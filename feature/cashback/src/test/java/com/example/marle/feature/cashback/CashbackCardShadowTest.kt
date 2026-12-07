package com.example.marle.feature.cashback

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.Test
import java.io.File

private const val PACKAGE = "src/main/java/com/example/marle/feature/cashback"

class CashbackCardShadowTest {

    private fun source(name: String) =
        File("$PACKAGE/$name").readText().replace(Regex("\\s+"), " ")

    @Test
    fun `cashback category card is elevated with figma shadow`() {
        val screen = source("CashbackScreen.kt")

        screen shouldContain ".background(FinanceTheme.colors.backgroundElevated01)"
        screen shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }

    @Test
    fun `cashback category card has no category avatar`() {
        source("CashbackScreen.kt") shouldNotContain "CategoryAvatar"
    }

    @Test
    fun `add cashback wizard card is elevated with figma shadow`() {
        val screen = source("AddCashbackScreen.kt")

        screen shouldContain ".background(FinanceTheme.colors.backgroundElevated01)"
        screen shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }
}
