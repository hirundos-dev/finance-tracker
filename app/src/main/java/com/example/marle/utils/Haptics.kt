package com.example.marle.utils

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Слой тактильной обратной связи.
 *
 * Осознанно построен на [HapticFeedback], а не на `Vibrator`: `performHapticFeedback`
 * уважает системную настройку вибрации, тогда как `Vibrator.vibrate(effect)` её
 * обходит. Поэтому в [VibrationController] базо тикает даже при выключенных
 * вибрациях в системе.
 *
 * [LocalHaptics] по умолчанию — no-op, чтобы `@Preview` и инструментальные тесты
 * работали без провайдера.
 */
class Haptics(private val feedback: HapticFeedback) {

    /** Лёгкий отклик на выбор: чип, тумблер, сегмент, чекбокс, радио. */
    fun select() {
        feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    /** Фиксация действия: подтверждение в модалке, сохранение. */
    fun confirm() {
        feedback.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    /** Отказ: ошибка валидации. */
    fun error() {
        feedback.performHapticFeedback(HapticFeedbackType.Reject)
    }

    companion object {
        val NoOp: Haptics = Haptics(
            object : HapticFeedback {
                override fun performHapticFeedback(type: HapticFeedbackType) = Unit
            }
        )
    }
}

val LocalHaptics = staticCompositionLocalOf { Haptics.NoOp }