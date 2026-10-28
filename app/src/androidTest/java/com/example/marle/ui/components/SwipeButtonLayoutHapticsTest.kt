package com.example.marle.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.haptics.LocalHaptics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.example.marle.core.ui.components.SwipeButtonLayoutBase

/**
 * Кнопки свайпа не отданы в дерево доступности (строка отдаёт его через
 * custom-действия), поэтому они не находятся по contentDescription и кликаются
 * по координатам: после свайпа влево под ними открывается нужная область.
 *
 * «Изменить» — выбор (лёгкий отклик), «удалить» — действие (подтверждение).
 */
class SwipeButtonLayoutHapticsTest {

    @get:Rule
    val rule = createComposeRule()

    private class RecordingHapticFeedback : HapticFeedback {
        val performed = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            performed += hapticFeedbackType
        }
    }

    private fun rowMatcher() = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun setRow(feedback: RecordingHapticFeedback, onEdit: () -> Unit = {}, onDelete: () -> Unit = {}) {
        rule.setContent {
            MarleTheme {
                CompositionLocalProvider(LocalHaptics provides Haptics(feedback)) {
                    SwipeButtonLayoutBase(
                        swipeKey = "test",
                        onEdit = onEdit,
                        onDelete = onDelete
                    ) {
                        Box(Modifier.fillMaxWidth().height(48.dp))
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    /** Раскрывает кнопки свайпом влево. */
    private fun openSwipeButtons() {
        rule.onNode(rowMatcher()).performTouchInput { swipeLeft() }
        rule.waitForIdle()
    }

    /** X центра кнопки, считая от правого края строки. */
    private fun buttonCenterX(fromRightDp: Float): Float {
        val root = rule.onRoot().fetchSemanticsNode()
        val density = rule.density
        val widthPx = root.size.width.toFloat()
        return with(density) { widthPx - fromRightDp.dp.toPx() }
    }

    /**
     * Клик по кнопке. Y — центр корня: строка в тесте растянута на всю высоту
     * (`fillMaxHeight` внутри `Box`), поэтому кнопки стоят по центру экрана,
     * а не по центру 48.dp-строки, как в списке.
     */
    private fun clickAt(xDpFromRight: Float) {
        val root = rule.onRoot().fetchSemanticsNode()
        val heightPx = root.size.height.toFloat()
        val x = buttonCenterX(xDpFromRight)
        rule.onRoot().performTouchInput { click(Offset(x, heightPx / 2f)) }
        rule.waitForIdle()
    }

    @Test
    fun edit_button_gives_light_tap() {
        val feedback = RecordingHapticFeedback()
        var edited = false
        setRow(feedback, onEdit = { edited = true })

        openSwipeButtons()
        // «Изменить» — вторая слева кнопка: от правого края это 16 (отступ) + 48
        // (ширина «Удалить») + 8 (зазор) + 24 (половина «Изменить»).
        clickAt(96f)

        assertTrue(edited)
        assertEquals(listOf(HapticFeedbackType.KeyboardTap), feedback.performed)
    }

    @Test
    fun delete_button_gives_confirm() {
        val feedback = RecordingHapticFeedback()
        var deleted = false
        setRow(feedback, onDelete = { deleted = true })

        openSwipeButtons()
        // «Удалить» — крайняя справа: 16 (отступ) + 24 (половина кнопки).
        clickAt(40f)

        assertTrue(deleted)
        assertEquals(listOf(HapticFeedbackType.Confirm), feedback.performed)
    }
}
