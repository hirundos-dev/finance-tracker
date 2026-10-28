package com.example.marle.feature.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val PERIODIC_WORK_NAME = "reminders_periodic"
    private val IMMEDIATE_WORK_NAME = "reminders_immediate"

    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Переоценить напоминания прямо сейчас — вызывается при переключении тумблера,
     * когда повод мог уже накопиться (давно нет операций, база пустая).
     *
     * `setExpedited` здесь не украшение: без него «немедленно» означает «когда
     * JobManager дойдёт», а в Doze это может затянуться, и пользователь уходит с
     * экрана, не увидев реакции на только что включённый тумблер.
     *
     * Разрешение `FOREGROUND_SERVICE` отдельно объявлять не нужно — `work-runtime`
     * уже объявляет его в своём манифесте, и мердж втягивает его в приложение.
     * Квота expedited-работ на старте может быть исчерпана, тогда запрос
     * выполняется как обычная работа — хуже, но работает, поэтому
     * `RUN_AS_NON_EXPEDITED_WORK_REQUEST`, а не `FAIL`.
     */
    fun scheduleImmediate() {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}