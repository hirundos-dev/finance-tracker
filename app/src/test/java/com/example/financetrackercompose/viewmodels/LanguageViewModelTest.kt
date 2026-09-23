package com.example.financetrackercompose.viewmodels

import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.ui.theme.LanguageMode
import com.example.financetrackercompose.utils.AppLocaleManager
import io.kotest.matchers.shouldBe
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
    private lateinit var viewModel: LanguageViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.languageMode } returns MutableStateFlow(LanguageMode.SYSTEM)
        appLocaleManager = mockk(relaxed = true)
        viewModel = LanguageViewModel(repository, appLocaleManager)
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
}