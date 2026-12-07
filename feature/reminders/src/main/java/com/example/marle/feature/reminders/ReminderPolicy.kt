package com.example.marle.feature.reminders

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Фиксированные пороги напоминаний. Пользователь их больше не выбирает:
 * экран «Уведомления» содержит только тумблеры (макет 7121:37724).
 * [ReminderState] по-прежнему принимает порог параметром — это делает политику
 * проверяемой без обращения к настройкам.
 */
const val IDLE_REMINDER_THRESHOLD_DAYS = 7
const val BACKUP_REMINDER_THRESHOLD_DAYS = 14

data class ReminderState(
    val idleEnabled: Boolean,
    val idleThresholdDays: Int,
    val backupEnabled: Boolean,
    val backupThresholdDays: Int,
    val firstInstallAtEpochDay: Long,
    val lastBackupAtEpochDay: Long?,
    val lastTransactionDateMillis: Long?,
    val idleShownForEpochDay: Long,
    val emptyReminderShown: Boolean,
    val backupShownAtEpochDay: Long
)

enum class ReminderType { IDLE, EMPTY_DB, BACKUP }

data class ReminderDecision(
    val toShow: List<ReminderType>,
    val idleShownForEpochDay: Long,
    val emptyReminderShown: Boolean,
    val backupShownAtEpochDay: Long
)

fun millisToEpochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

/** Условие «давно не было операций», без учёта флага «уже показывали». */
private fun idleDue(state: ReminderState, todayEpochDay: Long): Boolean {
    val lastTxDay = state.lastTransactionDateMillis?.let { millisToEpochDay(it) } ?: return false
    return todayEpochDay - lastTxDay >= state.idleThresholdDays
}

/** Условие «учёт так и не начат»: операций нет вовсе. */
private fun emptyDbDue(state: ReminderState, todayEpochDay: Long): Boolean {
    if (state.lastTransactionDateMillis != null) return false
    return todayEpochDay - state.firstInstallAtEpochDay >= state.idleThresholdDays
}

/** Условие «пора сделать бэкап». */
private fun backupDue(state: ReminderState, todayEpochDay: Long): Boolean {
    val base = state.lastBackupAtEpochDay ?: state.firstInstallAtEpochDay
    return todayEpochDay - base >= state.backupThresholdDays
}

/**
 * Типы напоминаний, чьё условие выполнено **сейчас** — без учёта флагов «уже показывали».
 *
 * Нужно для отмены устаревших уведомлений: как только условие перестало выполняться
 * (появилась первая операция, сделан бэкап, выключен тумблер), висящее в шторке
 * уведомление обязано исчезнуть — иначе оно продолжает утверждать неправду.
 * Отдельная функция, а не вывод из [evaluate], потому что [evaluate] отвечает на другой
 * вопрос: «пора ли показать то, чего пользователь ещё не видел».
 */
fun activeReminders(state: ReminderState, todayEpochDay: Long): Set<ReminderType> = buildSet {
    if (state.idleEnabled) {
        if (idleDue(state, todayEpochDay)) {
            add(ReminderType.IDLE)
        } else if (emptyDbDue(state, todayEpochDay)) {
            add(ReminderType.EMPTY_DB)
        }
    }
    if (state.backupEnabled && backupDue(state, todayEpochDay)) {
        add(ReminderType.BACKUP)
    }
}

fun evaluate(state: ReminderState, todayEpochDay: Long): ReminderDecision {
    var idleShownFor = state.idleShownForEpochDay
    var emptyShown = state.emptyReminderShown
    var backupShownAt = state.backupShownAtEpochDay
    val toShow = mutableListOf<ReminderType>()

    if (state.idleEnabled) {
        val lastTxDay = state.lastTransactionDateMillis?.let { millisToEpochDay(it) }
        if (lastTxDay != null) {
            if (idleDue(state, todayEpochDay) && state.idleShownForEpochDay != lastTxDay) {
                toShow += ReminderType.IDLE
                idleShownFor = lastTxDay
            }
        } else {
            if (emptyDbDue(state, todayEpochDay) && !state.emptyReminderShown) {
                toShow += ReminderType.EMPTY_DB
                emptyShown = true
            }
        }
    }

    if (state.backupEnabled) {
        val canShowAgain = state.backupShownAtEpochDay == -1L ||
            (todayEpochDay - state.backupShownAtEpochDay) >= state.backupThresholdDays
        if (backupDue(state, todayEpochDay) && canShowAgain) {
            toShow += ReminderType.BACKUP
            backupShownAt = todayEpochDay
        }
    }

    return ReminderDecision(toShow, idleShownFor, emptyShown, backupShownAt)
}