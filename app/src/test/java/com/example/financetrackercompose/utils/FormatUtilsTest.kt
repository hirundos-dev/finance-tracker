package com.example.financetrackercompose.utils

import io.kotest.matchers.shouldBe
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun `formatMoney default without sign`() {
        formatMoney(1234.5) shouldBe "1\u00A0234,5 ₽"
    }

    @Test
    fun `formatMoney zero`() {
        formatMoney(0.0) shouldBe "0 ₽"
    }

    @Test
    fun `formatMoney negative without sign`() {
        formatMoney(-500.0) shouldBe "500 ₽"
    }

    @Test
    fun `formatMoney positive with sign`() {
        formatMoney(1000.0, showSign = true) shouldBe "+1\u00A0000 ₽"
    }

    @Test
    fun `formatMoney negative with sign`() {
        formatMoney(-1000.0, showSign = true) shouldBe "-1\u00A0000 ₽"
    }

    @Test
    fun `formatMoney zero with sign`() {
        formatMoney(0.0, showSign = true) shouldBe "0 ₽"
    }

    @Test
    fun `formatMoney custom currency`() {
        formatMoney(100.0, currency = "$") shouldBe "100 $"
    }

    @Test
    fun `formatNumber default 2 decimals`() {
        formatNumber(1234.567) shouldBe "1\u00A0234,57"
    }

    @Test
    fun `formatNumber 0 decimals`() {
        formatNumber(1234.5, decimals = 0) shouldBe "1\u00A0234"
    }

    @Test
    fun `formatPercent basic`() {
        formatPercent(50.0) shouldBe "50%"
    }

    @Test
    fun `formatPercent with sign positive`() {
        formatPercent(12.5, showSign = true) shouldBe "+12.5%"
    }

    @Test
    fun `formatPercent with sign negative`() {
        formatPercent(-7.3, showSign = true) shouldBe "-7.3%"
    }

    @Test
    fun `formatPercent zero`() {
        formatPercent(0.0) shouldBe "0%"
    }

    @Test
    fun `formatPercent strips trailing zeros`() {
        formatPercent(10.10) shouldBe "10.1%"
    }

    @Test
    fun `formatAmountEdit formats with spaces`() {
        formatAmountEdit(1234.5) shouldBe "1\u00A0234,5"
    }

    @Test
    fun `formatAmountEdit zero`() {
        formatAmountEdit(0.0) shouldBe "0"
    }

    @Test
    fun `parseAmountEdit normal input`() {
        parseAmountEdit("1234.5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit with spaces`() {
        parseAmountEdit("1\u00A0234,5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit with NBSP`() {
        parseAmountEdit("1\u00A0234,5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit empty string`() {
        parseAmountEdit("") shouldBe null
    }

    @Test
    fun `parseAmountEdit non-numeric`() {
        parseAmountEdit("abc") shouldBe null
    }

    @Test
    fun `formatCount basic`() {
        formatCount(1234) shouldBe "1 234 опер."
    }

    @Test
    fun `formatCount small number`() {
        formatCount(5) shouldBe "5 опер."
    }

    @Test
    fun `formatCount custom unit`() {
        formatCount(100, unit = "транз.") shouldBe "100 транз."
    }
}
