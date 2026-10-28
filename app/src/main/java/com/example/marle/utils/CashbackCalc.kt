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

/** Порядок для виджета: самая выгодная категория первой, при равенстве — по алфавиту. */
fun sortGroupsByBestPercent(groups: List<CashbackGroup>): List<CashbackGroup> =
    groups.sortedWith(
        compareByDescending<CashbackGroup> { group -> group.banks.maxOfOrNull { it.percent } ?: 0.0 }
            .thenBy { it.category.name.lowercase() }
    )

/** Процент для интерфейса: разделитель — по локали, лишние нули не показываем. */
fun formatPercent(percent: Double, locale: Locale = Locale.getDefault()): String =
    formatAmountEdit(percent, locale) + "%"

/**
 * Ввод процента из текстового поля: принимает и `1,5`, и `1.5`, и `5`;
 * всё вне 0..100 и мусор — null (поле подсвечивается ошибкой, запись не сохраняется).
 */
fun parsePercentInput(raw: String): Double? =
    parseAmountEdit(raw)?.takeIf { it in 0.0..100.0 }

/** Ширина стопки кружков с нахлёстом: n кружков перекрываются на overlapPx каждый. */
fun bankStackWidthPx(count: Int, avatarPx: Int, overlapPx: Int): Int =
    if (count <= 0) 0 else avatarPx + (count - 1) * (avatarPx - overlapPx)

/** Сколько банков не поместилось в стопку (для бейджа «+N»). */
fun avatarOverflowCount(total: Int, max: Int): Int = (total - max).coerceAtLeast(0)

/**
 * Раскладка ряда кружков с бейджем «+N»: сколько кружков показать и сколько
 * осталось за бейджем. [maxSlots] — сколько влезает вместе с бейджем.
 * Если всё влезает без бейджа, показываем все; иначе один слот отдаём бейджу.
 */
data class AvatarRowLayout(val visible: Int, val overflow: Int)

fun buildAvatarRowLayout(total: Int, maxSlots: Int): AvatarRowLayout {
    if (total <= maxSlots) return AvatarRowLayout(visible = total, overflow = 0)
    val visible = (maxSlots - 1).coerceAtLeast(0)
    return AvatarRowLayout(visible = visible, overflow = total - visible)
}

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
