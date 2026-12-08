package com.example.marle.core.ui.components

import io.kotest.matchers.shouldBe
import org.junit.Test

/**
 * Шторка на всю высоту не должна открываться на якоре `PartiallyExpanded`:
 * иначе нижний [ButtonBar] оказывается за границей экрана (баг 16.3).
 */
class BottomSheetPartialExpansionTest {

    @Test
    fun `full height sheet always skips partial expansion`() {
        sheetSkipsPartialExpansion(skipPartiallyExpanded = false, fillMaxHeight = true) shouldBe true
        sheetSkipsPartialExpansion(skipPartiallyExpanded = true, fillMaxHeight = true) shouldBe true
    }

    @Test
    fun `wrapped content sheet keeps caller choice`() {
        sheetSkipsPartialExpansion(skipPartiallyExpanded = false, fillMaxHeight = false) shouldBe false
        sheetSkipsPartialExpansion(skipPartiallyExpanded = true, fillMaxHeight = false) shouldBe true
    }
}
