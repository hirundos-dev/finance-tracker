package com.example.financetrackercompose.viewmodels

import android.content.Context
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.utils.VibrationController
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import io.mockk.verify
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
class SettingsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: UserPreferencesRepository
    private lateinit var context: Context
    private lateinit var vibrationController: VibrationController
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.privacyHideEnabled } returns MutableStateFlow(false)
        every { repository.privacyHintNever } returns MutableStateFlow(false)
        context = mockk(relaxed = true)
        every { context.getSystemService(Context.SENSOR_SERVICE) } returns null
        vibrationController = mockk(relaxed = true)
        every { vibrationController.shortTick() } just Runs
        viewModel = SettingsViewModel(repository, context, vibrationController)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `privacy flags default to disabled`() {
        viewModel.privacyHideEnabled.value shouldBe false
        viewModel.privacyHintNever.value shouldBe false
        viewModel.privacyHidden.value shouldBe false
    }

    @Test
    fun `setPrivacyHideEnabled delegates to repository`() = runTest {
        viewModel.setPrivacyHideEnabled(true)
        coVerify { repository.setPrivacyHideEnabled(true) }
    }

    @Test
    fun `setPrivacyHintNever delegates to repository`() = runTest {
        viewModel.setPrivacyHintNever()
        coVerify { repository.setPrivacyHintNever() }
    }

    @Test
    fun `privacyHideEnabled reflects repository state`() = runTest {
        val stateFlow = MutableStateFlow(false)
        every { repository.privacyHideEnabled } returns stateFlow
        val vm = SettingsViewModel(repository, context, vibrationController)

        val job = launch { vm.privacyHideEnabled.collect { } }
        runCurrent()
        vm.privacyHideEnabled.value shouldBe false

        stateFlow.value = true
        runCurrent()
        vm.privacyHideEnabled.value shouldBe true

        job.cancel()
    }

    @Test
    fun `privacyHidden stays false without a sensor`() = runTest {
        viewModel.setPrivacyHideEnabled(true)
        runCurrent()
        viewModel.privacyHidden.value shouldBe false
    }

    @Test
    fun `background and foreground without a sensor are no-op`() = runTest {
        viewModel.onAppBackgrounded()
        viewModel.onAppForegrounded()
        viewModel.privacyHidden.value shouldBe false
    }

    @Test
    fun `background and foreground without a sensor do not vibrate`() = runTest {
        viewModel.onAppBackgrounded()
        viewModel.onAppForegrounded()
        runCurrent()
        verify(exactly = 0) { vibrationController.shortTick() }
    }

    @Test
    fun `disabling privacy reset does not vibrate`() = runTest {
        viewModel.setPrivacyHideEnabled(false)
        runCurrent()
        verify(exactly = 0) { vibrationController.shortTick() }
    }
}