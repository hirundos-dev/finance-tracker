package com.example.marle.core.ui.components

import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val COMPONENTS = "src/main/java/com/example/marle/core/ui/components"

class CardShadowTest {

    private fun source(name: String) =
        File("$COMPONENTS/$name").readText().replace(Regex("\\s+"), " ")

    @Test
    fun `settings group card is elevated with figma shadow`() {
        val card = source("SettingsGroupCard.kt")

        card shouldContain "containerColor = FinanceTheme.colors.backgroundElevated01"
        card shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }

    @Test
    fun `visual picker section is elevated with figma shadow`() {
        val picker = source("VisualPicker.kt")

        picker shouldContain ".background(FinanceTheme.colors.backgroundElevated01)"
        picker shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }

    @Test
    fun `universal cell is elevated so rows do not paint grey inside white cards`() {
        val cell = source("UniversalCell.kt")

        cell shouldContain "containerColor = FinanceTheme.colors.backgroundElevated01"
    }
}
