package com.example.marle.core.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.marle.core.common.Currency

/** Валюта, провайдится один раз в `MainActivity` и читается на местах вывода сумм. */
val LocalCurrency = staticCompositionLocalOf { Currency.DEFAULT }
