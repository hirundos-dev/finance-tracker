package com.example.marle.feature.transactions

import com.example.marle.core.ui.components.SearchBounds
import io.kotest.matchers.shouldBe
import org.junit.Test

/**
 * Правило снятия фокуса по тапу на экране «История».
 *
 * Фокус снимается везде, кроме самого поля поиска: тап по полю и по крестику
 * очистки оставляют фокус, чтобы можно было продолжить печатать.
 *
 * Проверка идёт по геометрии, а не по факту фокуса: у поля рядом крестик очистки,
 * и «поле в фокусе» как признак исключало бы вообще любой тап, пока фокус не снят.
 */
class HistoryFocusDismissTest {

    @Test
    fun tap_outside_search_field_clears_focus() {
        shouldClearFocusOnTap(
            dragged = false,
            searchBounds = BOUNDS,
            tapX = 600f,
            tapY = 400f
        ) shouldBe true
    }

    @Test
    fun tap_on_text_area_of_search_field_keeps_focus() {
        shouldClearFocusOnTap(dragged = false, searchBounds = BOUNDS, tapX = 100f, tapY = 50f) shouldBe false
    }

    @Test
    fun tap_on_clear_button_keeps_focus() {
        // крестик лежит справа внутри контейнера поля, но правее текстовой области —
        // именно этот случай ломал отсечение по координатам текстовой области
        shouldClearFocusOnTap(dragged = false, searchBounds = BOUNDS, tapX = 280f, tapY = 50f) shouldBe false
    }

    @Test
    fun tap_on_field_edge_counts_as_inside() {
        // пиксель на кромке ещё принадлежит полю
        shouldClearFocusOnTap(dragged = false, searchBounds = BOUNDS, tapX = 10f, tapY = 20f) shouldBe false
        shouldClearFocusOnTap(dragged = false, searchBounds = BOUNDS, tapX = 300f, tapY = 100f) shouldBe false
    }

    @Test
    fun dragging_never_clears_focus() {
        // иначе скролл списка и жест дергания отправляли бы клавиатуру при движении
        shouldClearFocusOnTap(dragged = true, searchBounds = BOUNDS, tapX = 600f, tapY = 400f) shouldBe false
    }

    @Test
    fun unknown_bounds_clears_focus_anywhere() {
        // поле ещё не измерено — исключать нечего
        shouldClearFocusOnTap(dragged = false, searchBounds = null, tapX = 100f, tapY = 50f) shouldBe true
    }

    private companion object {
        val BOUNDS = SearchBounds(left = 10f, top = 20f, right = 300f, bottom = 100f)
    }
}