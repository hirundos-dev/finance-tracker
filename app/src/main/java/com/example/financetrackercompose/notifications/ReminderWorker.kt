package com.example.financetrackercompose.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.utils.AppLocaleManager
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

    override suspend fun doWork(): Result = try {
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
        userPreferencesRepository.updateReminderFlags(
            idleShownForEpochDay = decision.idleShownForEpochDay,
            emptyReminderShown = decision.emptyReminderShown,
            backupShownAtEpochDay = decision.backupShownAtEpochDay
        )

        val localized = appLocaleManager.wrapLocale(applicationContext)
        decision.toShow.forEach { type ->
            val title = localized.getString(type.titleRes())
            val text = localized.getString(type.textRes())
            notificationController.show(type, title, text)
        }
        Result.success()
    } catch (e: Exception) {
        Result.retry()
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
}