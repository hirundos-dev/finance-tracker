package com.example.marle.feature.reminders

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ReminderPolicyTest {

    private val today = 20_000L

    private fun day(daysAgo: Long): Long = today - daysAgo

    private fun millisOf(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun idleState(
        lastTxEpochDay: Long? = today - 7,
        idleShownFor: Long = -1L,
        threshold: Int = 7
    ) = ReminderState(
        idleEnabled = true,
        idleThresholdDays = threshold,
        backupEnabled = false,
        backupThresholdDays = 30,
        firstInstallAtEpochDay = 19_900L,
        lastBackupAtEpochDay = null,
        lastTransactionDateMillis = lastTxEpochDay?.let { millisOf(it) },
        idleShownForEpochDay = idleShownFor,
        emptyReminderShown = false,
        backupShownAtEpochDay = -1L
    )

    @Test
    fun `idle shows exactly at threshold`() = runTest {
        val state = idleState(lastTxEpochDay = day(7), idleShownFor = -1L)
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.IDLE)
        decision.idleShownForEpochDay shouldBe day(7)
        decision.emptyReminderShown shouldBe false
        decision.backupShownAtEpochDay shouldBe -1L
    }

    // ===== activeReminders: что обязано висеть в шторке прямо сейчас =====

    @Test
    fun `idle reminder is active while the threshold is exceeded`() = runTest {
        activeReminders(idleState(lastTxEpochDay = day(10)), today) shouldBe setOf(ReminderType.IDLE)
    }

    @Test
    fun `idle reminder stops being active after a new operation`() = runTest {
        activeReminders(idleState(lastTxEpochDay = today), today) shouldBe emptySet()
    }

    @Test
    fun `already shown idle reminder is still active`() = runTest {
        // Условие выполнено, просто пользователь его уже видел. Уведомление не устарело,
        // поэтому отменять его нельзя — повторным показом занимается evaluate().
        val state = idleState(lastTxEpochDay = day(10), idleShownFor = day(10))
        activeReminders(state, today) shouldBe setOf(ReminderType.IDLE)
    }

    @Test
    fun `empty db reminder is active until the first operation`() = runTest {
        activeReminders(idleState(lastTxEpochDay = null), today) shouldBe setOf(ReminderType.EMPTY_DB)
    }

    @Test
    fun `empty db reminder stops being active after the first operation`() = runTest {
        activeReminders(idleState(lastTxEpochDay = today), today) shouldBe emptySet()
    }

    @Test
    fun `backup reminder stops being active after a backup`() = runTest {
        val due = idleState(lastTxEpochDay = today).copy(
            backupEnabled = true,
            backupThresholdDays = 30,
            lastBackupAtEpochDay = null,
            firstInstallAtEpochDay = today - 40
        )
        activeReminders(due, today) shouldBe setOf(ReminderType.BACKUP)
        activeReminders(due.copy(lastBackupAtEpochDay = today), today) shouldBe emptySet()
    }

    @Test
    fun `disabled reminder types are never active`() = runTest {
        val state = idleState(lastTxEpochDay = day(10)).copy(
            idleEnabled = false,
            backupEnabled = false
        )
        activeReminders(state, today) shouldBe emptySet()
    }

    @Test
    fun `idle shows above threshold`() = runTest {
        val state = idleState(lastTxEpochDay = day(10), idleShownFor = -1L)
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.IDLE)
        decision.idleShownForEpochDay shouldBe day(10)
    }

    @Test
    fun `idle does not show below threshold`() = runTest {
        val state = idleState(lastTxEpochDay = day(3), idleShownFor = -1L)
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.idleShownForEpochDay shouldBe -1L
    }

    @Test
    fun `idle does not repeat for same last transaction`() = runTest {
        val state = idleState(lastTxEpochDay = day(7), idleShownFor = day(7))
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.idleShownForEpochDay shouldBe day(7)
    }

    @Test
    fun `idle shows again after new transaction crosses threshold`() = runTest {
        val previouslyShown = idleState(lastTxEpochDay = day(20), idleShownFor = day(60))
        val decision = evaluate(previouslyShown, today)
        decision.toShow shouldBe listOf(ReminderType.IDLE)
        decision.idleShownForEpochDay shouldBe day(20)
    }

    @Test
    fun `empty db shows once at threshold`() = runTest {
        val state = ReminderState(
            idleEnabled = true,
            idleThresholdDays = 7,
            backupEnabled = false,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = day(7),
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.EMPTY_DB)
        decision.emptyReminderShown shouldBe true
    }

    @Test
    fun `empty db does not show below threshold`() = runTest {
        val state = ReminderState(
            idleEnabled = true,
            idleThresholdDays = 7,
            backupEnabled = false,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = day(3),
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.emptyReminderShown shouldBe false
    }

    @Test
    fun `empty db does not repeat`() = runTest {
        val state = ReminderState(
            idleEnabled = true,
            idleThresholdDays = 7,
            backupEnabled = false,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = day(20),
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = true,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.emptyReminderShown shouldBe true
    }

    @Test
    fun `backup falls back to first install when no backup yet`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = true,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = day(31),
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.BACKUP)
        decision.backupShownAtEpochDay shouldBe today
    }

    @Test
    fun `backup does not show below threshold`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = true,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = 19_900L,
            lastBackupAtEpochDay = day(10),
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.backupShownAtEpochDay shouldBe -1L
    }

    @Test
    fun `backup does not repeat before threshold since shown`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = true,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = 19_900L,
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = today - 15
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.backupShownAtEpochDay shouldBe today - 15
    }

    @Test
    fun `backup repeats after threshold since shown`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = true,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = 19_900L,
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = today - 31
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.BACKUP)
        decision.backupShownAtEpochDay shouldBe today
    }

    @Test
    fun `idle shownFor updates only on show`() = runTest {
        val state = idleState(lastTxEpochDay = day(2), idleShownFor = 5L)
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.idleShownForEpochDay shouldBe 5L
    }

    @Test
    fun `both toggles off returns empty with flags unchanged`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = false,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = 19_900L,
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = millisOf(day(50)),
            idleShownForEpochDay = 42L,
            emptyReminderShown = false,
            backupShownAtEpochDay = 43L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.idleShownForEpochDay shouldBe 42L
        decision.emptyReminderShown shouldBe false
        decision.backupShownAtEpochDay shouldBe 43L
    }
}