package com.example.marle.core.designsystem.theme

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.Test
import java.io.File

private const val THEME_SOURCE =
    "src/main/java/com/example/marle/core/designsystem/theme/Theme.kt"

class FigmaShadowStyleTest {

    private fun source() = File(THEME_SOURCE).readText().replace(Regex("\\s+"), " ")

    @Test
    fun `figma shadow styles mirror light effect styles`() {
        val theme = source()

        theme shouldContain "SHADOW_1(32.dp, 8.dp, 0.05f)"
        theme shouldContain "SHADOW_2(40.dp, 8.dp, 0.10f)"
        theme shouldContain "SHADOW_3(50.dp, 8.dp, 0.15f)"
    }

    @Test
    fun `figma shadow is applied by named style`() {
        val theme = source()

        theme shouldContain "enum class FigmaShadowStyle( val radius: Dp, val offsetY: Dp, val alpha: Float"
        theme shouldContain "style: FigmaShadowStyle"
        theme shouldNotContain "radius = 32.dp"
    }
}
