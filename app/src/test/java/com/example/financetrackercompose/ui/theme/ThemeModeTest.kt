package com.example.financetrackercompose.ui.theme

import io.kotest.matchers.shouldBe
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `SYSTEM follows system setting`() {
        ThemeMode.SYSTEM.isDark(followSystem = true) shouldBe true
        ThemeMode.SYSTEM.isDark(followSystem = false) shouldBe false
    }

    @Test
    fun `LIGHT is always light`() {
        ThemeMode.LIGHT.isDark(followSystem = true) shouldBe false
        ThemeMode.LIGHT.isDark(followSystem = false) shouldBe false
    }

    @Test
    fun `DARK is always dark`() {
        ThemeMode.DARK.isDark(followSystem = true) shouldBe true
        ThemeMode.DARK.isDark(followSystem = false) shouldBe true
    }
}
