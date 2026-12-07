package com.example.marle.core.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.core.presentation.R
import com.example.marle.data.Category
import com.example.marle.data.CategoryRepository
import com.example.marle.data.Goal
import com.example.marle.data.GoalRepository
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.data.parseKeywords
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SAVINGS_CATEGORY_NAME
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.core.common.findCategoryNameByKeyword
import com.example.marle.core.common.quickContributionAmountsMinor
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.compose.runtime.Stable
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import javax.inject.Inject
import com.example.marle.core.common.safeLaunch
import com.example.marle.utils.startOfCurrentMonth
import com.example.marle.utils.endOfCurrentMonth
import com.example.marle.core.ui.R as CoreUiR

@Stable
data class GoalWithProgress(
    val goal: Goal,
    /** Текущая сумма в минорных единицах (копейках). */
    val currentAmountMinor: Long,
    /** Расходы по ключевому слову за текущий месяц, в минорных единицах. */
    val monthContributionMinor: Long = 0L,
    /** Дата последнего взноса в миллисекундах или null, если взносов не было. */
    val lastContributionDate: Long? = null
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val transactionRepository: TransactionRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    init {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.error_load)) {
            goalRepository.onError.collect {
                eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(CoreUiR.string.error_load), SnackbarType.ERROR))
            }
        }
    }

    val goalsWithProgress: StateFlow<List<GoalWithProgress>?> = combine(
        goalRepository.getAllGoals(),
        goalRepository.getAllGoalsProgress(TransactionType.EXPENSE),
        goalRepository.getGoalsMonthlyProgress(
            expenseType = TransactionType.EXPENSE,
            startDate = startOfCurrentMonth(),
            endDate = endOfCurrentMonth()
        ),
        goalRepository.getLastGoalContributions(TransactionType.EXPENSE)
    ) { goals, progressList, monthlyList, lastContributions ->
        val progressMap = progressList.associate { it.id to it.progressMinor }
        val monthlyMap = monthlyList.associate { it.id to it.progressMinor }
        val lastContributionMap = lastContributions.associate { it.id to it.lastContributionDate }
        goals.map { goal ->
            GoalWithProgress(
                goal = goal,
                currentAmountMinor = (progressMap[goal.id] ?: 0L) + goal.initialAmountMinor,
                monthContributionMinor = monthlyMap[goal.id] ?: 0L,
                lastContributionDate = lastContributionMap[goal.id]
            )
        }
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    suspend fun getGoalById(id: Long): Goal? = goalRepository.getGoalById(id)

    fun getTransactionsForGoal(keyword: String): Flow<List<Transaction>> =
        transactionRepository.getTransactionsByKeyword(keyword)

    /** Взносы цели — только расходы с комментарием, равным ключевому слову. */
    fun getGoalContributions(keyword: String): Flow<List<Transaction>> {
        if (keyword.isBlank()) return flowOf(emptyList())
        return transactionRepository.getTransactionsByKeyword(keyword).map { list ->
            list.filter { it.type == TransactionType.EXPENSE && it.note.equals(keyword, true) }
        }
    }

    /** Популярные суммы взносов по ключу цели; для пустого ключа — дефолтные. */
    fun quickContributionAmounts(keyword: String): Flow<List<Long>> =
        getGoalContributions(keyword).map { transactions ->
            quickContributionAmountsMinor(transactions.map { it.amountMinor })
        }

    fun addQuickContribution(goal: Goal, amountMinor: Long) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.transaction_save_error)) {
            val categories = categoryRepository.getAllOnce()
            val categoryName = findCategoryNameByKeyword(
                categories
                    .filter { it.type == TransactionType.EXPENSE }
                    .map { it.name to parseKeywords(it.keywords) },
                goal.keyword
            ) ?: ensureSavingsCategory(categories, goal.keyword)

            transactionRepository.addTransaction(
                Transaction(
                    amountMinor = amountMinor,
                    category = categoryName,
                    type = TransactionType.EXPENSE,
                    date = System.currentTimeMillis(),
                    note = goal.keyword
                )
            )
            eventHelper.sendEvent(
                UiEvent.ShowSnackbar(context.getString(R.string.transaction_saved), SnackbarType.SUCCESS)
            )
        }
    }

    /** Категория «Сбережения» для взноса, по ключу цели; ключ не генерируется. */
    private suspend fun ensureSavingsCategory(categories: List<Category>, keyword: String): String {
        val savings = categories.firstOrNull {
            it.name == SAVINGS_CATEGORY_NAME && it.type == TransactionType.EXPENSE
        }
        when {
            savings == null -> categoryRepository.addCategory(
                Category(
                    name = SAVINGS_CATEGORY_NAME,
                    keywords = keyword,
                    type = TransactionType.EXPENSE
                )
            )
            keyword.isNotBlank() && keyword !in parseKeywords(savings.keywords) -> {
                val keywords = (parseKeywords(savings.keywords) + keyword).distinct().joinToString(", ")
                categoryRepository.updateCategory(savings.copy(keywords = keywords))
            }
        }
        return SAVINGS_CATEGORY_NAME
    }

    fun updateGoal(name: String, keyword: String, targetAmountMinor: Long, initialAmountMinor: Long, deadlineEpochDay: Long?, goalId: Long) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.goal_save_error)) {
            val goal = Goal(
                id = goalId,
                name = name.trim(),
                keyword = keyword.trim().lowercase(),
                targetAmountMinor = targetAmountMinor,
                initialAmountMinor = initialAmountMinor,
                deadlineEpochDay = deadlineEpochDay
            )
            goalRepository.updateGoal(goal)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_updated), SnackbarType.SUCCESS))
        }
    }

    fun addGoal(name: String, keyword: String, targetAmountMinor: Long, initialAmountMinor: Long, deadlineEpochDay: Long?) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.goal_save_error)) {
            val goal = Goal(
                name = name.trim(),
                keyword = keyword.trim().lowercase(),
                targetAmountMinor = targetAmountMinor,
                initialAmountMinor = initialAmountMinor,
                deadlineEpochDay = deadlineEpochDay,
                createdAtEpochDay = LocalDate.now().toEpochDay()
            )
            goalRepository.addGoal(goal)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_added), SnackbarType.SUCCESS))
        }
    }

    fun deleteGoal(goal: Goal) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.goal_delete_error)) {
            goalRepository.deleteGoal(goal.id)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_deleted), SnackbarType.SUCCESS))
        }
    }
}
