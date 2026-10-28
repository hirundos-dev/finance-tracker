package com.example.marle.feature.transactions

import io.kotest.matchers.shouldBe
import org.junit.Test
import com.example.marle.core.ui.components.LoadingBlock

class HistoryRefreshIndicatorTest {

    @Test
    fun shows_indicator_while_populated_list_reloads() {
        shouldShowRefreshIndicator(isRefreshLoading = true, itemCount = 30) shouldBe true
    }

    @Test
    fun hides_indicator_during_initial_load() {
        // пустой список на первой загрузке показывает LoadingBlock, а не дергание
        shouldShowRefreshIndicator(isRefreshLoading = true, itemCount = 0) shouldBe false
    }

    @Test
    fun hides_indicator_when_refresh_is_not_running() {
        shouldShowRefreshIndicator(isRefreshLoading = false, itemCount = 30) shouldBe false
    }

    @Test
    fun hides_indicator_when_list_stayed_empty_after_load() {
        shouldShowRefreshIndicator(isRefreshLoading = false, itemCount = 0) shouldBe false
    }
}
