package com.example.marle.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.UniversalBottomSheet
import org.junit.Rule
import org.junit.Test

/**
 * Регрессия 16.3: шторка с `fillMaxHeight = true` должна открываться сразу
 * полностью. На якоре `PartiallyExpanded` видна половина контента, и нижний
 * [ButtonBar] уезжает за границу экрана — кнопку нельзя ни увидеть, ни нажать.
 *
 * Контент намеренно высокий: на телефоне он занимает почти всю высоту шторки,
 * как `DatePicker` в шторке выбора срока.
 */
class BottomSheetFullHeightTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun full_height_sheet_shows_bottom_bar() {
        rule.setContent {
            MarleTheme {
                UniversalBottomSheet(
                    isOpen = true,
                    onDismiss = {},
                    isScrollable = false,
                    fillMaxHeight = true,
                    title = "Срок"
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(TALL_CONTENT_HEIGHT),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Выберите дату")
                        Text("Декабрь 2026")
                    }
                    ButtonBar(
                        primaryButton = { Button(onClick = {}) { Text("Применить") } },
                        secondaryButton = {
                            Button(onClick = {}, variant = ButtonVariant.SECONDARY) { Text("Отмена") }
                        }
                    )
                }
            }
        }

        rule.waitForIdle()

        // До фикса обе кнопки были за нижней границей экрана и assert падал.
        rule.onNodeWithText("Применить").assertIsDisplayed()
        rule.onNodeWithText("Отмена").assertIsDisplayed()
    }

    @Test
    fun wrapped_sheet_still_shows_bottom_bar() {
        rule.setContent {
            MarleTheme {
                UniversalBottomSheet(
                    isOpen = true,
                    onDismiss = {},
                    isScrollable = false,
                    title = "Период"
                ) {
                    Text("Свой выбор остаётся: шторка обжимает контент.")
                    ButtonBar(
                        primaryButton = { Button(onClick = {}) { Text("Применить") } }
                    )
                }
            }
        }

        rule.waitForIdle()

        rule.onNodeWithText("Применить").assertIsDisplayed()
    }

    private companion object {
        /** Выше половины экрана: на половине высоты бар уже не помещается. */
        val TALL_CONTENT_HEIGHT = 420.dp
    }
}
