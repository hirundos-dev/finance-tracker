package com.example.marle.utils

import android.content.res.Resources
import com.example.marle.core.presentation.R
import com.example.marle.data.AppLocaleManager

/**
 * Названия месяцев и относительных дней для языка приложения.
 *
 * Значения берутся из строковых ресурсов (`values/` — русский, `values-en/` —
 * английский), поэтому [Resources] должен принадлежать контексту, обёрнутому
 * локалью приложения (см. [AppLocaleManager.wrapLocale]): у системного контекста
 * остаётся язык устройства, а не выбранный в приложении.
 *
 * Класс — обычные данные без зависимостей от Android, поэтому чистые функции
 * из [DateUtils] остаются юнит-тестируемыми: в тестах подставляется фикстура.
 */
data class MonthNames(
    val nominative: List<String>,
    val genitive: List<String>,
    val prepositional: List<String>,
    val short: List<String>,
    val today: String,
    val yesterday: String
) {
    /** Именительный падеж: «Январь» — заголовок месяца. */
    fun monthNominative(month: Int): String = nominative.getOrElse(month) { "" }

    /** Родительный падеж: «15 января» — месяц внутри даты. */
    fun monthGenitive(month: Int): String = genitive.getOrElse(month) { "" }

    /** Предложный падеж: «в сентябре». */
    fun monthPrepositional(month: Int): String = prepositional.getOrElse(month) { "" }

    /** Сокращённая форма: «авг». */
    fun monthShort(month: Int): String = short.getOrElse(month) { "" }

    companion object {
        fun from(resources: Resources): MonthNames = MonthNames(
            nominative = resources.getStringArray(R.array.month_nominative).toList(),
            genitive = resources.getStringArray(R.array.month_genitive).toList(),
            prepositional = resources.getStringArray(R.array.month_prepositional).toList(),
            short = resources.getStringArray(R.array.month_short).toList(),
            today = resources.getString(R.string.date_today),
            yesterday = resources.getString(R.string.date_yesterday)
        )
    }
}
