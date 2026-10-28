package com.example.marle.feature.reminders

import android.content.Context
import androidx.work.ListenableWorker
import com.example.marle.data.TransactionRepository
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.data.AppLocaleManager
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Доставка напоминаний: связь между «показали» и «запомнили, что показали».
 *
 * Уведомление может быть недоставлено — пользователь отозвал разрешение после включения
 * тумблера или заблокировал канал «Напоминания», — и тогда `show()` молча выходит. Если
 * воркер всё равно записывает флаги подавления, напоминание сгорает: EMPTY_DB — навсегда,
 * IDLE — до появления новой операции, BACKUP — на порог дней. Возврат разрешения уже не
 * вернёт показ.
 */
class ReminderDeliveryTest {

    private val prefs = mockk<UserPreferencesRepository>()
    private val transactions = mockk<TransactionRepository>()
    private val controller = mockk<NotificationController>(relaxed = true)
    private val localeManager = mockk<AppLocaleManager>()
    private val baseContext = mockk<Context>()
    private val localizedContext = mockk<Context>()

    private val today = LocalDate.now().toEpochDay()

    private fun millisOf(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /**
     * Состояние «давно не вносил операции»: последняя операция 10 дней назад.
     */
    private fun stubIdleOverdue() {
        coEvery { prefs.getOrInitFirstInstallAt() } returns today - 100
        every { prefs.idleRemindersEnabled } returns flowOf(true)
        every { prefs.idleThresholdDays } returns flowOf(7)
        every { prefs.backupRemindersEnabled } returns flowOf(false)
        every { prefs.backupThresholdDays } returns flowOf(30)
        every { prefs.lastBackupAtEpochDay } returns flowOf(-1L)
        every { prefs.idleShownForEpochDay } returns flowOf(-1L)
        every { prefs.emptyReminderShown } returns flowOf(false)
        every { prefs.backupShownAtEpochDay } returns flowOf(-1L)
        coEvery { transactions.getLastTransactionDate() } returns millisOf(today - 10)
        coEvery { prefs.updateReminderFlags(any(), any(), any()) } returns Unit
        every { localeManager.wrapLocale(any()) } returns localizedContext
        every { localizedContext.getString(any<Int>()) } returns "text"
    }

    private suspend fun deliver(): ListenableWorker.Result = deliverReminders(
        appContext = baseContext,
        userPreferencesRepository = prefs,
        transactionRepository = transactions,
        notificationController = controller,
        appLocaleManager = localeManager
    )

    @Test
    fun `notifications unavailable do not consume the reminder`() = runTest {
        stubIdleOverdue()
        every { controller.areNotificationsAvailable() } returns false

        deliver() shouldBe ListenableWorker.Result.success()

        coVerify(exactly = 0) { prefs.updateReminderFlags(any(), any(), any()) }
        verify(exactly = 0) { controller.show(any(), any(), any()) }
        // локализованные строки не нужны, если показывать нечем
        verify(exactly = 0) { localeManager.wrapLocale(any()) }
    }

    @Test
    fun `notifications available show and remember the reminder`() = runTest {
        stubIdleOverdue()
        every { controller.areNotificationsAvailable() } returns true
        every { controller.show(any(), any(), any()) } returns true

        deliver() shouldBe ListenableWorker.Result.success()

        verify(exactly = 1) { controller.show(ReminderType.IDLE, any(), any()) }
        coVerify(exactly = 1) {
            prefs.updateReminderFlags(
                idleShownForEpochDay = today - 10,
                emptyReminderShown = false,
                backupShownAtEpochDay = -1L
            )
        }
    }

    @Test
    fun `undelivered reminder does not burn its flag`() = runTest {
        // Система отказала в публикации: show() вернул false — напоминание обязано
        // остаться «невиданным», иначе оно сгорит и больше не появится.
        stubIdleOverdue()
        every { controller.areNotificationsAvailable() } returns true
        every { controller.show(any(), any(), any()) } returns false

        deliver() shouldBe ListenableWorker.Result.success()

        verify(exactly = 1) { controller.show(ReminderType.IDLE, any(), any()) }
        coVerify(exactly = 1) {
            prefs.updateReminderFlags(
                idleShownForEpochDay = -1L,
                emptyReminderShown = false,
                backupShownAtEpochDay = -1L
            )
        }
    }

    @Test
    fun `only delivered reminders move their flags`() = runTest {
        // Поводов два (давно нет операций + пора сделать бэкап), дошёл только первый.
        stubIdleOverdue()
        every { prefs.backupRemindersEnabled } returns flowOf(true)
        every { prefs.backupThresholdDays } returns flowOf(30)
        every { controller.areNotificationsAvailable() } returns true
        every { controller.show(any(), any(), any()) } answers {
            firstArg<ReminderType>() == ReminderType.IDLE
        }

        deliver() shouldBe ListenableWorker.Result.success()

        verify(exactly = 1) { controller.show(ReminderType.IDLE, any(), any()) }
        verify(exactly = 1) { controller.show(ReminderType.BACKUP, any(), any()) }
        coVerify(exactly = 1) {
            prefs.updateReminderFlags(
                idleShownForEpochDay = today - 10,
                emptyReminderShown = false,
                backupShownAtEpochDay = -1L
            )
        }
    }

    @Test
    fun `resolved reminder is cancelled`() = runTest {
        // Операция внесена сегодня: напоминание «давно не было операций» больше не правда,
        // и висящее в шторке уведомление надо снять.
        stubIdleOverdue()
        coEvery { transactions.getLastTransactionDate() } returns millisOf(today)
        every { controller.areNotificationsAvailable() } returns true

        deliver() shouldBe ListenableWorker.Result.success()

        verify(exactly = 1) { controller.cancel(ReminderType.IDLE) }
        verify(exactly = 1) { controller.cancel(ReminderType.EMPTY_DB) }
        verify(exactly = 1) { controller.cancel(ReminderType.BACKUP) }
    }

    @Test
    fun `active reminder is not cancelled`() = runTest {
        stubIdleOverdue()
        every { controller.areNotificationsAvailable() } returns true

        deliver() shouldBe ListenableWorker.Result.success()

        verify(exactly = 0) { controller.cancel(ReminderType.IDLE) }
        verify(exactly = 1) { controller.cancel(ReminderType.EMPTY_DB) }
        verify(exactly = 1) { controller.cancel(ReminderType.BACKUP) }
    }

    @Test
    fun `reminder of a disabled type is cancelled`() = runTest {
        stubIdleOverdue()
        every { prefs.idleRemindersEnabled } returns flowOf(false)
        every { controller.areNotificationsAvailable() } returns true

        deliver() shouldBe ListenableWorker.Result.success()

        verify(exactly = 1) { controller.cancel(ReminderType.IDLE) }
        verify(exactly = 1) { controller.cancel(ReminderType.EMPTY_DB) }
    }

    @Test
    fun `nothing to show still persists unchanged flags when available`() = runTest {
        // порог 30 дней при операции 10 дней назад — показывать нечего
        stubIdleOverdue()
        every { prefs.idleThresholdDays } returns flowOf(30)
        every { controller.areNotificationsAvailable() } returns true

        deliver() shouldBe ListenableWorker.Result.success()

        verify(exactly = 0) { controller.show(any(), any(), any()) }
        coVerify(exactly = 1) {
            prefs.updateReminderFlags(
                idleShownForEpochDay = -1L,
                emptyReminderShown = false,
                backupShownAtEpochDay = -1L
            )
        }
    }

    @Test
    fun `failure of availability check is not silently treated as success`() = runTest {
        stubIdleOverdue()
        every { controller.areNotificationsAvailable() } throws IllegalStateException("no channel")

        deliver() shouldBe ListenableWorker.Result.retry()
    }

    @Test
    fun `failed date read retries instead of treating the db as empty`() = runTest {
        // Ошибка чтения даты последней операции раньше выглядела как «операций нет»:
        // воркер показывал «начните учёт» и сжигал флаг EMPTY_DB. Теперь исключение
        // уходит в retry, а флаги не трогаются.
        stubIdleOverdue()
        coEvery { transactions.getLastTransactionDate() } throws IllegalStateException("db locked")

        deliver() shouldBe ListenableWorker.Result.retry()

        coVerify(exactly = 0) { prefs.updateReminderFlags(any(), any(), any()) }
    }
}