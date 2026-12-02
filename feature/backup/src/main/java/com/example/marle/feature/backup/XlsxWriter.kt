package com.example.marle.feature.backup

import com.example.marle.data.Bank
import com.example.marle.data.CashbackBackupData
import com.example.marle.data.CashbackBackupEntry
import com.example.marle.data.CashbackCategory
import com.example.marle.data.Category
import com.example.marle.data.Goal
import com.example.marle.data.Merchant
import com.example.marle.data.Task
import com.example.marle.data.Transaction
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Минимальный OOXML-писатель: шесть листов (Categories/Transactions/Goals и три
 * листа кешбэка), седьмой `Merchants`, если он запрошен, и восьмой `Tasks`.
 * Текст — inline-строки (Excel их не исполняет как формулы),
 * числа — числовые ячейки, даты — serial-значения со стилем. Без внешних зависимостей.
 */
object XlsxWriter {

    private const val NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val NS_PKG_REL = "http://schemas.openxmlformats.org/package/2006/relationships"
    private const val NS_CT = "http://schemas.openxmlformats.org/package/2006/content-types"
    private const val NS_CORE = "http://schemas.openxmlformats.org/package/2006/metadata/core-properties"
    private const val NS_APP = "http://schemas.openxmlformats.org/officeDocument/2006/extended-properties"

    fun write(
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal> = emptyList(),
        cashback: CashbackBackupData = CashbackBackupData(),
        merchants: List<Merchant>? = null,
        tasks: List<Task> = emptyList()
    ): ByteArray {
        val hasMerchantsSheet = merchants != null
        val parts = linkedMapOf(
            "[Content_Types].xml" to contentTypes(hasMerchantsSheet),
            "_rels/.rels" to rootRels(),
            "docProps/core.xml" to coreProps(),
            "docProps/app.xml" to appProps(),
            "xl/workbook.xml" to workbook(hasMerchantsSheet),
            "xl/_rels/workbook.xml.rels" to workbookRels(hasMerchantsSheet),
            "xl/styles.xml" to styles(),
            "xl/worksheets/sheet1.xml" to categoriesSheet(categories),
            "xl/worksheets/sheet2.xml" to transactionsSheet(transactions),
            "xl/worksheets/sheet3.xml" to goalsSheet(goals),
            "xl/worksheets/sheet4.xml" to cashbackBanksSheet(cashback.banks),
            "xl/worksheets/sheet5.xml" to cashbackCategoriesSheet(cashback.categories),
            "xl/worksheets/sheet6.xml" to cashbackEntriesSheet(cashback.entries),
            "xl/worksheets/sheet8.xml" to tasksSheet(tasks)
        )
        if (merchants != null) {
            parts["xl/worksheets/sheet7.xml"] = merchantsSheet(merchants)
        }

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, content) in parts) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private sealed interface Cell {
        data class Text(val value: String) : Cell
        data class Number(val value: Double) : Cell
        data class Date(val epochMillis: Long) : Cell
        object Empty : Cell
    }

    private fun categoriesSheet(categories: List<Category>): String = sheet(
        header = listOf("name", "type", "keywords", "iconName", "colorIndex"),
        rows = categories.map { c ->
            listOf(
                Cell.Text(c.name), Cell.Text(c.type.name), Cell.Text(c.keywords),
                Cell.Text(c.iconName), Cell.Number(c.colorIndex.toDouble())
            )
        }
    )

    private fun transactionsSheet(transactions: List<Transaction>): String = sheet(
        header = listOf("date", "type", "category", "amount", "note"),
        rows = transactions.map { t ->
            listOf(
                Cell.Date(t.date), Cell.Text(t.type.name), Cell.Text(t.category),
                Cell.Number(t.amountMinor / 100.0), Cell.Text(t.note)
            )
        }
    )

    private fun goalsSheet(goals: List<Goal>): String = sheet(
        header = listOf(
            "name", "keyword", "targetAmount", "deadlineEpochDay", "initialAmount", "createdAtEpochDay"
        ),
        rows = goals.map { g ->
            listOf(
                Cell.Text(g.name), Cell.Text(g.keyword), Cell.Number(g.targetAmountMinor / 100.0),
                g.deadlineEpochDay?.let { Cell.Number(it.toDouble()) } ?: Cell.Empty,
                Cell.Number(g.initialAmountMinor / 100.0),
                g.createdAtEpochDay?.let { Cell.Number(it.toDouble()) } ?: Cell.Empty
            )
        }
    )

    private fun cashbackBanksSheet(banks: List<Bank>): String = sheet(
        header = listOf("name", "presetKey", "colorIndex", "logoKey", "isCustom", "iconName"),
        rows = banks.map { b ->
            listOf(
                Cell.Text(b.name), Cell.Text(b.presetKey), Cell.Number(b.colorIndex.toDouble()),
                Cell.Text(b.logoKey), Cell.Text(b.isCustom.toString()), Cell.Text(b.iconName)
            )
        }
    )

    private fun cashbackCategoriesSheet(categories: List<CashbackCategory>): String = sheet(
        header = listOf("name", "presetKey", "isCustom", "iconName", "colorIndex"),
        rows = categories.map { c ->
            listOf(
                Cell.Text(c.name), Cell.Text(c.presetKey), Cell.Text(c.isCustom.toString()),
                Cell.Text(c.iconName), Cell.Number(c.colorIndex.toDouble())
            )
        }
    )

    private fun cashbackEntriesSheet(entries: List<CashbackBackupEntry>): String = sheet(
        header = listOf("bank", "category", "percent", "year", "month"),
        rows = entries.map { e ->
            listOf(
                Cell.Text(e.bankName), Cell.Text(e.categoryName), Cell.Number(e.percent),
                Cell.Number(e.year.toDouble()), Cell.Number(e.month.toDouble())
            )
        }
    )

    private fun merchantsSheet(merchants: List<Merchant>): String = sheet(
        header = listOf(
            "name", "presetKey", "keywords", "iconName", "colorIndex", "imagePath", "isCustom", "sortOrder"
        ),
        rows = merchants.map { m ->
            listOf(
                Cell.Text(m.name), Cell.Text(m.presetKey), Cell.Text(m.keywords),
                Cell.Text(m.iconName), Cell.Number(m.colorIndex.toDouble()), Cell.Text(m.imagePath),
                Cell.Text(m.isCustom.toString()), Cell.Number(m.sortOrder.toDouble())
            )
        }
    )

    private fun tasksSheet(tasks: List<Task>): String = sheet(
        header = listOf(
            "title", "status", "isDone", "createdAtMillis", "statusChangedAtMillis",
            "description", "tag", "deadlineEpochDay", "informerTitle", "informerDescription"
        ),
        rows = tasks.map { t ->
            listOf(
                Cell.Text(t.title), Cell.Text(t.status.name), Cell.Text(t.isDone.toString()),
                Cell.Number(t.createdAtMillis.toDouble()), Cell.Number(t.statusChangedAtMillis.toDouble()),
                Cell.Text(t.description.orEmpty()), Cell.Text(t.tag.orEmpty()),
                t.deadlineEpochDay?.let { Cell.Number(it.toDouble()) } ?: Cell.Empty,
                Cell.Text(t.informerTitle.orEmpty()), Cell.Text(t.informerDescription.orEmpty())
            )
        }
    )

    private fun sheet(header: List<String>, rows: List<List<Cell>>): String {
        val sb = StringBuilder()
        sb.append(XML_DECL)
        sb.append("<worksheet xmlns=\"").append(NS_MAIN).append("\"><sheetData>")
        appendRow(sb, 1, header.map { Cell.Text(it) })
        rows.forEachIndexed { index, cells -> appendRow(sb, index + 2, cells) }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun appendRow(sb: StringBuilder, rowIndex: Int, cells: List<Cell>) {
        sb.append("<row r=\"").append(rowIndex).append("\">")
        cells.forEachIndexed { col, cell ->
            val ref = colLetter(col) + rowIndex
            when (cell) {
                is Cell.Text -> sb.append("<c r=\"").append(ref)
                    .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                    .append(xmlEscape(cell.value)).append("</t></is></c>")
                is Cell.Number -> sb.append("<c r=\"").append(ref).append("\"><v>")
                    .append(formatNumber(cell.value)).append("</v></c>")
                is Cell.Date -> sb.append("<c r=\"").append(ref).append("\" s=\"1\"><v>")
                    .append(formatSerial(cell.epochMillis)).append("</v></c>")
                Cell.Empty -> sb.append("<c r=\"").append(ref).append("\"/>")
            }
        }
        sb.append("</row>")
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A' + i % 26))
            i = i / 26 - 1
        }
        return sb.toString()
    }

    private fun formatNumber(value: Double): String =
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

    private fun formatSerial(epochMillis: Long): String =
        BigDecimal.valueOf(ExcelDate.toSerial(epochMillis)).toPlainString()

    private fun xmlEscape(value: String): String {
        val sb = StringBuilder(value.length + 16)
        for (ch in value) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun contentTypes(includeMerchants: Boolean): String = XML_DECL +
        "<Types xmlns=\"$NS_CT\">" +
        "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
        "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
        "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet3.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet4.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet5.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet6.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        (if (includeMerchants) "<Override PartName=\"/xl/worksheets/sheet7.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" else "") +
        "<Override PartName=\"/xl/worksheets/sheet8.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
        "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>" +
        "<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>" +
        "</Types>"

    private fun rootRels(): String = XML_DECL +
        "<Relationships xmlns=\"$NS_PKG_REL\">" +
        "<Relationship Id=\"rId1\" Type=\"$NS_REL/officeDocument\" Target=\"xl/workbook.xml\"/>" +
        "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>" +
        "<Relationship Id=\"rId3\" Type=\"$NS_REL/extended-properties\" Target=\"docProps/app.xml\"/>" +
        "</Relationships>"

    private fun workbook(includeMerchants: Boolean): String = XML_DECL +
        "<workbook xmlns=\"$NS_MAIN\" xmlns:r=\"$NS_REL\"><sheets>" +
        "<sheet name=\"Categories\" sheetId=\"1\" r:id=\"rId1\"/>" +
        "<sheet name=\"Transactions\" sheetId=\"2\" r:id=\"rId2\"/>" +
        "<sheet name=\"Goals\" sheetId=\"3\" r:id=\"rId3\"/>" +
        "<sheet name=\"CashbackBanks\" sheetId=\"4\" r:id=\"rId4\"/>" +
        "<sheet name=\"CashbackCategories\" sheetId=\"5\" r:id=\"rId5\"/>" +
        "<sheet name=\"CashbackEntries\" sheetId=\"6\" r:id=\"rId6\"/>" +
        (if (includeMerchants) "<sheet name=\"Merchants\" sheetId=\"7\" r:id=\"rId8\"/>" else "") +
        "<sheet name=\"Tasks\" sheetId=\"8\" r:id=\"rId9\"/>" +
        "</sheets></workbook>"

    private fun workbookRels(includeMerchants: Boolean): String = XML_DECL +
        "<Relationships xmlns=\"$NS_PKG_REL\">" +
        "<Relationship Id=\"rId1\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
        "<Relationship Id=\"rId2\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet2.xml\"/>" +
        "<Relationship Id=\"rId3\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet3.xml\"/>" +
        "<Relationship Id=\"rId4\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet4.xml\"/>" +
        "<Relationship Id=\"rId5\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet5.xml\"/>" +
        "<Relationship Id=\"rId6\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet6.xml\"/>" +
        (if (includeMerchants) "<Relationship Id=\"rId8\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet7.xml\"/>" else "") +
        "<Relationship Id=\"rId9\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet8.xml\"/>" +
        "<Relationship Id=\"rId7\" Type=\"$NS_REL/styles\" Target=\"styles.xml\"/>" +
        "</Relationships>"

    private fun styles(): String = XML_DECL +
        "<styleSheet xmlns=\"$NS_MAIN\">" +
        "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"yyyy\\-mm\\-dd\\ hh:mm:ss.000\"/></numFmts>" +
        "<fonts count=\"1\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>" +
        "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill>" +
        "<fill><patternFill patternType=\"gray125\"/></fill></fills>" +
        "<borders count=\"1\"><border/></borders>" +
        "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
        "<cellXfs count=\"2\">" +
        "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
        "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "</cellXfs>" +
        "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
        "</styleSheet>"

    private fun coreProps(): String = XML_DECL +
        "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\"" +
        " xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:dcterms=\"http://purl.org/dc/terms/\"" +
        " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">" +
        "<dc:creator>marle</dc:creator><cp:lastModifiedBy>marle</cp:lastModifiedBy>" +
        "<dcterms:created xsi:type=\"dcterms:W3CDTF\">2026-01-01T00:00:00Z</dcterms:created>" +
        "<dcterms:modified xsi:type=\"dcterms:W3CDTF\">2026-01-01T00:00:00Z</dcterms:modified>" +
        "</cp:coreProperties>"

    private fun appProps(): String = XML_DECL +
        "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\">" +
        "<Application>marle</Application></Properties>"

    private const val XML_DECL = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
}