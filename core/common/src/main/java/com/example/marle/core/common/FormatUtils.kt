package com.example.marle.core.common

import java.text.NumberFormat
import java.util.Locale

/**
 * Новый форматтер на каждый вызов: `NumberFormat` не потокобезопасен, а локаль
 * пользователь может сменить на лету (`Locale.setDefault`), поэтому кэш
 * неминуемо устареет.
 */
private fun moneyFormatter(locale: Locale): NumberFormat =
    NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

/**
 * Форматирует сумму: само число — по правилам [locale] (до двух знаков после
 * разделителя), символ валюты — по правилам [Currency] (сторона и пробел задаёт
 * сама валюта, а не локаль).
 *
 * При [showSign] знак `+`/`-` печатается перед символом валюты: `-92 000 ₽`.
 *
 * @param amount сумма; её модуль попадает в число, знак — по [showSign]
 * @param showSign добавлять `+`/`-` перед числом
 * @param currency валюта: символ, сторона и пробел
 * @param locale локаль форматирования; по умолчанию — выбранная в приложении
 */
fun formatMoney(
    amount: Double,
    showSign: Boolean = false,
    currency: Currency = Currency.DEFAULT,
    locale: Locale = Locale.getDefault()
): String {
    val formatted = moneyFormatter(locale).format(kotlin.math.abs(amount))
    val sign = when {
        !showSign -> ""
        amount > 0 -> "+"
        amount < 0 -> "-"
        else -> ""
    }
    val separator = if (currency.spaced) " " else ""
    return if (currency.prefix) {
        "$sign${currency.symbol}$separator$formatted"
    } else {
        "$sign$formatted$separator${currency.symbol}"
    }
}

/** Формат суммы для поля ввода (без валюты), по правилам локали. */
fun formatAmountEdit(amount: Double, locale: Locale = Locale.getDefault()): String =
    moneyFormatter(locale).format(amount)

private val whitespaceRegex = Regex("[\\s\\u00A0\\u202F]")

/**
 * Разбирает введённую сумму независимо от локали. Поддерживает `1234.5`,
 * `1234,5`, `1 234,5`, `1,234.56`, `1.234,56`: при наличии обоих разделителей
 * десятичным считается последний, остальные — группировка; при одном — он и
 * есть десятичный. Возвращает `null`, если число не разобрано.
 */
fun parseAmountEdit(text: String): Double? {
    val cleaned = text.trim().replace(whitespaceRegex, "")
    if (cleaned.isEmpty()) return null

    val lastComma = cleaned.lastIndexOf(',')
    val lastDot = cleaned.lastIndexOf('.')
    val normalized = when {
        lastComma >= 0 && lastDot >= 0 ->
            if (lastComma > lastDot) cleaned.replace(".", "").replace(',', '.')
            else cleaned.replace(",", "")
        lastComma >= 0 -> cleaned.replace(',', '.')
        else -> cleaned
    }
    return normalized.toDoubleOrNull()
}