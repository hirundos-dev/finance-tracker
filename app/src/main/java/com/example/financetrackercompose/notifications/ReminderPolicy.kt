package com.example.financetrackercompose.notifications

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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

fun evaluate(state: ReminderState, todayEpochDay: Long): ReminderDecision {
    var idleShownFor = state.idleShownForEpochDay
    var emptyShown = state.emptyReminderShown
    var backupShownAt = state.backupShownAtEpochDay
    val toShow = mutableListOf<ReminderType>()

    if (state.idleEnabled) {
        val lastTxDay = state.lastTransactionDateMillis?.let { millisToEpochDay(it) }
        if (lastTxDay != null) {
            val idleDays = todayEpochDay - lastTxDay
            if (idleDays >= state.idleThresholdDays && state.idleShownForEpochDay != lastTxDay) {
                toShow += ReminderType.IDLE
                idleShownFor = lastTxDay
            }
        } else {
            val sinceInstallDays = todayEpochDay - state.firstInstallAtEpochDay
            if (sinceInstallDays >= state.idleThresholdDays && !state.emptyReminderShown) {
                toShow += ReminderType.EMPTY_DB
                emptyShown = true
            }
        }
    }

    if (state.backupEnabled) {
        val base = state.lastBackupAtEpochDay ?: state.firstInstallAtEpochDay
        val backupDays = todayEpochDay - base
        val canShowAgain = state.backupShownAtEpochDay == -1L ||
            (todayEpochDay - state.backupShownAtEpochDay) >= state.backupThresholdDays
        if (backupDays >= state.backupThresholdDays && canShowAgain) {
            toShow += ReminderType.BACKUP
            backupShownAt = todayEpochDay
        }
    }

    return ReminderDecision(toShow, idleShownFor, emptyShown, backupShownAt)
}