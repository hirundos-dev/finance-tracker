package com.example.financetrackercompose.viewmodels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.GoalRepository
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.utils.BackupData
import com.example.financetrackercompose.utils.BackupManager
import com.example.financetrackercompose.utils.CSVHelper
import com.example.financetrackercompose.utils.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Logger
import javax.inject.Inject

enum class ImportMode { RESTORE, IMPORT }

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val goalRepository: GoalRepository,
    @ApplicationContext private val context: Context
) : BaseViewModel() {

    private val logger = Logger.getLogger(BackupViewModel::class.java.name)

    private val _totalTransactions = MutableStateFlow(0)
    val totalTransactions: StateFlow<Int> = _totalTransactions.asStateFlow()

    private val _isExportingCSV = MutableStateFlow(false)
    val isExportingCSV: StateFlow<Boolean> = _isExportingCSV.asStateFlow()

    private val _isExportingJSON = MutableStateFlow(false)
    val isExportingJSON: StateFlow<Boolean> = _isExportingJSON.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    init {
        viewModelScope.launch {
            _totalTransactions.value = repository.getAllTransactionsOnce().size
        }
    }

    fun refreshTotalCount() {
        viewModelScope.launch {
            _totalTransactions.value = repository.getAllTransactionsOnce().size
        }
    }

    fun exportCSV() {
        viewModelScope.launch {
            _isExportingCSV.value = true
            try {
                val categories = categoryRepository.getAllOnce()
                val transactions = repository.getAllTransactionsOnce()
                val goals = goalRepository.getAllGoalsOnce()
                val result = withContext(Dispatchers.IO) {
                    CSVHelper.exportToCSV(context, categories, transactions, goals)
                }
                if (result != null) {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
                } else {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
                }
            } catch (e: Exception) {
                logger.severe("CSV export failed: ${e.message}")
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            } finally {
                _isExportingCSV.value = false
            }
        }
    }

    fun exportJSON() {
        viewModelScope.launch {
            _isExportingJSON.value = true
            try {
                val categories = categoryRepository.getAllOnce()
                val transactions = repository.getAllTransactionsOnce()
                val goals = goalRepository.getAllGoalsOnce()
                val result = withContext(Dispatchers.IO) {
                    BackupManager.exportToJSON(context, categories, transactions, goals)
                }
                if (result != null) {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
                } else {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
                }
            } catch (e: Exception) {
                logger.severe("JSON export failed: ${e.message}")
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            } finally {
                _isExportingJSON.value = false
            }
        }
    }

    fun importFile(uri: Uri, mode: ImportMode) {
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val inputStream = context.contentResolver.openInputStream(uri)
                            ?: return@withContext ImportResult(error = "Cannot open file")
                        val backupData = detectAndParse(inputStream)
                        when (mode) {
                            ImportMode.RESTORE -> restoreAll(backupData)
                            ImportMode.IMPORT -> importAll(backupData)
                        }
                    } catch (e: Exception) {
                        logger.severe("Import parse failed: ${e.message}")
                        ImportResult(error = "Import failed")
                    }
                }
                _totalTransactions.value = repository.getAllTransactionsOnce().size
                if (result.error != null) {
                    sendEvent(UiEvent.ShowSnackbar(result.error, com.example.financetrackercompose.utils.SnackbarType.ERROR))
                } else {
                    val msg = when (mode) {
                        ImportMode.RESTORE -> context.getString(R.string.settings_import_restore_success, result.transactionsCount, result.categoriesCount, result.goalsCount)
                        ImportMode.IMPORT -> context.getString(R.string.settings_import_success, result.transactionsCount, result.categoriesCount, result.goalsCount, result.duplicates)
                    }
                    sendEvent(UiEvent.ShowSnackbar(msg, com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
                }
            } catch (e: Exception) {
                logger.severe("Import failed: ${e.message}")
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_import_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            } finally {
                _isImporting.value = false
            }
        }
    }

    private fun detectAndParse(inputStream: java.io.InputStream): BackupData {
        val maxSize = 10 * 1024 * 1024
        val bytes = inputStream.readNBytes(maxSize + 1)
        if (bytes.size > maxSize) throw IllegalArgumentException("File too large (max 10 MB)")
        val content = String(bytes)
        val bomStripped = content.removePrefix("\uFEFF").trimStart()

        return if (bomStripped.startsWith("#FINANCETRACKER BACKUP") || bomStripped.startsWith("sep=;")) {
            CSVHelper.importFromCSV(bytes.inputStream())
        } else {
            BackupManager.importFromJSON(bytes.inputStream())
        }
    }

    private suspend fun restoreAll(data: BackupData): ImportResult {
        repository.clearAll()
        categoryRepository.clearAll()
        goalRepository.clearAll()

        var insertedCategories = 0
        for (cat in data.categories) {
            try {
                categoryRepository.addCategory(cat)
                insertedCategories++
            } catch (_: Exception) { }
        }

        var insertedTransactions = 0
        var duplicates = 0
        for (tx in data.transactions) {
            try {
                repository.addTransaction(tx)
                insertedTransactions++
            } catch (_: Exception) {
                duplicates++
            }
        }

        var insertedGoals = 0
        for (goal in data.goals) {
            try {
                goalRepository.addGoal(goal)
                insertedGoals++
            } catch (_: Exception) { }
        }

        return ImportResult(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            goalsCount = insertedGoals,
            duplicates = duplicates
        )
    }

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
            } catch (_: Exception) { }
        }

        var insertedTransactions = 0
        var duplicates = 0
        for (tx in data.transactions) {
            val exists = repository.countByUnique(tx.date, tx.amount, tx.category, tx.note)
            if (exists > 0) {
                duplicates++
                continue
            }
            try {
                repository.addTransaction(tx)
                insertedTransactions++
            } catch (_: Exception) { }
        }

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
            } catch (_: Exception) { }
        }

        return ImportResult(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            goalsCount = insertedGoals,
            duplicates = duplicates,
            categorySkipped = skippedCategories
        )
    }

    data class ImportResult(
        val categoriesCount: Int = 0,
        val transactionsCount: Int = 0,
        val goalsCount: Int = 0,
        val duplicates: Int = 0,
        val categorySkipped: Int = 0,
        val error: String? = null
    )
}
