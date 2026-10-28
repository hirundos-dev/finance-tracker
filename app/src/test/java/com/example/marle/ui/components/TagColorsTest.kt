package com.example.marle.ui.components

import androidx.compose.ui.graphics.Color
import io.kotest.matchers.shouldBe
import org.junit.Test
import com.example.marle.core.ui.components.resolveTagColors
import com.example.marle.core.ui.components.TagStyle
import com.example.marle.core.ui.components.TagThemeColors

class TagColorsTest {

    private val theme = TagThemeColors(
        default = Color(0xFF3A3A3A),
        soft = Color(0xFFE9E9E9),
        onDefault = Color(0xFFFFFFFF)
    )

    @Test
    fun `no accent uses soft container and default label`() {
        val r = resolveTagColors(TagStyle.NO_ACCENT, Color.Magenta, theme)
        r.containerColor shouldBe theme.soft
        r.labelColor shouldBe theme.default
    }

    @Test
    fun `accent uses default container and on-default label`() {
        val r = resolveTagColors(TagStyle.ACCENT, Color.Magenta, theme)
        r.containerColor shouldBe theme.default
        r.labelColor shouldBe theme.onDefault
    }

    @Test
    fun `custom uses provided color for label and translucent container`() {
        val custom = Color(0xFF00642E)
        val r = resolveTagColors(TagStyle.CUSTOM, custom, theme)
        r.labelColor shouldBe custom
        r.containerColor.alpha shouldBe (0.15f * 255f + 0.5f).toInt() / 255f
        r.containerColor.red shouldBe custom.red
        r.containerColor.green shouldBe custom.green
        r.containerColor.blue shouldBe custom.blue
    }

    @Test
    fun `resolver respects the palette it is given`() {
        val neutral = TagThemeColors(
            default = Color(0xFF4A4A4A),
            soft = Color(0xFFE9E9E9),
            onDefault = Color(0xFFFFFFFF)
        )
        val r = resolveTagColors(TagStyle.NO_ACCENT, Color.Magenta, neutral)
        r.containerColor shouldBe neutral.soft
        r.labelColor shouldBe neutral.default
    }
}