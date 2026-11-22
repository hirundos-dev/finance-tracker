package com.example.marle.core.common

import java.time.LocalDate
import java.time.Period
import java.time.YearMonth

/** Расчёт взноса; поля информатора null, когда informer показывать не нужно. */
data class GoalContributionEstimate(
    val remainingMinor: Long,
    val months: Int,
    val closingYearMonth: YearMonth,
    val monthsToDeadline: Int?,
    val deltaMonths: Int?,
    val neededMonthlyMinor: Long?,
    val isLate: Boolean
)

fun estimateGoalContribution(
    currentMinor: Long,
    targetMinor: Long,
    monthlyMinor: Long,
    deadlineEpochDay: Long?,
    todayEpochDay: Long
): GoalContributionEstimate {
    val remainingMinor = (targetMinor - currentMinor).coerceAtLeast(0L)
    val months = if (remainingMinor == 0L) 0 else ceilDiv(remainingMinor, monthlyMinor).toInt()
    val closingYearMonth = YearMonth.from(LocalDate.ofEpochDay(todayEpochDay))
        .plusMonths(months.toLong())

    if (remainingMinor == 0L || deadlineEpochDay == null) {
        return GoalContributionEstimate(
            remainingMinor = remainingMinor,
            months = months,
            closingYearMonth = closingYearMonth,
            monthsToDeadline = null,
            deltaMonths = null,
            neededMonthlyMinor = null,
            isLate = false
        )
    }

    val today = LocalDate.ofEpochDay(todayEpochDay)
    val deadline = LocalDate.ofEpochDay(deadlineEpochDay)
    val period = Period.between(today, deadline)
    val monthsToDeadline = period.years * 12 + period.months
    val isLate = monthsToDeadline <= 0 || months > monthsToDeadline

    return GoalContributionEstimate(
        remainingMinor = remainingMinor,
        months = months,
        closingYearMonth = closingYearMonth,
        monthsToDeadline = monthsToDeadline,
        deltaMonths = if (isLate) {
            (months - monthsToDeadline).coerceAtLeast(1)
        } else {
            monthsToDeadline - months
        },
        // В макете строка «нужно … в месяц» сопровождает и «Успеваете, запас», и «Позже срока»:
        // это минимальный взнос, чтобы уложиться в срок, независимо от текущего темпа.
        neededMonthlyMinor = ceilDiv(remainingMinor, maxOf(monthsToDeadline, 1).toLong()),
        isLate = isLate
    )
}

private fun ceilDiv(dividend: Long, divisor: Long): Long = (dividend + divisor - 1) / divisor
