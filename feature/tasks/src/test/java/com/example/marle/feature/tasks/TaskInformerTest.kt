package com.example.marle.feature.tasks

import com.example.marle.data.Task
import com.example.marle.data.TaskStatus
import io.kotest.matchers.shouldBe
import org.junit.Test

class TaskInformerTest {

    private companion object {
        const val DAY_MILLIS = 24L * 60 * 60 * 1000
        const val NOW = 1_800_000_000_000L
    }

    @Test
    fun `informer appears at thresholds`() {
        taskInformer(
            Task(title = "a", status = TaskStatus.IN_PROGRESS, statusChangedAtMillis = NOW - 14 * DAY_MILLIS),
            NOW
        ) shouldBe TaskInformer(
            R.string.tasks_informer_in_progress_title,
            R.string.tasks_informer_in_progress_description
        )
        taskInformer(
            Task(title = "b", status = TaskStatus.TODO, statusChangedAtMillis = NOW - 60 * DAY_MILLIS),
            NOW
        ) shouldBe TaskInformer(
            R.string.tasks_informer_todo_title,
            R.string.tasks_informer_todo_description
        )
        taskInformer(
            Task(title = "c", status = TaskStatus.IDEA, statusChangedAtMillis = NOW - 240 * DAY_MILLIS),
            NOW
        ) shouldBe TaskInformer(
            R.string.tasks_informer_idea_title,
            R.string.tasks_informer_idea_description
        )
    }

    @Test
    fun `no informer before threshold or in future`() {
        taskInformer(
            Task(title = "a", status = TaskStatus.IN_PROGRESS, statusChangedAtMillis = NOW - 14 * DAY_MILLIS + 1),
            NOW
        ) shouldBe null
        taskInformer(
            Task(title = "b", status = TaskStatus.TODO, statusChangedAtMillis = NOW - 60 * DAY_MILLIS + 1),
            NOW
        ) shouldBe null
        taskInformer(
            Task(title = "c", status = TaskStatus.IDEA, statusChangedAtMillis = NOW - 240 * DAY_MILLIS + 1),
            NOW
        ) shouldBe null
        taskInformer(
            Task(title = "d", status = TaskStatus.IN_PROGRESS, statusChangedAtMillis = NOW + DAY_MILLIS),
            NOW
        ) shouldBe null
    }

    @Test
    fun `done task has no informer`() {
        taskInformer(
            Task(
                title = "a",
                status = TaskStatus.IN_PROGRESS,
                isDone = true,
                statusChangedAtMillis = NOW - 300 * DAY_MILLIS
            ),
            NOW
        ) shouldBe null
    }

    @Test
    fun `old manual informer text never triggers the block`() {
        taskInformer(
            Task(
                title = "a",
                status = TaskStatus.TODO,
                statusChangedAtMillis = NOW,
                informerTitle = "Позже срока",
                informerDescription = "Пора сделать"
            ),
            NOW
        ) shouldBe null
    }
}
