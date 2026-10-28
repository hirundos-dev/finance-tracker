package com.example.marle.utils

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.Locale
import com.example.marle.core.common.Currency
import com.example.marle.core.common.formatMoney
import com.example.marle.core.common.formatAmountEdit
import com.example.marle.core.common.parseAmountEdit

private val ru = Locale.forLanguageTag("ru-RU")
private val en = Locale.US

class FormatUtilsTest {

    @Test
    fun `formatMoney default without sign`() {
        formatMoney(1234.5, locale = ru) shouldBe "1\u00A0234,5 ₽"
    }

    @Test
    fun `formatMoney zero`() {
        formatMoney(0.0, locale = ru) shouldBe "0 ₽"
    }

    @Test
    fun `formatMoney negative without sign`() {
        formatMoney(-500.0, locale = ru) shouldBe "500 ₽"
    }

    @Test
    fun `formatMoney positive with sign`() {
        formatMoney(1000.0, showSign = true, locale = ru) shouldBe "+1\u00A0000 ₽"
    }

    @Test
    fun `formatMoney negative with sign`() {
        formatMoney(-1000.0, showSign = true, locale = ru) shouldBe "-1\u00A0000 ₽"
    }

    @Test
    fun `formatMoney zero with sign`() {
        formatMoney(0.0, showSign = true, locale = ru) shouldBe "0 ₽"
    }

    @Test
    fun `formatMoney prefix currency`() {
        formatMoney(100.0, currency = Currency.USD, locale = ru) shouldBe "$100"
    }

    @Test
    fun `formatMoney prefix currency with sign`() {
        formatMoney(1000.0, showSign = true, currency = Currency.EUR, locale = ru) shouldBe "+€1\u00A0000"
        formatMoney(-1000.0, showSign = true, currency = Currency.USD, locale = ru) shouldBe "-$1\u00A0000"
    }

    @Test
    fun `formatMoney suffix currency keeps space`() {
        formatMoney(100.0, currency = Currency.KZT, locale = ru) shouldBe "100 ₸"
    }

    @Test
    fun `formatMoney uses english grouping for en locale`() {
        formatMoney(1234.5, locale = en) shouldBe "1,234.5 ₽"
    }

    @Test
    fun `formatMoney follows the default locale`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(en)
            formatMoney(1234.5) shouldBe "1,234.5 ₽"
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `formatAmountEdit formats with spaces`() {
        formatAmountEdit(1234.5, locale = ru) shouldBe "1\u00A0234,5"
    }

    @Test
    fun `formatAmountEdit zero`() {
        formatAmountEdit(0.0, locale = ru) shouldBe "0"
    }

    @Test
    fun `formatAmountEdit english`() {
        formatAmountEdit(1234.5, locale = en) shouldBe "1,234.5"
    }

    @Test
    fun `parseAmountEdit normal input`() {
        parseAmountEdit("1234.5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit with spaces`() {
        parseAmountEdit("1 234,5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit with NBSP`() {
        parseAmountEdit("1\u00A0234,5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit english grouping with dot decimal`() {
        parseAmountEdit("1,234.56") shouldBe 1234.56
    }

    @Test
    fun `parseAmountEdit european grouping with comma decimal`() {
        parseAmountEdit("1.234,56") shouldBe 1234.56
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
    fun `parseAmountEdit lone separator`() {
        parseAmountEdit(".") shouldBe null
        parseAmountEdit(",") shouldBe null
    }
}