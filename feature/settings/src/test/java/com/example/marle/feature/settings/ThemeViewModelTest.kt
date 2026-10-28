package com.example.marle.feature.settings

import android.content.Context
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.ThemeMode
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: UserPreferencesRepository
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var viewModel: ThemeViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.themeMode } returns MutableStateFlow(ThemeMode.SYSTEM)
        context = mockk(relaxed = true)
        every { context.getString(any()) } returns "stub"
        eventHelper = EventHelper()
        viewModel = ThemeViewModel(repository, context, eventHelper)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `themeMode initial default is SYSTEM`() {
        viewModel.themeMode.value shouldBe ThemeMode.SYSTEM
    }

    @Test
    fun `setThemeMode delegates to repository`() = runTest {
        viewModel.setThemeMode(ThemeMode.DARK)
        coVerify { repository.setThemeMode(ThemeMode.DARK) }
    }

    @Test
    fun `setThemeMode failure sends error snackbar instead of crashing`() = runTest {
        // Сбой записи в DataStore раньше ронял процесс: исключение в viewModelScope
        // никому не адресовано.
        coEvery { repository.setThemeMode(any()) } throws IllegalStateException("no space")

        eventHelper.events.test {
            viewModel.setThemeMode(ThemeMode.DARK)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `themeMode reflects repository state`() = runTest {
        val stateFlow = MutableStateFlow(ThemeMode.SYSTEM)
        every { repository.themeMode } returns stateFlow
        val vm = ThemeViewModel(repository, context, eventHelper)

        val job = launch { vm.themeMode.collect { } }
        runCurrent()
        vm.themeMode.value shouldBe ThemeMode.SYSTEM

        stateFlow.value = ThemeMode.LIGHT
        runCurrent()
        vm.themeMode.value shouldBe ThemeMode.LIGHT

        job.cancel()
    }
}
