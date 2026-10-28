package com.example.marle.feature.settings

import android.content.Context
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.LanguageMode
import com.example.marle.data.AppLocaleManager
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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: UserPreferencesRepository
    private lateinit var appLocaleManager: AppLocaleManager
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var viewModel: LanguageViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.languageMode } returns MutableStateFlow(LanguageMode.SYSTEM)
        appLocaleManager = mockk(relaxed = true)
        context = mockk(relaxed = true)
        every { context.getString(any()) } returns "stub"
        eventHelper = EventHelper()
        viewModel = LanguageViewModel(repository, appLocaleManager, context, eventHelper)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `languageMode initial default is SYSTEM`() {
        viewModel.languageMode.value shouldBe LanguageMode.SYSTEM
    }

    @Test
    fun `setLanguageMode delegates to AppLocaleManager so cached locale updates`() = runTest {
        viewModel.setLanguageMode(LanguageMode.EN)
        coVerify(exactly = 1) { appLocaleManager.setLanguageMode(LanguageMode.EN) }
    }

    @Test
    fun `setLanguageMode does not bypass AppLocaleManager by writing repository directly`() =
        runTest {
            viewModel.setLanguageMode(LanguageMode.RU)
            coVerify(exactly = 0) { repository.setLanguageMode(any()) }
        }

    @Test
    fun `setLanguageMode failure sends error snackbar instead of crashing`() = runTest {
        coEvery { appLocaleManager.setLanguageMode(any()) } throws IllegalStateException("no space")

        eventHelper.events.test {
            viewModel.setLanguageMode(LanguageMode.EN)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            (event as UiEvent.ShowSnackbar).type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }
}