package com.example.marle.utils

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import com.example.marle.core.common.computeAvailableCard

class AvailableCardCalcTest {

    @Test
    fun `available is income minus expense and per day divides by days left`() {
        val data = computeAvailableCard(incomeMinor = 210_000L, expenseMinor = 63_000L, today = LocalDate.of(2026, 9, 10))
        data.availableMinor shouldBe 147_000L
        data.daysLeft shouldBe 21
        data.perDayMinor shouldBe 7_000L
    }

    @Test
    fun `last day of month counts today as the only day left`() {
        val data = computeAvailableCard(incomeMinor = 50_000L, expenseMinor = 20_000L, today = LocalDate.of(2026, 9, 30))
        data.daysLeft shouldBe 1
        data.perDayMinor shouldBe 30_000L
    }

    @Test
    fun `overdraft keeps available and per day negative`() {
        val data = computeAvailableCard(incomeMinor = 10_000L, expenseMinor = 30_000L, today = LocalDate.of(2026, 9, 10))
        data.availableMinor shouldBe -20_000L
        data.perDayMinor shouldBe -952L
    }

    @Test
    fun `per day rounds half up`() {
        val data = computeAvailableCard(incomeMinor = 100L, expenseMinor = 0L, today = LocalDate.of(2026, 9, 10))
        data.perDayMinor shouldBe 5L
    }

    @Test
    fun `shares split income and expense proportionally`() {
        val data = computeAvailableCard(incomeMinor = 3_000L, expenseMinor = 1_000L, today = LocalDate.of(2026, 9, 1))
        data.incomeShare shouldBe 0.75f
        data.expenseShare shouldBe 0.25f
    }

    @Test
    fun `zero totals give zero shares and zero available`() {
        val data = computeAvailableCard(incomeMinor = 0L, expenseMinor = 0L, today = LocalDate.of(2026, 9, 1))
        data.incomeShare shouldBe 0f
        data.expenseShare shouldBe 0f
        data.availableMinor shouldBe 0L
        data.perDayMinor shouldBe 0L
    }
}
