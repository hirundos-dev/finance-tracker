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
import com.example.financetrackercompose.R
import com.example.financetrackercompose.utils.UiEvent
import com.example.financetrackercompose.utils.endOfMonth
import com.example.financetrackercompose.utils.endOfYear
import com.example.financetrackercompose.utils.getMonthName
import com.example.financetrackercompose.utils.startOfMonth
import com.example.financetrackercompose.utils.startOfYear
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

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

    data class MonthSummary(
        val label: String,
        val year: Int,
        val month: Int,
        val income: Double,
        val expense: Double,
        val expenseCategories: List<CategoryTotalWithCount>,
        val incomeCategories: List<CategoryTotalWithCount>
    )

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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    suspend fun getTransactionById(id: Long) = repository.getTransactionById(id)

    fun getTransactionsByCategory(category: String): Flow<List<Transaction>> =
        repository.getTransactionsByCategory(category)

    fun getTransactionsByCategoryAndDate(category: String, year: Int, month: Int): Flow<List<Transaction>> {
        val startDate = if (month == -1) startOfYear(year) else startOfMonth(month, year)
        val endDate = if (month == -1) endOfYear(year) else endOfMonth(month, year)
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
}