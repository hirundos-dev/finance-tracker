package com.example.marle.feature.backup

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.marle.data.Category
import com.example.marle.data.Car
import com.example.marle.data.CarBackupData
import com.example.marle.data.CarBackupRecord
import com.example.marle.data.CarRecordWork
import com.example.marle.data.CarWorkKind
import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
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
import com.example.marle.data.Merchant
import com.example.marle.data.Task
import com.example.marle.data.TaskStatus

object BackupManager {

    private val logger = AndroidLogger.getLogger(BackupManager::class.java.name)
    private const val FORMAT_VERSION = 4
    private val VISUAL_NAME =
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.jpg$")

    /** Содержимое ZIP-бэкапа: тот же JSON, что и раньше, плюс файлы фото. */
    internal const val ZIP_JSON_ENTRY = "backup.json"
    internal const val ZIP_VISUALS_PREFIX = "visuals/"
    internal const val MAX_JSON_BYTES = 10 * 1024 * 1024
    internal const val MAX_VISUAL_BYTES = 5 * 1024 * 1024L
    internal const val MAX_VISUALS_TOTAL_BYTES = 96 * 1024 * 1024L
    internal const val MAX_ZIP_ENTRIES = 2000
    internal const val MAX_IMPORT_BYTES = 128 * 1024 * 1024L

    fun exportToJSON(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal> = emptyList(),
        cashback: CashbackBackupData? = null,
        settings: BackupSettings? = null,
        merchants: List<Merchant>? = null,
        tasks: List<Task> = emptyList(),
        car: CarBackupData? = null
    ): String? {
        return try {
            val fileName = "backup_${System.currentTimeMillis()}.json"

            val json = buildJSON(categories, transactions, goals, cashback, settings, merchants, tasks, car)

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

    /**
     * Экспорт ZIP-бэкапа: `backup.json` + файлы из [visualsDir]. Отдельный формат
     * нужен только когда пользователь согласился включить фото, поэтому JSON
     * внутри идентичен обычному бэкапу.
     */
    fun exportToZip(context: Context, json: String, visualsDir: File): String? {
        return try {
            val fileName = "backup_${System.currentTimeMillis()}.zip"
            val bytes = buildZip(json, visualsDir)
            val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                writeToMediaStore(context, bytes, fileName, "application/zip")
            } else {
                writeToDownloads(context, bytes, fileName)
            }
            if (saved) {
                fileName
            } else {
                logger.warning("exportToZip: file was not written")
                null
            }
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "exportToZip failed", e)
            null
        }
    }

    /** ZIP в памяти: `backup.json` первым, затем `visuals/<uuid>.jpg` в стабильном порядке. */
    internal fun buildZip(json: String, visualsDir: File): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(ZIP_JSON_ENTRY))
            zip.write(json.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            if (!visualsDir.isDirectory) return@use
            var total = 0L
            var count = 0
            for (file in visualsDir.listFiles()?.sortedBy { it.name }.orEmpty()) {
                if (count >= MAX_ZIP_ENTRIES) break
                if (!file.isFile || !isSafeVisualName(file.name)) continue
                if (file.length() > MAX_VISUAL_BYTES) continue
                if (total + file.length() > MAX_VISUALS_TOTAL_BYTES) continue
                zip.putNextEntry(ZipEntry("$ZIP_VISUALS_PREFIX${file.name}"))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                total += file.length()
                count++
            }
        }
        return out.toByteArray()
    }

    /**
     * Читает ZIP-бэкап. `null`, если записи `backup.json` нет: XLSX — тоже ZIP,
     * и сигнатуры `PK\x03\x04` недостаточно, чтобы отличить его от бэкапа.
     */
    internal fun readZip(input: InputStream): ZipBackup? {
        var json: String? = null
        val visuals = linkedMapOf<String, ByteArray>()
        var total = 0L
        var count = 0
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (++count > MAX_ZIP_ENTRIES) {
                    throw IllegalArgumentException("Too many zip entries")
                }
                when {
                    entry.name == ZIP_JSON_ENTRY -> {
                        json = zip.readLimited(MAX_JSON_BYTES).toString(Charsets.UTF_8)
                    }

                    entry.name.startsWith(ZIP_VISUALS_PREFIX) -> {
                        val name = entry.name.removePrefix(ZIP_VISUALS_PREFIX)
                        if (isSafeVisualName(name)) {
                            val bytes = zip.readLimited(MAX_VISUAL_BYTES.toInt())
                            if (total + bytes.size > MAX_VISUALS_TOTAL_BYTES) {
                                throw IllegalArgumentException("Zip visuals are too large")
                            }
                            total += bytes.size
                            visuals[name] = bytes
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        val content = json ?: return null
        return ZipBackup(json = content, visuals = visuals)
    }

    /** Раскладывает фото из бэкапа в каталог [targetDir]; возвращает число записанных файлов. */
    internal fun writeVisuals(visuals: Map<String, ByteArray>, targetDir: File): Int {
        if (visuals.isEmpty()) return 0
        targetDir.mkdirs()
        var written = 0
        for ((name, bytes) in visuals) {
            if (!isSafeVisualName(name)) continue
            File(targetDir, name).outputStream().use { it.write(bytes) }
            written++
        }
        return written
    }

    /** Имя файла фото: UUID плюс `.jpg`, как его создаёт `VisualStore`. */
    internal fun isSafeVisualName(name: String): Boolean = VISUAL_NAME.matches(name)

    private fun InputStream.readLimited(max: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val chunk = ByteArray(16 * 1024)
        while (true) {
            val read = read(chunk)
            if (read == -1) break
            if (out.size() + read > max) throw IllegalArgumentException("Zip entry is too large")
            out.write(chunk, 0, read)
        }
        return out.toByteArray()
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
        settings: BackupSettings? = null,
        merchants: List<Merchant>? = null,
        tasks: List<Task> = emptyList(),
        car: CarBackupData? = null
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
            obj.put("imagePath", cat.imagePath)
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
            obj.put("deadlineEpochDay", goal.deadlineEpochDay)
            obj.put("createdAtEpochDay", goal.createdAtEpochDay)
            goalsArray.put(obj)
        }
        root.put("goals", goalsArray)

        val tasksArray = JSONArray()
        for (task in tasks) {
            tasksArray.put(
                JSONObject()
                    .put("title", task.title)
                    .put("status", task.status.name)
                    .put("isDone", task.isDone)
                    .put("createdAtMillis", task.createdAtMillis)
                    .put("statusChangedAtMillis", task.statusChangedAtMillis)
                    .put("description", task.description)
                    .put("tag", task.tag)
                    .put("deadlineEpochDay", task.deadlineEpochDay)
                    .put("informerTitle", task.informerTitle)
                    .put("informerDescription", task.informerDescription)
            )
        }
        root.put("tasks", tasksArray)

        if (cashback != null) {
            root.put("cashback", cashback.toJson())
        }
        if (settings != null) {
            root.put("settings", settings.toJson())
        }
        if (merchants != null) {
            val merchantsArray = JSONArray()
            for (merchant in merchants) {
                merchantsArray.put(
                    JSONObject()
                        .put("name", merchant.name)
                        .put("presetKey", merchant.presetKey)
                        .put("keywords", merchant.keywords)
                        .put("iconName", merchant.iconName)
                        .put("colorIndex", merchant.colorIndex)
                        .put("imagePath", merchant.imagePath)
                        .put("isCustom", merchant.isCustom)
                        .put("sortOrder", merchant.sortOrder)
                )
            }
            root.put("merchants", merchantsArray)
        }

        if (car != null) {
            root.put("car", car.toJson())
        }

        return root.toString(2)
    }

    private fun CarBackupData.toJson(): JSONObject {
        val recordsArray = JSONArray()
        for (entry in records) {
            val worksArray = JSONArray()
            for (work in entry.works) {
                val workObj = JSONObject()
                    .put("title", work.title)
                    .put("kind", work.kind.name)
                work.workKey?.let { workObj.put("workKey", it) }
                work.intervalKm?.let { workObj.put("intervalKm", it) }
                work.intervalMonths?.let { workObj.put("intervalMonths", it) }
                work.officialKm?.let { workObj.put("officialKm", it) }
                work.officialMonths?.let { workObj.put("officialMonths", it) }
                worksArray.put(workObj)
            }
            val recordObj = JSONObject()
                .put("dateEpochDay", entry.dateEpochDay)
                .put("odometerKm", entry.odometerKm)
                .put("works", worksArray)
            entry.note?.let { recordObj.put("note", it) }
            entry.photoPath?.let { recordObj.put("photoPath", it) }
            recordsArray.put(recordObj)
        }

        return JSONObject()
            .put("brand", car.brand)
            .put("model", car.model)
            .put("engineCode", car.engineCode)
            .put("engineTitle", car.engineTitle)
            .put("gearbox", car.gearbox)
            .put("odometerKm", car.odometerKm)
            .put("createdAtMillis", car.createdAtMillis)
            .put("updatedAtMillis", car.updatedAtMillis)
            .put("records", recordsArray)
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
                    .put("imagePath", bank.imagePath)
                    .put("iconName", bank.iconName)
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
                    .put("imagePath", category.imagePath)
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
        val knownKeys = listOf("categories", "transactions", "goals", "cashback", "settings", "merchants", "tasks", "car")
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
                    isDefault = obj.optBoolean("isDefault", false),
                    imagePath = obj.optString("imagePath", "")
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
                    deadlineEpochDay = if (obj.has("deadlineEpochDay") && !obj.isNull("deadlineEpochDay")) {
                        obj.getLong("deadlineEpochDay")
                    } else {
                        null
                    },
                    createdAtEpochDay = if (obj.has("createdAtEpochDay") && !obj.isNull("createdAtEpochDay")) {
                        obj.getLong("createdAtEpochDay")
                    } else {
                        null
                    }
                )
                goals.add(goal)
            }
        }

        val merchantsArray = root.optJSONArray("merchants")
        val merchants = mutableListOf<Merchant>()
        if (merchantsArray != null) {
            for (i in 0 until merchantsArray.length()) {
                val obj = merchantsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                merchants.add(
                    Merchant(
                        id = 0,
                        name = name,
                        presetKey = obj.optString("presetKey", ""),
                        keywords = obj.optString("keywords", ""),
                        iconName = obj.optString("iconName", ""),
                        colorIndex = obj.optInt("colorIndex", 0),
                        imagePath = obj.optString("imagePath", ""),
                        isCustom = obj.optBoolean("isCustom", true),
                        sortOrder = obj.optInt("sortOrder", 0)
                    )
                )
            }
        }

        val tasksArray = root.optJSONArray("tasks")
        val tasks = mutableListOf<Task>()
        if (tasksArray != null) {
            for (i in 0 until tasksArray.length()) {
                val obj = tasksArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "")
                if (title.isBlank()) continue
                val createdAt = obj.optLong("createdAtMillis", 0L)
                tasks.add(
                    Task(
                        id = 0,
                        title = title,
                        status = parseTaskStatus(obj.optString("status", TaskStatus.TODO.name)),
                        isDone = obj.optBoolean("isDone", false),
                        createdAtMillis = createdAt,
                        statusChangedAtMillis = obj.optLong("statusChangedAtMillis", createdAt),
                        description = obj.optStringOrNull("description"),
                        tag = obj.optStringOrNull("tag"),
                        deadlineEpochDay = if (obj.has("deadlineEpochDay") && !obj.isNull("deadlineEpochDay")) {
                            obj.getLong("deadlineEpochDay")
                        } else {
                            null
                        },
                        informerTitle = obj.optStringOrNull("informerTitle"),
                        informerDescription = obj.optStringOrNull("informerDescription")
                    )
                )
            }
        }

        return BackupData(
            categories = categories,
            transactions = transactions,
            goals = goals,
            cashback = parseCashback(root),
            settings = parseSettings(root),
            merchants = merchants,
            hasMerchants = merchantsArray != null,
            tasks = tasks,
            hasTasks = tasksArray != null,
            car = parseCar(root)
        )
    }

    /** Блок `car`: машина и её журнал. Старые бэкапы блока не имеют — вернётся null. */
    private fun parseCar(root: JSONObject): CarBackupData? {
        val obj = root.optJSONObject("car") ?: return null
        val brand = obj.optString("brand", "").trim()
        val model = obj.optString("model", "").trim()
        if (brand.isEmpty() || model.isEmpty()) return null

        val records = mutableListOf<CarBackupRecord>()
        val recordsArray = obj.optJSONArray("records")
        if (recordsArray != null) {
            for (i in 0 until recordsArray.length()) {
                val recordObj = recordsArray.optJSONObject(i) ?: continue
                val odometerKm = recordObj.optInt("odometerKm", -1)
                if (odometerKm < 0) continue

                val works = mutableListOf<CarRecordWork>()
                recordObj.optJSONArray("works")?.let { worksArray ->
                    for (j in 0 until worksArray.length()) {
                        val workObj = worksArray.optJSONObject(j) ?: continue
                        val title = workObj.optString("title", "").trim()
                        if (title.isEmpty()) continue
                        works += CarRecordWork(
                            recordId = 0,
                            workKey = workObj.optStringOrNull("workKey")?.takeIf { it.isNotBlank() },
                            title = title,
                            kind = parseWorkKind(workObj.optString("kind", CarWorkKind.CUSTOM.name)),
                            intervalKm = workObj.optIntOrNull("intervalKm"),
                            intervalMonths = workObj.optIntOrNull("intervalMonths"),
                            officialKm = workObj.optIntOrNull("officialKm"),
                            officialMonths = workObj.optIntOrNull("officialMonths")
                        )
                    }
                }

                records += CarBackupRecord(
                    dateEpochDay = recordObj.optLong("dateEpochDay", 0L),
                    odometerKm = odometerKm,
                    note = recordObj.optStringOrNull("note")?.takeIf { it.isNotBlank() },
                    photoPath = recordObj.optStringOrNull("photoPath")?.takeIf { it.isNotBlank() },
                    works = works
                )
            }
        }

        val now = System.currentTimeMillis()
        return CarBackupData(
            car = Car(
                brand = brand,
                model = model,
                engineCode = obj.optString("engineCode", ""),
                engineTitle = obj.optString("engineTitle", ""),
                gearbox = obj.optString("gearbox", ""),
                odometerKm = obj.optInt("odometerKm", 0),
                createdAtMillis = obj.optLong("createdAtMillis", now),
                updatedAtMillis = obj.optLong("updatedAtMillis", now)
            ),
            records = records
        )
    }

    private fun parseWorkKind(value: String): CarWorkKind =
        runCatching { CarWorkKind.valueOf(value) }.getOrDefault(CarWorkKind.CUSTOM)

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
                        isCustom = bank.optBoolean("isCustom", true),
                        imagePath = bank.optString("imagePath", ""),
                        iconName = bank.optString("iconName", "")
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
                        colorIndex = category.optInt("colorIndex", -1),
                        imagePath = category.optString("imagePath", "")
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

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) getString(key) else null

    private fun parseTaskStatus(value: String): TaskStatus =
        TaskStatus.entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TaskStatus.TODO

    private fun JSONObject.moneyMinor(primary: String, legacy: String): Long =
        if (has(primary)) getLong(primary)
        else optDouble(legacy, 0.0).toMinorUnits()

    private fun saveToMediaStore(context: Context, json: String, fileName: String): Boolean =
        writeToMediaStore(context, json.toByteArray(Charsets.UTF_8), fileName, "application/json")

    private fun writeToMediaStore(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/marle"
            )
        }

        val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
            ?: return false
        val outputStream = resolver.openOutputStream(uri)
            ?: return false
        outputStream.use { it.write(bytes) }
        return true
    }

    private fun saveToDownloadsOld(context: Context, json: String, fileName: String): Boolean =
        writeToDownloads(context, json.toByteArray(Charsets.UTF_8), fileName)

    private fun writeToDownloads(context: Context, bytes: ByteArray, fileName: String): Boolean {
        val downloadsDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        val file = File(downloadsDir, fileName)
        file.outputStream().use { it.write(bytes) }
        return true
    }
}

/** Разобранный ZIP-бэкап: JSON и фото, ещё не разложенные по каталогу. */
internal data class ZipBackup(
    val json: String,
    val visuals: Map<String, ByteArray>
)
