package com.example.marle.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.feature.settings.R
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.LanguageMode
import com.example.marle.data.AppLocaleManager
import com.example.marle.core.common.EventHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import com.example.marle.core.common.safeLaunch
import com.example.marle.core.ui.R as CoreUiR

@HiltViewModel
class LanguageViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val appLocaleManager: AppLocaleManager,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
) : ViewModel() {

    val languageMode: StateFlow<LanguageMode> = userPreferencesRepository.languageMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LanguageMode.SYSTEM
    )

    fun setLanguageMode(mode: LanguageMode) {
        // Запись настройки языка может упасть — без safeLaunch исключение
        // в viewModelScope роняло процесс.
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.settings_save_error)) {
            appLocaleManager.setLanguageMode(mode)
        }
    }
}