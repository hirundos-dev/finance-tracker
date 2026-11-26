package com.example.marle.feature.tasks

import com.example.marle.data.Task
import com.example.marle.data.TaskStatus

internal data class TaskInformer(val titleRes: Int, val descriptionRes: Int)

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

internal fun taskInformer(task: Task, nowMillis: Long = System.currentTimeMillis()): TaskInformer? {
    if (task.isDone) return null
    val (thresholdDays, titleRes, descriptionRes) = when (task.status) {
        TaskStatus.IN_PROGRESS -> Triple(14L, R.string.tasks_informer_in_progress_title, R.string.tasks_informer_in_progress_description)
        TaskStatus.TODO -> Triple(60L, R.string.tasks_informer_todo_title, R.string.tasks_informer_todo_description)
        TaskStatus.IDEA -> Triple(240L, R.string.tasks_informer_idea_title, R.string.tasks_informer_idea_description)
    }
    if (nowMillis - task.statusChangedAtMillis < thresholdDays * DAY_MILLIS) return null
    return TaskInformer(titleRes, descriptionRes)
}
