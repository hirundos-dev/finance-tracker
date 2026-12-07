package com.example.marle.feature.backup

import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

private const val SCREEN_SOURCE =
    "src/main/java/com/example/marle/feature/backup/BackupScreen.kt"

class BackupCardShadowTest {

    @Test
    fun `backup card is elevated with figma shadow`() {
        val screen = File(SCREEN_SOURCE).readText().replace(Regex("\\s+"), " ")

        screen shouldContain "containerColor = FinanceTheme.colors.backgroundElevated01"
        screen shouldContain ".figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)"
    }
}
