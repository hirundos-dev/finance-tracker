package com.example.financetrackercompose.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.data.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val privacyHideEnabled: StateFlow<Boolean> = userPreferencesRepository.privacyHideEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val privacyHintNever: StateFlow<Boolean> = userPreferencesRepository.privacyHintNever.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    fun setPrivacyHideEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setPrivacyHideEnabled(enabled)
        }
    }

    fun setPrivacyHintNever() {
        viewModelScope.launch {
            userPreferencesRepository.setPrivacyHintNever()
        }
    }
}