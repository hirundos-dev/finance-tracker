package com.example.marle.feature.overview.components

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.feature.overview.R
import com.example.marle.utils.BankPercent
import com.example.marle.utils.CashbackGroup
import org.junit.Rule
import org.junit.Test

/**
 * Карточка кешбэка на дашборде: без групп показывает подсказку, с группами —
 * перечисляет категории, начиная с самой выгодной.
 */
class CashbackCardTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun shows_hint_when_there_is_no_cashback() {
        rule.setContent {
            MarleTheme {
                CashbackCard(groups = emptyList(), onOpen = {})
            }
        }

        rule.onNodeWithText(context.getString(R.string.cashback_widget_empty))
            .assertIsDisplayed()
    }

    @Test
    fun lists_categories_starting_with_the_best_one() {
        val groceries = group("Продукты", 3.0)
        val fuel = group("АЗС", 10.0)

        rule.setContent {
            MarleTheme {
                CashbackCard(groups = listOf(groceries, fuel), onOpen = {})
            }
        }

        rule.onNodeWithText("АЗС, Продукты").assertIsDisplayed()
    }

    private fun group(name: String, percent: Double): CashbackGroup = CashbackGroup(
        category = CashbackCategory(
            id = 1,
            name = name,
            isCustom = true
        ),
        banks = listOf(
            BankPercent(
                bank = Bank(id = 1, name = "Банк", presetKey = ""),
                percent = percent
            )
        )
    )
}
