package com.example.marle.core.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.core.common.safeLaunch
import com.example.marle.data.Task
import com.example.marle.data.TaskRepository
import com.example.marle.data.TaskStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import com.example.marle.core.ui.R as CoreUiR

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
) : ViewModel() {

    val events: Flow<UiEvent> = eventHelper.events

    init {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.error_load)) {
            taskRepository.onError.collect {
                eventHelper.sendEvent(
                    UiEvent.ShowSnackbar(context.getString(CoreUiR.string.error_load), SnackbarType.ERROR)
                )
            }
        }
    }

    val tasks: StateFlow<List<Task>?> = taskRepository.observeTasks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val inProgressCount: StateFlow<Int> = tasks
        .map { list -> list?.count { it.status == TaskStatus.IN_PROGRESS && !it.isDone } ?: 0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val hasBacklogTasks: StateFlow<Boolean> = tasks
        .map { list -> list?.any { !it.isDone && it.status != TaskStatus.IN_PROGRESS } ?: false }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    private fun String?.normalized(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    fun addTask(
        title: String,
        status: TaskStatus,
        description: String? = null,
        tag: String? = null,
        deadlineEpochDay: Long? = null,
    ) {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.task_save_error)) {
            taskRepository.insert(
                Task(
                    title = trimmed,
                    status = status,
                    description = description.normalized(),
                    tag = tag.normalized(),
                    deadlineEpochDay = deadlineEpochDay
                )
            )
        }
    }

    fun updateTask(
        id: Long,
        title: String,
        status: TaskStatus,
        description: String? = null,
        tag: String? = null,
        deadlineEpochDay: Long? = null,
    ) {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.task_save_error)) {
            val task = taskRepository.getTaskById(id)
            if (task != null) {
                taskRepository.update(
                    task.copy(
                        title = trimmed,
                        status = status,
                        statusChangedAtMillis = if (task.status == status) {
                            task.statusChangedAtMillis
                        } else {
                            System.currentTimeMillis()
                        },
                        description = description.normalized(),
                        tag = tag.normalized(),
                        deadlineEpochDay = deadlineEpochDay
                    )
                )
            }
        }
    }

    fun toggleDone(task: Task) {
        setDone(listOf(task.id), !task.isDone)
    }

    fun setDone(ids: List<Long>, done: Boolean) {
        if (ids.isEmpty()) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.task_save_error)) {
            taskRepository.setDone(ids, done)
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.task_delete_error)) {
            taskRepository.deleteById(id)
        }
    }

    fun deleteTasks(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.task_delete_error)) {
            taskRepository.deleteByIds(ids)
        }
    }

    fun moveTasks(ids: List<Long>, status: TaskStatus) {
        if (ids.isEmpty()) return
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.task_save_error)) {
            taskRepository.setStatus(ids, status)
        }
    }

    suspend fun getTaskById(id: Long): Task? = taskRepository.getTaskById(id)
}
