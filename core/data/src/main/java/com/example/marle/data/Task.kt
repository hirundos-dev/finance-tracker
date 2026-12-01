package com.example.marle.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val status: TaskStatus = TaskStatus.TODO,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val statusChangedAtMillis: Long = System.currentTimeMillis(),
    val description: String? = null,
    val tag: String? = null,
    /** Дата срока без времени: LocalDate.toEpochDay(). */
    val deadlineEpochDay: Long? = null,
    val informerTitle: String? = null,
    val informerDescription: String? = null
)

enum class TaskStatus { TODO, IN_PROGRESS, IDEA }
