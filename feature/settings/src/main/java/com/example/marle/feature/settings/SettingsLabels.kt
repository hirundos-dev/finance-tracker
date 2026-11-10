package com.example.marle.feature.settings

import androidx.annotation.StringRes
import com.example.marle.core.common.Currency
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.ThemeMode

/** Подписи текущих значений в настройках: макет показывает их вместо статичных описаний. */
@StringRes
internal fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@StringRes
internal fun LanguageMode.labelRes(): Int = when (this) {
    LanguageMode.SYSTEM -> R.string.language_system
    LanguageMode.RU -> R.string.language_russian
    LanguageMode.EN -> R.string.language_english
}

@StringRes
internal fun Currency.labelRes(): Int = when (this) {
    Currency.RUB -> R.string.currency_rub
    Currency.USD -> R.string.currency_usd
    Currency.EUR -> R.string.currency_eur
    Currency.KZT -> R.string.currency_kzt
    Currency.BYN -> R.string.currency_byn
    Currency.GBP -> R.string.currency_gbp
    Currency.JPY -> R.string.currency_jpy
}
