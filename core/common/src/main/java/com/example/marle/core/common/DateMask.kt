package com.example.marle.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

object DateMask {

    private val formatter = DateTimeFormatter.ofPattern("dd.MM.uuuu")
        .withResolverStyle(ResolverStyle.STRICT)
    private val fullPattern = Regex("\\d{2}\\.\\d{2}\\.\\d{4}")

    fun format(digits: String): String {
        val d = digits.take(8)
        return when {
            d.length <= 2 -> d
            d.length <= 4 -> {
                val s = "${d.take(2)}.${d.drop(2)}"
                if (d.length == 4) "$s." else s
            }
            else -> {
                val s = "${d.take(2)}.${d.drop(2).take(2)}."
                "$s${d.drop(4)}"
            }
        }
    }

    fun formatMillis(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().format(formatter)

    fun isValid(value: String): Boolean =
        fullPattern.matches(value) && toLocalDateOrNull(value) != null

    fun toLocalDateOrNull(value: String): LocalDate? = try {
        LocalDate.parse(value, formatter)
    } catch (e: DateTimeParseException) {
        null
    }

    fun toEpochMillisOrNull(value: String, baseMillis: Long): Long? =
        toLocalDateOrNull(value)?.let { date ->
            combineDateWithTimeOf(date, baseMillis)
        }

    /**
     * Подставляет календарную дату из [dateMillis], сохраняя время суток из [baseMillis].
     * Нужно там, где источник даёт «полночь дня» (например, `DatePicker`), а время
     * суток операции берётся из текущего значения.
     */
    fun dateMillisWithTimeOf(dateMillis: Long, baseMillis: Long): Long =
        combineDateWithTimeOf(
            Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate(),
            baseMillis
        )

    private fun combineDateWithTimeOf(date: LocalDate, baseMillis: Long): Long {
        val time = Instant.ofEpochMilli(baseMillis).atZone(ZoneId.systemDefault()).toLocalTime()
        return date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}
