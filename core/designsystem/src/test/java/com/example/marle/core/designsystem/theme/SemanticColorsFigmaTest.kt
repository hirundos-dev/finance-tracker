package com.example.marle.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import io.kotest.matchers.shouldBe
import org.junit.Test

class SemanticColorsFigmaTest {

    @Test
    fun `dark neutral tokens match figma`() {
        DarkTheme.neutralSoft shouldBe Color(0xFF5F5E61)
        DarkTheme.neutralMuted shouldBe Color(0xFF2D2C33)
    }

    @Test
    fun `background none is transparent in both themes`() {
        LightTheme.backgroundNone.alpha shouldBe 0f
        DarkTheme.backgroundNone.alpha shouldBe 0f
    }
}
