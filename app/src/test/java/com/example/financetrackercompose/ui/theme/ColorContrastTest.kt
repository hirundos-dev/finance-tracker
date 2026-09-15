package com.example.financetrackercompose.ui.theme

import androidx.compose.ui.graphics.Color
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

class ColorContrastTest {

    // ---- contrastRatio ----

    @Test
    fun `black and white ratio is 21`() {
        (contrastRatio(Color.Black, Color.White) - 21.0f).toDouble().shouldBeGreaterThanOrEqual(-1e-3)
    }

    @Test
    fun `identical colors ratio is 1`() {
        contrastRatio(Color.Red, Color.Red) shouldBe 1.0f
    }

    // ---- compositeOver ----

    @Test
    fun `fully opaque over gives same result`() {
        val c = compositeOver(Color.Red, Color.Blue)
        c.red shouldBe 1.0f
        c.green shouldBe 0.0f
        c.blue shouldBe 0.0f
    }

    @Test
    fun `zero alpha over returns base`() {
        val base = Color(0xFF262626)
        val result = compositeOver(Color(0f, 0f, 0f, 0f), base)
        result.red shouldBe base.red
    }

    // ---- ensureTextContrast: real project pairs ----

    @Test
    fun `Warning30 on dark tag composite gets contrast at least 4_5`() {
        val warning30 = Color(0xFF8A3800)
        val gray10 = Color(0xFF161616)
        val effectiveBg = compositeOver(warning30.copy(alpha = 0.15f), gray10)
        val fixed = ensureTextContrast(warning30, effectiveBg)
        contrastRatio(fixed, effectiveBg).toDouble() shouldBeGreaterThanOrEqual 4.5
    }

    @Test
    fun `Brand40 on Gray15 dark avatar gets contrast at least 4_5`() {
        val brand40 = Color(0xFF8A3FFC)
        val gray15 = Color(0xFF262626)
        val fixed = ensureTextContrast(brand40, gray15)
        contrastRatio(fixed, gray15).toDouble() shouldBeGreaterThanOrEqual 4.5
    }

    @Test
    fun `Brand40 on Gray80 light avatar gets contrast at least 4_5`() {
        val brand40 = Color(0xFF8A3FFC)
        val gray80 = Color(0xFFE0E0E0)
        val fixed = ensureTextContrast(brand40, gray80)
        contrastRatio(fixed, gray80).toDouble() shouldBeGreaterThanOrEqual 4.5
    }

    @Test
    fun `color already sufficient is returned unchanged`() {
        val gray10 = Color(0xFF161616)
        val white = Color.White
        ensureTextContrast(white, gray10) shouldBe white
    }

    @Test
    fun `Warning40 on white tag composite is sufficient`() {
        val warning40 = Color(0xFFBA4E00)
        val white = Color.White
        val effectiveBg = compositeOver(warning40.copy(alpha = 0.15f), white)
        val fixed = ensureTextContrast(warning40, effectiveBg)
        contrastRatio(fixed, effectiveBg).toDouble() shouldBeGreaterThanOrEqual 4.5
    }

    @Test
    fun `ensureTextContrast never returns null`() {
        val bg = Color(0xFF161616)
        ensureTextContrast(Color(0xFF8A3800), bg) shouldNotBe null
    }
}
