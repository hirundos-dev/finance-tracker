package com.example.marle.utils

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import com.example.marle.core.common.computeAvailableCard

class AvailableCardCalcTest {

    @Test
    fun `available is income minus expense and per day divides by days left`() {
        val data = computeAvailableCard(income = 2100.0, expense = 630.0, today = LocalDate.of(2026, 9, 10))
        data.available shouldBe 1470.0
        data.daysLeft shouldBe 21
        data.perDay shouldBe 1470.0 / 21
    }

    @Test
    fun `last day of month counts today as the only day left`() {
        val data = computeAvailableCard(income = 500.0, expense = 200.0, today = LocalDate.of(2026, 9, 30))
        data.daysLeft shouldBe 1
        data.perDay shouldBe 300.0
    }

    @Test
    fun `overdraft keeps available and per day negative`() {
        val data = computeAvailableCard(income = 100.0, expense = 300.0, today = LocalDate.of(2026, 9, 10))
        data.available shouldBe -200.0
        data.perDay shouldBe -200.0 / 21
    }

    @Test
    fun `shares split income and expense proportionally`() {
        val data = computeAvailableCard(income = 30.0, expense = 10.0, today = LocalDate.of(2026, 9, 1))
        data.incomeShare shouldBe 0.75f
        data.expenseShare shouldBe 0.25f
    }

    @Test
    fun `zero totals give zero shares and zero available`() {
        val data = computeAvailableCard(income = 0.0, expense = 0.0, today = LocalDate.of(2026, 9, 1))
        data.incomeShare shouldBe 0f
        data.expenseShare shouldBe 0f
        data.available shouldBe 0.0
        data.perDay shouldBe 0.0
    }
}
