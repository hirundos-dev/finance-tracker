package com.example.marle.utils

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val defaultLocale: Locale
    get() = Locale.getDefault()

/** Именительный падеж: «Январь» — заголовок месяца. */
fun getMonthName(month: Int, names: MonthNames): String = names.monthNominative(month)

/** Родительный падеж: «15 января» — месяц внутри даты. */
fun getMonthNameGenitive(month: Int, names: MonthNames): String = names.monthGenitive(month)

/** Предложный падеж: «в сентябре». */
fun getMonthNamePrepositional(month: Int, names: MonthNames): String = names.monthPrepositional(month)

/** Сокращённая форма: «авг». */
fun getShortMonthName(month: Int, names: MonthNames): String = names.monthShort(month)

fun formatPeriodShort(startDate: Long, endDate: Long, names: MonthNames): String {
    val start = toLocalDate(startDate)
    val end = toLocalDate(endDate)

    if (start == end) {
        return "${start.dayOfMonth} ${getShortMonthName(start.monthValue - 1, names)}"
    }

    val startDay = start.dayOfMonth
    val startMonth = getShortMonthName(start.monthValue - 1, names)
    val endDay = end.dayOfMonth
    val endMonth = getShortMonthName(end.monthValue - 1, names)

    return if (start.monthValue == end.monthValue && start.year == end.year) {
        "$startDay-$endDay $startMonth"
    } else {
        "$startDay $startMonth - $endDay $endMonth"
    }
}

fun startOfCurrentMonth(): Long {
    val now = LocalDate.now()
    return now.withDayOfMonth(1)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

fun endOfCurrentMonth(): Long {
    val now = LocalDate.now()
    return now.withDayOfMonth(1)
        .plusMonths(1)
        .minusDays(1)
        .atTime(LocalTime.MAX)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

fun startOfToday(): Long {
    return LocalDate.now()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

fun endOfToday(): Long {
    return LocalDate.now()
        .atTime(LocalTime.MAX)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

/**
 * Начало дня [daysAgo] календарных дней назад (0 — сегодня).
 *
 * В отличие от `startOfToday() - 24ч * daysAgo`, считается календарно через
 * [LocalDate.minusDays], поэтому остаётся локальной полуночью и не сдвигается
 * на час в зонах с переходом времени (DST).
 */
fun startOfDaysAgo(daysAgo: Long): Long =
    startOfDaysAgo(daysAgo, LocalDate.now(), ZoneId.systemDefault())

internal fun startOfDaysAgo(daysAgo: Long, today: LocalDate, zone: ZoneId): Long =
    today.minusDays(daysAgo)
        .atStartOfDay(zone)
        .toInstant()
        .toEpochMilli()

fun getCurrentMonthLabel(names: MonthNames): String {
    return getMonthName(LocalDate.now().monthValue - 1, names)
}

enum class PeriodLabelMode { CURRENT_MONTH, SHORT, CUSTOM }

fun periodLabel(
    mode: PeriodLabelMode,
    startDate: Long,
    endDate: Long,
    names: MonthNames
): String = when (mode) {
    PeriodLabelMode.CURRENT_MONTH -> getCurrentMonthLabel(names)
    PeriodLabelMode.SHORT -> formatPeriodShort(startDate, endDate, names)
    PeriodLabelMode.CUSTOM -> formatPeriodLabel(startDate, endDate, names)
}

fun monthOrYearLabel(month: Int, year: Int, names: MonthNames): String =
    if (month >= 0) getMonthName(month, names) else year.toString()

private fun toLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

fun formatPeriodLabel(startDate: Long, endDate: Long, names: MonthNames): String {
    val start = toLocalDate(startDate)
    val end = toLocalDate(endDate)
    val today = LocalDate.now()
    val currentYear = today.year

    if (start == end) {
        return when {
            start == today -> names.today
            start == today.minusDays(1) -> names.yesterday
            start.year == currentYear ->
                "${start.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1, names)}"
            else ->
                "${start.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1, names)} ${start.year}"
        }
    }

    if (start.year == end.year && start.monthValue == end.monthValue) {
        val range = "${start.dayOfMonth} - ${end.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1, names)}"
        return if (start.year == currentYear) range
        else "$range ${start.year}"
    }

    val startDay = start.dayOfMonth
    val startMonth = getMonthNameGenitive(start.monthValue - 1, names)
    val endDay = end.dayOfMonth
    val endMonth = getMonthNameGenitive(end.monthValue - 1, names)

    return when {
        start.year != end.year ->
            "$startDay $startMonth ${start.year} - $endDay $endMonth ${end.year}"
        start.year != currentYear ->
            "$startDay $startMonth - $endDay $endMonth ${start.year}"
        else -> "$startDay $startMonth - $endDay $endMonth"
    }
}

fun startOfMonth(month: Int, year: Int): Long {
    return LocalDate.of(year, month + 1, 1)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

fun endOfMonth(month: Int, year: Int): Long {
    return LocalDate.of(year, month + 1, 1)
        .plusMonths(1)
        .minusDays(1)
        .atTime(LocalTime.MAX)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

fun startOfYear(year: Int): Long {
    return LocalDate.of(year, 1, 1)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

fun endOfYear(year: Int): Long {
    return LocalDate.of(year, 12, 31)
        .atTime(LocalTime.MAX)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

fun toHistoryDateLabel(timestamp: Long, names: MonthNames): String =
    toHistoryDateLabel(timestamp, LocalDate.now(), names)

fun toHistoryDateLabel(timestamp: Long, now: LocalDate, names: MonthNames): String {
    val date = toLocalDate(timestamp)

    when {
        date == now -> return names.today
        date == now.minusDays(1) -> return names.yesterday
    }

    val day = date.dayOfMonth
    val month = getMonthNameGenitive(date.monthValue - 1, names)

    return if (date.year == now.year) "$day $month"
    else "$day $month ${date.year}"
}

fun formatDateTime(millis: Long, locale: Locale = defaultLocale): String {
    val instant = Instant.ofEpochMilli(millis)
    val dateTime = instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
    return dateTime.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale))
}