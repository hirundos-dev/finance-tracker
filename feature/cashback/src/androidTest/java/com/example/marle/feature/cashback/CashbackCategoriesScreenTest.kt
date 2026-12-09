package com.example.marle.feature.cashback

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.data.CashbackCategory
import org.junit.Rule
import org.junit.Test
import com.example.marle.core.ui.R as CoreUiR

/**
 * Справочник категорий кешбэка: поиск, пустой результат и удаление только своих.
 */
class CashbackCategoriesScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val searchPlaceholder = context.getString(R.string.cashback_categories_search_placeholder)
    private val emptyTitle = context.getString(R.string.cashback_categories_empty_title)
    private val deleteDescription = context.getString(CoreUiR.string.delete)

    @Test
    fun filters_categories_by_query() {
        show(customCategory(1, "Продукты"), customCategory(2, "Аптеки"))

        rule.onNodeWithContentDescription(searchPlaceholder).performTextInput("аптек")
        rule.waitForIdle()

        rule.onNodeWithText("Аптеки").assertIsDisplayed()
        rule.onNodeWithText("Продукты").assertDoesNotExist()
    }

    @Test
    fun shows_empty_state_when_nothing_matches() {
        show(customCategory(1, "Продукты"))

        rule.onNodeWithContentDescription(searchPlaceholder).performTextInput("нет такого")
        rule.waitForIdle()

        rule.onNodeWithText(emptyTitle).assertIsDisplayed()
    }

    @Test
    fun delete_is_available_only_for_custom_categories() {
        show(
            customCategory(1, "Моя категория"),
            // Преднастроенная: подпись берётся из ресурсов по `presetKey`, удалять её нельзя.
            CashbackCategory(id = 2, name = "Продукты", presetKey = "groceries", isCustom = false)
        )

        rule.waitForIdle()
        rule.onAllNodesWithContentDescription(deleteDescription).assertCountEquals(1)
    }

    private fun show(vararg categories: CashbackCategory) {
        rule.setContent {
            MarleTheme {
                CashbackCategoriesScreenContent(
                    categories = categories.toList(),
                    navController = rememberNavController(),
                    onDelete = {}
                )
            }
        }
    }

    private fun customCategory(id: Long, name: String) =
        CashbackCategory(id = id, name = name, isCustom = true)
}
