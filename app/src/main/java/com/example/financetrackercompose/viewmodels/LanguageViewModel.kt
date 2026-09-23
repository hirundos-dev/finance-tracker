package com.example.financetrackercompose.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.ui.theme.LanguageMode
import com.example.financetrackercompose.utils.AppLocaleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LanguageViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val appLocaleManager: AppLocaleManager
) : ViewModel() {

    val languageMode: StateFlow<LanguageMode> = userPreferencesRepository.languageMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LanguageMode.SYSTEM
    )

    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch {
            appLocaleManager.setLanguageMode(mode)
        }
    }
}