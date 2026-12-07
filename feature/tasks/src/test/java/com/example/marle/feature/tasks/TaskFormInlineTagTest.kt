package com.example.marle.feature.tasks

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val TASK_FORM_SOURCE = "src/main/java/com/example/marle/feature/tasks/TaskFormScreen.kt"

class TaskFormInlineTagTest {

    @Test
    fun `new task form starts on Сделать status`() {
        val statusInitialization = File(TASK_FORM_SOURCE).readText()
            .substringAfter("statusIndex by rememberSaveable")
            .substringBefore("\n")

        statusInitialization shouldContain "TaskStatus.TODO"
    }

    @Test
    fun `tag row has add chip that opens inline input writing entered text into tag`() {
        val tagSection = File(TASK_FORM_SOURCE).readText()
            .substringAfter("R.string.tasks_tag_label")
            .substringBefore("R.string.tasks_status_label")

        (tagSection.indexOf("AddTagChip(") > tagSection.indexOf("Chip(")) shouldBe true
        tagSection shouldContain "AppTextField("
        tagSection shouldContain "onValueChange = { tag = it }"
    }
}
