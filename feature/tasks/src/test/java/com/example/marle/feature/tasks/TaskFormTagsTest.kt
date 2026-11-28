package com.example.marle.feature.tasks

import io.kotest.matchers.shouldBe
import org.junit.Test

class TaskFormTagsTest {

    @Test
    fun `form offers only important tag for a new task`() {
        taskFormTagOptions("Важно") shouldBe listOf("Важно")
    }

    @Test
    fun `legacy tag stays visible so editing cannot silently drop it`() {
        taskFormTagOptions("Важно", "Срочно") shouldBe listOf("Важно", "Срочно")
        taskFormTagOptions("Важно", "  Срочно  ") shouldBe listOf("Важно", "Срочно")
        taskFormTagOptions("Важно", "Важно") shouldBe listOf("Важно")
    }
}
