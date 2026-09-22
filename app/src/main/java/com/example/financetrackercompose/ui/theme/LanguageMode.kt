package com.example.financetrackercompose.ui.theme

import java.util.Locale

enum class LanguageMode {
    SYSTEM,
    RU,
    EN;

    fun toLocale(systemLocale: Locale): Locale = when (this) {
        SYSTEM -> systemLocale
        RU -> Locale.forLanguageTag("ru")
        EN -> Locale.forLanguageTag("en")
    }
}