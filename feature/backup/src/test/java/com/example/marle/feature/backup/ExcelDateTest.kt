package com.example.marle.feature.backup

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

    @Test
    fun `round-trip keeps milliseconds in a DST zone`() {
        val zone = ZoneId.of("Europe/Berlin")
        val samples = listOf(
            Instant.parse("2026-07-17T09:30:45.123Z").toEpochMilli(), // лето
            Instant.parse("2026-01-15T20:00:00.500Z").toEpochMilli()  // зима
        )
        for (m in samples) {
            ExcelDate.fromSerial(ExcelDate.toSerial(m, zone), zone) shouldBe m
        }
    }

    @Test
    fun `fromSerial maps 1 to 1900-01-01`() {
        ExcelDate.fromSerial(1.0, utc) shouldBe Instant.parse("1900-01-01T00:00:00Z").toEpochMilli()
    }

    @Test
    fun `serials before the phantom 1900-02-29 round-trip`() {
        for (serial in listOf(1.0, 59.0)) {
            ExcelDate.toSerial(ExcelDate.fromSerial(serial, utc), utc) shouldBe (serial plusOrMinus 1e-9)
        }
    }
}