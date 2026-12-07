package com.example.marle.core.common

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class GoalLogicTest {

    // --- goalStatus ---

    @Test
    fun `completed goal with deadline wins over every other branch`() {
        val today = date(2025, 4, 25)
        val pastDeadline = date(2024, 1, 1)

        goalStatus(
            currentMinor = 10_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = pastDeadline,
            lastContributionDate = null,
            todayEpochDay = today
        ) shouldBe GoalStatus.CompletedOnTime

        goalStatus(
            currentMinor = 12_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = pastDeadline,
            lastContributionDate = null,
            todayEpochDay = today
        ) shouldBe GoalStatus.CompletedOnTime
    }

    @Test
    fun `completed goal without deadline is Completed`() {
        goalStatus(
            currentMinor = 10_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = null,
            lastContributionDate = null,
            todayEpochDay = date(2025, 4, 25)
        ) shouldBe GoalStatus.Completed
    }

    @Test
    fun `overdue interval is one year three months and twenty four days`() {
        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = date(2024, 1, 1),
            lastContributionDate = date(2025, 4, 25),
            todayEpochDay = date(2025, 4, 25)
        ) shouldBe GoalStatus.Overdue(GoalInterval(years = 1, months = 3, days = 24))
    }

    @Test
    fun `time left interval is one year three months and twenty four days`() {
        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = date(2025, 4, 25),
            lastContributionDate = date(2024, 1, 1),
            todayEpochDay = date(2024, 1, 1)
        ) shouldBe GoalStatus.TimeLeft(GoalInterval(years = 1, months = 3, days = 24))
    }

    @Test
    fun `deadline today is TimeLeft with zero interval`() {
        val today = date(2025, 4, 25)

        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = today,
            lastContributionDate = today,
            todayEpochDay = today
        ) shouldBe GoalStatus.TimeLeft(GoalInterval(0, 0, 0))
    }

    @Test
    fun `twenty days without contribution is long time no contribution`() {
        val today = date(2025, 4, 25)

        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = null,
            lastContributionDate = today - 20,
            todayEpochDay = today
        ) shouldBe GoalStatus.LongTimeNoContribution

        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = null,
            lastContributionDate = today - 19,
            todayEpochDay = today
        ) shouldBe GoalStatus.None
    }

    @Test
    fun `goal without contributions has no status until twentieth day from creation`() {
        val today = date(2025, 4, 25)

        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = null,
            lastContributionDate = null,
            todayEpochDay = today,
            createdAtEpochDay = today
        ) shouldBe GoalStatus.None

        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = null,
            lastContributionDate = null,
            todayEpochDay = today,
            createdAtEpochDay = today - 19
        ) shouldBe GoalStatus.None

        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = null,
            lastContributionDate = null,
            todayEpochDay = today,
            createdAtEpochDay = today - 20
        ) shouldBe GoalStatus.LongTimeNoContribution
    }

    @Test
    fun `legacy goal without creation date and contributions has no status`() {
        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = null,
            lastContributionDate = null,
            todayEpochDay = date(2025, 4, 25),
            createdAtEpochDay = null
        ) shouldBe GoalStatus.None
    }

    @Test
    fun `recent contribution wins over old creation date`() {
        val today = date(2025, 4, 25)

        goalStatus(
            currentMinor = 5_000_000L,
            targetMinor = 10_000_000L,
            deadlineEpochDay = null,
            lastContributionDate = today,
            todayEpochDay = today,
            createdAtEpochDay = today - 100
        ) shouldBe GoalStatus.None
    }

    @Test
    fun `almost reached is checked only after all deadline branches`() {
        val today = date(2025, 4, 25)
        val almostCurrent = 9_500_000L
        val target = 10_000_000L

        goalStatus(almostCurrent, target, date(2024, 1, 1), today, today) shouldBe
            GoalStatus.Overdue(GoalInterval(1, 3, 24))

        goalStatus(almostCurrent, target, date(2026, 8, 18), today, today) shouldBe
            GoalStatus.TimeLeft(GoalInterval(1, 3, 24))

        goalStatus(almostCurrent, target, null, today - 20, today) shouldBe
            GoalStatus.LongTimeNoContribution

        goalStatus(almostCurrent, target, null, today, today) shouldBe GoalStatus.AlmostReached
    }

    @Test
    fun `ordinary goal without deadline and with recent contribution has no status`() {
        val today = date(2025, 4, 25)

        goalStatus(5_000_000L, 10_000_000L, null, today, today) shouldBe GoalStatus.None
    }

    // --- estimateGoalContribution ---

    @Test
    fun `estimate without deadline has no informer`() {
        val estimate = estimateGoalContribution(
            currentMinor = 0L,
            targetMinor = 10_000_000L,
            monthlyMinor = 2_000_000L,
            deadlineEpochDay = null,
            todayEpochDay = date(2025, 11, 15)
        )

        estimate.remainingMinor shouldBe 10_000_000L
        estimate.months shouldBe 5
        estimate.closingYearMonth shouldBe YearMonth.of(2026, 4)
        estimate.monthsToDeadline shouldBe null
        estimate.deltaMonths shouldBe null
        estimate.neededMonthlyMinor shouldBe null
        estimate.isLate shouldBe false
    }

    @Test
    fun `months are rounded up and closing month uses current month`() {
        val estimate = estimateGoalContribution(
            currentMinor = 1_000_000L,
            targetMinor = 11_000_001L,
            monthlyMinor = 3_000_000L,
            deadlineEpochDay = null,
            todayEpochDay = date(2025, 11, 30)
        )

        estimate.remainingMinor shouldBe 10_000_001L
        estimate.months shouldBe 4
        estimate.closingYearMonth shouldBe YearMonth.of(2026, 3)
    }

    @Test
    fun `remaining zero has no informer even with overdue deadline`() {
        val estimate = estimateGoalContribution(
            currentMinor = 10_000_000L,
            targetMinor = 10_000_000L,
            monthlyMinor = 1_000_000L,
            deadlineEpochDay = date(2024, 1, 1),
            todayEpochDay = date(2025, 4, 25)
        )

        estimate.remainingMinor shouldBe 0L
        estimate.months shouldBe 0
        estimate.closingYearMonth shouldBe YearMonth.of(2025, 4)
        estimate.monthsToDeadline shouldBe null
        estimate.deltaMonths shouldBe null
        estimate.neededMonthlyMinor shouldBe null
        estimate.isLate shouldBe false
    }

    @Test
    fun `deadline today needs all remaining immediately without division by zero`() {
        val today = date(2025, 4, 25)

        val estimate = estimateGoalContribution(
            currentMinor = 0L,
            targetMinor = 10_000_000L,
            monthlyMinor = 1_000_000L,
            deadlineEpochDay = today,
            todayEpochDay = today
        )

        estimate.monthsToDeadline shouldBe 0
        estimate.isLate shouldBe true
        estimate.deltaMonths shouldBe 10
        estimate.neededMonthlyMinor shouldBe 10_000_000L
    }

    @Test
    fun `deadline less than one month away needs all remaining immediately`() {
        val estimate = estimateGoalContribution(
            currentMinor = 0L,
            targetMinor = 10_000_000L,
            monthlyMinor = 1_000_000L,
            deadlineEpochDay = date(2025, 4, 25),
            todayEpochDay = date(2025, 4, 10)
        )

        estimate.monthsToDeadline shouldBe 0
        estimate.isLate shouldBe true
        estimate.neededMonthlyMinor shouldBe 10_000_000L
    }

    @Test
    fun `deadline one month in the past needs all remaining immediately`() {
        val estimate = estimateGoalContribution(
            currentMinor = 0L,
            targetMinor = 5_000_000L,
            monthlyMinor = 1_000_000L,
            deadlineEpochDay = date(2025, 3, 25),
            todayEpochDay = date(2025, 4, 25)
        )

        estimate.monthsToDeadline shouldBe -1
        estimate.isLate shouldBe true
        estimate.deltaMonths shouldBe 6
        estimate.neededMonthlyMinor shouldBe 5_000_000L
    }

    @Test
    fun `late estimate reports month difference and needed monthly amount`() {
        val estimate = estimateGoalContribution(
            currentMinor = 0L,
            targetMinor = 10_000_000L,
            monthlyMinor = 1_000_000L,
            deadlineEpochDay = date(2025, 7, 1),
            todayEpochDay = date(2025, 1, 1)
        )

        estimate.months shouldBe 10
        estimate.monthsToDeadline shouldBe 6
        estimate.isLate shouldBe true
        estimate.deltaMonths shouldBe 4
        estimate.neededMonthlyMinor shouldBe 1_666_667L
        estimate.closingYearMonth shouldBe YearMonth.of(2025, 11)
    }

    @Test
    fun `on time estimate reports reserve and needed amount`() {
        val current = 0L
        val target = 10_000_000L
        val deadline = date(2025, 7, 1)
        val today = date(2025, 1, 1)

        val ahead = estimateGoalContribution(current, target, 2_000_000L, deadline, today)
        ahead.months shouldBe 5
        ahead.monthsToDeadline shouldBe 6
        ahead.isLate shouldBe false
        ahead.deltaMonths shouldBe 1
        ahead.neededMonthlyMinor shouldBe 1_666_667L
        ahead.closingYearMonth shouldBe YearMonth.of(2025, 6)

        val exact = estimateGoalContribution(current, target, 1_666_667L, deadline, today)
        exact.months shouldBe 6
        exact.isLate shouldBe false
        exact.deltaMonths shouldBe 0
        exact.neededMonthlyMinor shouldBe 1_666_667L
    }

    // --- quickContributionAmountsMinor ---

    @Test
    fun `quick amounts constants match rubles in kopecks`() {
        MIN_MONTHLY_CONTRIBUTION_MINOR shouldBe 300_000L
        MAX_MONTHLY_CONTRIBUTION_MINOR shouldBe 25_000_000L
        MONTHLY_CONTRIBUTION_STEP_MINOR shouldBe 50_000L
        SAVINGS_CATEGORY_NAME shouldBe "Сбережения"
        DEFAULT_QUICK_AMOUNTS_MINOR shouldBe listOf(100_000L, 1_000_000L, 2_500_000L)
    }

    @Test
    fun `quick amounts default without history`() {
        quickContributionAmountsMinor(emptyList()) shouldBe listOf(100_000L, 1_000_000L, 2_500_000L)
    }

    @Test
    fun `quick amounts round up 4567 and 12546 to 15000`() {
        quickContributionAmountsMinor(listOf(456_700L, 1_254_600L)) shouldBe
            listOf(456_700L, 1_254_600L, 1_500_000L)
    }

    @Test
    fun `quick amounts add 1000 for 245567`() {
        quickContributionAmountsMinor(listOf(24_556_700L)) shouldBe
            listOf(100_000L, 24_556_700L, 25_000_000L)
    }

    @Test
    fun `quick amounts keep three most frequent out of four unique`() {
        quickContributionAmountsMinor(
            listOf(100L, 100L, 200L, 200L, 200L, 300L, 400L)
        ) shouldBe listOf(100L, 200L, 300L)
    }

    @Test
    fun `quick amounts sort by amount when frequencies are equal`() {
        quickContributionAmountsMinor(listOf(400L, 300L, 200L, 100L)) shouldBe
            listOf(100L, 200L, 300L)
    }

    @Test
    fun `quick amounts ignore non positive history and top up in declared order`() {
        quickContributionAmountsMinor(listOf(0L, -100L, 500_000L, 500_000L)) shouldBe
            listOf(100_000L, 500_000L, 1_000_000L)
    }

    // --- findCategoryNameByKeyword ---

    @Test
    fun `category matcher returns the only matching category ignoring case`() {
        val categories = listOf(
            "Продукты" to listOf("магазин", "еда"),
            "Транспорт" to listOf("такси")
        )

        findCategoryNameByKeyword(categories, "МАГАЗИН") shouldBe "Продукты"
        findCategoryNameByKeyword(categories, "поездка на такси") shouldBe "Транспорт"
    }

    @Test
    fun `category matcher returns null for zero or two matches and for blank keyword`() {
        val categories = listOf(
            "Продукты" to listOf("магазин"),
            "Транспорт" to listOf("такси"),
            "Кафе" to listOf("магазин")
        )

        findCategoryNameByKeyword(categories, "кофе") shouldBe null
        findCategoryNameByKeyword(categories, "МАГАЗИН") shouldBe null
        findCategoryNameByKeyword(categories, "") shouldBe null
        findCategoryNameByKeyword(emptyList(), "магазин") shouldBe null
    }

    @Test
    fun `category matcher returns category when two of its keywords match`() {
        findCategoryNameByKeyword(
            listOf("Продукты" to listOf("магазин", "еда")),
            "магазин еда"
        ) shouldBe "Продукты"
    }

    private fun date(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).toEpochDay()
}
