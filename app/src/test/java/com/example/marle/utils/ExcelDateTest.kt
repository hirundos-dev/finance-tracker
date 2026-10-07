package com.example.marle.utils

import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ExcelDateTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun `toSerial maps 1900-03-01 to 61`() {
        val millis = Instant.parse("1900-03-01T00:00:00Z").toEpochMilli()
        ExcelDate.toSerial(millis, utc) shouldBe (61.0 plusOrMinus 1e-9)
    }

    @Test
    fun `toSerial maps epoch to 25569`() {
        ExcelDate.toSerial(0L, utc) shouldBe (25569.0 plusOrMinus 1e-9)
    }

    @Test
    fun `fromSerial maps 61 to 1900-03-01`() {
        ExcelDate.fromSerial(61.0, utc) shouldBe Instant.parse("1900-03-01T00:00:00Z").toEpochMilli()
    }

    @Test
    fun `round-trip keeps milliseconds`() {
        val samples = listOf(
            Instant.parse("2026-07-17T11:30:45.123Z").toEpochMilli(),
            System.currentTimeMillis()
        )
        for (m in samples) {
            ExcelDate.fromSerial(ExcelDate.toSerial(m, utc), utc) shouldBe m
        }
    }
}