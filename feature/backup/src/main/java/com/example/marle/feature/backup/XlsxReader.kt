package com.example.marle.feature.backup

import com.example.marle.core.common.toMinorUnits
import com.example.marle.data.Category
import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.zip.ZipInputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Чтение `.xlsx`: минимальный OOXML-парсер. Терпим к файлам, пересохранённым
 * настоящим Excel (sharedStrings, перестановка колонок), колонки сопоставляем по
 * заголовку. XML парсим с отключённым DOCTYPE/внешними сущностями (XXE).
 */
object XlsxReader {

    private const val NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    private val msDate = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss.SSS")
    private val secDate = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
    private val legacyDate = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    fun read(bytes: ByteArray): BackupData {
        val parts = unzip(bytes)

        val workbookBytes = parts["xl/workbook.xml"]
            ?: throw IllegalArgumentException("Not a marle backup file")
        val shared = parts["xl/sharedStrings.xml"]?.let { readSharedStrings(parseXml(it)) } ?: emptyList()
        val rels = parts["xl/_rels/workbook.xml.rels"]?.let { readRels(parseXml(it)) } ?: emptyMap()

        val categories = mutableListOf<Category>()
        val transactions = mutableListOf<Transaction>()
        val goals = mutableListOf<Goal>()
        val errors = mutableListOf<String>()
        var recognized = 0

        for ((name, rid) in readWorkbook(parseXml(workbookBytes))) {
            val target = rels[rid] ?: continue
            val path = if (target.startsWith("/")) target.removePrefix("/") else "xl/$target"
            val sheetBytes = parts[path] ?: continue
            val doc = parseXml(sheetBytes)
            when (name.trim().lowercase()) {
                "categories" -> { recognized++; categories += parseCategories(doc, shared, errors) }
                "transactions" -> { recognized++; transactions += parseTransactions(doc, shared, errors) }
                "goals" -> { recognized++; goals += parseGoals(doc, shared, errors) }
            }
        }

        if (recognized == 0) throw IllegalArgumentException("Not a marle backup file")
        return BackupData(categories, transactions, goals, errors)
    }

    internal fun unzip(bytes: ByteArray, maxBytes: Int = MAX_UNZIPPED): Map<String, ByteArray> {
        val result = linkedMapOf<String, ByteArray>()
        var total = 0
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val data = readEntry(zip, maxBytes, total)
                total += data.size
                result[entry.name] = data
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return result
    }

    private fun readEntry(zip: ZipInputStream, maxBytes: Int, alreadyRead: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val read = zip.read(buffer)
            if (read == -1) break
            out.write(buffer, 0, read)
            if (alreadyRead + out.size() > maxBytes) throw IllegalArgumentException("xlsx too large")
        }
        return out.toByteArray()
    }

    private fun parseXml(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        setFeatureQuietly(factory, "http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeatureQuietly(factory, "http://xml.org/sax/features/external-general-entities", false)
        setFeatureQuietly(factory, "http://xml.org/sax/features/external-parameter-entities", false)
        setFeatureQuietly(factory, XMLConstants.FEATURE_SECURE_PROCESSING, true)
        factory.isExpandEntityReferences = false
        setAttributeQuietly(factory, "http://javax.xml.XMLConstants/property/accessExternalDTD", "")
        setAttributeQuietly(factory, "http://javax.xml.XMLConstants/property/accessExternalSchema", "")
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun setFeatureQuietly(factory: DocumentBuilderFactory, name: String, value: Boolean) {
        try {
            factory.setFeature(name, value)
        } catch (_: Exception) {
            // Часть фич не поддерживается на Android; остальные уже отключены.
        }
    }

    private fun setAttributeQuietly(factory: DocumentBuilderFactory, name: String, value: String) {
        try {
            factory.setAttribute(name, value)
        } catch (_: Exception) {
        }
    }

    // --- структура пакета ---

    private fun readWorkbook(doc: Document): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val sheets = doc.getElementsByTagNameNS(NS_MAIN, "sheet")
        for (i in 0 until sheets.length) {
            val el = sheets.item(i) as? Element ?: continue
            result += el.getAttribute("name") to el.getAttributeNS(NS_REL, "id")
        }
        return result
    }

    private fun readRels(doc: Document): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val rels = doc.getElementsByTagNameNS("*", "Relationship")
        for (i in 0 until rels.length) {
            val el = rels.item(i) as? Element ?: continue
            result[el.getAttribute("Id")] = el.getAttribute("Target")
        }
        return result
    }

    private fun readSharedStrings(doc: Document): List<String> {
        val result = mutableListOf<String>()
        val items = doc.getElementsByTagNameNS(NS_MAIN, "si")
        for (i in 0 until items.length) {
            result += textOf(items.item(i))
        }
        return result
    }

    // --- листы ---

    private fun parseCategories(doc: Document, shared: List<String>, errors: MutableList<String>): List<Category> =
        dataRows(doc, shared).mapNotNull { row ->
            val name = str(row["name"])
            if (name.isEmpty()) {
                errors += "categories row skipped"
                return@mapNotNull null
            }
            Category(
                id = 0,
                name = name,
                keywords = str(row["keywords"]),
                type = typeOf(str(row["type"])),
                iconName = str(row["iconname"]),
                colorIndex = intOf(row["colorindex"])
            )
        }

    private fun parseTransactions(doc: Document, shared: List<String>, errors: MutableList<String>): List<Transaction> =
        dataRows(doc, shared).mapNotNull { row ->
            val date = row["date"]?.let { toEpochMillis(it) }
            val amountMinor = row["amount"]?.let { toMinor(it) }
            if (date == null || amountMinor == null) {
                errors += "transactions row skipped"
                return@mapNotNull null
            }
            Transaction(
                id = 0,
                amountMinor = amountMinor,
                category = str(row["category"]),
                type = typeOf(str(row["type"])),
                date = date,
                note = str(row["note"])
            )
        }

    private fun parseGoals(doc: Document, shared: List<String>, errors: MutableList<String>): List<Goal> =
        dataRows(doc, shared).mapNotNull { row ->
            val name = str(row["name"])
            if (name.isEmpty()) {
                errors += "goals row skipped"
                return@mapNotNull null
            }
            Goal(
                id = 0,
                name = name,
                keyword = str(row["keyword"]),
                targetAmountMinor = row["targetamount"]?.let { toMinor(it) } ?: 0L,
                initialAmountMinor = row["initialamount"]?.let { toMinor(it) } ?: 0L,
                iconName = str(row["iconname"]),
                colorIndex = intOf(row["colorindex"])
            )
        }

    private fun dataRows(doc: Document, shared: List<String>): List<Map<String, CellValue>> {
        val rows = elements(doc, NS_MAIN, "row")
        if (rows.isEmpty()) return emptyList()

        val header = mutableMapOf<String, String>()
        for (cell in cellsOf(rows.first())) {
            header[columnLetters(cell.getAttribute("r"))] = rawText(cell, shared).trim().lowercase()
        }

        return rows.drop(1).map { row ->
            val values = mutableMapOf<String, CellValue>()
            for (cell in cellsOf(row)) {
                val field = header[columnLetters(cell.getAttribute("r"))] ?: continue
                readCell(cell, shared)?.let { values[field] = it }
            }
            values
        }
    }

    // --- ячейки ---

    private sealed interface CellValue {
        data class Num(val value: Double) : CellValue
        data class Str(val value: String) : CellValue
    }

    private fun readCell(cell: Element, shared: List<String>): CellValue? = when (cell.getAttribute("t")) {
        "s" -> {
            val index = firstText(cell, "v").trim().toIntOrNull() ?: return null
            CellValue.Str(shared.getOrElse(index) { "" })
        }
        "inlineStr" -> CellValue.Str(textOf(cell))
        "str", "b" -> CellValue.Str(firstText(cell, "v"))
        else -> {
            val text = firstText(cell, "v").trim()
            when {
                text.isEmpty() -> null
                else -> text.toDoubleOrNull()?.let { CellValue.Num(it) } ?: CellValue.Str(text)
            }
        }
    }

    /** Текст ячейки без типовой конвертации — нужен только для строки заголовков. */
    private fun rawText(cell: Element, shared: List<String>): String = when (val value = readCell(cell, shared)) {
        is CellValue.Str -> value.value
        is CellValue.Num -> value.value.toString()
        null -> ""
    }

    private fun toEpochMillis(value: CellValue): Long? = when (value) {
        is CellValue.Num -> ExcelDate.fromSerial(value.value)
        is CellValue.Str -> parseDateText(value.value)
    }

    /** Рубли из ячейки → копейки. Нераспознанное значение или переполнение — null. */
    private fun toMinor(value: CellValue): Long? = when (value) {
        is CellValue.Num -> runCatching { value.value.toMinorUnits() }.getOrNull()
        is CellValue.Str -> value.value.trim().replace(',', '.').toBigDecimalOrNull()
            ?.let { decimal -> runCatching { decimal.toMinorUnits() }.getOrNull() }
    }

    private fun parseDateText(text: String): Long? {
        val trimmed = text.trim()
        for (formatter in listOf(msDate, secDate, legacyDate)) {
            try {
                return LocalDateTime.parse(trimmed, formatter)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (_: DateTimeParseException) {
            }
        }
        return null
    }

    private fun str(value: CellValue?): String = (value as? CellValue.Str)?.value.orEmpty()

    private fun intOf(value: CellValue?): Int = when (value) {
        is CellValue.Num -> value.value.toInt()
        is CellValue.Str -> value.value.trim().toIntOrNull() ?: 0
        null -> 0
    }

    private fun typeOf(value: String): TransactionType =
        if (value.equals("INCOME", ignoreCase = true)) TransactionType.INCOME else TransactionType.EXPENSE

    // --- DOM helpers ---

    private fun elements(node: Document, namespace: String, localName: String): List<Element> {
        val list = node.getElementsByTagNameNS(namespace, localName)
        return (0 until list.length).mapNotNull { list.item(it) as? Element }
    }

    private fun cellsOf(row: Element): List<Element> {
        val result = mutableListOf<Element>()
        val children = row.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType == Node.ELEMENT_NODE && node.localName == "c") {
                result += node as Element
            }
        }
        return result
    }

    private fun firstText(element: Element, localName: String): String {
        val list = element.getElementsByTagNameNS(NS_MAIN, localName)
        return if (list.length == 0) "" else list.item(0).textContent.orEmpty()
    }

    /** Конкатенация всех `<t>` внутри узла (`<is>`, `<si>`, в том числе из `<r>`). */
    private fun textOf(element: Node): String {
        if (element.nodeType != Node.ELEMENT_NODE) return element.textContent.orEmpty()
        val el = element as Element
        val texts = el.getElementsByTagNameNS(NS_MAIN, "t")
        if (texts.length == 0) return ""
        val sb = StringBuilder()
        for (i in 0 until texts.length) {
            sb.append(texts.item(i).textContent.orEmpty())
        }
        return sb.toString()
    }

    private fun columnLetters(ref: String): String = ref.takeWhile { it.isLetter() }

    internal const val MAX_UNZIPPED = 50 * 1024 * 1024
}