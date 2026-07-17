package com.example.financetrackercompose.viewmodels

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.CategoryTotalWithCount
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.TransactionType
import android.content.Context
import android.net.Uri
import com.example.financetrackercompose.R
import com.example.financetrackercompose.utils.BackupData
import com.example.financetrackercompose.utils.CSVHelper
import com.example.financetrackercompose.utils.BackupManager
import com.example.financetrackercompose.utils.UiEvent
import com.example.financetrackercompose.utils.endOfMonth
import com.example.financetrackercompose.utils.getMonthName
import com.example.financetrackercompose.utils.startOfMonth
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class ImportMode { RESTORE, IMPORT }

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    @ApplicationContext private val context: Context
) : BaseViewModel() {

    // ===== ПОТОКИ ДАННЫХ ДЛЯ UI =====

    val allMonthsData: StateFlow<List<MonthSummary>?> = combine(
        repository.getMonthTotals(),
        repository.getMonthCategoryTotals()
    ) { totals, categoryTotals ->
        if (totals.isEmpty() && categoryTotals.isEmpty()) {
            emptyList()
        } else {
            // Organize totals by (year, month)
            val totalMap = totals.groupBy { it.year to it.month }.mapValues { entry ->
                val income = entry.value.firstOrNull { it.type == TransactionType.INCOME }?.total ?: 0.0
                val expense = entry.value.firstOrNull { it.type == TransactionType.EXPENSE }?.total ?: 0.0
                income to expense
            }

            // Organize category totals by (year, month)
            val catMap = categoryTotals.groupBy { it.year to it.month }.mapValues { entry ->
                val expenseCats = entry.value
                    .filter { it.type == TransactionType.EXPENSE }
                    .map { CategoryTotalWithCount(it.category, it.totalAmount, it.count) }
                val incomeCats = entry.value
                    .filter { it.type == TransactionType.INCOME }
                    .map { CategoryTotalWithCount(it.category, it.totalAmount, it.count) }
                expenseCats to incomeCats
            }

            // Collect all unique (year, month) pairs, sorted
            val keys = (totalMap.keys + catMap.keys).sortedWith(
                compareBy({ it.first }, { it.second })
            )

            keys.map { (year, month) ->
                val m0 = month - 1
                val (income, expense) = totalMap[year to month] ?: (0.0 to 0.0)
                val (expenseCats, incomeCats) = catMap[year to month] ?: (emptyList<CategoryTotalWithCount>() to emptyList<CategoryTotalWithCount>())
                MonthSummary(
                    label = getMonthName(m0),
                    year = year,
                    month = m0,
                    income = income,
                    expense = expense,
                    expenseCategories = expenseCats,
                    incomeCategories = incomeCats
                )
            }
        }
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

    data class MonthSummary(
        val label: String,
        val year: Int,
        val month: Int,
        val income: Double,
        val expense: Double,
        val expenseCategories: List<CategoryTotalWithCount>,
        val incomeCategories: List<CategoryTotalWithCount>
    )

    suspend fun getTransactionById(id: Long) = repository.getTransactionById(id)

    fun getTransactionsByCategory(category: String): Flow<List<Transaction>> =
        repository.getTransactionsByCategory(category)

    fun getTransactionsByCategoryAndDate(category: String, year: Int, month: Int): Flow<List<Transaction>> {
        val startDate = startOfMonth(month, year)
        val endDate = endOfMonth(month, year)
        return repository.getTransactionsByCategoryAndDate(category, startDate, endDate)
    }

    fun getCategoryTotalsForPeriod(startDate: Long, endDate: Long): Flow<Pair<List<CategoryTotalWithCount>, List<CategoryTotalWithCount>>> =
        combine(
            repository.getCategoryTotalsWithCountForPeriod(TransactionType.EXPENSE, startDate, endDate),
            repository.getCategoryTotalsWithCountForPeriod(TransactionType.INCOME, startDate, endDate)
        ) { expenses, incomes -> expenses to incomes }

    fun getPeriodIncome(startDate: Long, endDate: Long): Flow<Double> =
        repository.getSumByTypeAndPeriod(TransactionType.INCOME, startDate, endDate)

    fun getPeriodExpense(startDate: Long, endDate: Long): Flow<Double> =
        repository.getSumByTypeAndPeriod(TransactionType.EXPENSE, startDate, endDate)

    fun searchTransactions(query: String): Flow<List<Transaction>> =
        repository.searchTransactions(query)

    fun getTransactionsForPeriodPaged(
        startDate: Long,
        endDate: Long,
        type: TransactionType?
    ): Flow<PagingData<Transaction>> = repository.getTransactionsFilteredPaged(
        startDate = startDate,
        endDate = endDate,
        type = type
    ).cachedIn(viewModelScope)

    // ===== ДЕЙСТВИЯ (ВЫЗЫВАЮТСЯ ИЗ UI) =====

    // Добавить транзакцию
    fun addTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                repository.addTransaction(transaction)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_saved), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_save_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    // Удалить транзакцию
    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                repository.deleteTransaction(transaction)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_deleted), com.example.financetrackercompose.utils.SnackbarType.INFO))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_delete_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    // Обновить транзакцию
    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                repository.updateTransaction(transaction)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_updated), com.example.financetrackercompose.utils.SnackbarType.INFO))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_update_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    // ===== ВСПОМОГАТЕЛЬНЫЕ ФУНКЦИИ =====
    suspend fun getAllTransactionsOnce(): List<Transaction> {
        return repository.getAllTransactionsOnce()
    }

    suspend fun insertAllOrIgnore(transactions: List<Transaction>): List<Long> {
        return repository.insertAllOrIgnore(transactions)
    }

    suspend fun getAllCategoriesOnce(): List<Category> {
        return categoryRepository.getAllOnce()
    }

    fun exportCSV() {
        viewModelScope.launch {
            _isExportingCSV.value = true
            try {
                val categories = categoryRepository.getAllOnce()
                val transactions = repository.getAllTransactionsOnce()
                val result = withContext(Dispatchers.IO) {
                    CSVHelper.exportToCSV(context, categories, transactions)
                }
                if (result != null) {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
                } else {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
                }
            } catch (e: Exception) {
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
                val result = withContext(Dispatchers.IO) {
                    BackupManager.exportToJSON(context, categories, transactions)
                }
                if (result != null) {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
                } else {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
                }
            } catch (e: Exception) {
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
                        ImportResult(error = "Import failed")
                    }
                }
                _totalTransactions.value = repository.getAllTransactionsOnce().size
                if (result.error != null) {
                    sendEvent(UiEvent.ShowSnackbar(result.error, com.example.financetrackercompose.utils.SnackbarType.ERROR))
                } else {
                    val msg = when (mode) {
                        ImportMode.RESTORE -> context.getString(R.string.settings_import_restore_success, result.transactionsCount, result.categoriesCount)
                        ImportMode.IMPORT -> context.getString(R.string.settings_import_success, result.transactionsCount, result.categoriesCount, result.duplicates)
                    }
                    sendEvent(UiEvent.ShowSnackbar(msg, com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
                }
            } catch (e: Exception) {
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

        return ImportResult(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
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

        return ImportResult(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            duplicates = duplicates,
            categorySkipped = skippedCategories
        )
    }

    data class ImportResult(
        val categoriesCount: Int = 0,
        val transactionsCount: Int = 0,
        val duplicates: Int = 0,
        val categorySkipped: Int = 0,
        val error: String? = null
    )
}