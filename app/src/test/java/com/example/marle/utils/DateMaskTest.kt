package com.example.marle.utils

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import com.example.marle.core.common.DateMask

class DateMaskTest {

    @Test
    fun `format empty`() {
        DateMask.format("") shouldBe ""
    }

    @Test
    fun `format partial day`() {
        DateMask.format("1") shouldBe "1"
    }

    @Test
    fun `format day only`() {
        DateMask.format("15") shouldBe "15"
    }

    @Test
    fun `format day and partial month keeps separator`() {
        DateMask.format("150") shouldBe "15.0"
    }

    @Test
    fun `format full day and month`() {
        DateMask.format("1505") shouldBe "15.05."
    }

    @Test
    fun `format day month partial year`() {
        DateMask.format("150520") shouldBe "15.05.20"
    }

    @Test
    fun `format full date`() {
        DateMask.format("15052026") shouldBe "15.05.2026"
    }

    @Test
    fun `format strips extra digits beyond 8`() {
        DateMask.format("15052026123") shouldBe "15.05.2026"
    }

    @Test
    fun `formatMillis padded day month`() {
        val millis = LocalDate.of(2026, 1, 3)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        DateMask.formatMillis(millis) shouldBe "03.01.2026"
    }

    @Test
    fun `isValid full date`() {
        DateMask.isValid("15.05.2026") shouldBe true
    }

    @Test
    fun `isValid rejects partial`() {
        DateMask.isValid("15.05") shouldBe false
    }

    @Test
    fun `isValid rejects bad month`() {
        DateMask.isValid("15.13.2026") shouldBe false
    }

    @Test
    fun `isValid rejects bad day`() {
        DateMask.isValid("31.02.2026") shouldBe false
    }

    @Test
    fun `isValid accepts leap day`() {
        DateMask.isValid("29.02.2024") shouldBe true
    }

    @Test
    fun `isValid rejects empty`() {
        DateMask.isValid("") shouldBe false
    }

    @Test
    fun `toLocalDateOrNull parses valid date`() {
        DateMask.toLocalDateOrNull("15.05.2026") shouldBe LocalDate.of(2026, 5, 15)
    }

    @Test
    fun `toLocalDateOrNull invalid returns null`() {
        DateMask.toLocalDateOrNull("31.02.2026") shouldBe null
    }

    @Test
    fun `toEpochMillisOrNull preserves time of day`() {
        val base = LocalDate.of(2026, 5, 15).atTime(14, 30)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val result = DateMask.toEpochMillisOrNull("20.06.2026", base)
        requireNotNull(result)
        val local = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault()).toLocalDateTime()
        local.toLocalDate() shouldBe LocalDate.of(2026, 6, 20)
        local.toLocalTime() shouldBe LocalTime.of(14, 30)
    }

    @Test
    fun `dateMillisWithTimeOf keeps base time of day`() {
        val base = LocalDate.of(2026, 5, 15).atTime(14, 30)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val newDate = LocalDate.of(2026, 6, 20).atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()

        val result = DateMask.dateMillisWithTimeOf(newDate, base)

        val local = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault()).toLocalDateTime()
        local.toLocalDate() shouldBe LocalDate.of(2026, 6, 20)
        local.toLocalTime() shouldBe LocalTime.of(14, 30)
    }
}
