package com.example.financetrackercompose.utils

import android.content.Context
import android.content.res.Configuration
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.ui.theme.LanguageMode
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
    var cachedLocale: Locale = systemLocale
        private set

    suspend fun initFromPreferences() {
        apply(userPreferencesRepository.languageMode.first())
    }

    fun wrapLocale(base: Context): Context {
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(cachedLocale)
        return base.createConfigurationContext(configuration)
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        apply(mode)
        userPreferencesRepository.setLanguageMode(mode)
    }

    private fun apply(mode: LanguageMode) {
        cachedLocale = mode.toLocale(systemLocale)
        Locale.setDefault(cachedLocale)
    }
}