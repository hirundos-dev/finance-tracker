package com.example.marle.feature.goals

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.marle.core.designsystem.theme.MarleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Форма новой цели: кнопка активна только при имени и сумме,
 * в колбэк уходят распарсенные минорные единицы.
 */
@RunWith(AndroidJUnit4::class)
class AddGoalScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val submitted = mutableListOf<Submitted>()

    private data class Submitted(val name: String, val keyword: String, val amountMinor: Long)

    private fun show() {
        rule.setContent {
            MarleTheme {
                AddGoalScreenContent(
                    navController = rememberNavController(),
                    onAddGoal = { name, keyword, amountMinor, _, _ ->
                        submitted += Submitted(name, keyword, amountMinor)
                    }
                )
            }
        }
    }

    private fun addButton() = rule.onNodeWithText(context.getString(R.string.goal_add_button))

    @Test
    fun add_button_stays_disabled_until_name_and_amount_are_set() {
        show()

        addButton().assertIsNotEnabled()

        rule.onNodeWithContentDescription(context.getString(R.string.goal_name_label))
            .performTextInput("Отпуск")
        addButton().assertIsNotEnabled()

        rule.onNodeWithContentDescription(context.getString(R.string.goal_target_amount_label))
            .performTextInput("1500")
        addButton().assertIsEnabled()
    }

    @Test
    fun blank_name_does_not_enable_button() {
        show()

        rule.onNodeWithContentDescription(context.getString(R.string.goal_name_label))
            .performTextInput("   ")
        rule.onNodeWithContentDescription(context.getString(R.string.goal_target_amount_label))
            .performTextInput("1500")

        addButton().assertIsNotEnabled()
    }

    @Test
    fun submitted_amount_is_converted_to_minor_units() {
        show()

        rule.onNodeWithContentDescription(context.getString(R.string.goal_name_label))
            .performTextInput("Отпуск")
        rule.onNodeWithContentDescription(context.getString(R.string.goal_target_amount_label))
            .performTextInput("1500")
        addButton().performClick()

        assertEquals(1, submitted.size)
        assertEquals("Отпуск", submitted.single().name)
        assertEquals(150_000L, submitted.single().amountMinor)
    }
}
