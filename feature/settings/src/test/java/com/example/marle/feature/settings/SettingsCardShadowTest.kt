package com.example.marle.feature.settings

import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val PACKAGE = "src/main/java/com/example/marle/feature/settings"

class SettingsCardShadowTest {

    private fun source(name: String) =
        File("$PACKAGE/$name").readText().replace(Regex("\\s+"), " ")

    @Test
    fun `unselected language option is elevated with figma shadow`() {
        val screen = source("LanguageScreen.kt")

        screen shouldContain "else FinanceTheme.colors.backgroundElevated01"
        screen shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }

    @Test
    fun `unselected currency option is elevated with figma shadow`() {
        val screen = source("CurrencyScreen.kt")

        screen shouldContain "else FinanceTheme.colors.backgroundElevated01"
        screen shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }

    @Test
    fun `about card is elevated with figma shadow`() {
        val screen = source("AboutScreen.kt")

        screen shouldContain "containerColor = FinanceTheme.colors.backgroundElevated01"
        screen shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }
}
