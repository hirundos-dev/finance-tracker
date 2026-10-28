package com.example.marle.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.marle.R
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.haptics.LocalHaptics
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.example.marle.core.ui.R as CoreUiR
import com.example.marle.core.ui.components.ModalCard
import com.example.marle.core.ui.components.PrivacyHintDialog

/**
 * Privacy-hint должен быть нашей ModalCard, а не Material AlertDialog.
 * Проверяем не только тексты и колбэки, но и признак ModalCard — кнопку
 * закрытия, которой у Material-диалога нет.
 */
class PrivacyHintDialogTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun str(@StringRes id: Int): String = context.getString(id)

    private class RecordingHapticFeedback : HapticFeedback {
        val performed = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            performed += hapticFeedbackType
        }
    }

    private fun setDialogWithRecordingHaptics(
        feedback: RecordingHapticFeedback,
        onGotIt: () -> Unit = {},
        onNeverAgain: () -> Unit = {}
    ) {
        rule.setContent {
            MarleTheme {
                CompositionLocalProvider(LocalHaptics provides Haptics(feedback)) {
                    PrivacyHintDialog(onGotIt = onGotIt, onNeverAgain = onNeverAgain)
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun primary_action_vibrates_confirm() {
        val feedback = RecordingHapticFeedback()
        setDialogWithRecordingHaptics(feedback)

        rule.onNodeWithText(str(CoreUiR.string.privacy_hint_got_it)).performClick()
        rule.waitForIdle()

        assertEquals(listOf(HapticFeedbackType.Confirm), feedback.performed)
    }

    @Test
    fun secondary_action_vibrates_confirm() {
        val feedback = RecordingHapticFeedback()
        setDialogWithRecordingHaptics(feedback)

        rule.onNodeWithText(str(CoreUiR.string.privacy_hint_never)).performClick()
        rule.waitForIdle()

        assertEquals(listOf(HapticFeedbackType.Confirm), feedback.performed)
    }

    @Test
    fun shows_title_and_message() {
        rule.setContent {
            MarleTheme {
                PrivacyHintDialog(onGotIt = {}, onNeverAgain = {})
            }
        }
        rule.waitForIdle()

        rule.onNodeWithText(str(CoreUiR.string.privacy_hint_title)).assertIsDisplayed()
        rule.onNodeWithText(str(CoreUiR.string.privacy_hint_message), substring = true).assertIsDisplayed()
    }

    @Test
    fun renders_modalCard_close_button() {
        rule.setContent {
            MarleTheme {
                PrivacyHintDialog(onGotIt = {}, onNeverAgain = {})
            }
        }
        rule.waitForIdle()

        rule.onNode(hasContentDescription(str(CoreUiR.string.close))).assertIsDisplayed()
    }

    @Test
    fun primary_action_invokes_onGotIt() {
        var gotIt = 0
        rule.setContent {
            MarleTheme {
                PrivacyHintDialog(onGotIt = { gotIt++ }, onNeverAgain = {})
            }
        }
        rule.waitForIdle()

        rule.onNodeWithText(str(CoreUiR.string.privacy_hint_got_it)).performClick()
        rule.waitForIdle()

        assertEquals(1, gotIt)
    }

    @Test
    fun secondary_action_invokes_onNeverAgain() {
        var never = 0
        rule.setContent {
            MarleTheme {
                PrivacyHintDialog(onGotIt = {}, onNeverAgain = { never++ })
            }
        }
        rule.waitForIdle()

        rule.onNodeWithText(str(CoreUiR.string.privacy_hint_never)).performClick()
        rule.waitForIdle()

        assertEquals(1, never)
    }

    @Test
    fun close_button_invokes_onGotIt() {
        var gotIt = 0
        rule.setContent {
            MarleTheme {
                PrivacyHintDialog(onGotIt = { gotIt++ }, onNeverAgain = {})
            }
        }
        rule.waitForIdle()

        rule.onNodeWithContentDescription(str(CoreUiR.string.close)).performClick()
        rule.waitForIdle()

        assertEquals(1, gotIt)
    }
}