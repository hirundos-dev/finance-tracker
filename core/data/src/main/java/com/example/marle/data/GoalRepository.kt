package com.example.marle.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

interface GoalRepository {
    val onError: SharedFlow<Unit>
    fun getAllGoals(): Flow<List<Goal>>
    suspend fun getAllGoalsOnce(): List<Goal>
    suspend fun addGoal(goal: Goal)
    suspend fun deleteGoal(id: Long)
    suspend fun getGoalById(id: Long): Goal?
    suspend fun updateGoal(goal: Goal)
    suspend fun clearAll()
    fun getAllGoalsProgress(expenseType: TransactionType): Flow<List<GoalProgress>>
    fun getGoalsMonthlyProgress(expenseType: TransactionType, startDate: Long, endDate: Long): Flow<List<GoalProgress>>
    fun getLastGoalContributions(expenseType: TransactionType): Flow<List<GoalLastContribution>>
}
