package com.example.financetrackercompose.utils

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ruLocale = Locale.forLanguageTag("ru")
private val genitiveFormatter = DateTimeFormatter.ofPattern("d MMMM", ruLocale)
private val dateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", ruLocale)

private val monthNames = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)

private val monthGenitiveNames = List(12) { month ->
    LocalDate.of(2024, month + 1, 15).format(genitiveFormatter).substringAfter(" ")
}

fun getMonthName(month: Int): String = monthNames.getOrElse(month) { "" }

fun getMonthNameGenitive(month: Int): String = monthGenitiveNames.getOrElse(month) { "" }

fun getShortMonthName(month: Int): String = listOf(
    "янв", "фев", "мар", "апр", "май", "июн",
    "июл", "авг", "сен", "окт", "ноя", "дек"
).getOrElse(month) { "" }

fun formatPeriodShort(startDate: Long, endDate: Long): String {
    val start = toLocalDate(startDate)
    val end = toLocalDate(endDate)

    if (start == end) {
        return "${start.dayOfMonth} ${getShortMonthName(start.monthValue - 1)}"
    }

    val startDay = start.dayOfMonth
    val startMonth = getShortMonthName(start.monthValue - 1)
    val endDay = end.dayOfMonth
    val endMonth = getShortMonthName(end.monthValue - 1)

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

fun getCurrentMonthLabel(): String {
    return getMonthName(LocalDate.now().monthValue - 1)
}

private fun toLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

fun formatPeriodLabel(startDate: Long, endDate: Long): String {
    val start = toLocalDate(startDate)
    val end = toLocalDate(endDate)
    val today = LocalDate.now()
    val currentYear = today.year

    if (start == end) {
        return when {
            start == today -> "Сегодня"
            start == today.minusDays(1) -> "Вчера"
            start.year == currentYear ->
                "${start.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1)}"
            else ->
                "${start.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1)} ${start.year}"
        }
    }

    if (start.year == end.year && start.monthValue == end.monthValue) {
        val range = "${start.dayOfMonth} - ${end.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1)}"
        return if (start.year == currentYear) range
        else "$range ${start.year}"
    }

    val startDay = start.dayOfMonth
    val startMonth = getMonthNameGenitive(start.monthValue - 1)
    val endDay = end.dayOfMonth
    val endMonth = getMonthNameGenitive(end.monthValue - 1)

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

fun toHistoryDateLabel(timestamp: Long): String = toHistoryDateLabel(timestamp, LocalDate.now())

fun toHistoryDateLabel(timestamp: Long, now: LocalDate): String {
    val date = toLocalDate(timestamp)

    when {
        date == now -> return "Сегодня"
        date == now.minusDays(1) -> return "Вчера"
    }

    val day = date.dayOfMonth
    val month = getMonthNameGenitive(date.monthValue - 1)

    return if (date.year == now.year) "$day $month"
    else "$day $month ${date.year}"
}

fun formatDateTime(millis: Long): String {
    val instant = Instant.ofEpochMilli(millis)
    val dateTime = instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
    return dateTime.format(dateTimeFormatter)
}
