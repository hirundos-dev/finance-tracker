package com.example.marle.core.presentation

import com.example.marle.data.CategoryTotalWithCount
import com.example.marle.data.MonthCategoryDto
import com.example.marle.data.MonthTotalDto
import com.example.marle.data.TransactionType
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test

class DashboardMonthAggregatorTest {

    @Test
    fun `empty totals and categories returns empty list`() {
        buildMonthSummaries(emptyList(), emptyList()).shouldBeEmpty()
    }

    @Test
    fun `single month with income and expense`() {
        val totals = listOf(
            MonthTotalDto(year = 2026, month = 3, type = TransactionType.INCOME, totalMinor = 10_000_000L),
            MonthTotalDto(year = 2026, month = 3, type = TransactionType.EXPENSE, totalMinor = 4_500_000L)
        )
        val categories = listOf(
            MonthCategoryDto(year = 2026, month = 3, type = TransactionType.EXPENSE, category = "Еда", totalAmountMinor = 3_000_000L, count = 10),
            MonthCategoryDto(year = 2026, month = 3, type = TransactionType.EXPENSE, category = "Транспорт", totalAmountMinor = 1_500_000L, count = 5),
            MonthCategoryDto(year = 2026, month = 3, type = TransactionType.INCOME, category = "Зарплата", totalAmountMinor = 10_000_000L, count = 1)
        )

        val result = buildMonthSummaries(totals, categories)

        result shouldHaveSize 1
        val ms = result.first()
        ms.year shouldBe 2026
        ms.month shouldBe 2
        ms.incomeMinor shouldBe 10_000_000L
        ms.expenseMinor shouldBe 4_500_000L
        ms.expenseCategories shouldHaveSize 2
        ms.expenseCategories[0] shouldBe CategoryTotalWithCount("Еда", 3_000_000L, 10)
        ms.incomeCategories shouldHaveSize 1
        ms.incomeCategories[0] shouldBe CategoryTotalWithCount("Зарплата", 10_000_000L, 1)
    }

    @Test
    fun `multiple months sorted chronologically`() {
        val totals = listOf(
            MonthTotalDto(year = 2025, month = 12, type = TransactionType.EXPENSE, totalMinor = 2_000_000L),
            MonthTotalDto(year = 2026, month = 1, type = TransactionType.EXPENSE, totalMinor = 1_000_000L)
        )

        val result = buildMonthSummaries(totals, emptyList())

        result shouldHaveSize 2
        result[0].year shouldBe 2025
        result[1].year shouldBe 2026
    }
}
