package com.example.marle.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.clearFocusOnOutsideTap
import org.junit.Rule
import org.junit.Test

/**
 * Единое поведение текстовых полей: тап по пустому месту экрана снимает фокус,
 * а тап по самому полю — нет. Модификатор вешается на корневой контейнер экрана.
 */
class ClearFocusOnOutsideTapTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun tap_outside_text_field_clears_focus() {
        setField()

        val field = rule.onNodeWithContentDescription(LABEL)
        field.performClick()
        field.assertIsFocused()

        rule.onRoot().performTouchInput { click(Offset(300f, 300f)) }

        field.assertIsNotFocused()
    }

    @Test
    fun tap_on_text_field_keeps_focus() {
        setField()

        val field = rule.onNodeWithContentDescription(LABEL)
        field.performTextInput("1")
        field.assertIsFocused()

        field.performClick()

        field.assertIsFocused()
    }

    private fun setField() {
        rule.setContent {
            MarleTheme {
                var value by remember { mutableStateOf("") }
                Box(modifier = Modifier.fillMaxSize().clearFocusOnOutsideTap()) {
                    AppTextField(value = value, onValueChange = { value = it }, label = LABEL)
                }
            }
        }
    }

    private companion object {
        const val LABEL = "Сумма"
    }
}
