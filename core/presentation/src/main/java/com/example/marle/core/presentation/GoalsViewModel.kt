package com.example.marle.core.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.core.presentation.R
import com.example.marle.data.Goal
import com.example.marle.data.GoalRepository
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.compose.runtime.Stable
import kotlinx.coroutines.flow.*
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
    val monthContributionMinor: Long = 0L
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val transactionRepository: TransactionRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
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
        )
    ) { goals, progressList, monthlyList ->
        val progressMap = progressList.associate { it.id to it.progressMinor }
        val monthlyMap = monthlyList.associate { it.id to it.progressMinor }
        goals.map { goal ->
            GoalWithProgress(
                goal = goal,
                currentAmountMinor = (progressMap[goal.id] ?: 0L) + goal.initialAmountMinor,
                monthContributionMinor = monthlyMap[goal.id] ?: 0L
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

    fun updateGoal(name: String, keyword: String, targetAmountMinor: Long, initialAmountMinor: Long, iconName: String, colorIndex: Int, goalId: Long) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.goal_save_error)) {
            val goal = Goal(
                id = goalId,
                name = name.trim(),
                keyword = keyword.trim().lowercase(),
                targetAmountMinor = targetAmountMinor,
                initialAmountMinor = initialAmountMinor,
                iconName = iconName,
                colorIndex = colorIndex
            )
            goalRepository.updateGoal(goal)
            eventHelper.sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_updated), SnackbarType.SUCCESS))
        }
    }

    fun addGoal(name: String, keyword: String, targetAmountMinor: Long, initialAmountMinor: Long, iconName: String, colorIndex: Int) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.goal_save_error)) {
            val goal = Goal(
                name = name.trim(),
                keyword = keyword.trim().lowercase(),
                targetAmountMinor = targetAmountMinor,
                initialAmountMinor = initialAmountMinor,
                iconName = iconName,
                colorIndex = colorIndex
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
