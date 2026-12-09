package com.example.marle.feature.overview.components

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.feature.overview.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Главный виджет дашборда: сумма, доходы и расходы всегда на месте, а режим
 * «средний расход в день» переключается тапом по сумме.
 */
class FinanceWidgetTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun shows_amount_income_and_expense() {
        rule.setContent {
            MarleTheme {
                FinanceWidget(
                    label = context.getString(R.string.overview_available_in, "декабре"),
                    amountText = "45 000 ₽",
                    incomeText = "120 000 ₽",
                    expenseText = "75 000 ₽",
                    incomeShare = 0.6f,
                    expenseShare = 0.4f,
                    masked = false,
                    onToggleMode = {}
                )
            }
        }

        rule.onNodeWithText(context.getString(R.string.overview_available_in, "декабре"))
            .assertIsDisplayed()
        rule.onNodeWithText("45 000 ₽").assertIsDisplayed()
        rule.onNodeWithText("120 000 ₽").assertIsDisplayed()
        rule.onNodeWithText("75 000 ₽").assertIsDisplayed()
    }

    @Test
    fun toggle_mode_is_reachable() {
        var toggles = 0
        rule.setContent {
            MarleTheme {
                FinanceWidget(
                    label = "label",
                    amountText = "45 000 ₽",
                    incomeText = "120 000 ₽",
                    expenseText = "75 000 ₽",
                    incomeShare = 0.6f,
                    expenseShare = 0.4f,
                    masked = false,
                    onToggleMode = { toggles++ }
                )
            }
        }

        rule.onNodeWithContentDescription(context.getString(R.string.overview_toggle_mode))
            .performClick()

        assertEquals(1, toggles)
    }

    @Test
    fun masks_amounts_when_privacy_is_on() {
        rule.setContent {
            MarleTheme {
                FinanceWidget(
                    label = "label",
                    amountText = "45 000 ₽",
                    incomeText = "120 000 ₽",
                    expenseText = "75 000 ₽",
                    incomeShare = 0.6f,
                    expenseShare = 0.4f,
                    masked = true,
                    onToggleMode = {}
                )
            }
        }

        // Сумма, доходы и расходы — все три помечаются как скрытые.
        rule.onAllNodesWithContentDescription(
            context.getString(com.example.marle.core.ui.R.string.privacy_sum_hidden)
        ).assertCountEquals(3)
    }
}
