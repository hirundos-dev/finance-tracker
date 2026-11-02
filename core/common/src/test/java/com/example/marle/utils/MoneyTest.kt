package com.example.marle.utils

import com.example.marle.core.common.divideRounding
import com.example.marle.core.common.minorToDecimal
import com.example.marle.core.common.toMinorUnits
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.math.BigDecimal

class MoneyTest {

    @Test
    fun `two decimals convert exactly`() {
        1234.56.toMinorUnits() shouldBe 123456L
    }

    @Test
    fun `negative converts`() {
        (-500.0).toMinorUnits() shouldBe -50000L
    }

    @Test
    fun `half up uses decimal representation`() {
        2.675.toMinorUnits() shouldBe 268L
    }

    @Test
    fun `expression result rounds`() {
        33.333333333333336.toMinorUnits() shouldBe 3333L
    }

    @Test
    fun `binary drift does not leak`() {
        (0.1 + 0.2).toMinorUnits() shouldBe 30L
    }

    @Test
    fun `minor to decimal keeps scale`() {
        minorToDecimal(3333L) shouldBe BigDecimal("33.33")
    }

    @Test
    fun `divide rounding half up`() {
        10000L.divideRounding(3) shouldBe 3333L
        100L.divideRounding(3) shouldBe 33L
    }
}
