package com.example.marle.feature.transactions

import com.example.marle.utils.MonthNames

/**
 * Фикстуры вместо строковых ресурсов: Robolectric в проекте нет, поэтому в
 * JVM-тестах настоящие `Resources` недоступны.
 *
 * Содержимое самих ресурсов проверяет instrumented-тест `MonthNamesResourcesTest`.
 */
val ruMonthNames = MonthNames(
    nominative = listOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    ),
    genitive = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    ),
    prepositional = listOf(
        "январе", "феврале", "марте", "апреле", "мае", "июне",
        "июле", "августе", "сентябре", "октябре", "ноябре", "декабре"
    ),
    short = listOf(
        "янв", "фев", "мар", "апр", "май", "июн",
        "июл", "авг", "сен", "окт", "ноя", "дек"
    ),
    today = "Сегодня",
    yesterday = "Вчера"
)

val enMonthNames = MonthNames(
    nominative = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    ),
    genitive = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    ),
    prepositional = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    ),
    short = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    ),
    today = "Today",
    yesterday = "Yesterday"
)
