package com.example.marle.data

import android.content.Context
import android.content.res.Configuration
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.LanguageMode
import kotlinx.coroutines.flow.first
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppLocaleManager @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) {
    private val systemLocale: Locale = Locale.getDefault()

    @Volatile
    private var mode: LanguageMode = LanguageMode.SYSTEM

    @Volatile
    var cachedLocale: Locale = systemLocale
        private set

    suspend fun initFromPreferences() {
        apply(userPreferencesRepository.languageMode.first())
    }

    /**
     * Оборачивает контекст локалью интерфейса.
     *
     * Для `SYSTEM` локаль берётся из конфигурации базового контекста, а не из
     * `cachedLocale`: язык системы может смениться, пока процесс жив, —
     * `Application.onCreate` тогда не вызывается, кэш остался бы прежним, и
     * строки отрисовались бы на старом языке, пока числа уже в новом формате.
     */
    fun wrapLocale(base: Context): Context {
        val baseConfiguration = base.resources.configuration
        val locale = if (mode == LanguageMode.SYSTEM) {
            baseConfiguration.locales[0]
        } else {
            cachedLocale
        }
        if (locale != cachedLocale) {
            // Числа форматируются через Locale.getDefault(); держим его
            // в согласии с локалью интерфейса, иначе строки и суммы
            // окажутся на разных языках.
            cachedLocale = locale
            Locale.setDefault(locale)
        }
        val configuration = Configuration(baseConfiguration)
        configuration.setLocale(locale)
        return base.createConfigurationContext(configuration)
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        apply(mode)
        userPreferencesRepository.setLanguageMode(mode)
    }

    private fun apply(mode: LanguageMode) {
        this.mode = mode
        cachedLocale = mode.toLocale(systemLocale)
        Locale.setDefault(cachedLocale)
    }
}