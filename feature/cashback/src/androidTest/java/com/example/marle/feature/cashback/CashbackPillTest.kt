package com.example.marle.feature.cashback

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.utils.BankPercent
import com.example.marle.utils.CashbackGroup
import org.junit.Rule
import org.junit.Test

/**
 * Пилюля с несколькими банками появляется, когда у банков одной категории
 * совпал процент. Именно этот путь ронял экран: нахлёст аватаров делался
 * отрицательным `Modifier.padding`, который Compose запрещает.
 */
class CashbackPillTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun category_card_with_two_banks_at_equal_percent_renders() {
        val group = CashbackGroup(
            category = CashbackCategory(id = 1, name = "Категория", presetKey = "groceries"),
            banks = listOf(
                BankPercent(Bank(id = 1, name = "Первый банк", presetKey = "tbank"), 5.0),
                BankPercent(Bank(id = 2, name = "Второй банк", presetKey = "sber"), 5.0)
            )
        )

        rule.setContent {
            MarleTheme {
                CashbackCategoryCard(group = group)
            }
        }

        rule.onRoot().assertIsDisplayed()
    }
}
