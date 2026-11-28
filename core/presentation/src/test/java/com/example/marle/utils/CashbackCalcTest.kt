package com.example.marle.utils

import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.data.CashbackEntryRow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class CashbackCalcTest {

    private val ru = Locale.forLanguageTag("ru")

    private fun row(bankName: String, categoryName: String, percent: Double) = CashbackEntryRow(
        bank = Bank(id = bankName.hashCode().toLong(), name = bankName),
        category = CashbackCategory(id = categoryName.hashCode().toLong(), name = categoryName),
        percent = percent
    )

    @Test
    fun `cashback period offset zero returns the current month`() {
        cashbackPeriod(offset = 0, today = LocalDate.of(2026, 10, 18)) shouldBe CashbackPeriod(2026, 9)
    }

    @Test
    fun `cashback period offset one rolls December over to January of the next year`() {
        cashbackPeriod(offset = 1, today = LocalDate.of(2026, 12, 15)) shouldBe CashbackPeriod(2027, 0)
    }

    @Test
    fun `cashback period offset one stays inside the same year`() {
        cashbackPeriod(offset = 1, today = LocalDate.of(2026, 6, 1)) shouldBe CashbackPeriod(2026, 6)
    }

    @Test
    fun `build cashback groups returns an empty list for empty rows`() {
        buildCashbackGroups(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `build cashback groups groups rows by category and sorts banks by percent desc`() {
        val groups = buildCashbackGroups(
            listOf(
                row("ВТБ", "Продукты", 5.0),
                row("Сбербанк", "Продукты", 7.0),
                row("Т-Банк", "Продукты", 3.0)
            )
        )

        groups shouldHaveSize 1
        groups[0].category.name shouldBe "Продукты"
        groups[0].banks.map { it.bank.name } shouldBe listOf("Сбербанк", "ВТБ", "Т-Банк")
    }

    @Test
    fun `build cashback groups sorts categories by name ignoring case`() {
        val groups = buildCashbackGroups(
            listOf(
                row("ВТБ", "яблоки", 5.0),
                row("ВТБ", "Бананы", 1.0)
            )
        )

        groups.map { it.category.name } shouldBe listOf("Бананы", "яблоки")
    }

    @Test
    fun `build cashback groups keeps one bank once when the same pair appears twice`() {
        val groups = buildCashbackGroups(
            listOf(
                row("ВТБ", "Продукты", 5.0),
                row("ВТБ", "Продукты", 9.0)
            )
        )

        groups shouldHaveSize 1
        groups[0].banks shouldHaveSize 1
        groups[0].banks[0].percent shouldBe 9.0
    }

    @Test
    fun `build bank pills merges banks with equal percent`() {
        val banks = buildCashbackGroups(
            listOf(row("ВТБ", "Продукты", 5.0), row("Т-Банк", "Продукты", 5.0))
        )[0].banks

        val pills = buildBankPills(banks)

        pills shouldHaveSize 1
        pills[0].percent shouldBe 5.0
        pills[0].banks.map { it.name } shouldBe listOf("ВТБ", "Т-Банк")
    }

    @Test
    fun `build bank pills keeps different percents as separate pills in desc order`() {
        val banks = buildCashbackGroups(
            listOf(
                row("ВТБ", "Продукты", 2.0),
                row("Сбербанк", "Продукты", 5.0),
                row("Т-Банк", "Продукты", 2.0)
            )
        )[0].banks

        val pills = buildBankPills(banks)

        pills.map { it.percent } shouldBe listOf(5.0, 2.0)
        pills[0].banks.map { it.name } shouldBe listOf("Сбербанк")
        pills[1].banks.map { it.name } shouldBe listOf("ВТБ", "Т-Банк")
    }

    @Test
    fun `build bank pills returns empty list for empty banks`() {
        buildBankPills(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `sort groups by best percent orders by the top percent and breaks ties by name`() {
        val groups = buildCashbackGroups(
            listOf(
                row("ВТБ", "Аптека", 5.0),
                row("ВТБ", "Бензин", 9.0),
                row("ВТБ", "Вкусное", 5.0)
            )
        )

        sortGroupsByBestPercent(groups).map { it.category.name } shouldBe listOf("Бензин", "Аптека", "Вкусное")
    }

    @Test
    fun `all spending category stays first with the lowest percent`() {
        val bank = Bank(id = 10, name = "ВТБ")
        val allSpending = CashbackCategory(id = 1, name = "Все траты", presetKey = "all")
        val medicine = CashbackCategory(id = 2, name = "Медицина", presetKey = "medicine")
        val groups = buildCashbackGroups(
            listOf(
                CashbackEntryRow(bank = bank, category = allSpending, percent = 1.0),
                CashbackEntryRow(bank = bank, category = medicine, percent = 10.0)
            )
        )

        sortGroupsByBestPercent(groups).first().category.presetKey shouldBe "all"
    }

    @Test
    fun `sortCategoriesWithAllFirst preserves the rest of the order`() {
        val a = CashbackCategory(id = 1, name = "A")
        val all = CashbackCategory(id = 2, name = "Все траты", presetKey = "all")
        val b = CashbackCategory(id = 3, name = "B")
        val c = CashbackCategory(id = 4, name = "C")

        sortCategoriesWithAllFirst(listOf(a, all, b, c)).map { it.id } shouldBe listOf(all.id, a.id, b.id, c.id)
    }

    @Test
    fun `format percent uses the locale separator and drops the trailing fraction`() {
        formatPercent(5.0, ru) shouldBe "5%"
        formatPercent(1.5, ru) shouldBe "1,5%"
    }

    @Test
    fun `parse percent input accepts comma and dot`() {
        parsePercentInput("1,5") shouldBe 1.5
        parsePercentInput("1.5") shouldBe 1.5
        parsePercentInput("5") shouldBe 5.0
    }

    @Test
    fun `parse percent input rejects out of range and garbage`() {
        parsePercentInput("150") shouldBe null
        parsePercentInput("-5") shouldBe null
        parsePercentInput("") shouldBe null
        parsePercentInput(",") shouldBe null
        parsePercentInput("abc") shouldBe null
    }

    @Test
    fun `summary of empty groups has zero counts and undefined range`() {
        val summary = buildCashbackSummary(emptyList())

        summary.categoryCount shouldBe 0
        summary.bankCount shouldBe 0
        summary.minPercent shouldBe null
        summary.maxPercent shouldBe null
    }

    @Test
    fun `summary counts categories and distinct banks across groups`() {
        val summary = buildCashbackSummary(
            buildCashbackGroups(
                listOf(
                    row("Сбербанк", "Продукты", 5.0),
                    row("Т-Банк", "Продукты", 3.0),
                    row("Сбербанк", "Транспорт", 7.0)
                )
            )
        )

        summary.categoryCount shouldBe 2
        summary.bankCount shouldBe 2
        summary.minPercent shouldBe 3.0
        summary.maxPercent shouldBe 7.0
    }

    @Test
    fun `summary range spans min and max across all groups`() {
        val summary = buildCashbackSummary(
            buildCashbackGroups(
                listOf(
                    row("Сбербанк", "Продукты", 1.5),
                    row("Т-Банк", "Транспорт", 5.0)
                )
            )
        )

        summary.minPercent shouldBe 1.5
        summary.maxPercent shouldBe 5.0
    }
}
