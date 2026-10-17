package com.example.marle.utils

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val defaultLocale: Locale
    get() = Locale.getDefault()

private val russianMonthNames = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)

private val russianMonthGenitiveNames = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

private val russianMonthPrepositionalNames = listOf(
    "январе", "феврале", "марте", "апреле", "мае", "июне",
    "июле", "августе", "сентябре", "октябре", "ноябре", "декабре"
)

private val russianShortMonthNames = listOf(
    "янв", "фев", "мар", "апр", "май", "июн",
    "июл", "авг", "сен", "окт", "ноя", "дек"
)

fun getMonthName(month: Int, locale: Locale = defaultLocale): String {
    if (month !in 0..11) return ""
    if (locale.language == "ru") return russianMonthNames[month]
    return LocalDate.of(2024, month + 1, 1)
        .format(DateTimeFormatter.ofPattern("MMMM", locale))
}

fun getMonthNameGenitive(month: Int, locale: Locale = defaultLocale): String {
    if (month !in 0..11) return ""
    if (locale.language == "ru") return russianMonthGenitiveNames[month]
    return LocalDate.of(2024, month + 1, 15)
        .format(DateTimeFormatter.ofPattern("d MMMM", locale))
        .substringAfter(" ")
}

/** Предложный падеж: «в сентябре»; для не-rus локалей — просто MMMM. */
fun getMonthNamePrepositional(month: Int, locale: Locale = defaultLocale): String {
    if (month !in 0..11) return ""
    if (locale.language == "ru") return russianMonthPrepositionalNames[month]
    return LocalDate.of(2024, month + 1, 1)
        .format(DateTimeFormatter.ofPattern("MMMM", locale))
}

fun getShortMonthName(month: Int, locale: Locale = defaultLocale): String {
    if (month !in 0..11) return ""
    if (locale.language == "ru") return russianShortMonthNames[month]
    return LocalDate.of(2024, month + 1, 1)
        .format(DateTimeFormatter.ofPattern("MMM", locale))
        .removeSuffix(".")
}

fun formatPeriodShort(startDate: Long, endDate: Long, locale: Locale = defaultLocale): String {
    val start = toLocalDate(startDate)
    val end = toLocalDate(endDate)

    if (start == end) {
        return "${start.dayOfMonth} ${getShortMonthName(start.monthValue - 1, locale)}"
    }

    val startDay = start.dayOfMonth
    val startMonth = getShortMonthName(start.monthValue - 1, locale)
    val endDay = end.dayOfMonth
    val endMonth = getShortMonthName(end.monthValue - 1, locale)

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

fun getCurrentMonthLabel(locale: Locale = defaultLocale): String {
    return getMonthName(LocalDate.now().monthValue - 1, locale)
}

enum class PeriodLabelMode { CURRENT_MONTH, SHORT, CUSTOM }

fun periodLabel(
    mode: PeriodLabelMode,
    startDate: Long,
    endDate: Long,
    locale: Locale = defaultLocale
): String = when (mode) {
    PeriodLabelMode.CURRENT_MONTH -> getCurrentMonthLabel(locale)
    PeriodLabelMode.SHORT -> formatPeriodShort(startDate, endDate, locale)
    PeriodLabelMode.CUSTOM -> formatPeriodLabel(startDate, endDate, locale)
}

fun monthOrYearLabel(month: Int, year: Int, locale: Locale = defaultLocale): String =
    if (month >= 0) getMonthName(month, locale) else year.toString()

private fun toLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

fun formatPeriodLabel(startDate: Long, endDate: Long, locale: Locale = defaultLocale): String {
    val start = toLocalDate(startDate)
    val end = toLocalDate(endDate)
    val today = LocalDate.now()
    val currentYear = today.year

    if (start == end) {
        return when {
            start == today -> todayWord(locale)
            start == today.minusDays(1) -> yesterdayWord(locale)
            start.year == currentYear ->
                "${start.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1, locale)}"
            else ->
                "${start.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1, locale)} ${start.year}"
        }
    }

    if (start.year == end.year && start.monthValue == end.monthValue) {
        val range = "${start.dayOfMonth} - ${end.dayOfMonth} ${getMonthNameGenitive(start.monthValue - 1, locale)}"
        return if (start.year == currentYear) range
        else "$range ${start.year}"
    }

    val startDay = start.dayOfMonth
    val startMonth = getMonthNameGenitive(start.monthValue - 1, locale)
    val endDay = end.dayOfMonth
    val endMonth = getMonthNameGenitive(end.monthValue - 1, locale)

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

fun toHistoryDateLabel(timestamp: Long, locale: Locale = defaultLocale): String =
    toHistoryDateLabel(timestamp, LocalDate.now(), locale)

fun toHistoryDateLabel(timestamp: Long, now: LocalDate, locale: Locale = defaultLocale): String {
    val date = toLocalDate(timestamp)

    when {
        date == now -> return todayWord(locale)
        date == now.minusDays(1) -> return yesterdayWord(locale)
    }

    val day = date.dayOfMonth
    val month = getMonthNameGenitive(date.monthValue - 1, locale)

    return if (date.year == now.year) "$day $month"
    else "$day $month ${date.year}"
}

fun formatDateTime(millis: Long, locale: Locale = defaultLocale): String {
    val instant = Instant.ofEpochMilli(millis)
    val dateTime = instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
    return dateTime.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale))
}

private fun todayWord(locale: Locale): String =
    if (locale.language == "ru") "Сегодня" else "Today"

private fun yesterdayWord(locale: Locale): String =
    if (locale.language == "ru") "Вчера" else "Yesterday"