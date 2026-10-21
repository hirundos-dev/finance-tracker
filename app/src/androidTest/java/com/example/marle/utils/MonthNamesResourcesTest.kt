package com.example.marle.utils

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/**
 * Проверка самих строковых ресурсов: в приложении нет Robolectric, поэтому в
 * юнит-тестах настоящие `Resources` недоступны и месяцы подставляются фикстурой.
 * Здесь проверяется, что в `values/` и `values-en/` лежат ожидаемые формы месяцев.
 */
@RunWith(AndroidJUnit4::class)
class MonthNamesResourcesTest {

    private fun namesFor(locale: Locale): MonthNames {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(context.resources.configuration).apply { setLocale(locale) }
        return MonthNames.from(context.createConfigurationContext(configuration).resources)
    }

    @Test
    fun russianMonthNames() {
        val names = namesFor(Locale.forLanguageTag("ru"))

        assertEquals(
            listOf(
                "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
                "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
            ),
            names.nominative
        )
        assertEquals(
            listOf(
                "января", "февраля", "марта", "апреля", "мая", "июня",
                "июля", "августа", "сентября", "октября", "ноября", "декабря"
            ),
            names.genitive
        )
        assertEquals(
            listOf(
                "январе", "феврале", "марте", "апреле", "мае", "июне",
                "июле", "августе", "сентябре", "октябре", "ноябре", "декабре"
            ),
            names.prepositional
        )
        assertEquals(
            listOf(
                "янв", "фев", "мар", "апр", "май", "июн",
                "июл", "авг", "сен", "окт", "ноя", "дек"
            ),
            names.short
        )
        assertEquals("Сегодня", names.today)
        assertEquals("Вчера", names.yesterday)
    }

    @Test
    fun englishMonthNames() {
        val names = namesFor(Locale.forLanguageTag("en"))

        val full = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        assertEquals(full, names.nominative)
        assertEquals(full, names.genitive)
        assertEquals(full, names.prepositional)
        assertEquals(
            listOf(
                "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
            ),
            names.short
        )
        assertEquals("Today", names.today)
        assertEquals("Yesterday", names.yesterday)
    }

    @Test
    fun monthOutOfRangeIsEmpty() {
        val names = namesFor(Locale.forLanguageTag("ru"))

        assertEquals("", names.monthNominative(12))
        assertEquals("", names.monthNominative(-1))
        assertEquals("", names.monthGenitive(12))
        assertEquals("", names.monthPrepositional(12))
        assertEquals("", names.monthShort(12))
    }
}
