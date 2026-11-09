package com.example.marle.feature.backup

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.feature.backup.R
import com.example.marle.data.AppLocaleManager
import com.example.marle.data.BackupRestoreRepository
import com.example.marle.data.CashbackRepository
import com.example.marle.data.CategoryRepository
import com.example.marle.data.GoalRepository
import com.example.marle.data.TransactionRepository
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import com.example.marle.core.common.AndroidLogger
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
    private val backupRestoreRepository: BackupRestoreRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val cashbackRepository: CashbackRepository,
    private val appLocaleManager: AppLocaleManager
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    private val logger = AndroidLogger.getLogger(BackupViewModel::class.java.name)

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
            val result = withContext(Dispatchers.IO) {
                val cashback = cashbackRepository.getBackupSnapshot(YearMonth.now())
                CSVHelper.exportToCSV(context, categories, transactions, goals, cashback)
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
            val result = withContext(Dispatchers.IO) {
                val cashback = cashbackRepository.getBackupSnapshot(YearMonth.now())
                val settings = readSettings()
                BackupManager.exportToJSON(context, categories, transactions, goals, cashback, settings)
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
            val result = withContext(Dispatchers.IO) {
                val cashback = cashbackRepository.getBackupSnapshot(YearMonth.now())
                XlsxHelper.exportToXlsx(context, categories, transactions, goals, cashback)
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
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                        ?: return@withContext ImportResult(error = context.getString(R.string.settings_import_open_error))
                    val backupData = detectAndParse(inputStream)
                    when (mode) {
                        ImportMode.RESTORE -> restoreAll(backupData)
                        ImportMode.IMPORT -> importAll(backupData)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logger.severe("Import parse failed: ${e.message}")
                    ImportResult(error = context.getString(R.string.settings_import_error))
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
                if (result.cashbackCount > 0) {
                    eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_import_cashback, result.cashbackCount), SnackbarType.SUCCESS))
                }
            }
        }
    }

    private fun detectAndParse(inputStream: java.io.InputStream): BackupData {
        val maxSize = 10 * 1024 * 1024
        val buffer = ByteArray(maxSize + 1)
        var total = 0
        while (total < buffer.size) {
            val read = inputStream.read(buffer, total, buffer.size - total)
            if (read == -1) break
            total += read
        }
        val bytes = buffer.copyOf(total)
        if (bytes.size > maxSize) throw IllegalArgumentException("File too large (max 10 MB)")
        // xlsx — это ZIP: магия PK\x03\x04. Проверяем байты до декодирования в
        // строку. Полная сигнатура, а не только «PK», чтобы случайный бинарник
        // не ушёл в xlsx-парсер.
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()
        ) {
            return XlsxHelper.importFromXlsx(bytes.inputStream())
        }
        val content = String(bytes)
        val bomStripped = content.removePrefix("\uFEFF").trimStart()

        return if (bomStripped.startsWith("#FINANCETRACKER BACKUP") || bomStripped.startsWith("sep=;")) {
            CSVHelper.importFromCSV(bytes.inputStream())
        } else {
            BackupManager.importFromJSON(bytes.inputStream())
        }
    }

    private suspend fun restoreAll(data: BackupData): ImportResult {
        // Страховка на самом месте разрушения: пустой разбор (чужой файл или
        // бэкап без данных) не должен очищать базу, даже если парсер его пропустил.
        // Файл только с настройками тоже не считается восстановлением: применять
        // их без данных пользователь не просил.
        val cashbackEmpty = data.cashback == null || data.cashback.isEmpty
        if (data.categories.isEmpty() && data.transactions.isEmpty() && data.goals.isEmpty() && cashbackEmpty) {
            return ImportResult(error = context.getString(R.string.settings_import_invalid_file))
        }

        // Очистка и вставка — одна транзакция внутри репозитория: сбой в середине
        // откатывает всё, и база остаётся в прежнем состоянии.
        val report = backupRestoreRepository.replaceAll(
            categories = data.categories,
            transactions = data.transactions,
            goals = data.goals,
            cashback = data.cashback,
            cashbackFrom = YearMonth.now()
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
            cashbackCount = report.cashbackCount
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
            } catch (_: Exception) { }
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
            } catch (_: Exception) { }
        }

        val cashbackCount = if (data.cashback != null) {
            backupRestoreRepository.importCashback(data.cashback, YearMonth.now())
        } else {
            0
        }

        return ImportResult(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            goalsCount = insertedGoals,
            duplicates = duplicates,
            categorySkipped = skippedCategories,
            skippedRows = data.errors.size,
            cashbackCount = cashbackCount
        )
    }

    data class ImportResult(
        val categoriesCount: Int = 0,
        val transactionsCount: Int = 0,
        val goalsCount: Int = 0,
        val duplicates: Int = 0,
        val categorySkipped: Int = 0,
        val skippedRows: Int = 0,
        val cashbackCount: Int = 0,
        val error: String? = null
    )
}
