package com.example.marle.core.common

import java.time.LocalDate
import java.time.Period

/** Человекочитаемый интервал между двумя датами. */
data class GoalInterval(val years: Int, val months: Int, val days: Int)

/** Статус цели; плашка рисуется для любого значения, кроме [GoalStatus.None]. */
sealed interface GoalStatus {
    data object Completed : GoalStatus
    data object CompletedOnTime : GoalStatus
    data class Overdue(val interval: GoalInterval) : GoalStatus
    data class TimeLeft(val interval: GoalInterval) : GoalStatus
    data object LongTimeNoContribution : GoalStatus
    data object AlmostReached : GoalStatus
    data object None : GoalStatus
}

private const val LONG_TIME_NO_CONTRIBUTION_DAYS = 20L

fun goalStatus(
    currentMinor: Long,
    targetMinor: Long,
    deadlineEpochDay: Long?,
    lastContributionDate: Long?,
    todayEpochDay: Long,
    /** Дата создания цели: без взносов отсчёт идёт от неё, а не от «никогда». */
    createdAtEpochDay: Long? = null
): GoalStatus {
    val lastActivityEpochDay = lastContributionDate ?: createdAtEpochDay
    return when {
    currentMinor >= targetMinor ->
        if (deadlineEpochDay != null) GoalStatus.CompletedOnTime else GoalStatus.Completed

    deadlineEpochDay != null && deadlineEpochDay < todayEpochDay ->
        GoalStatus.Overdue(intervalBetween(deadlineEpochDay, todayEpochDay))

    deadlineEpochDay != null ->
        GoalStatus.TimeLeft(intervalBetween(todayEpochDay, deadlineEpochDay))

    lastActivityEpochDay != null &&
        todayEpochDay - lastActivityEpochDay >= LONG_TIME_NO_CONTRIBUTION_DAYS ->
        GoalStatus.LongTimeNoContribution

    isGoalAlmostReached(currentMinor, targetMinor) -> GoalStatus.AlmostReached

    else -> GoalStatus.None
    }
}

private fun intervalBetween(fromEpochDay: Long, toEpochDay: Long): GoalInterval {
    val period = Period.between(
        LocalDate.ofEpochDay(fromEpochDay),
        LocalDate.ofEpochDay(toEpochDay)
    )
    return GoalInterval(period.years, period.months, period.days)
}
