package com.example.financetrackercompose.utils

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

private val ru = Locale.forLanguageTag("ru")
private val en = Locale.forLanguageTag("en")

class DateUtilsTest {

    @Test
    fun `getMonthName january ru`() {
        getMonthName(0, ru) shouldBe "Январь"
    }

    @Test
    fun `getMonthName january en`() {
        getMonthName(0, en) shouldBe "January"
    }

    @Test
    fun `getMonthName december ru`() {
        getMonthName(11, ru) shouldBe "Декабрь"
    }

    @Test
    fun `getMonthName out of range`() {
        getMonthName(12, ru) shouldBe ""
    }

    @Test
    fun `getMonthNameGenitive january ru`() {
        getMonthNameGenitive(0, ru) shouldBe "января"
    }

    @Test
    fun `getMonthNameGenitive january en equals nominative`() {
        getMonthNameGenitive(0, en) shouldBe "January"
    }

    @Test
    fun `getMonthNameGenitive december ru`() {
        getMonthNameGenitive(11, ru) shouldBe "декабря"
    }

    @Test
    fun `getMonthNameGenitive out of range`() {
        getMonthNameGenitive(12, ru) shouldBe ""
    }

    @Test
    fun `getShortMonthName january ru and en`() {
        getShortMonthName(0, ru) shouldBe "янв"
        getShortMonthName(0, en) shouldBe "Jan"
    }

    @Test
    fun `getShortMonthName out of range`() {
        getShortMonthName(12, ru) shouldBe ""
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
    fun `toHistoryDateLabel today ru`() {
        val now = ZonedDateTime.now(ZoneId.systemDefault()).toInstant().toEpochMilli()
        toHistoryDateLabel(now, ru) shouldBe "Сегодня"
    }

    @Test
    fun `toHistoryDateLabel today en`() {
        val now = ZonedDateTime.now(ZoneId.systemDefault()).toInstant().toEpochMilli()
        toHistoryDateLabel(now, en) shouldBe "Today"
    }

    @Test
    fun `toHistoryDateLabel yesterday ru`() {
        val yesterday = System.currentTimeMillis() - 86_400_000L
        toHistoryDateLabel(yesterday, ru) shouldBe "Вчера"
    }

    @Test
    fun `toHistoryDateLabel yesterday en`() {
        val yesterday = System.currentTimeMillis() - 86_400_000L
        toHistoryDateLabel(yesterday, en) shouldBe "Yesterday"
    }

    @Test
    fun `toHistoryDateLabel older date current year ru`() {
        val date = ZonedDateTime.of(2026, 3, 15, 12, 0, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        toHistoryDateLabel(date, ru) shouldBe "15 марта"
    }

    @Test
    fun `toHistoryDateLabel older date current year en`() {
        val date = ZonedDateTime.of(2026, 3, 15, 12, 0, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        toHistoryDateLabel(date, en) shouldBe "15 March"
    }

    @Test
    fun `toHistoryDateLabel different year ru`() {
        val date = ZonedDateTime.of(2024, 3, 15, 12, 0, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        toHistoryDateLabel(date, ru) shouldBe "15 марта 2024"
    }

    @Test
    fun `toHistoryDateLabel different year en`() {
        val date = ZonedDateTime.of(2024, 3, 15, 12, 0, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        toHistoryDateLabel(date, en) shouldBe "15 March 2024"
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

    @Test
    fun `periodLabel current month ru matches nominative month`() {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val start = startOfMonth(now.monthValue - 1, now.year)
        val end = endOfMonth(now.monthValue - 1, now.year)
        periodLabel(PeriodLabelMode.CURRENT_MONTH, start, end, ru) shouldBe getMonthName(now.monthValue - 1, ru)
    }

    @Test
    fun `periodLabel current month en matches nominative month`() {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val start = startOfMonth(now.monthValue - 1, now.year)
        val end = endOfMonth(now.monthValue - 1, now.year)
        periodLabel(PeriodLabelMode.CURRENT_MONTH, start, end, en) shouldBe getMonthName(now.monthValue - 1, en)
    }

    @Test
    fun `periodLabel short ru uses short month`() {
        val start = startOfMonth(7, 2026)
        val end = endOfMonth(7, 2026)
        periodLabel(PeriodLabelMode.SHORT, start, end, ru) shouldBe "1-31 авг"
    }

    @Test
    fun `periodLabel short en uses short month`() {
        val start = startOfMonth(7, 2026)
        val end = endOfMonth(7, 2026)
        periodLabel(PeriodLabelMode.SHORT, start, end, en) shouldBe "1-31 Aug"
    }

    @Test
    fun `periodLabel custom ru uses full range`() {
        val start = startOfMonth(7, 2026)
        val end = endOfMonth(7, 2026)
        periodLabel(PeriodLabelMode.CUSTOM, start, end, ru) shouldBe "1 - 31 августа"
    }

    @Test
    fun `periodLabel custom en uses full range`() {
        val start = startOfMonth(7, 2026)
        val end = endOfMonth(7, 2026)
        periodLabel(PeriodLabelMode.CUSTOM, start, end, en) shouldBe "1 - 31 August"
    }

    @Test
    fun `monthOrYearLabel month ru localizes at render time`() {
        monthOrYearLabel(8, 2026, ru) shouldBe "Сентябрь"
    }

    @Test
    fun `monthOrYearLabel month en localizes at render time`() {
        monthOrYearLabel(8, 2026, en) shouldBe "September"
    }

    @Test
    fun `monthOrYearLabel year mode returns year only`() {
        monthOrYearLabel(-1, 2026, ru) shouldBe "2026"
        monthOrYearLabel(-1, 2026, en) shouldBe "2026"
    }
}