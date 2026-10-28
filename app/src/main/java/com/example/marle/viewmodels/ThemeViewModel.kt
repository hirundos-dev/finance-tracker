package com.example.marle.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.R
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.core.common.ThemeMode
import com.example.marle.utils.EventHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = userPreferencesRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemeMode.SYSTEM
    )

    fun setThemeMode(mode: ThemeMode) {
        // Запись настройки может упасть (нет места, повреждённый файл настроек):
        // без safeLaunch исключение в viewModelScope роняло процесс.
        viewModelScope.safeLaunch(eventHelper, context.getString(R.string.settings_save_error)) {
            userPreferencesRepository.setThemeMode(mode)
        }
    }
}
