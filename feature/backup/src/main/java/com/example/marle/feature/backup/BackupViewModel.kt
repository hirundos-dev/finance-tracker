package com.example.marle.feature.backup

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.feature.backup.R
import com.example.marle.data.AppLocaleManager
import com.example.marle.data.BackupRestoreRepository
import com.example.marle.data.CashbackRepository
import com.example.marle.data.CarRepository
import com.example.marle.data.CategoryRepository
import com.example.marle.data.GoalRepository
import com.example.marle.data.MerchantRepository
import com.example.marle.data.TaskRepository
import com.example.marle.data.TransactionRepository
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.data.VisualStore
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import com.example.marle.core.common.AndroidLogger
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import com.example.marle.core.common.safeLaunch
import com.example.marle.core.ui.R as CoreUiR

enum class ImportMode { RESTORE, IMPORT }

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val goalRepository: GoalRepository,
    private val merchantRepository: MerchantRepository,
    private val taskRepository: TaskRepository,
    private val carRepository: CarRepository,
    private val backupRestoreRepository: BackupRestoreRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val cashbackRepository: CashbackRepository,
    private val appLocaleManager: AppLocaleManager,
    private val visualStore: VisualStore
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    private val logger = AndroidLogger.getLogger(BackupViewModel::class.java.name)

    /** Фото попадают в бэкап только по выбору пользователя. */
    val backupIncludeImages: StateFlow<Boolean> = userPreferencesRepository.backupIncludeImages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true
    )

    fun setBackupIncludeImages(enabled: Boolean) {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.settings_save_error)) {
            userPreferencesRepository.setBackupIncludeImages(enabled)
        }
    }

    private val _totalTransactions = MutableStateFlow(0)
    val totalTransactions: StateFlow<Int> = _totalTransactions.asStateFlow()

    private val _isExportingCSV = MutableStateFlow(false)
    val isExportingCSV: StateFlow<Boolean> = _isExportingCSV.asStateFlow()

    private val _isExportingJSON = MutableStateFlow(false)
    val isExportingJSON: StateFlow<Boolean> = _isExportingJSON.asStateFlow()

    private val _isExportingXLSX = MutableStateFlow(false)
    val isExportingXLSX: StateFlow<Boolean> = _isExportingXLSX.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    fun refreshTotalCount() {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.error_load)) {
            _totalTransactions.value = repository.getTransactionCount()
        }
    }

    fun exportCSV() {
        _isExportingCSV.value = true
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.settings_export_error), onFinally = { _isExportingCSV.value = false }) {
            val categories = categoryRepository.getAllOnce()
            val transactions = repository.getAllTransactionsOnce()
            val goals = goalRepository.getAllGoalsOnce()
            val merchants = merchantRepository.getAllOnce()
            val tasks = taskRepository.getAllOnce()
            val result = withContext(Dispatchers.IO) {
                val cashback = cashbackRepository.getBackupSnapshot(YearMonth.now())
                CSVHelper.exportToCSV(context, categories, transactions, goals, cashback, merchants, tasks)
            }
            if (result != null) {
                userPreferencesRepository.setLastBackupAtEpochDay(LocalDate.now().toEpochDay())
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), SnackbarType.SUCCESS))
            } else {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), SnackbarType.ERROR))
            }
        }
    }

    fun exportJSON() {
        _isExportingJSON.value = true
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.settings_export_error), onFinally = { _isExportingJSON.value = false }) {
            val categories = categoryRepository.getAllOnce()
            val transactions = repository.getAllTransactionsOnce()
            val goals = goalRepository.getAllGoalsOnce()
            val merchants = merchantRepository.getAllOnce()
            val tasks = taskRepository.getAllOnce()
            val car = carRepository.exportForBackup()
            val result = withContext(Dispatchers.IO) {
                val cashback = cashbackRepository.getBackupSnapshot(YearMonth.now())
                val settings = readSettings()
                if (backupIncludeImages.value) {
                    val json = BackupManager.buildJSON(categories, transactions, goals, cashback, settings, merchants, tasks, car)
                    BackupManager.exportToZip(context, json, visualStore.directory)
                } else {
                    BackupManager.exportToJSON(context, categories, transactions, goals, cashback, settings, merchants, tasks, car)
                }
            }
            if (result != null) {
                userPreferencesRepository.setLastBackupAtEpochDay(LocalDate.now().toEpochDay())
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), SnackbarType.SUCCESS))
            } else {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), SnackbarType.ERROR))
            }
        }
    }

    fun exportXLSX() {
        _isExportingXLSX.value = true
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.settings_export_error), onFinally = { _isExportingXLSX.value = false }) {
            val categories = categoryRepository.getAllOnce()
            val transactions = repository.getAllTransactionsOnce()
            val goals = goalRepository.getAllGoalsOnce()
            val merchants = merchantRepository.getAllOnce()
            val tasks = taskRepository.getAllOnce()
            val result = withContext(Dispatchers.IO) {
                val cashback = cashbackRepository.getBackupSnapshot(YearMonth.now())
                XlsxHelper.exportToXlsx(context, categories, transactions, goals, cashback, merchants, tasks)
            }
            if (result != null) {
                userPreferencesRepository.setLastBackupAtEpochDay(LocalDate.now().toEpochDay())
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), SnackbarType.SUCCESS))
            } else {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), SnackbarType.ERROR))
            }
        }
    }

    fun importFile(uri: Uri, mode: ImportMode) {
        _isImporting.value = true
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.settings_import_error), onFinally = { _isImporting.value = false }) {
            val result = withContext(Dispatchers.IO) {
                var temp: File? = null
                try {
                    val file = copyToCache(uri)
                        ?: return@withContext ImportResult(error = context.getString(R.string.settings_import_open_error))
                    temp = file
                    val parsed = detectAndParse(file)
                    // Фото раскладываем до вставки строк: категория с imagePath
                    // сразу находит свой файл, а не показывает иконку до рестарта.
                    if (parsed.visuals.isNotEmpty()) {
                        BackupManager.writeVisuals(parsed.visuals, visualStore.directory)
                    }
                    // Фото мерчантов раскладываются выше; если файла нет (например, бэкап
                    // без изображений), путь оставлять нельзя — иконка не отобразится.
                    val data = cleanStaleMerchantPaths(parsed.data)
                    when (mode) {
                        ImportMode.RESTORE -> restoreAll(data)
                        ImportMode.IMPORT -> importAll(data)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logger.severe("Import parse failed: ${e.message}")
                    ImportResult(error = context.getString(R.string.settings_import_error))
                } finally {
                    temp?.delete()
                }
            }
            _totalTransactions.value = repository.getTransactionCount()
            if (result.error != null) {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(result.error, SnackbarType.ERROR))
            } else {
                userPreferencesRepository.setLastBackupAtEpochDay(LocalDate.now().toEpochDay())
                val msg = when (mode) {
                    ImportMode.RESTORE -> context.getString(R.string.settings_import_restore_success, result.transactionsCount, result.categoriesCount, result.goalsCount)
                    ImportMode.IMPORT -> context.getString(R.string.settings_import_success, result.transactionsCount, result.categoriesCount, result.goalsCount, result.duplicates)
                }
                eventHelper.sendEvent(UiEvent.ShowSnackbar(msg, SnackbarType.SUCCESS))
                if (result.skippedRows > 0) {
                    eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_import_skipped, result.skippedRows), SnackbarType.WARNING))
                }
                if (result.failedRows > 0) {
                    eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_import_failed, result.failedRows), SnackbarType.WARNING))
                }
                if (result.cashbackCount > 0) {
                    eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_import_cashback, result.cashbackCount), SnackbarType.SUCCESS))
                }
                if (result.merchantsCount > 0) {
                    eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_import_merchants, result.merchantsCount), SnackbarType.SUCCESS))
                }
                if (result.merchantSkipped > 0) {
                    eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_import_merchants_skipped, result.merchantSkipped), SnackbarType.WARNING))
                }
            }
        }
    }

    /**Возвращает копию бэкапа с очищенными путями мерчантов, чьи фото отсутствуют.*/
    private fun cleanStaleMerchantPaths(data: BackupData): BackupData {
        if (data.merchants.isEmpty()) return data
        val directory = visualStore.directory
        return data.copy(
            merchants = data.merchants.map { merchant ->
                if (merchant.imagePath.isNotEmpty() && !File(directory, merchant.imagePath).exists()) {
                    merchant.copy(imagePath = "")
                } else {
                    merchant
                }
            }
        )
    }

    /** Копия выбранного файла в кеш: ZIP с фото нельзя читать целиком в память. */
    private fun copyToCache(uri: Uri): File? {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val temp = File(context.cacheDir, "import_${System.currentTimeMillis()}.tmp")
        try {
            input.use { source ->
                temp.outputStream().use { target ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > BackupManager.MAX_IMPORT_BYTES) {
                            throw IllegalArgumentException("File too large")
                        }
                        target.write(buffer, 0, read)
                    }
                }
            }
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
        return temp
    }

    private fun detectAndParse(file: File): ParsedBackup {
        val signature = ByteArray(4)
        var signatureSize = 0
        file.inputStream().use { input ->
            while (signatureSize < signature.size) {
                val read = input.read(signature, signatureSize, signature.size - signatureSize)
                if (read == -1) break
                signatureSize += read
            }
        }
        // ZIP-бэкап и XLSX — оба ZIP: сначала ищем в архиве backup.json,
        // и только если его нет, отдаём файл xlsx-парсеру.
        if (signatureSize == 4 && signature.isZipSignature()) {
            val zip = file.inputStream().use { BackupManager.readZip(it) }
            if (zip != null) {
                return ParsedBackup(
                    data = BackupManager.importFromJSON(zip.json.byteInputStream()),
                    visuals = zip.visuals
                )
            }
            return ParsedBackup(XlsxHelper.importFromXlsx(file.inputStream()))
        }
        if (file.length() > BackupManager.MAX_JSON_BYTES) {
            throw IllegalArgumentException("File too large (max 10 MB)")
        }
        val bytes = file.readBytes()
        val content = String(bytes)
        val bomStripped = content.removePrefix("\uFEFF").trimStart()

        val data = if (bomStripped.startsWith("#FINANCETRACKER BACKUP") || bomStripped.startsWith("sep=;")) {
            CSVHelper.importFromCSV(bytes.inputStream())
        } else {
            BackupManager.importFromJSON(bytes.inputStream())
        }
        return ParsedBackup(data)
    }

    private fun ByteArray.isZipSignature(): Boolean =
        this[0] == 0x50.toByte() && this[1] == 0x4B.toByte() &&
            this[2] == 0x03.toByte() && this[3] == 0x04.toByte()

    private data class ParsedBackup(
        val data: BackupData,
        val visuals: Map<String, ByteArray> = emptyMap()
    )

    private suspend fun restoreAll(data: BackupData): ImportResult {
        // Страховка на самом месте разрушения: пустой разбор (чужой файл или
        // бэкап без данных) не должен очищать базу, даже если парсер его пропустил.
        // Файл только с настройками тоже не считается восстановлением: применять
        // их без данных пользователь не просил.
        val cashbackEmpty = data.cashback == null || data.cashback.isEmpty
        if (data.categories.isEmpty() && data.transactions.isEmpty() && data.goals.isEmpty() &&
            data.merchants.isEmpty() && data.tasks.isEmpty() && data.car == null && cashbackEmpty) {
            return ImportResult(error = context.getString(R.string.settings_import_invalid_file))
        }

        // Очистка и вставка — одна транзакция внутри репозитория: сбой в середине
        // откатывает всё, и база остаётся в прежнем состоянии.
        val report = backupRestoreRepository.replaceAll(
            categories = data.categories,
            transactions = data.transactions,
            goals = data.goals,
            cashback = data.cashback,
            cashbackFrom = YearMonth.now(),
            merchants = if (data.hasMerchants) data.merchants else null,
            tasks = if (data.hasTasks) data.tasks else null,
            car = data.car
        )

        // Настройки применяем только после успешных данных. Их сбой не отменяет
        // восстановление: тема/язык — вторичны по сравнению с транзакциями.
        applySettings(data.settings)

        return ImportResult(
            categoriesCount = report.categoriesCount,
            transactionsCount = report.transactionsCount,
            goalsCount = report.goalsCount,
            duplicates = report.duplicates,
            skippedRows = data.errors.size,
            cashbackCount = report.cashbackCount,
            merchantsCount = report.merchantsCount
        )
    }

    private suspend fun applySettings(settings: BackupSettings?) {
        if (settings == null) return
        try {
            settings.themeMode?.let { userPreferencesRepository.setThemeMode(it) }
            settings.languageMode?.let { appLocaleManager.setLanguageMode(it) }
            settings.currency?.let { userPreferencesRepository.setCurrency(it) }
            settings.privacyHideEnabled?.let { userPreferencesRepository.setPrivacyHideEnabled(it) }
            settings.idleRemindersEnabled?.let { userPreferencesRepository.setIdleRemindersEnabled(it) }
            settings.backupRemindersEnabled?.let { userPreferencesRepository.setBackupRemindersEnabled(it) }
            settings.idleThresholdDays?.let { userPreferencesRepository.setIdleThresholdDays(it) }
            settings.backupThresholdDays?.let { userPreferencesRepository.setBackupThresholdDays(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warning("Settings restore failed: ${e.message}")
        }
    }

    private suspend fun readSettings(): BackupSettings = BackupSettings(
        themeMode = userPreferencesRepository.themeMode.first(),
        languageMode = userPreferencesRepository.languageMode.first(),
        currency = userPreferencesRepository.currency.first(),
        privacyHideEnabled = userPreferencesRepository.privacyHideEnabled.first(),
        idleRemindersEnabled = userPreferencesRepository.idleRemindersEnabled.first(),
        backupRemindersEnabled = userPreferencesRepository.backupRemindersEnabled.first(),
        idleThresholdDays = userPreferencesRepository.idleThresholdDays.first(),
        backupThresholdDays = userPreferencesRepository.backupThresholdDays.first()
    )

    private suspend fun importAll(data: BackupData): ImportResult {
        var insertedCategories = 0
        var skippedCategories = 0
        // Строки, которые не удалось вставить: репозиторий бросил исключение.
        // Без счётчика такие строки исчезали молча — пользователь узнавал
        // о потере только по неполному бэкапу после восстановления.
        var failedRows = 0
        val existingNames = categoryRepository.getAllOnce().map { it.name }.toSet()

        for (cat in data.categories) {
            if (cat.name in existingNames) {
                skippedCategories++
                continue
            }
            try {
                categoryRepository.addCategory(cat)
                insertedCategories++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.warning("Category import failed: ${cat.name}: ${e.message}")
                failedRows++
            }
        }

        val insertedIds = repository.insertAllOrIgnore(data.transactions)
        val insertedTransactions = insertedIds.count { it != -1L }
        val duplicates = data.transactions.size - insertedTransactions

        var insertedGoals = 0
        var skippedGoals = 0
        val existingGoalNames = goalRepository.getAllGoalsOnce().map { it.name }.toSet()

        for (goal in data.goals) {
            if (goal.name in existingGoalNames) {
                skippedGoals++
                continue
            }
            try {
                goalRepository.addGoal(goal)
                insertedGoals++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.warning("Goal import failed: ${goal.name}: ${e.message}")
                failedRows++
            }
        }

        var insertedMerchants = 0
        var merchantSkipped = 0
        for (merchant in data.merchants) {
            if (merchantRepository.findByName(merchant.name) != null) {
                merchantSkipped++
                continue
            }
            try {
                if (merchantRepository.addIgnore(merchant.copy(id = 0)) != -1L) insertedMerchants++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.warning("Merchant import failed: ${merchant.name}: ${e.message}")
                failedRows++
            }
        }

        val cashbackCount = if (data.cashback != null) {
            backupRestoreRepository.importCashback(data.cashback, YearMonth.now())
        } else {
            0
        }

        val existingTasks = taskRepository.getAllOnce()
            .map { it.title to it.createdAtMillis }
            .toSet()
        for (task in data.tasks) {
            if ((task.title to task.createdAtMillis) in existingTasks) continue
            try {
                taskRepository.insert(task.copy(id = 0))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.warning("Task import failed: ${task.title}: ${e.message}")
                failedRows++
            }
        }

        return ImportResult(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            goalsCount = insertedGoals,
            duplicates = duplicates,
            categorySkipped = skippedCategories,
            skippedRows = data.errors.size,
            failedRows = failedRows,
            cashbackCount = cashbackCount,
            merchantsCount = insertedMerchants,
            merchantSkipped = merchantSkipped
        )
    }

    data class ImportResult(
        val categoriesCount: Int = 0,
        val transactionsCount: Int = 0,
        val goalsCount: Int = 0,
        val duplicates: Int = 0,
        val categorySkipped: Int = 0,
        val skippedRows: Int = 0,
        /** Строки, на которых репозиторий бросил исключение: не вставлены. */
        val failedRows: Int = 0,
        val cashbackCount: Int = 0,
        val merchantsCount: Int = 0,
        val merchantSkipped: Int = 0,
        val error: String? = null
    )
}
