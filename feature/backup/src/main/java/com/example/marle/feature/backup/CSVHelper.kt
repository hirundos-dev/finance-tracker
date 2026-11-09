package com.example.marle.feature.backup

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.marle.data.Category
import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.data.CashbackBackupData
import java.io.File
import java.io.InputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level
import com.example.marle.core.common.toMinorUnits

data class BackupData(
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val errors: List<String> = emptyList(),
    /** `null` — в файле не было блока кешбэка (старый формат). */
    val cashback: CashbackBackupData? = null,
    /** `null` — в файле не было блока настроек (CSV/XLSX и старый JSON). */
    val settings: BackupSettings? = null
)

object CSVHelper {

    private val logger = AndroidLogger.getLogger(CSVHelper::class.java.name)
    // Экспорт пишет миллисекунды: без них round-trip CSV менял дату, а с ней и ключ
    // уникального индекса (date, amount, category, note) — импорт того же файла после
    // восстановления из JSON давал дубликаты.
    private val msDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss.SSS")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
    private val legacyDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    private const val BOM = "\uFEFF"
    private const val FORMULA_TRIGGERS = "=+-@"
    private const val HEADER = "#FINANCETRACKER BACKUP v1"
    private const val CATEGORIES_SECTION = "#CATEGORIES"
    private const val TRANSACTIONS_SECTION = "#TRANSACTIONS"
    private const val GOALS_SECTION = "#GOALS"
    private const val CATEGORIES_COLUMNS = "name;type;keywords;iconName;colorIndex"
    private const val TRANSACTIONS_COLUMNS = "date;type;category;amount;note"
    private const val GOALS_COLUMNS = "name;keyword;targetAmount;iconName;colorIndex;initialAmount"

    fun exportToCSV(context: Context, categories: List<Category>, transactions: List<Transaction>, goals: List<Goal> = emptyList()): String? {
        return try {
            val fileName = "backup_${System.currentTimeMillis()}.csv"

            val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(context, categories, transactions, goals, fileName)
            } else {
                saveToDownloadsOld(context, categories, transactions, goals, fileName)
            }

            // Файл мог не записаться без исключения: insert/openOutputStream
            // возвращают null при недоступном томе или переполнении хранилища.
            // Раньше это выглядело как успех, а счётчик бэкапа сбрасывался.
            if (saved) {
                fileName
            } else {
                logger.warning("exportToCSV: file was not written")
                null
            }
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "exportToCSV failed", e)
            null
        }
    }

    fun importFromCSV(inputStream: InputStream): BackupData {
        val categories = mutableListOf<Category>()
        val transactions = mutableListOf<Transaction>()
        val goals = mutableListOf<Goal>()
        val errors = mutableListOf<String>()
        var sectionsFound = 0
        var sawContent = false

        try {
            inputStream.bufferedReader().use { reader ->
                val lines = readCsvRecords(reader)
                var currentSection = ""
                var headerSkipped = false

                for (line in lines) {
                    val trimmed = line.trim()
                        .removePrefix(BOM)
                        .trim()

                    if (trimmed.isBlank()) continue
                    sawContent = true
                    if (trimmed == HEADER || trimmed == "sep=;") continue

                    when (trimmed) {
                        CATEGORIES_SECTION -> { currentSection = "categories"; headerSkipped = false; sectionsFound++; continue }
                        TRANSACTIONS_SECTION -> { currentSection = "transactions"; headerSkipped = false; sectionsFound++; continue }
                        GOALS_SECTION -> { currentSection = "goals"; headerSkipped = false; sectionsFound++; continue }
                    }

                    when (currentSection) {
                        "categories" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val category = parseCategoryRow(trimmed)
                            if (category != null) categories.add(category)
                        }
                        "transactions" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val transaction = parseTransactionRow(trimmed, errors)
                            if (transaction != null) transactions.add(transaction)
                        }
                        "goals" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val goal = parseGoalRow(trimmed)
                            if (goal != null) goals.add(goal)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "importFromCSV failed", e)
            throw e
        }

        // Содержимое есть, а ни одного маркера секции нет — это не бэкап, а
        // произвольный CSV, начинающийся с "sep=;" (экспорт из таблицы). Пустой
        // разбор в режиме RESTORE раньше приводил к очистке базы, поэтому такой
        // файл отвергаем. Полностью пустой файл остаётся валидным «пустым» вводом.
        if (sectionsFound == 0 && sawContent) {
            throw IllegalArgumentException("Not a marle backup file")
        }

        return BackupData(categories, transactions, goals, errors)
    }

    private fun saveToMediaStore(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>,
        fileName: String
    ): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/marle"
            )
        }

        val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
            ?: return false
        val outputStream = resolver.openOutputStream(uri)
            ?: return false
        outputStream.bufferedWriter().use { writer ->
            writeContent(writer, categories, transactions, goals)
        }
        return true
    }

    private fun saveToDownloadsOld(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>,
        fileName: String
    ): Boolean {
        val downloadsDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        val file = File(downloadsDir, fileName)
        file.printWriter().use { writer ->
            writeContent(writer, categories, transactions, goals)
        }
        return true
    }

    internal fun writeContent(writer: java.io.Writer, categories: List<Category>, transactions: List<Transaction>, goals: List<Goal> = emptyList()) {
        writer.write(BOM)
        writer.write("sep=;\n")
        writer.write("$HEADER\n")

        writer.write("$CATEGORIES_SECTION\n")
        writer.write("$CATEGORIES_COLUMNS\n")
        for (cat in categories) {
            writer.write(formatCategoryRow(cat))
        }

        writer.write("$TRANSACTIONS_SECTION\n")
        writer.write("$TRANSACTIONS_COLUMNS\n")
        for (tx in transactions) {
            writer.write(formatTransactionRow(tx))
        }

        if (goals.isNotEmpty()) {
            writer.write("$GOALS_SECTION\n")
            writer.write("$GOALS_COLUMNS\n")
            for (goal in goals) {
                writer.write(formatGoalRow(goal))
            }
        }
    }

    internal fun csvEscape(value: String): String {
        // Excel/Sheets исполняют текст, начинающийся с = + - @, как формулу.
        // Ведущий апостроф заставляет читать значение как обычный текст;
        // на импорте он снимается в unescapeFormula. Апостроф ставим ДО
        // квотирования: иначе он встал бы перед открывающей кавычкой и Excel
        // разобрал бы поле как незакавыченное, разбив его по «;».
        val neutralized = if (value.isNotEmpty() && value[0] in FORMULA_TRIGGERS) "'$value" else value
        return if (neutralized.contains(';') || neutralized.contains('"') || neutralized.contains('\n')) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    /**
     * Снимает защитный апостроф, добавленный [csvEscape] против формул.
     * Значение, которое само начиналось с «'» + формулы, здесь неотличимо от
     * защищённого, поэтому теряет апостроф — осознанное ограничение: для заметок
     * это вырожденный случай.
     */
    internal fun unescapeFormula(value: String): String =
        if (value.length > 1 && value[0] == '\'' && value[1] in FORMULA_TRIGGERS) value.substring(1) else value

    private fun formatDate(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(msDateFormatter)
    }

    /**
     * Принимает три формата: с миллисекундами (текущий экспорт), с секундами и
     * legacy без секунд. Файлы, выгруженные предыдущими версиями, читаются дальше.
     */
    private fun parseDate(dateStr: String): Long {
        val localDateTime = try {
            java.time.LocalDateTime.parse(dateStr, msDateFormatter)
        } catch (e: java.time.format.DateTimeParseException) {
            try {
                java.time.LocalDateTime.parse(dateStr, dateFormatter)
            } catch (e2: java.time.format.DateTimeParseException) {
                java.time.LocalDateTime.parse(dateStr, legacyDateFormatter)
            }
        }
        return localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun formatAmount(minor: Long): String =
        java.math.BigDecimal.valueOf(minor, 2).toPlainString().replace('.', ',')

    private fun parseAmount(amountStr: String): Long {
        val value = amountStr.replace(',', '.').toBigDecimalOrNull()
            ?: throw NumberFormatException("Unparseable amount")
        // NaN/Infinity из правленого файла не разбираются в BigDecimal и уходят
        // в errors как нераспознанные; переполнение Long ловится тем же catch.
        return value.toMinorUnits()
    }

    private fun formatCategoryRow(category: Category): String {
        return "${csvEscape(category.name)};" +
                "${category.type.name};" +
                "${csvEscape(category.keywords)};" +
                "${csvEscape(category.iconName)};" +
                "${category.colorIndex}\n"
    }

    private fun parseCategoryRow(row: String): Category? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 4) return null

            Category(
                id = 0,
                name = parts[0],
                type = if (parts[1] == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE,
                keywords = parts.getOrElse(2) { "" },
                iconName = parts.getOrElse(3) { "" },
                colorIndex = parts.getOrElse(4) { "0" }.toIntOrNull() ?: 0
            )
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Failed to parse category row (${row.length} chars)", e)
            null
        }
    }

    internal fun formatTransactionRow(transaction: Transaction): String {
        val dateStr = formatDate(transaction.date)
        val typeStr = if (transaction.type == TransactionType.INCOME) "INCOME" else "EXPENSE"
        val amountStr = formatAmount(transaction.amountMinor)

        return "$dateStr;" +
                "$typeStr;" +
                "${csvEscape(transaction.category)};" +
                "$amountStr;" +
                "${csvEscape(transaction.note)}\n"
    }

    private fun parseTransactionRow(row: String, errors: MutableList<String>): Transaction? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 5) return null

            Transaction(
                id = 0,
                amountMinor = parseAmount(parts[3]),
                category = parts[2],
                type = if (parts[1] == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE,
                date = parseDate(parts[0]),
                note = parts.getOrElse(4) { "" }
            )
        } catch (e: Exception) {
            // Содержимое строки в лог не пишем: это сумма, категория и заметка
            // пользователя, а logcat доступен любому с adb. Сама строка попадает
            // в errors и показывается пользователю как «пропущено строк: N».
            logger.log(Level.WARNING, "Failed to parse transaction row (${row.length} chars)", e)
            errors.add(row)
            null
        }
    }

    private fun formatGoalRow(goal: Goal): String {
        return "${csvEscape(goal.name)};" +
                "${csvEscape(goal.keyword)};" +
                "${formatAmount(goal.targetAmountMinor)};" +
                "${csvEscape(goal.iconName)};" +
                "${goal.colorIndex};" +
                "${formatAmount(goal.initialAmountMinor)}\n"
    }

    private fun parseGoalRow(row: String): Goal? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 5) return null

            Goal(
                id = 0,
                name = parts[0],
                keyword = parts[1],
                targetAmountMinor = parts.getOrElse(2) { "0" }.let { runCatching { parseAmount(it) }.getOrDefault(0L) },
                iconName = parts[3],
                colorIndex = parts[4].toIntOrNull() ?: 0,
                initialAmountMinor = parts.getOrNull(5)?.let { runCatching { parseAmount(it) }.getOrDefault(0L) } ?: 0L
            )
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Failed to parse goal row (${row.length} chars)", e)
            null
        }
    }

    /**
     * Читает записи CSV, уважая кавычки: перевод строки внутри поля в кавычках —
     * часть значения, а не конец записи. Кавычка открывает поле только в его
     * начале, а одиночная кавычка в середине незакавыченного поля — обычный
     * символ: иначе одна потерянная кавычка в правленом файле склеила бы весь
     * остаток файла в одну запись (старое `readLines()` так не ломалось).
     * Удвоенная кавычка `""` внутри поля — литеральная кавычка и поле не закрывает.
     */
    internal fun readCsvRecords(reader: java.io.BufferedReader): List<String> {
        val records = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var atFieldStart = true

        var code = reader.read()
        while (code != -1) {
            val char = code.toChar()
            when {
                inQuotes && char == '"' -> {
                    current.append(char)
                    val next = reader.read()
                    if (next != -1 && next.toChar() == '"') {
                        current.append('"') // "" — литеральная кавычка, поле не закрыто
                    } else {
                        inQuotes = false
                        atFieldStart = false
                        code = next
                        continue
                    }
                }
                inQuotes -> current.append(char)
                char == '"' && atFieldStart -> {
                    inQuotes = true
                    current.append(char)
                    atFieldStart = false
                }
                char == '\n' -> {
                    // \r остаётся от CRLF-терминатора строки — срезаем его.
                    records.add(current.toString().removeSuffix("\r"))
                    current.clear()
                    atFieldStart = true
                }
                else -> {
                    current.append(char)
                    atFieldStart = char == ';'
                }
            }
            code = reader.read()
        }
        if (current.isNotEmpty()) records.add(current.toString().removeSuffix("\r"))
        return records
    }

    private fun parseCsvRow(row: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var quotedField = false

        fun finishField() {
            // Поле в кавычках берётся как есть: пробелы по краям значимы, они часть
            // заметки и участвуют в ключе уникального индекса. Без кавычек — trim,
            // как и раньше: так читаются файлы, где после «;» стоит пробел.
            result.add(unescapeFormula(if (quotedField) current.toString() else current.toString().trim()))
            current.clear()
            quotedField = false
        }

        var index = 0
        while (index < row.length) {
            val char = row[index]
            when {
                char == '"' -> {
                    if (inQuotes && index + 1 < row.length && row[index + 1] == '"') {
                        // Удвоенная кавычка внутри поля — одна литеральная кавычка
                        // (раньше обе просто выбрасывались, и текст терял «"»).
                        current.append('"')
                        index++
                    } else {
                        inQuotes = !inQuotes
                        quotedField = true
                    }
                }
                char == ';' && !inQuotes -> finishField()
                else -> current.append(char)
            }
            index++
        }
        finishField()

        return result
    }
}
