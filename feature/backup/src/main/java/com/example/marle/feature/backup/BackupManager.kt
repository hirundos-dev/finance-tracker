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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level
import com.example.marle.core.common.toMinorUnits

object BackupManager {

    private val logger = AndroidLogger.getLogger(BackupManager::class.java.name)
    private const val FORMAT_VERSION = 2

    fun exportToJSON(context: Context, categories: List<Category>, transactions: List<Transaction>, goals: List<Goal> = emptyList()): String? {
        return try {
            val fileName = "backup_${System.currentTimeMillis()}.json"

            val json = buildJSON(categories, transactions, goals)

            val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(context, json, fileName)
            } else {
                saveToDownloadsOld(context, json, fileName)
            }

            // Файл мог не записаться без исключения: insert/openOutputStream
            // возвращают null при недоступном томе или переполнении хранилища.
            // Раньше это выглядело как успех, а счётчик бэкапа сбрасывался.
            if (saved) {
                fileName
            } else {
                logger.warning("exportToJSON: file was not written")
                null
            }
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "exportToJSON failed", e)
            null
        }
    }

    fun importFromJSON(inputStream: InputStream): BackupData {
        return try {
            val jsonString = inputStream.bufferedReader().readText()
            parseJSON(jsonString)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "importFromJSON failed", e)
            throw e
        }
    }

    private fun formatDate(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()

    private fun parseDate(dateStr: String): Long =
        LocalDate.parse(dateStr).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /**
     * Ядро экспорта без Android-записи: сериализует данные в JSON-строку.
     * `internal` — чтобы round-trip (buildJSON → importFromJSON) покрывался
     * JVM-тестами, как `CSVHelper.writeContent`.
     */
    internal fun buildJSON(categories: List<Category>, transactions: List<Transaction>, goals: List<Goal>): String {
        val root = JSONObject()

        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportDate", System.currentTimeMillis())

        val catsArray = JSONArray()
        for (cat in categories) {
            val obj = JSONObject()
            obj.put("name", cat.name)
            obj.put("type", cat.type.name)
            obj.put("keywords", cat.keywords)
            obj.put("iconName", cat.iconName)
            obj.put("colorIndex", cat.colorIndex)
            obj.put("isDefault", cat.isDefault)
            catsArray.put(obj)
        }
        root.put("categories", catsArray)

        val txsArray = JSONArray()
        for (tx in transactions) {
            val obj = JSONObject()
            obj.put("amount", tx.amountMinor / 100.0)
            obj.put("amountMinor", tx.amountMinor)
            obj.put("category", tx.category)
            obj.put("type", tx.type.name)
            obj.put("date", tx.date)
            obj.put("dateFormatted", formatDate(tx.date))
            obj.put("note", tx.note)
            txsArray.put(obj)
        }
        root.put("transactions", txsArray)

        val goalsArray = JSONArray()
        for (goal in goals) {
            val obj = JSONObject()
            obj.put("name", goal.name)
            obj.put("keyword", goal.keyword)
            obj.put("targetAmount", goal.targetAmountMinor / 100.0)
            obj.put("targetAmountMinor", goal.targetAmountMinor)
            obj.put("initialAmount", goal.initialAmountMinor / 100.0)
            obj.put("initialAmountMinor", goal.initialAmountMinor)
            obj.put("iconName", goal.iconName)
            obj.put("colorIndex", goal.colorIndex)
            goalsArray.put(obj)
        }
        root.put("goals", goalsArray)

        return root.toString(2)
    }

    private fun parseJSON(jsonString: String): BackupData {
        val root = JSONObject(jsonString)

        val formatVersion = root.optInt("formatVersion", 1)
        if (formatVersion < 1 || formatVersion > FORMAT_VERSION) {
            throw IllegalArgumentException("Unsupported format version: $formatVersion")
        }

        // Произвольный JSON без единого ожидаемого массива (например, чужой
        // конфиг) раньше молча превращался в пустой BackupData, а в режиме
        // RESTORE пустой разбор стирал базу. Настоящий бэкап всегда содержит
        // хотя бы один из этих ключей — buildJSON пишет все три.
        if (!root.has("categories") && !root.has("transactions") && !root.has("goals")) {
            throw IllegalArgumentException("Not a marle backup file")
        }

        val categories = mutableListOf<Category>()
        val catsArray = root.optJSONArray("categories")
        if (catsArray != null) {
            for (i in 0 until catsArray.length()) {
                val obj = catsArray.getJSONObject(i)
                val category = Category(
                    id = 0,
                    name = obj.getString("name"),
                    type = if (obj.getString("type") == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE,
                    keywords = obj.optString("keywords", ""),
                    iconName = obj.optString("iconName", ""),
                    colorIndex = obj.optInt("colorIndex", 0),
                    isDefault = obj.optBoolean("isDefault", false)
                )
                categories.add(category)
            }
        }

        val transactions = mutableListOf<Transaction>()
        val txsArray = root.optJSONArray("transactions")
        if (txsArray != null) {
            for (i in 0 until txsArray.length()) {
                val obj = txsArray.getJSONObject(i)
                val transaction = Transaction(
                    id = 0,
                    amountMinor = obj.moneyMinor("amountMinor", "amount"),
                    category = obj.getString("category"),
                    type = if (obj.getString("type") == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE,
                    date = if (obj.has("date")) obj.getLong("date") else parseDate(obj.getString("dateFormatted")),
                    note = obj.optString("note", "")
                )
                transactions.add(transaction)
            }
        }

        val goals = mutableListOf<Goal>()
        val goalsArray = root.optJSONArray("goals")
        if (goalsArray != null) {
            for (i in 0 until goalsArray.length()) {
                val obj = goalsArray.getJSONObject(i)
                val goal = Goal(
                    id = 0,
                    name = obj.getString("name"),
                    keyword = obj.getString("keyword"),
                    targetAmountMinor = obj.moneyMinor("targetAmountMinor", "targetAmount"),
                    initialAmountMinor = obj.moneyMinor("initialAmountMinor", "initialAmount"),
                    iconName = obj.optString("iconName", ""),
                    colorIndex = obj.optInt("colorIndex", 0)
                )
                goals.add(goal)
            }
        }

        return BackupData(categories, transactions, goals)
    }

    private fun JSONObject.moneyMinor(primary: String, legacy: String): Long =
        if (has(primary)) getLong(primary)
        else optDouble(legacy, 0.0).toMinorUnits()

    private fun saveToMediaStore(context: Context, json: String, fileName: String): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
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
            writer.write(json)
        }
        return true
    }

    private fun saveToDownloadsOld(context: Context, json: String, fileName: String): Boolean {
        val downloadsDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        val file = File(downloadsDir, fileName)
        file.printWriter().use { writer ->
            writer.write(json)
        }
        return true
    }
}
