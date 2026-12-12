package com.example.marle.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.LanguageMode
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import java.util.Locale

class AppLocaleManagerTest {

    // setLanguageMode вызывает Locale.setDefault; без восстановления тесты
    // зависят от порядка выполнения и локали хоста.
    private val originalLocale = Locale.getDefault()

    @After
    fun restoreLocale() {
        Locale.setDefault(originalLocale)
    }

    private fun managerWith(mode: LanguageMode): AppLocaleManager {
        val repository = mockk<UserPreferencesRepository>(relaxed = true) {
            every { languageMode } returns MutableStateFlow(mode)
        }
        return AppLocaleManager(repository)
    }

    @Test
    fun `initFromPreferences SYSTEM keeps system locale`() = runTest {
        val systemLocale = Locale.getDefault()
        val manager = managerWith(LanguageMode.SYSTEM)

        manager.initFromPreferences()

        manager.cachedLocale.language shouldBe systemLocale.language
    }

    @Test
    fun `setLanguageMode RU sets locale and persists`() = runTest {
        val repository = mockk<UserPreferencesRepository>(relaxed = true) {
            every { languageMode } returns MutableStateFlow(LanguageMode.SYSTEM)
        }
        val manager = AppLocaleManager(repository)

        manager.setLanguageMode(LanguageMode.RU)

        manager.cachedLocale.language shouldBe "ru"
        coVerify { repository.setLanguageMode(LanguageMode.RU) }
    }

    @Test
    fun `wrapLocale wraps with cached locale configuration`() = runTest {
        val manager = managerWith(LanguageMode.EN)
        manager.initFromPreferences()
        val res = mockk<Resources>(relaxed = true) {
            every { configuration } returns Configuration()
        }
        val wrapped = mockk<Context>()
        val base = mockk<Context>(relaxed = true) {
            every { resources } returns res
            every { createConfigurationContext(any()) } returns wrapped
        }

        val result = manager.wrapLocale(base)

        result shouldBe wrapped
        verify { base.createConfigurationContext(any()) }
    }
}