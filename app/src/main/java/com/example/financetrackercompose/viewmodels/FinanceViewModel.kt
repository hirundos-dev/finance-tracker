package com.example.financetrackercompose.viewmodels

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.CategoryTotalWithCount
import com.example.financetrackercompose.data.PeriodSummaryDto
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.TransactionType
import android.content.Context
import com.example.financetrackercompose.R
import com.example.financetrackercompose.utils.EventHelper
import com.example.financetrackercompose.utils.SnackbarType
import com.example.financetrackercompose.utils.UiEvent
import com.example.financetrackercompose.utils.endOfMonth
import com.example.financetrackercompose.utils.endOfYear

import com.example.financetrackercompose.utils.startOfMonth
import com.example.financetrackercompose.utils.startOfYear
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    init {
        viewModelScope.launch {
            repository.onError.collect {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.error_load), SnackbarType.ERROR))
            }
        }
    }

    // ===== ПОТОКИ ДАННЫХ ДЛЯ UI =====

    val allMonthsData: StateFlow<List<MonthSummary>?> = combine(
        repository.getMonthTotals(),
        repository.getMonthCategoryTotals()
    ) { totals, categoryTotals ->
        buildMonthSummaries(totals, categoryTotals)
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val allCategoriesFlow: Flow<List<Category>> = combine(
        categoryRepository.getExpenseCategories(),
        categoryRepository.getIncomeCategories()
    ) { expense, income ->
        (expense.orEmpty() + income.orEmpty())
    }

    val allMonthsDisplayData: StateFlow<List<MonthData>?> = combine(
        allMonthsData,
        allCategoriesFlow
    ) { months, categories ->
        months?.let { buildMonthData(it, categories) }
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @Stable
    data class MonthSummary(
        val label: String,
        val year: Int,
        val month: Int,
        val income: Double,
        val expense: Double,
        val expenseCategories: List<CategoryTotalWithCount>,
        val incomeCategories: List<CategoryTotalWithCount>
    )

    @Stable
    data class YearSummary(
        val label: String,
        val year: Int,
        val income: Double,
        val expense: Double,
        val expenseCategories: List<CategoryTotalWithCount>,
        val incomeCategories: List<CategoryTotalWithCount>
    )

    val allYearsData: StateFlow<List<YearSummary>?> = allMonthsData.map { months ->
        months?.groupBy { it.year }?.map { (year, yearMonths) ->
            val income = yearMonths.sumOf { it.income }
            val expense = yearMonths.sumOf { it.expense }

            val expenseCats = yearMonths.flatMap { it.expenseCategories }
                .groupBy { it.category }
                .map { (cat, items) ->
                    CategoryTotalWithCount(cat, items.sumOf { it.totalAmount }, items.sumOf { it.count })
                }
                .sortedByDescending { it.totalAmount }

            val incomeCats = yearMonths.flatMap { it.incomeCategories }
                .groupBy { it.category }
                .map { (cat, items) ->
                    CategoryTotalWithCount(cat, items.sumOf { it.totalAmount }, items.sumOf { it.count })
                }
                .sortedByDescending { it.totalAmount }

            YearSummary(
                label = year.toString(),
                year = year,
                income = income,
                expense = expense,
                expenseCategories = expenseCats,
                incomeCategories = incomeCats
            )
        }?.sortedBy { it.year } ?: emptyList()
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allYearsDisplayData: StateFlow<List<MonthData>?> = combine(
        allYearsData,
        allCategoriesFlow
    ) { years, categories ->
        years?.let { buildYearData(it, categories) }
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    suspend fun getTransactionById(id: Long) = repository.getTransactionById(id)

    fun getTransactionsByCategory(category: String): Flow<List<Transaction>> =
        repository.getTransactionsByCategory(category)

    fun getTransactionsByCategoryAndDate(category: String, year: Int, month: Int): Flow<List<Transaction>> {
        val startDate = if (month == -1) startOfYear(year) else startOfMonth(month, year)
        val endDate = if (month == -1) endOfYear(year) else endOfMonth(month, year)
        return repository.getTransactionsByCategoryAndDate(category, startDate, endDate)
    }

    fun getPeriodSummary(startDate: Long, endDate: Long): Flow<PeriodSummaryDto> =
        repository.getPeriodSummary(startDate, endDate, TransactionType.INCOME, TransactionType.EXPENSE)

    suspend fun getAverageMonthlyAmount(category: String, type: TransactionType, startDate: Long, endDate: Long): Double =
        repository.getAverageMonthlyAmount(category, type, startDate, endDate)

    suspend fun getCategorySumByTypeAndPeriod(category: String, type: TransactionType, startDate: Long, endDate: Long): Double =
        repository.getCategorySumByTypeAndPeriod(category, type, startDate, endDate)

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
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.transaction_save_error)) {
            repository.addTransaction(transaction)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_saved), SnackbarType.SUCCESS))
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.transaction_delete_error)) {
            repository.deleteTransaction(transaction)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_deleted), SnackbarType.INFO))
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.transaction_update_error)) {
            repository.updateTransaction(transaction)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.transaction_updated), SnackbarType.INFO))
        }
    }
}