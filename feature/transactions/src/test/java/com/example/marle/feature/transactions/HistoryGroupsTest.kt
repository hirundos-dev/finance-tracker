package com.example.marle.feature.transactions

import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate

class HistoryGroupsTest {

    private fun atStartOfDay(date: LocalDate): Long =
        date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun tx(date: LocalDate, id: Long) = Transaction(
        id = id,
        amountMinor = 10_000L,
        category = "Cat",
        type = TransactionType.EXPENSE,
        date = atStartOfDay(date),
        note = "note $id"
    )

    private val now = LocalDate.of(2026, 9, 14)

    @Test
    fun `buildDayGroups empty returns empty list`() {
        buildDayGroups(emptyList(), now, ruMonthNames) shouldBe emptyList()
    }

    @Test
    fun `buildDayGroups single transaction`() {
        val groups = buildDayGroups(listOf(tx(LocalDate.of(2026, 9, 14), 1)), now, ruMonthNames)
        groups.size shouldBe 1
        groups[0].label shouldBe "Сегодня"
        groups[0].firstIndex shouldBe 0
        groups[0].lastIndex shouldBe 0
        groups[0].transactions.map { it.id } shouldBe listOf(1L)
    }

    @Test
    fun `buildDayGroups splits by day labels`() {
        val items = listOf(
            tx(LocalDate.of(2026, 9, 14), 1),
            tx(LocalDate.of(2026, 9, 13), 2),
            tx(LocalDate.of(2026, 9, 12), 3)
        )
        val groups = buildDayGroups(items, now, ruMonthNames)
        groups.map { it.label } shouldBe listOf("Сегодня", "Вчера", "12 сентября")
        groups.map { it.firstIndex } shouldBe listOf(0, 1, 2)
        groups.map { it.lastIndex } shouldBe listOf(0, 1, 2)
    }

    @Test
    fun `buildDayGroups merges same day items into one group`() {
        val items = listOf(
            tx(LocalDate.of(2026, 9, 14), 1),
            tx(LocalDate.of(2026, 9, 14), 2),
            tx(LocalDate.of(2026, 9, 13), 3)
        )
        val groups = buildDayGroups(items, now, ruMonthNames)
        groups.size shouldBe 2
        groups[0].transactions.map { it.id } shouldBe listOf(1L, 2L)
        groups[1].firstIndex shouldBe 2
    }

    @Test
    fun `appendDayGroups with empty prev builds from scratch`() {
        val items = listOf(
            tx(LocalDate.of(2026, 9, 13), 1),
            tx(LocalDate.of(2026, 9, 12), 2)
        )
        val groups = appendDayGroups(emptyList(), items, now, ruMonthNames)
        groups.map { it.label } shouldBe listOf("Вчера", "12 сентября")
    }

    @Test
    fun `appendDayGroups appends new group when label differs`() {
        val prev = buildDayGroups(listOf(tx(LocalDate.of(2026, 9, 14), 1)), now, ruMonthNames)
        val next = appendDayGroups(prev, listOf(tx(LocalDate.of(2026, 9, 13), 2)), now, ruMonthNames)
        next.map { it.label } shouldBe listOf("Сегодня", "Вчера")
        next[1].firstIndex shouldBe 1
        next[1].lastIndex shouldBe 1
    }

    @Test
    fun `appendDayGroups merges into last group when label equals`() {
        val prev = buildDayGroups(listOf(tx(LocalDate.of(2026, 9, 13), 1)), now, ruMonthNames)
        val next = appendDayGroups(prev, listOf(tx(LocalDate.of(2026, 9, 13), 2)), now, ruMonthNames)
        next.size shouldBe 1
        next[0].transactions.map { it.id } shouldBe listOf(1L, 2L)
        next[0].lastIndex shouldBe 1
    }

    @Test
    fun `appendDayGroups merges partial tail into last group`() {
        val prev = buildDayGroups(listOf(tx(LocalDate.of(2026, 9, 13), 1)), now, ruMonthNames)
        val tail = listOf(
            tx(LocalDate.of(2026, 9, 13), 2),
            tx(LocalDate.of(2026, 9, 12), 3)
        )
        val next = appendDayGroups(prev, tail, now, ruMonthNames)
        next.map { it.label } shouldBe listOf("Вчера", "12 сентября")
        next[0].transactions.map { it.id } shouldBe listOf(1L, 2L)
        next[1].firstIndex shouldBe 2
        next[1].lastIndex shouldBe 2
    }
}