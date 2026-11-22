package com.example.marle.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level

class GoalRepositoryImpl(
    private val goalDao: GoalDao
) : GoalRepository {

    private val logger = AndroidLogger.getLogger(GoalRepositoryImpl::class.java.name)

    private val _onError = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    override val onError: SharedFlow<Unit> = _onError.asSharedFlow()

    override fun getAllGoals(): Flow<List<Goal>> =
        goalDao.getAllGoals()
            .catchDbErrors(logger, "getAllGoals", emptyList(), _onError)

    override suspend fun getAllGoalsOnce(): List<Goal> = try {
        goalDao.getAllGoalsOnce()
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getAllGoalsOnce failed", e)
        _onError.tryEmit(Unit)
        emptyList()
    }

    override suspend fun addGoal(goal: Goal) {
        try {
            goalDao.insertGoal(goal)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "addGoal failed", e)
            throw e
        }
    }

    override suspend fun deleteGoal(id: Long) {
        try {
            goalDao.deleteGoalById(id)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "deleteGoal failed", e)
            throw e
        }
    }

    override suspend fun getGoalById(id: Long): Goal? {
        try {
            return goalDao.getGoalById(id)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "getGoalById failed", e)
            throw e
        }
    }

    override suspend fun updateGoal(goal: Goal) {
        try {
            goalDao.updateGoal(goal.id, goal.name, goal.keyword, goal.targetAmountMinor, goal.initialAmountMinor, goal.deadlineEpochDay)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "updateGoal failed", e)
            throw e
        }
    }

    override fun getAllGoalsProgress(expenseType: TransactionType): Flow<List<GoalProgress>> =
        goalDao.getAllGoalsProgress(expenseType)
            .catchDbErrors(logger, "getAllGoalsProgress", emptyList(), _onError)

    override fun getGoalsMonthlyProgress(
        expenseType: TransactionType,
        startDate: Long,
        endDate: Long
    ): Flow<List<GoalProgress>> =
        goalDao.getGoalsMonthlyProgress(expenseType, startDate, endDate)
            .catchDbErrors(logger, "getGoalsMonthlyProgress", emptyList(), _onError)

    override fun getLastGoalContributions(expenseType: TransactionType): Flow<List<GoalLastContribution>> =
        goalDao.getLastGoalContributions(expenseType)
            .catchDbErrors(logger, "getLastGoalContributions", emptyList(), _onError)

    override suspend fun clearAll() {
        try {
            goalDao.deleteAll()
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "clearAll failed", e)
            throw e
        }
    }
}
