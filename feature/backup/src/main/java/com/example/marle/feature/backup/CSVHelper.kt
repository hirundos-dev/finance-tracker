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
import com.example.marle.data.CarBackupData
import com.example.marle.data.CashbackBackupEntry
import com.example.marle.data.CashbackCategory
import com.example.marle.data.Bank
import com.example.marle.data.Merchant
import com.example.marle.data.Task
import com.example.marle.data.TaskStatus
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
    val settings: BackupSettings? = null,
    val merchants: List<Merchant> = emptyList(),
    /** `true` — в файле была секция/лист мерчантов, даже если список пуст. */
    val hasMerchants: Boolean = false,
    val tasks: List<Task> = emptyList(),
    /** `true` — в файле была секция/лист задач, даже если список пуст. */
    val hasTasks: Boolean = false,
    /** `null` — в файле не было блока авто-журнала (бэкап до версии 4). */
    val car: CarBackupData? = null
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
    private const val MERCHANTS_SECTION = "#MERCHANTS"
    private const val TASKS_SECTION = "#TASKS"
    private const val CASHBACK_BANKS_SECTION = "#CASHBACK_BANKS"
    private const val CASHBACK_CATEGORIES_SECTION = "#CASHBACK_CATEGORIES"
    private const val CASHBACK_ENTRIES_SECTION = "#CASHBACK_ENTRIES"
    private const val CATEGORIES_SECTION = "#CATEGORIES"
    private const val TRANSACTIONS_SECTION = "#TRANSACTIONS"
    private const val GOALS_SECTION = "#GOALS"
    private const val MERCHANTS_COLUMNS = "name;presetKey;keywords;iconName;colorIndex;imagePath;isCustom;sortOrder"
    private const val TASKS_COLUMNS = "title;status;isDone;createdAtMillis;statusChangedAtMillis;description;tag;deadlineEpochDay;informerTitle;informerDescription"
    private const val CASHBACK_BANKS_COLUMNS = "name;presetKey;colorIndex;logoKey;isCustom;iconName"
    private const val CASHBACK_CATEGORIES_COLUMNS = "name;presetKey;isCustom;iconName;colorIndex"
    private const val CASHBACK_ENTRIES_COLUMNS = "bank;category;percent;year;month"
    private const val CATEGORIES_COLUMNS = "name;type;keywords;iconName;colorIndex"
    private const val TRANSACTIONS_COLUMNS = "date;type;category;amount;note"
    private const val GOALS_COLUMNS = "name;keyword;targetAmount;iconName;colorIndex;initialAmount;deadlineEpochDay;createdAtEpochDay"

    fun exportToCSV(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal> = emptyList(),
        cashback: CashbackBackupData = CashbackBackupData(),
        merchants: List<Merchant>? = null,
        tasks: List<Task> = emptyList()
    ): String? {
        return try {
            val fileName = "backup_${System.currentTimeMillis()}.csv"

            val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(context, categories, transactions, goals, cashback, fileName, merchants, tasks)
            } else {
                saveToDownloadsOld(context, categories, transactions, goals, cashback, fileName, merchants, tasks)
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
        val cashbackBanks = mutableListOf<Bank>()
        val cashbackCategories = mutableListOf<CashbackCategory>()
        val cashbackEntries = mutableListOf<CashbackBackupEntry>()
        val merchants = mutableListOf<Merchant>()
        val tasks = mutableListOf<Task>()
        var sectionsFound = 0
        var cashbackSectionsFound = 0
        var merchantsSectionsFound = 0
        var tasksSectionsFound = 0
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
                        TASKS_SECTION -> { currentSection = "tasks"; headerSkipped = false; tasksSectionsFound++; sectionsFound++; continue }
                        MERCHANTS_SECTION -> { currentSection = "merchants"; headerSkipped = false; merchantsSectionsFound++; sectionsFound++; continue }
                        CASHBACK_BANKS_SECTION -> { currentSection = "cashbackBanks"; headerSkipped = false; cashbackSectionsFound++; sectionsFound++; continue }
                        CASHBACK_CATEGORIES_SECTION -> { currentSection = "cashbackCategories"; headerSkipped = false; cashbackSectionsFound++; sectionsFound++; continue }
                        CASHBACK_ENTRIES_SECTION -> { currentSection = "cashbackEntries"; headerSkipped = false; cashbackSectionsFound++; sectionsFound++; continue }
                        CATEGORIES_SECTION -> { currentSection = "categories"; headerSkipped = false; sectionsFound++; continue }
                        TRANSACTIONS_SECTION -> { currentSection = "transactions"; headerSkipped = false; sectionsFound++; continue }
                        GOALS_SECTION -> { currentSection = "goals"; headerSkipped = false; sectionsFound++; continue }
                    }

                    when (currentSection) {
                        "tasks" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val task = parseTaskRow(trimmed)
                            if (task != null) tasks.add(task)
                        }
                        "merchants" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val merchant = parseMerchantRow(trimmed)
                            if (merchant != null) merchants.add(merchant)
                        }
                        "cashbackBanks" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val bank = parseCashbackBankRow(trimmed)
                            if (bank != null) cashbackBanks.add(bank)
                        }
                        "cashbackCategories" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val category = parseCashbackCategoryRow(trimmed)
                            if (category != null) cashbackCategories.add(category)
                        }
                        "cashbackEntries" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val entry = parseCashbackEntryRow(trimmed)
                            if (entry != null) cashbackEntries.add(entry)
                        }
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

        val cashback = if (cashbackSectionsFound > 0) {
            CashbackBackupData(cashbackBanks, cashbackCategories, cashbackEntries)
        } else {
            null
        }

        return BackupData(
            categories, transactions, goals, errors,
            cashback = cashback,
            merchants = merchants,
            hasMerchants = merchantsSectionsFound > 0,
            tasks = tasks,
            hasTasks = tasksSectionsFound > 0
        )
    }

    private fun saveToMediaStore(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>,
        cashback: CashbackBackupData,
        fileName: String,
        merchants: List<Merchant>?,
        tasks: List<Task>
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
            writeContent(writer, categories, transactions, goals, cashback, merchants, tasks)
        }
        return true
    }

    private fun saveToDownloadsOld(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>,
        cashback: CashbackBackupData,
        fileName: String,
        merchants: List<Merchant>?,
        tasks: List<Task>
    ): Boolean {
        val downloadsDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        val file = File(downloadsDir, fileName)
        file.printWriter().use { writer ->
            writeContent(writer, categories, transactions, goals, cashback, merchants, tasks)
        }
        return true
    }

    internal fun writeContent(
        writer: java.io.Writer,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal> = emptyList(),
        cashback: CashbackBackupData = CashbackBackupData(),
        merchants: List<Merchant>? = null,
        tasks: List<Task> = emptyList()
    ) {
        writer.write(BOM)
        writer.write("sep=;\n")
        writer.write("$HEADER\n")

        // Задачи идут до известных старых секций: прежний парсер пропускает
        // незнакомые заголовки и продолжает читать файл.
        writer.write("$TASKS_SECTION\n")
        writer.write("$TASKS_COLUMNS\n")
        for (task in tasks) {
            writer.write(formatTaskRow(task))
        }

        // Мерчанты и кешбэк идут первыми: старый парсер не знает этих заголовков и
        // просто пропускает строки до #CATEGORIES, поэтому файл читается и там.
        if (merchants != null) {
            writer.write("$MERCHANTS_SECTION\n")
            writer.write("$MERCHANTS_COLUMNS\n")
            for (merchant in merchants) {
                writer.write(formatMerchantRow(merchant))
            }
        }

        // Секции кешбэка идут первыми: старый парсер не знает этих заголовков и
        // просто пропускает строки до #CATEGORIES, поэтому файл читается и там.
        writer.write("$CASHBACK_BANKS_SECTION\n")
        writer.write("$CASHBACK_BANKS_COLUMNS\n")
        for (bank in cashback.banks) {
            writer.write(formatCashbackBankRow(bank))
        }

        writer.write("$CASHBACK_CATEGORIES_SECTION\n")
        writer.write("$CASHBACK_CATEGORIES_COLUMNS\n")
        for (category in cashback.categories) {
            writer.write(formatCashbackCategoryRow(category))
        }

        writer.write("$CASHBACK_ENTRIES_SECTION\n")
        writer.write("$CASHBACK_ENTRIES_COLUMNS\n")
        for (entry in cashback.entries) {
            writer.write(formatCashbackEntryRow(entry))
        }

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

    private fun formatMerchantRow(merchant: Merchant): String =
        "${csvEscape(merchant.name)};" +
            "${csvEscape(merchant.presetKey)};" +
            "${csvEscape(merchant.keywords)};" +
            "${csvEscape(merchant.iconName)};" +
            "${merchant.colorIndex};" +
            "${csvEscape(merchant.imagePath)};" +
            "${merchant.isCustom};" +
            "${merchant.sortOrder}\n"

    private fun parseMerchantRow(row: String): Merchant? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 6) return null
            val name = parts[0].trim()
            if (name.isEmpty()) return null

            Merchant(
                id = 0,
                name = name,
                presetKey = parts[1],
                keywords = parts[2],
                iconName = parts[3],
                colorIndex = parts[4].toIntOrNull() ?: 0,
                imagePath = parts[5],
                isCustom = parts.getOrElse(6) { "true" }.equals("true", ignoreCase = true),
                sortOrder = parts.getOrElse(7) { "0" }.toIntOrNull() ?: 0
            )
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Failed to parse merchant row (${row.length} chars)", e)
            null
        }
    }

    private fun formatTaskRow(task: Task): String {
        return "${csvEscape(task.title)};" +
                "${task.status.name};" +
                "${task.isDone};" +
                "${task.createdAtMillis};" +
                "${task.statusChangedAtMillis};" +
                "${csvEscape(task.description.orEmpty())};" +
                "${csvEscape(task.tag.orEmpty())};" +
                "${task.deadlineEpochDay?.toString().orEmpty()};" +
                "${csvEscape(task.informerTitle.orEmpty())};" +
                "${csvEscape(task.informerDescription.orEmpty())}\n"
    }

    private fun parseTaskRow(row: String): Task? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 2) return null

            val title = parts[0]
            if (title.isBlank()) return null
            val createdAt = parts.getOrElse(3) { "" }.toLongOrNull() ?: 0L

            Task(
                id = 0,
                title = title,
                status = parseTaskStatus(parts[1]),
                isDone = parts.getOrElse(2) { "false" }.equals("true", ignoreCase = true),
                createdAtMillis = createdAt,
                statusChangedAtMillis = parts.getOrElse(4) { "" }.toLongOrNull() ?: createdAt,
                description = parts.getOrNull(5)?.takeIf { it.isNotEmpty() },
                tag = parts.getOrNull(6)?.takeIf { it.isNotEmpty() },
                deadlineEpochDay = parts.getOrNull(7)?.toLongOrNull(),
                informerTitle = parts.getOrNull(8)?.takeIf { it.isNotEmpty() },
                informerDescription = parts.getOrNull(9)?.takeIf { it.isNotEmpty() }
            )
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Failed to parse task row (${row.length} chars)", e)
            null
        }
    }

    private fun parseTaskStatus(value: String): TaskStatus =
        TaskStatus.entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TaskStatus.TODO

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

    private fun formatCashbackBankRow(bank: Bank): String {
        return "${csvEscape(bank.name)};" +
                "${csvEscape(bank.presetKey)};" +
                "${bank.colorIndex};" +
                "${csvEscape(bank.logoKey)};" +
                "${bank.isCustom};" +
                "${csvEscape(bank.iconName)}\n"
    }

    private fun parseCashbackBankRow(row: String): Bank? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 5) return null
            val name = parts[0].trim()
            if (name.isEmpty()) return null

            Bank(
                id = 0,
                name = name,
                presetKey = parts[1],
                colorIndex = parts[2].toIntOrNull() ?: 0,
                logoKey = parts[3],
                isCustom = parts[4].equals("true", ignoreCase = true),
                iconName = parts.getOrElse(5) { "" }
            )
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Failed to parse cashback bank row (${row.length} chars)", e)
            null
        }
    }

    private fun formatCashbackCategoryRow(category: CashbackCategory): String {
        return "${csvEscape(category.name)};" +
                "${csvEscape(category.presetKey)};" +
                "${category.isCustom};" +
                "${csvEscape(category.iconName)};" +
                "${category.colorIndex}\n"
    }

    private fun parseCashbackCategoryRow(row: String): CashbackCategory? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 5) return null
            val name = parts[0].trim()
            if (name.isEmpty()) return null

            CashbackCategory(
                id = 0,
                name = name,
                presetKey = parts[1],
                isCustom = parts[2].equals("true", ignoreCase = true),
                iconName = parts[3],
                colorIndex = parts[4].toIntOrNull() ?: -1
            )
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Failed to parse cashback category row (${row.length} chars)", e)
            null
        }
    }

    private fun formatCashbackEntryRow(entry: CashbackBackupEntry): String {
        // Процент пишем с запятой, как суммы: так файл одинаково открывается
        // в русской локали Excel. Чтение принимает и запятую, и точку.
        val percent = java.math.BigDecimal.valueOf(entry.percent)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')
        return "${csvEscape(entry.bankName)};" +
                "${csvEscape(entry.categoryName)};" +
                "$percent;" +
                "${entry.year};" +
                "${entry.month}\n"
    }

    private fun parseCashbackEntryRow(row: String): CashbackBackupEntry? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 5) return null

            val bankName = parts[0].trim()
            val categoryName = parts[1].trim()
            val percent = parts[2].replace(',', '.').toDoubleOrNull()
            val year = parts[3].toIntOrNull() ?: 0
            val month = parts[4].toIntOrNull() ?: 0

            if (bankName.isEmpty() || categoryName.isEmpty()) return null
            if (percent == null || percent !in 0.0..100.0) return null
            if (year <= 0 || month !in 1..12) return null

            CashbackBackupEntry(
                bankName = bankName,
                categoryName = categoryName,
                percent = percent,
                year = year,
                month = month
            )
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Failed to parse cashback entry row (${row.length} chars)", e)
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
        // Первые шесть колонок исторические: пустая иконка и 0 сохраняют
        // совместимость со старыми импортёрами, седьмая несёт дату цели.
        return "${csvEscape(goal.name)};" +
                "${csvEscape(goal.keyword)};" +
                "${formatAmount(goal.targetAmountMinor)};" +
                ";" +
                "0;" +
                "${formatAmount(goal.initialAmountMinor)};" +
                "${goal.deadlineEpochDay?.toString().orEmpty()};" +
                "${goal.createdAtEpochDay?.toString().orEmpty()}\n"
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
                initialAmountMinor = parts.getOrNull(5)?.let { runCatching { parseAmount(it) }.getOrDefault(0L) } ?: 0L,
                deadlineEpochDay = parts.getOrNull(6)?.toLongOrNull(),
                createdAtEpochDay = parts.getOrNull(7)?.toLongOrNull()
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
