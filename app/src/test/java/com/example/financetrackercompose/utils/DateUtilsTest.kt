package com.example.financetrackercompose.utils

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DateUtilsTest {

    @Test
    fun `getMonthName january`() {
        getMonthName(0) shouldBe "Январь"
    }

    @Test
    fun `getMonthName december`() {
        getMonthName(11) shouldBe "Декабрь"
    }

    @Test
    fun `getMonthName out of range`() {
        getMonthName(12) shouldBe ""
    }

    @Test
    fun `getMonthNameGenitive january`() {
        getMonthNameGenitive(0) shouldBe "января"
    }

    @Test
    fun `getMonthNameGenitive december`() {
        getMonthNameGenitive(11) shouldBe "декабря"
    }

    @Test
    fun `startOfMonth returns midnight first day`() {
        val result = startOfMonth(0, 2026)
        val ldt = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        ldt.dayOfMonth shouldBe 1
        ldt.monthValue shouldBe 1
        ldt.hour shouldBe 0
        ldt.minute shouldBe 0
    }

    @Test
    fun `endOfMonth returns end of last day`() {
        val result = endOfMonth(0, 2026)
        val ldt = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        ldt.dayOfMonth shouldBe 31
        ldt.monthValue shouldBe 1
    }

    @Test
    fun `endOfMonth february non-leap`() {
        val result = endOfMonth(1, 2025)
        val ldt = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        ldt.dayOfMonth shouldBe 28
    }

    @Test
    fun `endOfMonth february leap`() {
        val result = endOfMonth(1, 2024)
        val ldt = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        ldt.dayOfMonth shouldBe 29
    }

    @Test
    fun `toHistoryDateLabel today`() {
        val now = System.currentTimeMillis()
        toHistoryDateLabel(now) shouldBe "Сегодня"
    }

    @Test
    fun `toHistoryDateLabel yesterday`() {
        val yesterday = System.currentTimeMillis() - 86_400_000L
        toHistoryDateLabel(yesterday) shouldBe "Вчера"
    }

    @Test
    fun `toHistoryDateLabel older date current year`() {
        val date = ZonedDateTime.of(2026, 3, 15, 12, 0, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        toHistoryDateLabel(date) shouldBe "15 марта"
    }

    @Test
    fun `toHistoryDateLabel different year`() {
        val date = ZonedDateTime.of(2024, 3, 15, 12, 0, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        toHistoryDateLabel(date) shouldBe "15 марта 2024"
    }

    @Test
    fun `formatDateTime returns date and time`() {
        val date = ZonedDateTime.of(2026, 7, 17, 14, 30, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        val result = formatDateTime(date)
        result shouldContain "17"
        result shouldContain "2026"
        result shouldContain "14:30"
    }
}