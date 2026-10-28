package com.example.marle.feature.backup

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.floor

/**
 * Перевод между epoch millis и serial-датами Excel (1900 date system).
 *
 * База — 1899-12-30T00:00 в локальной зоне. Для современных дат даёт serial 61
 * для 1900-03-01 и 25569 для epoch. До фиктивного 1900-02-29 (serial 60) Excel
 * нумерует на день иначе, поэтому для serial < 60 нужен сдвиг на день.
 */
internal object ExcelDate {

    private const val NANOS_PER_DAY = 86_400_000_000_000L

    fun toSerial(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Double {
        val wall = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDateTime()
        val base = LocalDateTime.of(1899, 12, 30, 0, 0)
        // Duration.toNanos() переполняет Long для далёких дат; считаем целые дни
        // и остаток отдельно.
        val duration = Duration.between(base, wall)
        val days = duration.toDays()
        val remainderNanos = duration.minusDays(days).toNanos()
        val serial = days.toDouble() + remainderNanos.toDouble() / NANOS_PER_DAY.toDouble()
        // До фиктивного 1900-02-29 (serial 60) Excel нумерует на день иначе —
        // тот же сдвиг, что и в fromSerial.
        return if (serial < 61.0) serial - 1.0 else serial
    }

    fun fromSerial(serial: Double, zone: ZoneId = ZoneId.systemDefault()): Long {
        val whole = floor(serial)
        val dayOffset = if (serial < 60.0) whole + 1.0 else whole
        val nanos = Math.round((serial - whole) * NANOS_PER_DAY.toDouble())
        val wall = LocalDateTime.of(1899, 12, 30, 0, 0)
            .plusDays(dayOffset.toLong())
            .plusNanos(nanos)
        // Double-точность serial даёт суб-микросекундный шум. Округляем до
        // ближайшей миллисекунды, иначе усечение теряет 1 мс и ломает round-trip.
        val instant = wall.atZone(zone).toInstant()
        return instant.epochSecond * 1000L + Math.round(instant.nano / 1_000_000.0)
    }
}