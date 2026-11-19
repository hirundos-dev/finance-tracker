package com.example.marle.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.components.AppTextField
import org.junit.Rule
import org.junit.Test

/**
 * Поле занимает только свою плашку 56 dp. Если decorationBox растягивается
 * на доступную высоту, тап «мимо» всё равно попадает в поле и фокус не снимается.
 */
class AppTextFieldBoundsTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun text_field_does_not_stretch_to_parent_height() {
        rule.setContent {
            MarleTheme {
                var value by remember { mutableStateOf("") }
                Box(modifier = Modifier.fillMaxSize()) {
                    AppTextField(value = value, onValueChange = { value = it }, label = "Сумма")
                }
            }
        }

        val bounds = rule.onNodeWithContentDescription("Сумма").fetchSemanticsNode().boundsInRoot
        check(bounds.height < 400f) { "Field is too tall: $bounds" }
    }
}
