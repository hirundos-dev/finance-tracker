package com.example.marle.viewmodels

import android.content.Context
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.notifications.ReminderScheduler
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemindersViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: UserPreferencesRepository
    private lateinit var scheduler: ReminderScheduler
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var viewModel: RemindersViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.idleRemindersEnabled } returns MutableStateFlow(false)
        every { repository.idleThresholdDays } returns MutableStateFlow(7)
        every { repository.backupRemindersEnabled } returns MutableStateFlow(false)
        every { repository.backupThresholdDays } returns MutableStateFlow(30)
        scheduler = mockk(relaxed = true)
        context = mockk(relaxed = true)
        every { context.getString(any()) } returns "stub"
        eventHelper = EventHelper()
        viewModel = RemindersViewModel(repository, scheduler, context, eventHelper)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `setIdleEnabled persists and schedules immediate check on enable`() = runTest {
        viewModel.setIdleEnabled(true)

        coVerify { repository.setIdleRemindersEnabled(true) }
        verify { scheduler.scheduleImmediate() }
    }

    @Test
    fun `setIdleEnabled failure does not schedule and reports error`() = runTest {
        // Настройка не сохранилась — пересчитывать напоминания по ней нельзя,
        // и падать тоже: раньше исключение в viewModelScope роняло процесс.
        coEvery { repository.setIdleRemindersEnabled(any()) } throws IllegalStateException("no space")

        eventHelper.events.test {
            viewModel.setIdleEnabled(true)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }

        verify(exactly = 0) { scheduler.scheduleImmediate() }
    }

    @Test
    fun `setIdleEnabled false does not schedule immediate check`() = runTest {
        viewModel.setIdleEnabled(false)

        coVerify { repository.setIdleRemindersEnabled(false) }
        verify(exactly = 0) { scheduler.scheduleImmediate() }
    }

    @Test
    fun `setBackupEnabled schedules immediate check only on enable`() = runTest {
        viewModel.setBackupEnabled(true)
        viewModel.setBackupEnabled(false)

        coVerify { repository.setBackupRemindersEnabled(true) }
        coVerify { repository.setBackupRemindersEnabled(false) }
        verify(exactly = 1) { scheduler.scheduleImmediate() }
    }

    @Test
    fun `setIdleThreshold persists threshold`() = runTest {
        viewModel.setIdleThreshold(14)

        coVerify { repository.setIdleThresholdDays(14) }
    }

    @Test
    fun `setBackupThreshold persists threshold`() = runTest {
        viewModel.setBackupThreshold(60)

        coVerify { repository.setBackupThresholdDays(60) }
    }

    @Test
    fun `threshold and toggle flows expose stored values`() = runTest {
        viewModel.idleEnabled.first() shouldBe false
        viewModel.idleThresholdDays.first() shouldBe 7
        viewModel.backupEnabled.first() shouldBe false
        viewModel.backupThresholdDays.first() shouldBe 30
    }
}