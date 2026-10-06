package com.example.marle.utils

import java.text.NumberFormat
import java.util.Locale

private val ruLocale = Locale.forLanguageTag("ru-RU")

private val moneyFormat = NumberFormat.getNumberInstance(ruLocale).apply {
    minimumFractionDigits = 0
    maximumFractionDigits = 2
}

/**
 * Форматирует сумму с учётом валюты отображения. Символ ставится перед числом
 * ($100) или после него (100 ₽) по правилу [currency].
 */
fun formatMoney(
    amount: Double,
    showSign: Boolean = false,
    currency: Currency = Currency.DEFAULT
): String {
    val sign = when {
        !showSign -> ""
        amount > 0 -> "+"
        amount < 0 -> "-"
        else -> ""
    }
    val formattedAmount = moneyFormat.format(kotlin.math.abs(amount))
    val separator = if (currency.spaced) " " else ""
    return if (currency.prefix) {
        "$sign${currency.symbol}$separator$formattedAmount"
    } else {
        "$sign$formattedAmount$separator${currency.symbol}"
    }
}

fun formatAmountEdit(amount: Double): String = moneyFormat.format(amount)

private val whitespaceRegex = Regex("[\\s\\u00A0]")

fun parseAmountEdit(text: String): Double? =
    text.replace(whitespaceRegex, "").replace(',', '.').toDoubleOrNull()