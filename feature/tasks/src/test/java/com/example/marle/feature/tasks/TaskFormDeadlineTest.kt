package com.example.marle.feature.tasks

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val TASK_FORM_SOURCE = "src/main/java/com/example/marle/feature/tasks/TaskFormScreen.kt"

class TaskFormDeadlineTest {

    private val form = File(TASK_FORM_SOURCE).readText().replace(Regex("\\s+"), " ")

    @Test
    fun `deadline is saved and restored in task form`() {
        form shouldContain "var deadlineEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }"
        form shouldContain "deadlineEpochDay = task.deadlineEpochDay"
        form shouldContain "deadlineEpochDay = deadlineEpochDay"
    }

    @Test
    fun `deadline card opens date picker and switch off clears the date`() {
        form shouldContain "TaskDeadlineCard("
        form shouldContain "showDatePicker = true"
        form shouldContain "deadlineEpochDay = null"
        form shouldContain "DatePicker("
        form shouldContain "state = datePickerState"
        // Пикер забирает свободную высоту: иначе бар висит в середине шторки.
        form shouldContain ".weight(1f)"
        form shouldContain "UniversalBottomSheet("
    }

    @Test
    fun `deadline date picker opens sheet fully expanded`() {
        val sheet = form.substringAfter("if (showDatePicker)")

        sheet shouldContain "skipPartiallyExpanded = true"
    }

    @Test
    fun `deadline plate body is elevated like other cards`() {
        form shouldContain ".background(FinanceTheme.colors.backgroundElevated01, shape)"
    }

    @Test
    fun `deadline strings exist in both locales`() {
        val ru = File("src/main/res/values/strings.xml").readText()
        val en = File("src/main/res/values-en/strings.xml").readText()
        listOf("tasks_deadline_label", "tasks_deadline_not_set", "tasks_deadline_date_label", "tasks_deadline_apply")
            .forEach { name ->
                (ru.contains("name=\"$name\"") && en.contains("name=\"$name\"")) shouldBe true
            }
    }
}
