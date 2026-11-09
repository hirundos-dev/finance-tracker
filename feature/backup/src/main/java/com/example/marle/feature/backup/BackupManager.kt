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
import com.example.marle.core.common.Currency
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.Level
import com.example.marle.core.common.ThemeMode
import com.example.marle.core.common.toMinorUnits
import com.example.marle.data.Bank
import com.example.marle.data.CashbackBackupData
import com.example.marle.data.CashbackBackupEntry
import com.example.marle.data.CashbackCategory

object BackupManager {

    private val logger = AndroidLogger.getLogger(BackupManager::class.java.name)
    private const val FORMAT_VERSION = 3

    fun exportToJSON(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal> = emptyList(),
        cashback: CashbackBackupData? = null,
        settings: BackupSettings? = null
    ): String? {
        return try {
            val fileName = "backup_${System.currentTimeMillis()}.json"

            val json = buildJSON(categories, transactions, goals, cashback, settings)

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
    internal fun buildJSON(
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>,
        cashback: CashbackBackupData? = null,
        settings: BackupSettings? = null
    ): String {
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

        if (cashback != null) {
            root.put("cashback", cashback.toJson())
        }
        if (settings != null) {
            root.put("settings", settings.toJson())
        }

        return root.toString(2)
    }

    private fun CashbackBackupData.toJson(): JSONObject {
        val banksArray = JSONArray()
        for (bank in banks) {
            banksArray.put(
                JSONObject()
                    .put("name", bank.name)
                    .put("presetKey", bank.presetKey)
                    .put("colorIndex", bank.colorIndex)
                    .put("logoKey", bank.logoKey)
                    .put("isCustom", bank.isCustom)
            )
        }

        val categoriesArray = JSONArray()
        for (category in categories) {
            categoriesArray.put(
                JSONObject()
                    .put("name", category.name)
                    .put("presetKey", category.presetKey)
                    .put("isCustom", category.isCustom)
                    .put("iconName", category.iconName)
                    .put("colorIndex", category.colorIndex)
            )
        }

        val entriesArray = JSONArray()
        for (entry in entries) {
            entriesArray.put(
                JSONObject()
                    .put("bank", entry.bankName)
                    .put("category", entry.categoryName)
                    .put("percent", entry.percent)
                    .put("year", entry.year)
                    .put("month", entry.month)
            )
        }

        return JSONObject()
            .put("banks", banksArray)
            .put("categories", categoriesArray)
            .put("entries", entriesArray)
    }

    private fun BackupSettings.toJson(): JSONObject {
        val obj = JSONObject()
        themeMode?.let { obj.put("themeMode", it.name) }
        languageMode?.let { obj.put("languageMode", it.name) }
        currency?.let { obj.put("currency", it.name) }
        privacyHideEnabled?.let { obj.put("privacyHideEnabled", it) }
        idleRemindersEnabled?.let { obj.put("idleRemindersEnabled", it) }
        backupRemindersEnabled?.let { obj.put("backupRemindersEnabled", it) }
        idleThresholdDays?.let { obj.put("idleThresholdDays", it) }
        backupThresholdDays?.let { obj.put("backupThresholdDays", it) }
        return obj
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
        val knownKeys = listOf("categories", "transactions", "goals", "cashback", "settings")
        if (knownKeys.none { root.has(it) }) {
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

        return BackupData(
            categories = categories,
            transactions = transactions,
            goals = goals,
            cashback = parseCashback(root),
            settings = parseSettings(root)
        )
    }

    private fun parseCashback(root: JSONObject): CashbackBackupData? {
        val obj = root.optJSONObject("cashback") ?: return null

        val banks = mutableListOf<Bank>()
        val banksArray = obj.optJSONArray("banks")
        if (banksArray != null) {
            for (i in 0 until banksArray.length()) {
                val bank = banksArray.optJSONObject(i) ?: continue
                val name = bank.optString("name", "").trim()
                if (name.isEmpty()) continue
                banks.add(
                    Bank(
                        id = 0,
                        name = name,
                        presetKey = bank.optString("presetKey", ""),
                        colorIndex = bank.optInt("colorIndex", 0),
                        logoKey = bank.optString("logoKey", ""),
                        isCustom = bank.optBoolean("isCustom", true)
                    )
                )
            }
        }

        val categories = mutableListOf<CashbackCategory>()
        val categoriesArray = obj.optJSONArray("categories")
        if (categoriesArray != null) {
            for (i in 0 until categoriesArray.length()) {
                val category = categoriesArray.optJSONObject(i) ?: continue
                val name = category.optString("name", "").trim()
                if (name.isEmpty()) continue
                categories.add(
                    CashbackCategory(
                        id = 0,
                        name = name,
                        presetKey = category.optString("presetKey", ""),
                        isCustom = category.optBoolean("isCustom", true),
                        iconName = category.optString("iconName", ""),
                        colorIndex = category.optInt("colorIndex", -1)
                    )
                )
            }
        }

        val entries = mutableListOf<CashbackBackupEntry>()
        val entriesArray = obj.optJSONArray("entries")
        if (entriesArray != null) {
            for (i in 0 until entriesArray.length()) {
                val entry = entriesArray.optJSONObject(i) ?: continue
                val bankName = entry.optString("bank", "").trim()
                val categoryName = entry.optString("category", "").trim()
                val percent = entry.optDouble("percent", Double.NaN)
                val year = entry.optInt("year", 0)
                val month = entry.optInt("month", 0)
                if (bankName.isEmpty() || categoryName.isEmpty()) continue
                if (percent.isNaN() || percent !in 0.0..100.0) continue
                if (year <= 0 || month !in 1..12) continue
                entries.add(
                    CashbackBackupEntry(
                        bankName = bankName,
                        categoryName = categoryName,
                        percent = percent,
                        year = year,
                        month = month
                    )
                )
            }
        }

        return CashbackBackupData(banks = banks, categories = categories, entries = entries)
    }

    private fun parseSettings(root: JSONObject): BackupSettings? {
        val obj = root.optJSONObject("settings") ?: return null
        return BackupSettings(
            themeMode = obj.optEnum("themeMode"),
            languageMode = obj.optEnum("languageMode"),
            currency = obj.optEnum("currency"),
            privacyHideEnabled = obj.optBooleanOrNull("privacyHideEnabled"),
            idleRemindersEnabled = obj.optBooleanOrNull("idleRemindersEnabled"),
            backupRemindersEnabled = obj.optBooleanOrNull("backupRemindersEnabled"),
            idleThresholdDays = obj.optIntOrNull("idleThresholdDays"),
            backupThresholdDays = obj.optIntOrNull("backupThresholdDays")
        )
    }

    private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String): T? {
        if (!has(key) || isNull(key)) return null
        val raw = optString(key, "")
        return enumValues<T>().firstOrNull { it.name == raw }
    }

    private fun JSONObject.optBooleanOrNull(key: String): Boolean? =
        if (has(key) && !isNull(key)) getBoolean(key) else null

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) getInt(key) else null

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
