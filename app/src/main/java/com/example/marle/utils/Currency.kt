package com.example.marle.utils

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Валюта отображения сумм. В настройках хранится по [name] (как `theme_mode`),
 * влияет только на обозначение — суммы не конвертируются.
 *
 * @param symbol Символ валюты
 * @param prefix `true` — символ перед числом (`$100`), `false` — после (`100 ₽`)
 * @param spaced нужен ли пробел между числом и символом
 */
enum class Currency(
    val symbol: String,
    val prefix: Boolean,
    val spaced: Boolean
) {
    RUB("₽", prefix = false, spaced = true),
    USD("$", prefix = true, spaced = false),
    EUR("€", prefix = true, spaced = false),
    KZT("₸", prefix = false, spaced = true),
    BYN("Br", prefix = false, spaced = true),
    GBP("£", prefix = true, spaced = false),
    JPY("¥", prefix = true, spaced = false);

    companion object {
        /** Валюта по умолчанию и фолбэк для неизвестного сохранённого значения. */
        val DEFAULT = RUB
    }
}

/** Валюта, провайдится один раз в `MainActivity` и читается на местах вывода сумм. */
val LocalCurrency = staticCompositionLocalOf { Currency.DEFAULT }