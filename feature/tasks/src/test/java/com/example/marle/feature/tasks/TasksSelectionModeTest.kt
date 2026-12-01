package com.example.marle.feature.tasks

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val TASKS_SCREEN_SOURCE = "src/main/java/com/example/marle/feature/tasks/TasksScreen.kt"

private fun tasksSource(): String = File(TASKS_SCREEN_SOURCE).readText()

private fun String.compact(): String = replace(Regex("\\s+"), " ")

class TasksSelectionModeTest {

    @Test
    fun `navigation bar shows close icon and selection count while selecting`() {
        val screen = tasksSource()
            .substringAfter("private fun TasksScreenContent(")
            .substringBefore("@Composable\nprivate fun TaskRow")
            .compact()

        screen shouldContain "title = if (selectionMode) pluralStringResource("
        screen shouldContain "leftIcon = { if (selectionMode) CloseIcon() else BackIcon() }"
        Regex("pluralStringResource").findAll(screen).count() shouldBe 1
    }

    @Test
    fun `selection count resource says elements`() {
        val strings = File("src/main/res/values/strings.xml").readText()

        strings shouldContain "<item quantity=\"one\">%d элемент</item>"
        strings shouldContain "<item quantity=\"few\">%d элемента</item>"
        strings shouldContain "<item quantity=\"many\">%d элементов</item>"
    }

    @Test
    fun `checkbox stays in done state when card is selected`() {
        val row = tasksSource().substringAfter("private fun TaskRow(").compact()

        row shouldContain "Checkbox( selected = task.isDone,"
    }

    @Test
    fun `bulk actions use horizontal buttons with secondary delete and primary move`() {
        val actions = tasksSource()
            .substringAfter("private fun BulkActions(")
            .substringBefore("@Composable\nprivate fun TaskMoveSheet")
            .compact()

        actions shouldContain "ButtonBar( orientation = BarOrientation.HORIZONTAL,"
        actions shouldContain "size = ButtonSize.L, variant = ButtonVariant.SECONDARY"
        actions shouldContain "size = ButtonSize.L, variant = ButtonVariant.PRIMARY"
    }
}
