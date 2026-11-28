package com.example.marle.feature.tasks

import io.kotest.matchers.shouldBe
import org.junit.Test

class TaskFormTagsTest {

    @Test
    fun `form offers only important tag even when tasks use custom tags`() {
        taskFormTagOptions("Важно", listOf("Срочно", "Дом")) shouldBe listOf("Важно")
    }
}
