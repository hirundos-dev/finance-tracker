package com.example.marle.core.ui.haptics

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import io.kotest.matchers.shouldBe
import org.junit.Test

class HapticsTest {

    private class RecordingHapticFeedback : HapticFeedback {
        val performed = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            performed += hapticFeedbackType
        }
    }

    @Test
    fun `select performs a light selection tick`() {
        val feedback = RecordingHapticFeedback()
        val haptics = Haptics(feedback)

        haptics.select()

        feedback.performed shouldBe listOf(HapticFeedbackType.KeyboardTap)
    }

    @Test
    fun `confirm performs a confirm feedback`() {
        val feedback = RecordingHapticFeedback()
        val haptics = Haptics(feedback)

        haptics.confirm()

        feedback.performed shouldBe listOf(HapticFeedbackType.Confirm)
    }

    @Test
    fun `error performs a reject feedback`() {
        val feedback = RecordingHapticFeedback()
        val haptics = Haptics(feedback)

        haptics.error()

        feedback.performed shouldBe listOf(HapticFeedbackType.Reject)
    }
}
