package com.example.marle.feature.categories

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
import com.example.marle.core.designsystem.theme.MarleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Форма новой категории: единственное правило валидации — непустое имя после
 * `trim()`. Пустое или из одних пробелов имя не должно ни включать кнопку,
 * ни уходить в ViewModel.
 */
class AddCategoryScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val addButton: String = context.getString(R.string.category_add_button)

    private val nameLabel: String = context.getString(R.string.category_name_label)

    @Test
    fun add_button_stays_disabled_while_name_is_blank() {
        rule.setContent {
            MarleTheme {
                AddCategoryScreenContent(
                    navController = rememberNavController(),
                    onAddCategory = { _, _, _, _, _ -> }
                )
            }
        }

        rule.onNodeWithText(addButton).assertIsNotEnabled()

        // Одни пробелы именем не считаются: trims до пустой строки.
        rule.onNodeWithContentDescription(nameLabel).performTextInput("   ")
        rule.onNodeWithText(addButton).assertIsNotEnabled()
    }

    @Test
    fun add_button_enables_once_name_is_typed() {
        rule.setContent {
            MarleTheme {
                AddCategoryScreenContent(
                    navController = rememberNavController(),
                    onAddCategory = { _, _, _, _, _ -> }
                )
            }
        }

        rule.onNodeWithContentDescription(nameLabel).performTextInput("Продукты")

        rule.onNodeWithText(addButton).assertIsEnabled()
    }

    @Test
    fun submitted_name_is_trimmed() {
        var submittedName: String? = null
        var submittedKeywords: String? = null

        rule.setContent {
            MarleTheme {
                AddCategoryScreenContent(
                    navController = rememberNavController(),
                    onAddCategory = { name, keywords, _, _, _ ->
                        submittedName = name
                        submittedKeywords = keywords
                    }
                )
            }
        }

        rule.onNodeWithContentDescription(nameLabel).performTextInput("  Продукты  ")
        rule.onNodeWithText(addButton).performClick()

        assertEquals("Продукты", submittedName)
        assertEquals("", submittedKeywords)
    }
}
