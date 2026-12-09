package com.example.marle.feature.overview.components

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.R
import org.junit.Rule
import org.junit.Test

/**
 * Строка операции на дашборде: сумма скрывается вместе с остальными суммами,
 * но название и подпись остаются читаемыми.
 */
class TransactionRowTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun shows_everything_when_privacy_is_off() {
        rule.setContent {
            MarleTheme {
                row(masked = false)
            }
        }

        rule.onNodeWithText("Пятёрочка").assertIsDisplayed()
        rule.onNodeWithText("−1 250 ₽").assertIsDisplayed()
    }

    @Test
    fun hides_amount_but_keeps_title_when_privacy_is_on() {
        rule.setContent {
            MarleTheme {
                row(masked = true)
            }
        }

        rule.onNodeWithText("Пятёрочка").assertIsDisplayed()
        rule.onNodeWithText("Продукты").assertIsDisplayed()
        rule.onNodeWithContentDescription(
            context.getString(R.string.privacy_sum_hidden)
        ).assertIsDisplayed()
    }

    @androidx.compose.runtime.Composable
    private fun row(masked: Boolean) {
        TransactionRow(
            title = "Пятёрочка",
            subtitle = "Продукты",
            amount = "−1 250 ₽",
            icon = Icons.Rounded.ShoppingCart,
            masked = masked,
            onClick = {}
        )
    }
}
