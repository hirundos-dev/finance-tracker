package com.example.marle.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

interface TaskRepository {
    val onError: SharedFlow<Unit>
    fun observeTasks(): Flow<List<Task>>
    suspend fun getTaskById(id: Long): Task?
    suspend fun getAllOnce(): List<Task>
    suspend fun insert(task: Task): Long
    suspend fun insertAll(tasks: List<Task>): Int
    suspend fun update(task: Task)
    suspend fun clearAll()
    suspend fun deleteById(id: Long)
    suspend fun deleteByIds(ids: List<Long>)
    suspend fun setDone(ids: List<Long>, done: Boolean)
    suspend fun setStatus(ids: List<Long>, status: TaskStatus)
}
