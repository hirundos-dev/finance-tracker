package com.example.financetrackercompose.data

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
    fun getAllGoalsProgress(incomeType: TransactionType, expenseType: TransactionType): Flow<List<GoalProgress>>
}
