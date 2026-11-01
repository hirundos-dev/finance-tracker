package com.example.marle.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.OnestFont
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Страховка отрисовки строки категорий виджета кешбэка: длинный список имён
 * обязан обрезаться многоточием, а не обрываться молча.
 *
 * Тест повторяет параметры `Text` из `OverviewBetaScreen` (стиль 12sp/16sp,
 * `maxLines = 2`, `TextOverflow.Ellipsis`, ширина карточки 328dp минус паддинги 16dp)
 * и проверяет **пиксели**: строка, которой не хватило двух строк, должна
 * заканчиваться знаком «…».
 */
class CashbackWidgetTextOverflowTest {

    @get:Rule
    val rule = createComposeRule()

    private val style = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )

    private val ink = Color(0xFF5F5E61)
    private val paper = Color.White

    /** Ширина текстовой области карточки: 328dp − 2×16dp паддинга. */
    private val textWidthDp = 296.dp

    private fun renderMutable(initial: String): (String) -> Unit {
        val state = mutableStateOf(initial)
        rule.setContent {
            MarleTheme {
                Box(modifier = Modifier.requiredWidth(textWidthDp).background(paper)) {
                    Text(
                        text = state.value,
                        style = style,
                        color = ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().testTag(TEXT_TAG)
                    )
                }
            }
        }
        rule.waitForIdle()
        return { newText: String ->
            state.value = newText
            rule.waitForIdle()
        }
    }

    /** Отпечаток отрисовки: число строк, правый край чернил и признак «…» в конце. */
    private data class Rendered(val rows: Int, val rightmostInk: Int, val endsWithEllipsis: Boolean)

    private fun inspect(shot: PixelMap, density: Float): Rendered {
        val boxWidth = (textWidthDp.value * density).toInt().coerceAtMost(shot.width)
        fun isInk(x: Int, y: Int): Boolean {
            val p = shot[x, y]
            return p.red < 0.75f && p.green < 0.75f && p.blue < 0.75f
        }

        var rows = 0
        var prevInk = false
        var lastInkRow = -1
        for (y in 0 until shot.height) {
            var inked = false
            for (x in 0 until boxWidth) if (isInk(x, y)) { inked = true; break }
            if (inked) lastInkRow = y
            if (inked && !prevInk) rows++
            prevInk = inked
        }
        if (lastInkRow < 0) return Rendered(0, -1, false)

        var right = -1
        for (y in 0 until shot.height) {
            for (x in boxWidth - 1 downTo 0) if (isInk(x, y)) { if (x > right) right = x; break }
        }

        // Многоточие: три узких пятна чернил, лежащих ТОЛЬКО в нижней трети
        // последней строки. Буквы поднимаются выше — поэтому проверяем обе полосы.
        val linePx = (16 * density).toInt()
        val lineBottom = lastInkRow
        val lineTop = (lastInkRow - linePx + 1).coerceAtLeast(0)
        val upperTop = lineTop
        val upperBottom = lineTop + linePx / 3
        val lowerTop = lineBottom - linePx / 3
        val lowerBottom = lineBottom

        fun columnInk(x: Int, from: Int, to: Int): Boolean {
            for (y in from.coerceAtLeast(0)..to.coerceAtMost(shot.height - 1)) {
                if (isInk(x, y)) return true
            }
            return false
        }

        val lowerCols = (0 until boxWidth).map { columnInk(it, lowerTop, lowerBottom) }
        val upperCols = (0 until boxWidth).map { columnInk(it, upperTop, upperBottom) }

        // Точки многоточия — в самом правом конце строки, и выше базовой линии пусто.
        val blobs = mutableListOf<Pair<Int, Int>>()
        var start = -1
        for (x in 0 until boxWidth) {
            if (lowerCols[x] && start < 0) start = x
            if (!lowerCols[x] && start >= 0) { blobs += start to (x - 1); start = -1 }
        }
        if (start >= 0) blobs += start to (boxWidth - 1)
        val narrowTail = blobs.filter { it.second - it.first in 0..6 }
        val hasThreeDotsAtTail =
            narrowTail.size >= 3 && narrowTail.takeLast(3).none { upperCols[it.first] || upperCols[it.second] }

        return Rendered(rows, right, hasThreeDotsAtTail)
    }

    private fun measure(text: String, set: (String) -> Unit): Rendered {
        set(text)
        val node = rule.onNodeWithTag(TEXT_TAG)
        val shot = node.captureToImage().toPixelMap()
        return inspect(shot, rule.density.density)
    }

    @Test
    fun short_list_fits_without_ellipsis() {
        val set = renderMutable("ЖЖ")
        val r = measure((1..3).joinToString(", ") { "ЖЖ" }, set)
        assertTrue("короткий список должен уложиться в одну строку", r.rows == 1)
        assertTrue("короткому списку многоточие не нужно", !r.endsWithEllipsis)
    }

    @Test
    fun long_list_is_ellipsized_not_silently_cut() {
        val set = renderMutable("ЖЖ")
        val r = measure((1..22).joinToString(", ") { "ЖЖ" }, set)

        assertTrue("текст не отрисован вовсе", r.rightmostInk > 0)
        assertTrue("длинный список обязан занять две строки", r.rows == 2)
        assertTrue(
            "строка категорий обрезана без многоточия (правый край=${r.rightmostInk}, строк=${r.rows})",
            r.endsWithEllipsis
        )
    }

    private companion object {
        const val TEXT_TAG = "cashback_categories_text"
    }
}
