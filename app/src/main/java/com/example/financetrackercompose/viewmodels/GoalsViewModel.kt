package com.example.financetrackercompose.viewmodels

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.Goal
import com.example.financetrackercompose.data.GoalRepository
import com.example.financetrackercompose.utils.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GoalWithProgress(
    val goal: Goal,
    val currentAmount: Double
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    @ApplicationContext private val context: Context
) : BaseViewModel() {

    val goalsWithProgress: StateFlow<List<GoalWithProgress>> = combine(
        goalRepository.getAllGoals(),
        goalRepository.getAllGoalsProgress()
    ) { goals, progressList ->
        val progressMap = progressList.associate { it.id to it.progress }
        goals.map { goal ->
            GoalWithProgress(goal = goal, currentAmount = progressMap[goal.id] ?: 0.0)
        }
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    suspend fun getGoalById(id: Long): Goal? = goalRepository.getGoalById(id)

    fun updateGoal(name: String, keyword: String, targetAmount: Double, iconName: String, colorIndex: Int, goalId: Long) {
        viewModelScope.launch {
            try {
                val goal = Goal(
                    id = goalId,
                    name = name.trim(),
                    keyword = keyword.trim().lowercase(),
                    targetAmount = targetAmount,
                    iconName = iconName,
                    colorIndex = colorIndex
                )
                goalRepository.updateGoal(goal)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_updated), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_save_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    fun addGoal(name: String, keyword: String, targetAmount: Double, iconName: String, colorIndex: Int) {
        viewModelScope.launch {
            try {
                val goal = Goal(
                    name = name.trim(),
                    keyword = keyword.trim().lowercase(),
                    targetAmount = targetAmount,
                    iconName = iconName,
                    colorIndex = colorIndex
                )
                goalRepository.addGoal(goal)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_added), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_save_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }

    fun deleteGoal(goal: Goal) {
        viewModelScope.launch {
            try {
                goalRepository.deleteGoal(goal.id)
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_deleted), com.example.financetrackercompose.utils.SnackbarType.SUCCESS))
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.goal_delete_error), com.example.financetrackercompose.utils.SnackbarType.ERROR))
            }
        }
    }
}
