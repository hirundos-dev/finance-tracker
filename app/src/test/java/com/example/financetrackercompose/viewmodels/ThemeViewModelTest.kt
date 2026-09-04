package com.example.financetrackercompose.viewmodels

import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.ui.theme.ThemeMode
import app.cash.turbine.test
import io.kotest.matchers.shouldBe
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
    private lateinit var viewModel: ThemeViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.themeMode } returns MutableStateFlow(ThemeMode.SYSTEM)
        viewModel = ThemeViewModel(repository)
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
    fun `themeMode reflects repository state`() = runTest {
        val stateFlow = MutableStateFlow(ThemeMode.SYSTEM)
        every { repository.themeMode } returns stateFlow
        val vm = ThemeViewModel(repository)

        val job = launch { vm.themeMode.collect { } }
        runCurrent()
        vm.themeMode.value shouldBe ThemeMode.SYSTEM

        stateFlow.value = ThemeMode.LIGHT
        runCurrent()
        vm.themeMode.value shouldBe ThemeMode.LIGHT

        job.cancel()
    }
}
