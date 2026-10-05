package com.example.marle.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.example.marle.R
import com.example.marle.data.TransactionRepository
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.utils.AppLocaleManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import kotlinx.coroutines.flow.first

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val transactionRepository: TransactionRepository,
    private val notificationController: NotificationController,
    private val appLocaleManager: AppLocaleManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): ListenableWorker.Result = deliverReminders(
        appContext = applicationContext,
        userPreferencesRepository = userPreferencesRepository,
        transactionRepository = transactionRepository,
        notificationController = notificationController,
        appLocaleManager = appLocaleManager
    )
}

/**
 * Тело воркера, вынесенное из `doWork()` ради тестируемости.
 *
 * Ключевое здесь — **запоминается только то, что действительно отправлено.** Показывать
 * и запоминать — разные вещи. Если уведомление недоставить, `NotificationController.show()`
 * выходит молча, и без этой связки воркер всё равно записал бы флаги подавления:
 * EMPTY_DB погас бы навсегда, IDLE — до появления новой операции, BACKUP — на порог дней.
 * Возврат разрешения уже не вернул бы показ.
 *
 * Поэтому запись флагов идёт после показа: если показ упадёт, флаг не сгорит и WorkManager
 * повторит работу.
 */
internal suspend fun deliverReminders(
    appContext: Context,
    userPreferencesRepository: UserPreferencesRepository,
    transactionRepository: TransactionRepository,
    notificationController: NotificationController,
    appLocaleManager: AppLocaleManager
): ListenableWorker.Result = try {
    val today = LocalDate.now().toEpochDay()
    val firstInstall = userPreferencesRepository.getOrInitFirstInstallAt()
    val state = ReminderState(
        idleEnabled = userPreferencesRepository.idleRemindersEnabled.first(),
        idleThresholdDays = userPreferencesRepository.idleThresholdDays.first(),
        backupEnabled = userPreferencesRepository.backupRemindersEnabled.first(),
        backupThresholdDays = userPreferencesRepository.backupThresholdDays.first(),
        firstInstallAtEpochDay = firstInstall,
        lastBackupAtEpochDay = userPreferencesRepository.lastBackupAtEpochDay.first()
            .takeIf { it != -1L },
        lastTransactionDateMillis = transactionRepository.getLastTransactionDate(),
        idleShownForEpochDay = userPreferencesRepository.idleShownForEpochDay.first(),
        emptyReminderShown = userPreferencesRepository.emptyReminderShown.first(),
        backupShownAtEpochDay = userPreferencesRepository.backupShownAtEpochDay.first()
    )
    val decision = evaluate(state, today)

    if (notificationController.areNotificationsAvailable()) {
        val localized = appLocaleManager.wrapLocale(appContext)
        decision.toShow.forEach { type ->
            val title = localized.getString(type.titleRes())
            val text = localized.getString(type.textRes())
            notificationController.show(type, title, text)
        }

        userPreferencesRepository.updateReminderFlags(
            idleShownForEpochDay = decision.idleShownForEpochDay,
            emptyReminderShown = decision.emptyReminderShown,
            backupShownAtEpochDay = decision.backupShownAtEpochDay
        )
    }
    ListenableWorker.Result.success()
} catch (e: Exception) {
    ListenableWorker.Result.retry()
}

private fun ReminderType.titleRes(): Int = when (this) {
    ReminderType.IDLE -> R.string.reminder_idle_title
    ReminderType.EMPTY_DB -> R.string.reminder_empty_title
    ReminderType.BACKUP -> R.string.reminder_backup_title
}

private fun ReminderType.textRes(): Int = when (this) {
    ReminderType.IDLE -> R.string.reminder_idle_text
    ReminderType.EMPTY_DB -> R.string.reminder_empty_text
    ReminderType.BACKUP -> R.string.reminder_backup_text
}