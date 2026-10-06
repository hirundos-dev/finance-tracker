package com.example.marle.utils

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
    fun `formatMoney prefix currency`() {
        formatMoney(100.0, currency = Currency.USD) shouldBe "$100"
    }

    @Test
    fun `formatMoney prefix currency with sign`() {
        formatMoney(1000.0, showSign = true, currency = Currency.EUR) shouldBe "+€1\u00A0000"
        formatMoney(-1000.0, showSign = true, currency = Currency.USD) shouldBe "-$1\u00A0000"
    }

    @Test
    fun `formatMoney suffix currency keeps space`() {
        formatMoney(100.0, currency = Currency.KZT) shouldBe "100 ₸"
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
}
