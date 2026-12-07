package com.example.marle.data

import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class TaskRepositoryImpl(
    private val taskDao: TaskDao
) : TaskRepository {

    private val logger = AndroidLogger.getLogger(TaskRepositoryImpl::class.java.name)

    private val _onError = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    override val onError: SharedFlow<Unit> = _onError.asSharedFlow()

    override fun observeTasks(): Flow<List<Task>> =
        taskDao.observeTasks()
            .catchDbErrors(logger, "observeTasks", emptyList(), _onError)

    override suspend fun getTaskById(id: Long): Task? = try {
        taskDao.getTaskById(id)
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "getTaskById failed", e)
        throw e
    }

    override suspend fun insert(task: Task): Long = try {
        taskDao.insert(task)
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "insert failed", e)
        throw e
    }

    override suspend fun getAllOnce(): List<Task> = try {
        taskDao.getAllOnce()
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "getAllOnce failed", e)
        throw e
    }

    override suspend fun insertAll(tasks: List<Task>): Int = try {
        taskDao.insertAll(tasks).count { it != -1L }
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "insertAll failed", e)
        throw e
    }

    override suspend fun update(task: Task) {
        try {
            taskDao.update(task)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "update failed", e)
            throw e
        }
    }

    override suspend fun deleteById(id: Long) {
        try {
            taskDao.deleteById(id)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "deleteById failed", e)
            throw e
        }
    }

    override suspend fun clearAll() {
        try {
            taskDao.deleteAll()
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "clearAll failed", e)
            throw e
        }
    }

    override suspend fun deleteByIds(ids: List<Long>) {
        try {
            taskDao.deleteByIds(ids)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "deleteByIds failed", e)
            throw e
        }
    }

    override suspend fun setDone(ids: List<Long>, done: Boolean) {
        try {
            taskDao.setDone(ids, done)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "setDone failed", e)
            throw e
        }
    }

    override suspend fun setStatus(ids: List<Long>, status: TaskStatus) {
        try {
            taskDao.setStatus(ids, status, System.currentTimeMillis())
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "setStatus failed", e)
            throw e
        }
    }
}
