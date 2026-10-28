package com.example.marle.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.haptics.LocalHaptics
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.example.marle.core.ui.components.FloatingTabBar
import com.example.marle.core.ui.components.TabItem

/**
 * Переключение вкладки — такой же выбор, как чип или сегмент, поэтому отклик
 * лёгкий ([HapticFeedbackType.KeyboardTap]). Повторный тап по активной вкладке
 * ничего не меняет и отклика не получает.
 */
class FloatingTabBarHapticsTest {

    @get:Rule
    val rule = createComposeRule()

    private class RecordingHapticFeedback : HapticFeedback {
        val performed = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            performed += hapticFeedbackType
        }
    }

    private fun setTabBar(feedback: RecordingHapticFeedback, onSelect: (Int) -> Unit = {}) {
        rule.setContent {
            MarleTheme {
                CompositionLocalProvider(LocalHaptics provides Haptics(feedback)) {
                    FloatingTabBar(
                        items = listOf(
                            TabItem("Обзор", Icons.Rounded.Home),
                            TabItem("Настройки", Icons.Rounded.Settings)
                        ),
                        selectedIndex = 0,
                        onSelect = onSelect,
                        onAddClick = {}
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun switching_tab_gives_light_tap() {
        val feedback = RecordingHapticFeedback()
        var selected = -1
        setTabBar(feedback) { selected = it }

        rule.onNodeWithText("Настройки").performClick()
        rule.waitForIdle()

        assertEquals(listOf(HapticFeedbackType.KeyboardTap), feedback.performed)
        assertEquals(1, selected)
    }

    @Test
    fun tapping_active_tab_gives_no_feedback() {
        val feedback = RecordingHapticFeedback()
        setTabBar(feedback)

        rule.onNodeWithText("Обзор").performClick()
        rule.waitForIdle()

        assertEquals(emptyList<HapticFeedbackType>(), feedback.performed)
    }
}
