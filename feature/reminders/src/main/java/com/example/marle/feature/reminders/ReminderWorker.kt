package com.example.marle.feature.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.example.marle.feature.reminders.R
import com.example.marle.data.CarCatalog
import com.example.marle.data.CarRepository
import com.example.marle.data.DueCalculator
import com.example.marle.data.TransactionRepository
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.data.AppLocaleManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val transactionRepository: TransactionRepository,
    private val carRepository: CarRepository,
    private val notificationController: NotificationController,
    private val appLocaleManager: AppLocaleManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): ListenableWorker.Result = deliverReminders(
        appContext = applicationContext,
        userPreferencesRepository = userPreferencesRepository,
        transactionRepository = transactionRepository,
        carRepository = carRepository,
        notificationController = notificationController,
        appLocaleManager = appLocaleManager
    )
}

/**
 * Тело воркера, вынесенное из `doWork()` ради тестируемости.
 *
 * Два правила, и оба про то, чтобы напоминание не врало.
 *
 * 1. **Запоминается только доставленное.** `NotificationController.show()` возвращает
 *    `Boolean`: показ может не состояться — уведомления выключены, отозвано разрешение,
 *    система отказала в публикации. Флаги подавления двигаются только для тех типов,
 *    которые действительно показаны, иначе EMPTY_DB сгорел бы навсегда, IDLE — до появления
 *    новой операции, BACKUP — на порог дней, и возврат разрешения уже не вернул бы показ.
 * 2. **Устаревшее снимается.** Типы, чьё условие перестало выполняться (`activeReminders`),
 *    отменяются: уведомление, продолжающее утверждать «давно не было операций» после того,
 *    как операции внесены, — это ложь в шторке, а `setAutoCancel(true)` убирает его только по тапу.
 */
internal suspend fun deliverReminders(
    appContext: Context,
    userPreferencesRepository: UserPreferencesRepository,
    transactionRepository: TransactionRepository,
    carRepository: CarRepository,
    notificationController: NotificationController,
    appLocaleManager: AppLocaleManager
): ListenableWorker.Result = try {
    val today = LocalDate.now().toEpochDay()
    val firstInstall = userPreferencesRepository.getOrInitFirstInstallAt()
    val state = ReminderState(
        idleEnabled = userPreferencesRepository.idleRemindersEnabled.first(),
        idleThresholdDays = IDLE_REMINDER_THRESHOLD_DAYS,
        backupEnabled = userPreferencesRepository.backupRemindersEnabled.first(),
        backupThresholdDays = BACKUP_REMINDER_THRESHOLD_DAYS,
        firstInstallAtEpochDay = firstInstall,
        lastBackupAtEpochDay = userPreferencesRepository.lastBackupAtEpochDay.first()
            .takeIf { it != -1L },
        lastTransactionDateMillis = transactionRepository.getLastTransactionDate(),
        idleShownForEpochDay = userPreferencesRepository.idleShownForEpochDay.first(),
        emptyReminderShown = userPreferencesRepository.emptyReminderShown.first(),
        backupShownAtEpochDay = userPreferencesRepository.backupShownAtEpochDay.first()
    )
    val decision = evaluate(state, today)

    val active = activeReminders(state, today)
    ReminderType.entries
        .filterNot { it in active }
        .forEach { notificationController.cancel(it) }

    if (notificationController.areNotificationsAvailable()) {
        val localized = appLocaleManager.wrapLocale(appContext)
        val shownTypes = decision.toShow.filter { type ->
            val title = localized.getString(type.titleRes())
            val text = localized.getString(type.textRes())
            notificationController.show(type, title, text)
        }.toSet()

        deliverCarReminders(
            carRepository = carRepository,
            userPreferencesRepository = userPreferencesRepository,
            notificationController = notificationController,
            localized = localized,
            todayEpochDay = today
        )

        userPreferencesRepository.updateReminderFlags(
            idleShownForEpochDay = if (ReminderType.IDLE in shownTypes) {
                decision.idleShownForEpochDay
            } else {
                state.idleShownForEpochDay
            },
            emptyReminderShown = if (ReminderType.EMPTY_DB in shownTypes) {
                decision.emptyReminderShown
            } else {
                state.emptyReminderShown
            },
            backupShownAtEpochDay = if (ReminderType.BACKUP in shownTypes) {
                decision.backupShownAtEpochDay
            } else {
                state.backupShownAtEpochDay
            }
        )
    }
    ListenableWorker.Result.success()
} catch (e: CancellationException) {
    // Отмена воркера (переустановка периода, лимиты) — не сбой: retry() перезапустил бы
    // того, кого уже отменили. Пробрасываем, как в safeLaunch/BackupViewModel.
    throw e
} catch (e: Exception) {
    ListenableWorker.Result.retry()
}

/**
 * Напоминания по работам авто-журнала.
 *
 * Работает только для машин, которые есть в каталоге: для чужого двигателя
 * `CarCatalog.golf5` бросит исключение, а воркер уйдёт в `retry()`.
 *
 * Метка показа пишется только для доставленных уведомлений: без разрешения на
 * уведомления показ не состоится, и «просроченное масло» должно напомнить
 * снова, когда разрешение вернут.
 */
private suspend fun deliverCarReminders(
    carRepository: CarRepository,
    userPreferencesRepository: UserPreferencesRepository,
    notificationController: NotificationController,
    localized: Context,
    todayEpochDay: Long
) {
    val car = carRepository.getCar() ?: return
    if (car.engineCode != CarCatalog.GOLF5_BCA_ENGINE) return

    val spec = CarCatalog.golf5(car.engineCode, car.gearbox)
    val due = DueCalculator.computeFor(
        works = spec.works,
        records = carRepository.getRecords(car.id),
        recordWorks = carRepository.getWorks(car.id),
        odometerKm = car.odometerKm,
        todayEpochDay = todayEpochDay
    )
    val shownAt = userPreferencesRepository.carReminderShownAt.first()
    val notifications = CarReminderBuilder.build(due, shownAt, todayEpochDay)

    // Работа, чей срок снова в порядке, теряет уведомление: в шторке не должно
    // висеть «пора менять масло» после замены.
    val urgent = notifications.map { it.workKey }.toSet()
    due.filter { it.workKey !in urgent }
        .forEach { notificationController.cancelCar(it.workKey) }

    val delivered = notifications.filter { notification ->
        notificationController.showCar(
            workKey = notification.workKey,
            title = notification.title,
            text = carNotificationText(localized, notification)
        )
    }
    if (delivered.isNotEmpty()) {
        userPreferencesRepository.setCarReminderShownAt(
            shownAt + delivered.associate { it.workKey to todayEpochDay }
        )
    }
}

/**
 * Текст уведомления: показываем то измерение, которое и подошло к порогу.
 * У работы с интервалом по км и по месяцам одновременно остаток «10 000 км»
 * при «осталось 7 дней» бесполезен — важен срок.
 */
private fun carNotificationText(context: Context, notification: CarNotification): String {
    val km = notification.remainingKm
    val days = notification.remainingDays
    return when {
        km != null && km < 0 -> context.getString(R.string.car_reminder_km_overdue, -km)
        days != null && days < 0 ->
            context.getString(R.string.car_reminder_days_overdue, -days.toInt())
        km != null && km <= DueCalculator.WARN_KM ->
            context.getString(R.string.car_reminder_km_left, km)
        days != null && days <= DueCalculator.WARN_DAYS ->
            context.getString(R.string.car_reminder_days_left, days.toInt())
        km != null -> context.getString(R.string.car_reminder_km_left, km)
        days != null -> context.getString(R.string.car_reminder_days_left, days.toInt())
        else -> ""
    }
}

private fun ReminderType.titleRes(): Int = when (this) {    ReminderType.IDLE -> R.string.reminder_idle_title
    ReminderType.EMPTY_DB -> R.string.reminder_empty_title
    ReminderType.BACKUP -> R.string.reminder_backup_title
}

private fun ReminderType.textRes(): Int = when (this) {
    ReminderType.IDLE -> R.string.reminder_idle_text
    ReminderType.EMPTY_DB -> R.string.reminder_empty_text
    ReminderType.BACKUP -> R.string.reminder_backup_text
}