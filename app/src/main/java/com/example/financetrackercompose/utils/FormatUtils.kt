package com.example.financetrackercompose.utils

import java.text.NumberFormat
import java.util.Locale

private val ruLocale = Locale.forLanguageTag("ru-RU")

private val moneyFormat = NumberFormat.getNumberInstance(ruLocale).apply {
    minimumFractionDigits = 0
    maximumFractionDigits = 2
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

fun formatAmountEdit(amount: Double): String = moneyFormat.format(amount)

private val whitespaceRegex = Regex("[\\s\\u00A0]")

fun parseAmountEdit(text: String): Double? =
    text.replace(whitespaceRegex, "").replace(',', '.').toDoubleOrNull()