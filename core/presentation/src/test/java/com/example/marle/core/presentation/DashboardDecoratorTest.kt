package com.example.marle.core.presentation

import com.example.marle.data.Category
import com.example.marle.data.CategoryExpense
import com.example.marle.data.CategoryTotalWithCount
import com.example.marle.data.TransactionType
import com.example.marle.core.ui.availableColorLongs
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test

class DashboardDecoratorTest {

    private fun category(
        name: String,
        colorIndex: Int = 0,
        iconName: String = "",
        type: TransactionType = TransactionType.EXPENSE
    ) = Category(name = name, type = type, iconName = iconName, colorIndex = colorIndex)

    @Test
    fun `empty summaries produce empty list`() {
        buildMonthData(emptyList(), emptyList()).shouldBeEmpty()
    }

    @Test
    fun `known categories get palette color, icon and negated expense`() {
        val ms = FinanceViewModel.MonthSummary(
            year = 2026,
            month = 2,
            incomeMinor = 10_000_000L,
            expenseMinor = 4_500_000L,
            expenseCategories = listOf(CategoryTotalWithCount("Еда", 3_000_000L, 10)),
            incomeCategories = listOf(CategoryTotalWithCount("Зарплата", 10_000_000L, 1))
        )
        val cats = listOf(
            category("Еда", colorIndex = 2, iconName = "Restaurant"),
            category("Зарплата", colorIndex = 5, iconName = "Work", type = TransactionType.INCOME)
        )

        val result = buildMonthData(listOf(ms), cats)

        result shouldHaveSize 1
        val month = result.first()
        month.year shouldBe 2026
        month.month shouldBe 2
        month.incomeMinor shouldBe 10_000_000L
        month.expenseMinor shouldBe 4_500_000L
        month.categories shouldHaveSize 2

        val food = month.categories.first { it.name == "Еда" }
        food.amountMinor shouldBe -3_000_000L
        food.color shouldBe availableColorLongs[2]
        food.iconName shouldBe "Restaurant"
        food.count shouldBe 10

        val salary = month.categories.first { it.name == "Зарплата" }
        salary.amountMinor shouldBe 10_000_000L
        salary.color shouldBe availableColorLongs[5]
        salary.iconName shouldBe "Work"
        salary.count shouldBe 1
    }

    @Test
    fun `categories sorted by absolute amount descending`() {
        val ms = FinanceViewModel.MonthSummary(
            year = 2026,
            month = 2,
            incomeMinor = 0L,
            expenseMinor = 10_000L,
            expenseCategories = listOf(
                CategoryTotalWithCount("Малый", 1_000L, 1),
                CategoryTotalWithCount("Большой", 10_000L, 1),
                CategoryTotalWithCount("Средний", 5_000L, 1)
            ),
            incomeCategories = emptyList()
        )

        val result = buildMonthData(listOf(ms), emptyList())

        result.first().categories.map { it.name } shouldBe listOf("Большой", "Средний", "Малый")
    }

    @Test
    fun `orphan category gets unresolved color sentinel`() {
        val ms = FinanceViewModel.MonthSummary(
            year = 2026,
            month = 2,
            incomeMinor = 0L,
            expenseMinor = 10_000L,
            expenseCategories = listOf(CategoryTotalWithCount("Удалена", 10_000L, 2)),
            incomeCategories = emptyList()
        )

        val result = buildMonthData(listOf(ms), emptyList())

        val orphan = result.first().categories.first()
        orphan.color shouldBe CategoryExpense.UNRESOLVED_COLOR
        orphan.iconName shouldBe ""
    }

    @Test
    fun `invalid color index falls back to gray`() {
        val ms = FinanceViewModel.MonthSummary(
            year = 2026,
            month = 2,
            incomeMinor = 0L,
            expenseMinor = 10_000L,
            expenseCategories = listOf(CategoryTotalWithCount("Сломанный", 10_000L, 1)),
            incomeCategories = emptyList()
        )

        val result = buildMonthData(
            listOf(ms),
            listOf(category("Сломанный", colorIndex = availableColorLongs.size + 1))
        )

        result.first().categories.first().color shouldBe 0xFF9E9E9E.toLong()
    }

    @Test
    fun `year summary maps to month -1`() {
        val ys = FinanceViewModel.YearSummary(
            year = 2026,
            incomeMinor = 10_000_000L,
            expenseMinor = 4_500_000L,
            expenseCategories = listOf(CategoryTotalWithCount("Еда", 4_500_000L, 20)),
            incomeCategories = listOf(CategoryTotalWithCount("Зарплата", 10_000_000L, 12))
        )

        val result = buildYearData(listOf(ys), emptyList())

        result shouldHaveSize 1
        val year = result.first()
        year.year shouldBe 2026
        year.month shouldBe -1
        year.incomeMinor shouldBe 10_000_000L
        year.expenseMinor shouldBe 4_500_000L
        year.categories.map { it.name } shouldContainExactlyInAnyOrder setOf("Еда", "Зарплата")
        year.categories.first { it.name == "Еда" }.amountMinor shouldBe -4_500_000L
        year.categories.first { it.name == "Зарплата" }.amountMinor shouldBe 10_000_000L
    }

    @Test
    fun `buildYearData with empty summaries returns empty list`() {
        buildYearData(emptyList(), emptyList()).shouldBeEmpty()
    }
}
