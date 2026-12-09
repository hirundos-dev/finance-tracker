package com.example.marle.feature.cashback

import android.content.Context
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.data.CashbackCategory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.example.marle.core.ui.R as CoreUiR

/**
 * Форма своей категории кешбэка: сохранение доступно только с именем,
 * в колбэк уходит имя без пробелов по краям.
 */
class CashbackCategoryFormScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val nameLabel = context.getString(R.string.cashback_category_name_hint)
    private val saveText = context.getString(CoreUiR.string.save)

    @Test
    fun save_stays_disabled_while_name_is_blank() {
        show()

        rule.onNodeWithText(saveText).assertIsNotEnabled()
    }

    @Test
    fun save_enables_once_name_is_typed() {
        show()

        rule.onNodeWithContentDescription(nameLabel).performTextInput("Продукты")
        rule.waitForIdle()

        rule.onNodeWithText(saveText).assertIsEnabled()
    }

    @Test
    fun submitted_name_is_trimmed() {
        var saved: CashbackCategory? = null
        show(onSave = { category, _, _ -> saved = category })

        rule.onNodeWithContentDescription(nameLabel).performTextInput("  Продукты  ")
        rule.onNodeWithText(saveText).performClick()
        rule.waitForIdle()

        // Пробелы по краям не должны попадать в БД: `name` участвует в уникальном индексе.
        assertEquals("Продукты", saved?.name)
    }

    private fun show(onSave: (CashbackCategory, android.net.Uri?, Boolean) -> Unit = { _, _, _ -> }) {
        rule.setContent {
            MarleTheme {
                CashbackCategoryFormScreenContent(
                    categoryId = null,
                    category = null,
                    loaded = true,
                    navController = rememberNavController(),
                    onSave = onSave,
                    onDelete = {}
                )
            }
        }
    }
}
