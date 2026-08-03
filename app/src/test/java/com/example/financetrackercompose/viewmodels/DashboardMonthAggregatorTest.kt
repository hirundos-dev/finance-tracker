package com.example.financetrackercompose.viewmodels

import com.example.financetrackercompose.data.CategoryTotalWithCount
import com.example.financetrackercompose.data.MonthCategoryDto
import com.example.financetrackercompose.data.MonthTotalDto
import com.example.financetrackercompose.data.TransactionType
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.doubles.shouldBeExactly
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
            MonthTotalDto(year = 2026, month = 3, type = TransactionType.INCOME, total = 100_000.0),
            MonthTotalDto(year = 2026, month = 3, type = TransactionType.EXPENSE, total = 45_000.0)
        )
        val categories = listOf(
            MonthCategoryDto(year = 2026, month = 3, type = TransactionType.EXPENSE, category = "Еда", totalAmount = 30_000.0, count = 10),
            MonthCategoryDto(year = 2026, month = 3, type = TransactionType.EXPENSE, category = "Транспорт", totalAmount = 15_000.0, count = 5),
            MonthCategoryDto(year = 2026, month = 3, type = TransactionType.INCOME, category = "Зарплата", totalAmount = 100_000.0, count = 1)
        )

        val result = buildMonthSummaries(totals, categories)

        result shouldHaveSize 1
        val ms = result.first()
        ms.label shouldBe "Март"
        ms.year shouldBe 2026
        ms.month shouldBe 2
        ms.income shouldBeExactly 100_000.0
        ms.expense shouldBeExactly 45_000.0
        ms.expenseCategories shouldHaveSize 2
        ms.expenseCategories[0] shouldBe CategoryTotalWithCount("Еда", 30_000.0, 10)
        ms.incomeCategories shouldHaveSize 1
        ms.incomeCategories[0] shouldBe CategoryTotalWithCount("Зарплата", 100_000.0, 1)
    }

    @Test
    fun `multiple months sorted chronologically`() {
        val totals = listOf(
            MonthTotalDto(year = 2025, month = 12, type = TransactionType.EXPENSE, total = 20_000.0),
            MonthTotalDto(year = 2026, month = 1, type = TransactionType.EXPENSE, total = 10_000.0)
        )

        val result = buildMonthSummaries(totals, emptyList())

        result shouldHaveSize 2
        result[0].label shouldBe "Декабрь"
        result[0].year shouldBe 2025
        result[1].label shouldBe "Январь"
        result[1].year shouldBe 2026
    }
}
