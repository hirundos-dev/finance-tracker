package com.example.marle.utils

import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.data.CashbackEntryRow
import java.time.LocalDate
import java.util.Locale
import com.example.marle.core.common.formatAmountEdit
import com.example.marle.core.common.parseAmountEdit

/** Месяц кешбэка: `month` — 0..11 (январь = 0), как в БД. */
data class CashbackPeriod(val year: Int, val month: Int)

data class BankPercent(val bank: Bank, val percent: Double)

data class CashbackGroup(val category: CashbackCategory, val banks: List<BankPercent>)

/**
 * Месяц кешбэка по смещению от текущего: 0 — текущий, 1 — следующий.
 * Через сквозной индекс месяца, чтобы декабрь переносился в январь следующего года.
 */
fun cashbackPeriod(offset: Int, today: LocalDate = LocalDate.now()): CashbackPeriod {
    val monthIndex = today.year * 12 + (today.monthValue - 1) + offset
    return CashbackPeriod(year = monthIndex.floorDiv(12), month = monthIndex.mod(12))
}

/**
 * Раскладывает записи месяца по категориям. Внутри категории банки идут по убыванию
 * процента (при равенстве — по имени), категории — по алфавиту.
 * Повтор пары банк+категория схлопывается в один элемент с максимальным процентом:
 * уникальный индекс в БД такого не допускает, но функция не должна зависеть от этого.
 */
fun buildCashbackGroups(rows: List<CashbackEntryRow>): List<CashbackGroup> =
    rows.groupBy { it.category.id }
        .map { (_, categoryRows) ->
            CashbackGroup(
                category = categoryRows.first().category,
                banks = categoryRows
                    .groupBy { it.bank.id }
                    .map { (_, bankRows) ->
                        BankPercent(bank = bankRows.first().bank, percent = bankRows.maxOf { it.percent })
                    }
                    .sortedWith(compareByDescending<BankPercent> { it.percent }.thenBy { it.bank.name })
            )
        }
        .sortedBy { it.category.name.lowercase() }

/** Стабильная перестановка: «Все траты» всегда первая, остальные — как пришли. */
fun sortCategoriesWithAllFirst(categories: List<CashbackCategory>): List<CashbackCategory> =
    categories.filter { it.presetKey == "all" } + categories.filterNot { it.presetKey == "all" }

/**
 * Порядок для виджета и списка: «Все траты» первой независимо от процента,
 * дальше — самая выгодная категория, при равенстве — по алфавиту.
 */
fun sortGroupsByBestPercent(groups: List<CashbackGroup>): List<CashbackGroup> =
    groups.sortedWith(
        compareBy<CashbackGroup> { it.category.presetKey != "all" }
            .thenByDescending { group -> group.banks.maxOfOrNull { it.percent } ?: 0.0 }
            .thenBy { it.category.name.lowercase() }
    )

/** Процент для интерфейса: разделитель — по локали, лишние нули не показываем. */
fun formatPercent(percent: Double, locale: Locale = Locale.getDefault()): String =
    formatAmountEdit(percent, locale) + "%"

/** Пилюля в списке кешбэка: все банки с одинаковым процентом собраны вместе. */
data class CashbackBankPill(val percent: Double, val banks: List<Bank>)

/**
 * Банки с равным процентом идут в одну пилюлю, с разным — в отдельные.
 * Порядок пилюль — по первому появлению процента (банки уже отсортированы
 * по убыванию процента), банки внутри пилюли сохраняют исходный порядок.
 */
fun buildBankPills(banks: List<BankPercent>): List<CashbackBankPill> =
    banks.groupBy { it.percent }
        .map { (percent, entries) -> CashbackBankPill(percent, entries.map { it.bank }) }

/**
 * Ввод процента из текстового поля: принимает и `1,5`, и `1.5`, и `5`;
 * всё вне 0..100 и мусор — null (поле подсвечивается ошибкой, запись не сохраняется).
 */
fun parsePercentInput(raw: String): Double? =
    parseAmountEdit(raw)?.takeIf { it in 0.0..100.0 }

/**
 * Числа для строки-сводки виджета: сколько категорий, сколько разных банков
 * и какой разброс процентов. `null`-проценты в разброс не попадают;
 * при пустом списке разброс не определён — оба поля `null`.
 */
data class CashbackSummary(
    val categoryCount: Int,
    val bankCount: Int,
    val minPercent: Double?,
    val maxPercent: Double?
)

fun buildCashbackSummary(groups: List<CashbackGroup>): CashbackSummary {
    val percents = groups.flatMap { group -> group.banks.map { it.percent } }
    return CashbackSummary(
        categoryCount = groups.size,
        bankCount = groups.flatMap { group -> group.banks }
            .map { it.bank.id }
            .distinct()
            .size,
        minPercent = percents.minOrNull(),
        maxPercent = percents.maxOrNull()
    )
}
