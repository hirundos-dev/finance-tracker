package com.example.financetrackercompose.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.util.logging.Level
import java.util.logging.Logger

class GoalRepositoryImpl(
    private val goalDao: GoalDao
) : GoalRepository {

    private val logger = Logger.getLogger(GoalRepositoryImpl::class.java.name)

    override fun getAllGoals(): Flow<List<Goal>> =
        goalDao.getAllGoals()
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getAllGoals failed", e); emit(emptyList()) }

    override suspend fun getAllGoalsOnce(): List<Goal> = try {
        goalDao.getAllGoalsOnce()
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getAllGoalsOnce failed", e)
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
            goalDao.updateGoal(goal.id, goal.name, goal.keyword, goal.targetAmount, goal.iconName, goal.colorIndex)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "updateGoal failed", e)
            throw e
        }
    }

    override fun getAllGoalsProgress(): Flow<List<GoalProgress>> =
        goalDao.getAllGoalsProgress()
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getAllGoalsProgress failed", e); emit(emptyList()) }

    override suspend fun clearAll() {
        try {
            goalDao.deleteAll()
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "clearAll failed", e)
            throw e
        }
    }
}
