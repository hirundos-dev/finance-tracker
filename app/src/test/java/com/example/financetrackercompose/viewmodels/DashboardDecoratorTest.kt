package com.example.financetrackercompose.viewmodels

import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.CategoryExpense
import com.example.financetrackercompose.data.CategoryTotalWithCount
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.data.availableColorLongs
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.doubles.shouldBeExactly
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
            label = "Март",
            year = 2026,
            month = 2,
            income = 100_000.0,
            expense = 45_000.0,
            expenseCategories = listOf(CategoryTotalWithCount("Еда", 30_000.0, 10)),
            incomeCategories = listOf(CategoryTotalWithCount("Зарплата", 100_000.0, 1))
        )
        val cats = listOf(
            category("Еда", colorIndex = 2, iconName = "Restaurant"),
            category("Зарплата", colorIndex = 5, iconName = "Work", type = TransactionType.INCOME)
        )

        val result = buildMonthData(listOf(ms), cats)

        result shouldHaveSize 1
        val month = result.first()
        month.label shouldBe "Март"
        month.year shouldBe 2026
        month.month shouldBe 2
        month.income shouldBeExactly 100_000.0
        month.expense shouldBeExactly 45_000.0
        month.categories shouldHaveSize 2

        val food = month.categories.first { it.name == "Еда" }
        food.amount shouldBeExactly -30_000.0
        food.color shouldBe availableColorLongs[2]
        food.iconName shouldBe "Restaurant"
        food.count shouldBe 10

        val salary = month.categories.first { it.name == "Зарплата" }
        salary.amount shouldBeExactly 100_000.0
        salary.color shouldBe availableColorLongs[5]
        salary.iconName shouldBe "Work"
        salary.count shouldBe 1
    }

    @Test
    fun `categories sorted by absolute amount descending`() {
        val ms = FinanceViewModel.MonthSummary(
            label = "Март",
            year = 2026,
            month = 2,
            income = 0.0,
            expense = 100.0,
            expenseCategories = listOf(
                CategoryTotalWithCount("Малый", 10.0, 1),
                CategoryTotalWithCount("Большой", 100.0, 1),
                CategoryTotalWithCount("Средний", 50.0, 1)
            ),
            incomeCategories = emptyList()
        )

        val result = buildMonthData(listOf(ms), emptyList())

        result.first().categories.map { it.name } shouldBe listOf("Большой", "Средний", "Малый")
    }

    @Test
    fun `orphan category gets unresolved color sentinel`() {
        val ms = FinanceViewModel.MonthSummary(
            label = "Март",
            year = 2026,
            month = 2,
            income = 0.0,
            expense = 100.0,
            expenseCategories = listOf(CategoryTotalWithCount("Удалена", 100.0, 2)),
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
            label = "Март",
            year = 2026,
            month = 2,
            income = 0.0,
            expense = 100.0,
            expenseCategories = listOf(CategoryTotalWithCount("Сломанный", 100.0, 1)),
            incomeCategories = emptyList()
        )

        val result = buildMonthData(
            listOf(ms),
            listOf(category("Сломанный", colorIndex = availableColorLongs.size + 1))
        )

        result.first().categories.first().color shouldBe 0xFF9E9E9E.toLong()
    }

    @Test
    fun `year summary maps to month -1 with year label`() {
        val ys = FinanceViewModel.YearSummary(
            label = "2026",
            year = 2026,
            income = 100_000.0,
            expense = 45_000.0,
            expenseCategories = listOf(CategoryTotalWithCount("Еда", 45_000.0, 20)),
            incomeCategories = listOf(CategoryTotalWithCount("Зарплата", 100_000.0, 12))
        )

        val result = buildYearData(listOf(ys), emptyList())

        result shouldHaveSize 1
        val year = result.first()
        year.label shouldBe "2026"
        year.year shouldBe 2026
        year.month shouldBe -1
        year.income shouldBeExactly 100_000.0
        year.expense shouldBeExactly 45_000.0
        year.categories.map { it.name } shouldContainExactlyInAnyOrder setOf("Еда", "Зарплата")
        year.categories.first { it.name == "Еда" }.amount shouldBeExactly -45_000.0
        year.categories.first { it.name == "Зарплата" }.amount shouldBeExactly 100_000.0
    }

    @Test
    fun `buildYearData with empty summaries returns empty list`() {
        buildYearData(emptyList(), emptyList()).shouldBeEmpty()
    }
}