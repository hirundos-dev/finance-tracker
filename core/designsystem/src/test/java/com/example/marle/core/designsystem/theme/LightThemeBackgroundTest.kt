package com.example.marle.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import io.kotest.matchers.shouldBe
import org.junit.Test

class LightThemeBackgroundTest {

    @Test
    fun `light theme screen background matches figma FAFAFA`() {
        LightTheme.backgroundSurface02 shouldBe Color(0xFFFAFAFA)
    }
}
