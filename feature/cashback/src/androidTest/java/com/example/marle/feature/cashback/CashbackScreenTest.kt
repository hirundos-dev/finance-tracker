package com.example.marle.feature.cashback

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.utils.BankPercent
import com.example.marle.utils.CashbackGroup
import com.example.marle.utils.formatPercent
import org.junit.Rule
import org.junit.Test

/**
 * Список кешбэка: пустое состояние, ожидание данных и порядок карточек.
 *
 * Экран проверяется через [CashbackGroupList] — он принимает готовые группы,
 * поэтому ViewModel и навигация в тесте не нужны.
 */
class CashbackScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val emptyTitle = context.getString(R.string.cashback_empty_title)

    @Test
    fun shows_empty_state_when_there_are_no_categories() {
        rule.setContent {
            MarleTheme { CashbackGroupList(groups = emptyList(), onAdd = {}) }
        }

        rule.waitForIdle()
        rule.onNodeWithText(emptyTitle).assertIsDisplayed()
    }

    @Test
    fun waits_for_data_before_showing_empty_state() {
        rule.setContent {
            MarleTheme { CashbackGroupList(groups = null, onAdd = {}) }
        }

        rule.waitForIdle()
        // null — это загрузка, а не «ничего не настроено»: заглушка не должна мигать.
        rule.onNodeWithText(emptyTitle).assertDoesNotExist()
    }

    @Test
    fun shows_category_label_with_its_percent() {
        rule.setContent {
            MarleTheme {
                CashbackGroupList(
                    groups = listOf(group("Продукты", percent = 5.0)),
                    onAdd = {}
                )
            }
        }

        rule.waitForIdle()
        rule.onNodeWithText("Продукты").assertIsDisplayed()
        rule.onNodeWithText(formatPercent(5.0)).assertIsDisplayed()
    }

    @Test
    fun most_profitable_category_goes_first() {
        rule.setContent {
            MarleTheme {
                CashbackGroupList(
                    groups = listOf(
                        group("Аптеки", percent = 1.0),
                        group("Продукты", percent = 15.0)
                    ),
                    onAdd = {}
                )
            }
        }

        rule.waitForIdle()
        val profitableTop = rule.onNodeWithText("Продукты").fetchSemanticsNode().boundsInRoot.top
        val cheapTop = rule.onNodeWithText("Аптеки").fetchSemanticsNode().boundsInRoot.top
        // Порядок в списке — часть продукта: самая выгодная категория сверху.
        assert(profitableTop < cheapTop) {
            "Ожидали «Продукты» (15%) выше «Аптек» (1%), а получили $profitableTop и $cheapTop"
        }
    }

    private fun group(name: String, percent: Double) = CashbackGroup(
        category = CashbackCategory(
            id = name.hashCode().toLong(),
            name = name,
            isCustom = true
        ),
        banks = listOf(
            BankPercent(Bank(id = 1, name = "Банк", presetKey = "tbank"), percent)
        )
    )
}
