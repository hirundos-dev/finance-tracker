package com.example.marle.core.presentation

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import com.example.marle.data.Category
import com.example.marle.data.CategoryRepository
import com.example.marle.data.CategoryTotalWithCount
import com.example.marle.data.MerchantRepository
import com.example.marle.data.PeriodSummaryDto
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import android.content.Context
import com.example.marle.core.presentation.R
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.utils.endOfMonth
import com.example.marle.utils.endOfYear

import com.example.marle.utils.startOfMonth
import com.example.marle.utils.startOfYear
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import com.example.marle.core.common.safeLaunch
import com.example.marle.core.ui.MerchantVisuals
import com.example.marle.core.ui.R as CoreUiR

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val merchantRepository: MerchantRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper,
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    init {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.error_load)) {
            repository.onError.collect {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(CoreUiR.string.error_load), SnackbarType.ERROR))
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
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val allCategoriesFlow: Flow<List<Category>> = combine(
        categoryRepository.getExpenseCategories(),
        categoryRepository.getIncomeCategories()
    ) { expense, income ->
        (expense.orEmpty() + income.orEmpty())
    }

    /** Все категории обоих типов — источник иконок и цветов для строк операций. */
    val allCategories: StateFlow<List<Category>> = allCategoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Оформление мерчантов для подстановки в строки операций по комментарию. */
    val merchantVisuals: StateFlow<MerchantVisuals?> = merchantRepository.observeAll()
        .map { MerchantVisuals(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allMonthsDisplayData: StateFlow<List<MonthData>?> = combine(
        allMonthsData,
        allCategoriesFlow
    ) { months, categories ->
        months?.let { buildMonthData(it, categories) }
    }.distinctUntilChanged()
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @Stable
    data class MonthSummary(
        val year: Int,
        val month: Int,
        /** Доходы в минорных единицах (копейках). */
        val incomeMinor: Long,
        /** Расходы в минорных единицах (копейках). */
        val expenseMinor: Long,
        val expenseCategories: List<CategoryTotalWithCount>,
        val incomeCategories: List<CategoryTotalWithCount>
    )

    @Stable
    data class YearSummary(
        val year: Int,
        /** Доходы в минорных единицах (копейках). */
        val incomeMinor: Long,
        /** Расходы в минорных единицах (копейках). */
        val expenseMinor: Long,
        val expenseCategories: List<CategoryTotalWithCount>,
        val incomeCategories: List<CategoryTotalWithCount>
    )

    val allYearsData: StateFlow<List<YearSummary>?> = allMonthsData.map { months ->
        months?.groupBy { it.year }?.map { (year, yearMonths) ->
            val income = yearMonths.sumOf { it.incomeMinor }
            val expense = yearMonths.sumOf { it.expenseMinor }

            val expenseCats = yearMonths.flatMap { it.expenseCategories }
                .groupBy { it.category }
                .map { (cat, items) ->
                    CategoryTotalWithCount(cat, items.sumOf { it.totalAmountMinor }, items.sumOf { it.count })
                }
                .sortedByDescending { it.totalAmountMinor }

            val incomeCats = yearMonths.flatMap { it.incomeCategories }
                .groupBy { it.category }
                .map { (cat, items) ->
                    CategoryTotalWithCount(cat, items.sumOf { it.totalAmountMinor }, items.sumOf { it.count })
                }
                .sortedByDescending { it.totalAmountMinor }

            YearSummary(
                year = year,
                incomeMinor = income,
                expenseMinor = expense,
                expenseCategories = expenseCats,
                incomeCategories = incomeCats
            )
        }?.sortedBy { it.year } ?: emptyList()
    }.flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allYearsDisplayData: StateFlow<List<MonthData>?> = combine(
        allYearsData,
        allCategoriesFlow
    ) { years, categories ->
        years?.let { buildYearData(it, categories) }
    }.distinctUntilChanged()
        .flowOn(computationDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /**
     * Последние операции для виджета на Обзоре. null — ещё грузится, пустой список — данных нет;
     * вызывающий обязан различать эти два случая, иначе блок мигнёт при загрузке.
     */
    val recentTransactions: StateFlow<List<Transaction>?> = repository.getRecentTransactions(RECENT_TRANSACTIONS_LIMIT)
        .distinctUntilChanged()
        .flowOn(computationDispatcher)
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

    suspend fun getAverageMonthlyAmount(category: String, type: TransactionType, startDate: Long, endDate: Long): Long =
        repository.getAverageMonthlyAmount(category, type, startDate, endDate)

    suspend fun getCategorySumByTypeAndPeriod(category: String, type: TransactionType, startDate: Long, endDate: Long): Long =
        repository.getCategorySumByTypeAndPeriod(category, type, startDate, endDate)

    fun getTransactionsForPeriodPaged(
        startDate: Long,
        endDate: Long,
        type: TransactionType?
    ): Flow<PagingData<Transaction>> = repository.getTransactionsFilteredPaged(
        startDate = startDate,
        endDate = endDate,
        type = type
    )

    /**
     * Поиск внутри выбранного периода и типа. Пустой [query] — обычный отфильтрованный список.
     */
    fun getTransactionsSearchPaged(
        startDate: Long,
        endDate: Long,
        type: TransactionType?,
        query: String
    ): Flow<PagingData<Transaction>> = repository.getTransactionsSearchPaged(
        startDate = startDate,
        endDate = endDate,
        type = type,
        query = query
    )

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

    companion object {
        /** Сколько операций показывает виджет «Недавние операции» на Обзоре. */
        const val RECENT_TRANSACTIONS_LIMIT = 3
    }
}