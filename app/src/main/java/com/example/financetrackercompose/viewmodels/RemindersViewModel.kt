package com.example.financetrackercompose.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RemindersViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val idleEnabled: StateFlow<Boolean> = userPreferencesRepository.idleRemindersEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val idleThresholdDays: StateFlow<Int> = userPreferencesRepository.idleThresholdDays.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 7
    )

    val backupEnabled: StateFlow<Boolean> = userPreferencesRepository.backupRemindersEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val backupThresholdDays: StateFlow<Int> = userPreferencesRepository.backupThresholdDays.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 30
    )

    fun setIdleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setIdleRemindersEnabled(enabled)
            if (enabled) reminderScheduler.scheduleImmediate()
        }
    }

    fun setBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setBackupRemindersEnabled(enabled)
            if (enabled) reminderScheduler.scheduleImmediate()
        }
    }

    fun setIdleThreshold(days: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setIdleThresholdDays(days)
        }
    }

    fun setBackupThreshold(days: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setBackupThresholdDays(days)
        }
    }
}