package com.example.marle.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import io.kotest.matchers.shouldBe
import org.junit.Test

class LightThemeBackgroundTest {

    @Test
    fun `light theme screen background matches figma F5F5F5`() {
        LightTheme.backgroundSurface02 shouldBe Color(0xFFF5F5F5)
    }
}
