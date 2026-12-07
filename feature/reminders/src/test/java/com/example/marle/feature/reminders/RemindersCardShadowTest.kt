package com.example.marle.feature.reminders

import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val SCREEN_SOURCE =
    "src/main/java/com/example/marle/feature/reminders/RemindersScreen.kt"

class RemindersCardShadowTest {

    @Test
    fun `reminders card is elevated with figma shadow`() {
        val screen = File(SCREEN_SOURCE).readText().replace(Regex("\\s+"), " ")

        screen shouldContain "color = FinanceTheme.colors.backgroundElevated01"
        screen shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }
}
