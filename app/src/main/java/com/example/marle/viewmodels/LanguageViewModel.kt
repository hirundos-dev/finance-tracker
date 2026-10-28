package com.example.marle.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.R
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.LanguageMode
import com.example.marle.utils.AppLocaleManager
import com.example.marle.utils.EventHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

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
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.settings_save_error)) {
            appLocaleManager.setLanguageMode(mode)
        }
    }
}