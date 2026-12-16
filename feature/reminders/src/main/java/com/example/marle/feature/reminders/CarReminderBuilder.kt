package com.example.marle.feature.reminders

import com.example.marle.data.DueItem
import com.example.marle.data.DueLevel

/**
 * Готовое уведомление о работе по машине. Текст собирает воркер из ресурсов,
 * а здесь остаётся только то, что нужно для выбора строки: остаток и признак просрочки.
 */
internal data class CarNotification(
    val workKey: String,
    val title: String,
    val remainingKm: Int?,
    val remainingDays: Long?,
    val isOverdue: Boolean
)

/**
 * Отбор работ, о которых стоит напомнить.
 *
 * Напоминаем только о тех работах, где срок уже подошёл ([DueLevel.SOON]) или прошёл
 * ([DueLevel.OVERDUE]). Работы без истории (`NO_DATA`) молчат: каталог знает интервал,
 * но не знает, когда деталь меняли в прошлый раз, — напоминание было бы выдумкой.
 *
 * Повторное напоминание об одной работе — не чаще [MIN_INTERVAL_DAYS] дней: сроки
 * считаются в километрах и месяцах, и ежедневное уведомление «пора менять масло»
 * ничего не добавляет, кроме раздражения. Метка показа хранится по ключу работы,
 * поэтому «просроченное масло» не заглушает «просроченные колодки».
 */
internal object CarReminderBuilder {

    const val MIN_INTERVAL_DAYS = 7L

    fun build(
        due: List<DueItem>,
        shownAt: Map<String, Long>,
        todayEpochDay: Long
    ): List<CarNotification> = due
        .filter { it.level == DueLevel.OVERDUE || it.level == DueLevel.SOON }
        .filter { item ->
            val lastShown = shownAt[item.workKey] ?: return@filter true
            todayEpochDay - lastShown >= MIN_INTERVAL_DAYS
        }
        .map { item ->
            CarNotification(
                workKey = item.workKey,
                title = item.title,
                remainingKm = item.remainingKm,
                remainingDays = item.remainingDays,
                isOverdue = item.level == DueLevel.OVERDUE
            )
        }
}
