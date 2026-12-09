package com.example.marle.feature.overview.components

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.feature.overview.R
import org.junit.Rule
import org.junit.Test

/**
 * Плитка задач различает три состояния: есть задачи в работе, есть только
 * бэклог («взять задачу»), пусто. Тексты берутся из ресурсов, чтобы тест не
 * зависел от локали эмулятора.
 */
class ActiveTasksCardTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun shows_count_when_tasks_are_in_progress() {
        val expected = context.resources.getQuantityString(
            R.plurals.overview_tasks_in_progress,
            3,
            3
        )

        rule.setContent {
            MarleTheme {
                ActiveTasksCard(inProgressCount = 3, hasBacklogTasks = true, onOpen = {})
            }
        }

        rule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun suggests_taking_task_when_only_backlog_remains() {
        rule.setContent {
            MarleTheme {
                ActiveTasksCard(inProgressCount = 0, hasBacklogTasks = true, onOpen = {})
            }
        }

        rule.onNodeWithText(context.getString(R.string.overview_tasks_take_new))
            .assertIsDisplayed()
    }

    @Test
    fun shows_empty_state_when_nothing_is_left() {
        rule.setContent {
            MarleTheme {
                ActiveTasksCard(inProgressCount = 0, hasBacklogTasks = false, onOpen = {})
            }
        }

        rule.onNodeWithText(context.getString(R.string.overview_tasks_empty))
            .assertIsDisplayed()
    }
}
