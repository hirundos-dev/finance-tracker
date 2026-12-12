package com.example.marle.data

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.marle.core.common.LanguageMode
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale

/**
 * Локаль обёрнутого контекста, а не способ хранения настройки: проверяется,
 * что `SYSTEM` берёт язык из конфигурации базового контекста (он меняется при
 * смене языка системы), а явный язык не зависит от неё.
 */
@RunWith(AndroidJUnit4::class)
class AppLocaleManagerWrappingTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val originalLocale: Locale = Locale.getDefault()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val manager = AppLocaleManager(
        UserPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = scope) {
                File(context.cacheDir, "app-locale-wrapping-${System.nanoTime()}.preferences_pb")
            }
        )
    )

    @After
    fun cleanUp() {
        Locale.setDefault(originalLocale)
        scope.cancel()
    }

    private fun contextWith(languageTag: String): Context {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(LocaleList(Locale.forLanguageTag(languageTag)))
        return context.createConfigurationContext(configuration)
    }

    @Test
    fun systemMode_follows_locale_of_base_context() = runTest {
        manager.setLanguageMode(LanguageMode.SYSTEM)

        val wrapped = manager.wrapLocale(contextWith("ru"))

        wrapped.resources.configuration.locales[0].language shouldBe "ru"
    }

    @Test
    fun explicitRu_ignores_locale_of_base_context() = runTest {
        manager.setLanguageMode(LanguageMode.RU)

        val wrapped = manager.wrapLocale(contextWith("en"))

        wrapped.resources.configuration.locales[0].language shouldBe "ru"
    }

    @Test
    fun systemMode_keeps_locale_default_in_sync() = runTest {
        manager.setLanguageMode(LanguageMode.SYSTEM)

        manager.wrapLocale(contextWith("ru"))

        Locale.getDefault().language shouldBe "ru"
    }
}
