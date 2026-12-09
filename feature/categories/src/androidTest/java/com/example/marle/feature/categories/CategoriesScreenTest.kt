package com.example.marle.feature.categories

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.data.Category
import com.example.marle.data.TransactionType
import org.junit.Rule
import org.junit.Test

/**
 * Список категорий: экран различает три состояния — ещё грузим, пусто, есть данные.
 * Проверяется именно различимость: при `null` блока данных нет, при пустом списке
 * показывается заглушка, иначе — строки категорий.
 */
class CategoriesScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val addButton: String = context.getString(R.string.category_add_button)

    @Test
    fun lists_expense_and_income_categories() {
        rule.setContent {
            MarleTheme {
                CategoriesScreenContent(
                    navController = rememberNavController(),
                    expenseCategories = listOf(category(1, "Продукты", TransactionType.EXPENSE)),
                    incomeCategories = listOf(category(2, "Зарплата", TransactionType.INCOME))
                )
            }
        }

        rule.onNodeWithText("Продукты").assertIsDisplayed()
        rule.onNodeWithText("Зарплата").assertIsDisplayed()
        rule.onNodeWithText(addButton).assertIsDisplayed()
    }

    @Test
    fun shows_empty_state_when_there_are_no_categories() {
        rule.setContent {
            MarleTheme {
                CategoriesScreenContent(
                    navController = rememberNavController(),
                    expenseCategories = emptyList(),
                    incomeCategories = emptyList()
                )
            }
        }

        rule.onNodeWithText(context.getString(R.string.category_no_categories))
            .assertIsDisplayed()
        // Кнопка добавления остаётся: из пустого состояния должен быть выход.
        rule.onNodeWithText(addButton).assertIsDisplayed()
    }

    @Test
    fun waits_for_data_before_showing_rows() {
        rule.setContent {
            MarleTheme {
                CategoriesScreenContent(
                    navController = rememberNavController(),
                    expenseCategories = null,
                    incomeCategories = null
                )
            }
        }

        rule.onNodeWithText("Продукты").assertDoesNotExist()
        // Заглушка «нет категорий» — про пустой список, а не про загрузку.
        rule.onNodeWithText(context.getString(R.string.category_no_categories))
            .assertDoesNotExist()
        rule.onNodeWithText(addButton).assertIsDisplayed()
    }

    private fun category(id: Long, name: String, type: TransactionType) = Category(
        id = id,
        name = name,
        keywords = "",
        type = type,
        isDefault = false,
        iconName = "",
        colorIndex = 0
    )
}
