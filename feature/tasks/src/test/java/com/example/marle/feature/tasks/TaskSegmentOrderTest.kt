package com.example.marle.feature.tasks

import com.example.marle.data.TaskStatus
import io.kotest.matchers.shouldBe
import org.junit.Test

class TaskSegmentOrderTest {
    @Test
    fun `segments follow approved order`() {
        taskStatusOrder shouldBe listOf(TaskStatus.IN_PROGRESS, TaskStatus.TODO, TaskStatus.IDEA)
    }
}
