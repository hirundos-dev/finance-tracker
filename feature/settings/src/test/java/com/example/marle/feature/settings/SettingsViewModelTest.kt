package com.example.marle.feature.settings

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.marle.data.CashbackCategory
import com.example.marle.data.CashbackRepository
import com.example.marle.data.CategoryRepository
import com.example.marle.data.Merchant
import com.example.marle.data.MerchantRepository
import com.example.marle.data.UserPreferencesRepository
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
import kotlinx.coroutines.flow.flowOf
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
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var merchantRepository: MerchantRepository
    private lateinit var cashbackRepository: CashbackRepository
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        categoryRepository = mockk(relaxed = true)
        merchantRepository = mockk(relaxed = true)
        cashbackRepository = mockk(relaxed = true)
        every { cashbackRepository.observeCategories() } returns flowOf(
            listOf(
                CashbackCategory(id = 1, name = "Все траты", presetKey = "all"),
                CashbackCategory(id = 2, name = "Продукты", presetKey = "groceries")
            )
        )
        every { repository.privacyHideEnabled } returns MutableStateFlow(false)
        every { repository.privacyHintNever } returns MutableStateFlow(false)
        every { merchantRepository.observeAll() } returns flowOf(
            listOf(
                Merchant(id = 1, name = "Пятёрочка"),
                Merchant(id = 2, name = "Магнит"),
                Merchant(id = 3, name = "Ozon")
            )
        )
        context = mockk(relaxed = true)
        every { context.getSystemService(Context.SENSOR_SERVICE) } returns null
        every { context.getString(any()) } returns "stub"
        eventHelper = EventHelper()
        viewModel = SettingsViewModel(repository, categoryRepository, merchantRepository, cashbackRepository, context, eventHelper)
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
    fun `merchantsCount reflects merchant repository state`() = runTest {
        val job = launch { viewModel.merchantsCount.collect { } }
        runCurrent()

        viewModel.merchantsCount.value shouldBe 3

        job.cancel()
    }

    @Test
    fun `cashbackCategoriesCount reflects cashback repository state`() = runTest {
        val job = launch { viewModel.cashbackCategoriesCount.collect { } }
        runCurrent()

        viewModel.cashbackCategoriesCount.value shouldBe 2

        job.cancel()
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
    fun `setPrivacyHideEnabled failure sends error snackbar instead of crashing`() = runTest {
        coEvery { repository.setPrivacyHideEnabled(any()) } throws IllegalStateException("no space")

        eventHelper.events.test {
            viewModel.setPrivacyHideEnabled(true)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `privacyHideEnabled reflects repository state`() = runTest {
        val stateFlow = MutableStateFlow(false)
        every { repository.privacyHideEnabled } returns stateFlow
        val vm = SettingsViewModel(repository, categoryRepository, merchantRepository, cashbackRepository, context, eventHelper)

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
    fun `enabling privacy while backgrounded does not register the sensor`() = runTest {
        val sensorManager = mockk<SensorManager>(relaxed = true)
        every { context.getSystemService(Context.SENSOR_SERVICE) } returns sensorManager
        every { sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY) } returns mockk<Sensor>(relaxed = true)
        val stateFlow = MutableStateFlow(false)
        every { repository.privacyHideEnabled } returns stateFlow
        val vm = SettingsViewModel(repository, categoryRepository, merchantRepository, cashbackRepository, context, eventHelper)

        vm.onAppBackgrounded()
        stateFlow.value = true
        runCurrent()

        verify(exactly = 0) {
            sensorManager.registerListener(any<SensorEventListener>(), any<Sensor>(), any<Int>())
        }

        vm.onAppForegrounded()
        runCurrent()

        verify(exactly = 1) {
            sensorManager.registerListener(any<SensorEventListener>(), any<Sensor>(), any<Int>())
        }
    }

    @Test
    fun `backgrounding unregisters the sensor`() = runTest {
        val sensorManager = mockk<SensorManager>(relaxed = true)
        every { context.getSystemService(Context.SENSOR_SERVICE) } returns sensorManager
        every { sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY) } returns mockk<Sensor>(relaxed = true)
        val stateFlow = MutableStateFlow(false)
        every { repository.privacyHideEnabled } returns stateFlow
        val vm = SettingsViewModel(repository, categoryRepository, merchantRepository, cashbackRepository, context, eventHelper)

        vm.onAppForegrounded()
        stateFlow.value = true
        runCurrent()

        verify(exactly = 1) {
            sensorManager.registerListener(any<SensorEventListener>(), any<Sensor>(), any<Int>())
        }

        vm.onAppBackgrounded()

        verify(exactly = 1) { sensorManager.unregisterListener(any<SensorEventListener>()) }
    }

    // Тесты «не вибрирует» удалены вместе с VibrationController: вибрации в
    // ViewModel больше нет, а проверять её отсутствие в юнит-тесте нечем —
    // уровень ниже проверяется тем, что SettingsViewModel вообще не ссылается
    // на вибромотор (grep по VibrationController даёт только сам класс, который
    // тоже удалён).
}