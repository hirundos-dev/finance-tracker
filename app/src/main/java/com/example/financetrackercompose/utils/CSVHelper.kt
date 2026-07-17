package com.example.financetrackercompose.utils

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import java.io.File
import java.io.InputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.logging.Level
import java.util.logging.Logger

data class BackupData(
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList()
)

object CSVHelper {

    private val logger = Logger.getLogger(CSVHelper::class.java.name)
    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    private const val BOM = "\uFEFF"
    private const val HEADER = "#FINANCETRACKER BACKUP v1"
    private const val CATEGORIES_SECTION = "#CATEGORIES"
    private const val TRANSACTIONS_SECTION = "#TRANSACTIONS"
    private const val CATEGORIES_COLUMNS = "name;type;keywords;iconName;colorIndex"
    private const val TRANSACTIONS_COLUMNS = "date;type;category;amount;note"

    fun exportToCSV(context: Context, categories: List<Category>, transactions: List<Transaction>): String? {
        return try {
            val fileName = "backup_${System.currentTimeMillis()}.csv"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(context, categories, transactions, fileName)
            } else {
                saveToDownloadsOld(context, categories, transactions, fileName)
            }

            fileName
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "exportToCSV failed", e)
            null
        }
    }

    fun importFromCSV(inputStream: InputStream): BackupData {
        val categories = mutableListOf<Category>()
        val transactions = mutableListOf<Transaction>()

        try {
            inputStream.bufferedReader().use { reader ->
                val lines = reader.readLines()
                var currentSection = ""
                var headerSkipped = false

                for (line in lines) {
                    val trimmed = line.trim()
                        .removePrefix(BOM)
                        .trim()

                    if (trimmed.isBlank()) continue
                    if (trimmed == HEADER || trimmed == "sep=;") continue

                    when (trimmed) {
                        CATEGORIES_SECTION -> { currentSection = "categories"; continue }
                        TRANSACTIONS_SECTION -> { currentSection = "transactions"; continue }
                    }

                    when (currentSection) {
                        "categories" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val category = parseCategoryRow(trimmed)
                            if (category != null) categories.add(category)
                        }
                        "transactions" -> {
                            if (!headerSkipped) { headerSkipped = true; continue }
                            val transaction = parseTransactionRow(trimmed)
                            if (transaction != null) transactions.add(transaction)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "importFromCSV failed", e)
            throw e
        }

        return BackupData(categories, transactions)
    }

    private fun saveToMediaStore(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        fileName: String
    ) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/FinanceTracker"
            )
        }

        val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
        uri?.let {
            resolver.openOutputStream(it)?.use { outputStream ->
                outputStream.bufferedWriter().use { writer ->
                    writeContent(writer, categories, transactions)
                }
            }
        }
    }

    private fun saveToDownloadsOld(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        fileName: String
    ) {
        val downloadsDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        val file = File(downloadsDir, fileName)
        file.printWriter().use { writer ->
            writeContent(writer, categories, transactions)
        }
    }

    private fun writeContent(writer: java.io.Writer, categories: List<Category>, transactions: List<Transaction>) {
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
    }

    private fun csvEscape(value: String): String {
        return if (value.contains(';') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun formatDate(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(dateFormatter)
    }

    private fun parseDate(dateStr: String): Long {
        return try {
            val localDateTime = java.time.LocalDateTime.parse(dateStr, dateFormatter)
            localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }

    private fun formatAmount(amount: Double): String {
        return String.format(java.util.Locale("ru"), "%.2f", amount)
    }

    private fun parseAmount(amountStr: String): Double {
        return try {
            amountStr.replace(',', '.').toDouble()
        } catch (e: NumberFormatException) {
            0.0
        }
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
            logger.log(Level.WARNING, "Failed to parse category row: $row", e)
            null
        }
    }

    private fun formatTransactionRow(transaction: Transaction): String {
        val dateStr = formatDate(transaction.date)
        val typeStr = if (transaction.type == TransactionType.INCOME) "INCOME" else "EXPENSE"
        val amountStr = formatAmount(transaction.amount)

        return "$dateStr;" +
                "$typeStr;" +
                "${csvEscape(transaction.category)};" +
                "$amountStr;" +
                "${csvEscape(transaction.note)}\n"
    }

    private fun parseTransactionRow(row: String): Transaction? {
        return try {
            val parts = parseCsvRow(row)
            if (parts.size < 5) return null

            Transaction(
                id = 0,
                amount = parseAmount(parts[3]),
                category = parts[2],
                type = if (parts[1] == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE,
                date = parseDate(parts[0]),
                note = parts.getOrElse(4) { "" }
            )
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Failed to parse transaction row: $row", e)
            null
        }
    }

    private fun parseCsvRow(row: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false

        for (char in row) {
            when {
                char == '"' -> inQuotes = !inQuotes
                char == ';' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(char)
            }
        }
        result.add(current.toString().trim())

        return result
    }
}
