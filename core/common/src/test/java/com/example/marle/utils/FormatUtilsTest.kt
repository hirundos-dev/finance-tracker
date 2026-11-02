package com.example.marle.utils

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.Locale
import com.example.marle.core.common.Currency
import com.example.marle.core.common.formatMoney
import com.example.marle.core.common.formatMoneyEdit
import com.example.marle.core.common.formatAmountEdit
import com.example.marle.core.common.parseAmountEdit
import com.example.marle.core.common.parseMoneyEdit

private val ru = Locale.forLanguageTag("ru-RU")
private val en = Locale.US

class FormatUtilsTest {

    @Test
    fun `formatMoney default without sign`() {
        formatMoney(123_450L, locale = ru) shouldBe "1\u00A0234,5 ₽"
    }

    @Test
    fun `formatMoney zero`() {
        formatMoney(0L, locale = ru) shouldBe "0 ₽"
    }

    @Test
    fun `formatMoney negative without sign`() {
        formatMoney(-50_000L, locale = ru) shouldBe "500 ₽"
    }

    @Test
    fun `formatMoney positive with sign`() {
        formatMoney(100_000L, showSign = true, locale = ru) shouldBe "+1\u00A0000 ₽"
    }

    @Test
    fun `formatMoney negative with sign`() {
        formatMoney(-100_000L, showSign = true, locale = ru) shouldBe "-1\u00A0000 ₽"
    }

    @Test
    fun `formatMoney zero with sign`() {
        formatMoney(0L, showSign = true, locale = ru) shouldBe "0 ₽"
    }

    @Test
    fun `formatMoney prefix currency`() {
        formatMoney(10_000L, currency = Currency.USD, locale = ru) shouldBe "$100"
    }

    @Test
    fun `formatMoney prefix currency with sign`() {
        formatMoney(100_000L, showSign = true, currency = Currency.EUR, locale = ru) shouldBe "+€1\u00A0000"
        formatMoney(-100_000L, showSign = true, currency = Currency.USD, locale = ru) shouldBe "-$1\u00A0000"
    }

    @Test
    fun `formatMoney suffix currency keeps space`() {
        formatMoney(10_000L, currency = Currency.KZT, locale = ru) shouldBe "100 ₸"
    }

    @Test
    fun `formatMoney uses english grouping for en locale`() {
        formatMoney(123_450L, locale = en) shouldBe "1,234.5 ₽"
    }

    @Test
    fun `formatMoney follows the default locale`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(en)
            formatMoney(123_450L) shouldBe "1,234.5 ₽"
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `formatMoneyEdit formats with spaces`() {
        formatMoneyEdit(123_450L, locale = ru) shouldBe "1\u00A0234,5"
    }

    @Test
    fun `formatMoneyEdit keeps kopecks`() {
        formatMoneyEdit(123_456L, locale = ru) shouldBe "1\u00A0234,56"
    }

    @Test
    fun `formatMoneyEdit zero`() {
        formatMoneyEdit(0L, locale = ru) shouldBe "0"
    }

    @Test
    fun `formatMoneyEdit english`() {
        formatMoneyEdit(123_450L, locale = en) shouldBe "1,234.5"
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
    fun `parseMoneyEdit normal input`() {
        parseMoneyEdit("1234.5") shouldBe 123_450L
    }

    @Test
    fun `parseMoneyEdit with spaces`() {
        parseMoneyEdit("1 234,56") shouldBe 123_456L
    }

    @Test
    fun `parseMoneyEdit with NBSP`() {
        parseMoneyEdit("1\u00A0234,56") shouldBe 123_456L
    }

    @Test
    fun `parseMoneyEdit english grouping with dot decimal`() {
        parseMoneyEdit("1,234.56") shouldBe 123_456L
    }

    @Test
    fun `parseMoneyEdit european grouping with comma decimal`() {
        parseMoneyEdit("1.234,56") shouldBe 123_456L
    }

    @Test
    fun `parseMoneyEdit rounds half up`() {
        parseMoneyEdit("2,675") shouldBe 268L
    }

    @Test
    fun `parseMoneyEdit rounds small value to zero`() {
        parseMoneyEdit("0,004") shouldBe 0L
    }

    @Test
    fun `parseMoneyEdit negative`() {
        parseMoneyEdit("-500") shouldBe -50_000L
    }

    @Test
    fun `parseMoneyEdit empty string`() {
        parseMoneyEdit("") shouldBe null
    }

    @Test
    fun `parseMoneyEdit non-numeric`() {
        parseMoneyEdit("abc") shouldBe null
    }

    @Test
    fun `parseMoneyEdit lone separator`() {
        parseMoneyEdit(".") shouldBe null
        parseMoneyEdit(",") shouldBe null
    }

    @Test
    fun `parseMoneyEdit overflow`() {
        parseMoneyEdit("999999999999999999") shouldBe null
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