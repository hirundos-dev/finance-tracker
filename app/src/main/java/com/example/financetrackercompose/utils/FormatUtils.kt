package com.example.financetrackercompose.utils

import java.text.NumberFormat
import java.util.Locale

const val DEFAULT_UNIT = "опер."

private val moneyFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru")).apply {
    minimumFractionDigits = 0
    maximumFractionDigits = 2
}

private val currencyFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru")).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}

private fun numberFormat(decimals: Int): NumberFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru")).apply {
    minimumFractionDigits = decimals
    maximumFractionDigits = decimals
}

/**
 * Форматирует число в валюту с пробелами каждые 3 цифры
 * @param amount Сумма для форматирования
 * @param showSign Показывать ли знак (+/-)
 * @param currency Валюта (по умолчанию "₽")
 * @return Отформатированная строка
 * 
 * Примеры:
 * formatMoney(1234.56) -> "1 234.56 ₽"
 * formatMoney(1000.0) -> "1 000 ₽"
 * formatMoney(1234.56, showSign = true) -> "+1 234.56 ₽"
 * formatMoney(1000000, currency = "$") -> "1 000 000 $"
 */
fun formatMoney(
    amount: Double,
    showSign: Boolean = false,
    currency: String = "₽"
): String {
    val sign = when {
        !showSign -> ""
        amount > 0 -> "+"
        amount < 0 -> "-"
        else -> ""
    }
    val absoluteAmount = kotlin.math.abs(amount)

    val formattedAmount = moneyFormat.format(absoluteAmount)

    return buildString {
        if (sign.isNotEmpty()) append(sign)
        append(formattedAmount)
        append(" ")
        append(currency)
    }
}

/**
 * Форматирует число с пробелами каждые 3 цифры
 * @param number Число для форматирования
 * @param decimals Количество знаков после запятой (по умолчанию 2)
 * @return Отформатированная строка
 * 
 * Примеры:
 * formatNumber(1234567.89) -> "1 234 567.89"
 * formatNumber(1000, decimals = 0) -> "1 000"
 */
fun formatNumber(
    number: Double,
    decimals: Int = 2
): String {
    return numberFormat(decimals).format(number)
}

/**
 * Форматирует процент
 * @param value Значение процента
 * @param showSign Показывать ли знак (+/-)
 * @return Отформатированная строка
 * 
 * Примеры:
 * formatPercent(12.5) -> "12.5%"
 * formatPercent(12.5, showSign = true) -> "+12.5%"
 */
fun formatPercent(
    value: Double,
    showSign: Boolean = false,
    decimals: Int = 2
): String {
    val sign = when {
        showSign && value > 0 -> "+"
        showSign && value < 0 -> "-"
        else -> ""
    }
    val absoluteValue = kotlin.math.abs(value)
    val formattedValue = String.format(Locale.US, "%.${decimals}f", absoluteValue)
        .replace(',', '.')
        .trimEnd('0')
        .trimEnd('.')

    return "$sign$formattedValue%"
}

/**
 * Форматирует количество операций
 * @param count Количество
 * @param unit Единица измерения (по умолчанию "опер.")
 * @return Отформатированная строка
 */
fun formatAmountEdit(amount: Double): String = moneyFormat.format(amount)

fun parseAmountEdit(text: String): Double? =
    text.replace(Regex("[\\s\\u00A0]"), "").replace(',', '.').toDoubleOrNull()

fun formatCount(
    count: Int,
    unit: String = DEFAULT_UNIT
): String {
    val formattedCount = count.toString()
        .reversed()
        .chunked(3)
        .joinToString(" ")
        .reversed()

    return "$formattedCount $unit"
}