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
 * Форматирует сумму в копейках: само число — по правилам [locale] (до двух знаков
 * после разделителя), символ валюты — по правилам [Currency] (сторона и пробел
 * задаёт сама валюта, а не локаль).
 *
 * При [showSign] знак `+`/`-` печатается перед символом валюты: `-92 000 ₽`.
 *
 * @param minor сумма в минорных единицах (копейках); её модуль попадает в число,
 *   знак — по [showSign]
 * @param showSign добавлять `+`/`-` перед числом
 * @param currency валюта: символ, сторона и пробел
 * @param locale локаль форматирования; по умолчанию — выбранная в приложении
 */
fun formatMoney(
    minor: Long,
    showSign: Boolean = false,
    currency: Currency = Currency.DEFAULT,
    locale: Locale = Locale.getDefault()
): String {
    val formatted = moneyFormatter(locale).format(minorToDecimal(minor).abs())
    val sign = when {
        !showSign -> ""
        minor > 0 -> "+"
        minor < 0 -> "-"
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

/** Формат суммы в копейках для поля ввода (без валюты), по правилам локали. */
fun formatMoneyEdit(minor: Long, locale: Locale = Locale.getDefault()): String =
    moneyFormatter(locale).format(minorToDecimal(minor))

private val whitespaceRegex = Regex("[\\s\\u00A0\\u202F]")

/**
 * Нормализует разделители введённой суммы независимо от локали. Поддерживает
 * `1234.5`, `1234,5`, `1 234,5`, `1,234.56`, `1.234,56`: при наличии обоих
 * разделителей десятичным считается последний, остальные — группировка; при
 * одном — он и есть десятичный. Возвращает `null`, если строка пустая.
 */
private fun normalizeAmountSeparators(text: String): String? {
    val cleaned = text.trim().replace(whitespaceRegex, "")
    if (cleaned.isEmpty()) return null

    val lastComma = cleaned.lastIndexOf(',')
    val lastDot = cleaned.lastIndexOf('.')
    return when {
        lastComma >= 0 && lastDot >= 0 ->
            if (lastComma > lastDot) cleaned.replace(".", "").replace(',', '.')
            else cleaned.replace(",", "")
        lastComma >= 0 -> cleaned.replace(',', '.')
        else -> cleaned
    }
}

/**
 * Разбирает введённую сумму независимо от локали (см. [normalizeAmountSeparators])
 * и возвращает её в копейках с округлением HALF_UP: `2,675` → `268`.
 * Возвращает `null`, если число не разобрано или не помещается в `Long`.
 */
fun parseMoneyEdit(text: String): Long? {
    val normalized = normalizeAmountSeparators(text) ?: return null
    val decimal = normalized.toBigDecimalOrNull() ?: return null
    return runCatching { decimal.toMinorUnits() }.getOrNull()
}

/**
 * Разбирает введённую сумму независимо от локали (см. [normalizeAmountSeparators]).
 * Возвращает `null`, если число не разобрано. Для денег используйте
 * [parseMoneyEdit] — эта функция осталась для процентов кешбэка.
 */
fun parseAmountEdit(text: String): Double? =
    normalizeAmountSeparators(text)?.toDoubleOrNull()