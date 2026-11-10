package com.example.marle.feature.reminders

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marle.feature.reminders.R
import com.example.marle.data.UserPreferencesRepository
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
class RemindersViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
) : ViewModel() {

    val idleEnabled: StateFlow<Boolean> = userPreferencesRepository.idleRemindersEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val backupEnabled: StateFlow<Boolean> = userPreferencesRepository.backupRemindersEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    fun setIdleEnabled(enabled: Boolean) {
        // Запись настройки может упасть: без safeLaunch исключение в viewModelScope
        // роняло процесс, а планировщик запускался бы на несохранённом значении.
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.settings_save_error)) {
            userPreferencesRepository.setIdleRemindersEnabled(enabled)
            if (enabled) reminderScheduler.scheduleImmediate()
        }
    }

    fun setBackupEnabled(enabled: Boolean) {
        viewModelScope.safeLaunch(eventHelper, context.getString(CoreUiR.string.settings_save_error)) {
            userPreferencesRepository.setBackupRemindersEnabled(enabled)
            if (enabled) reminderScheduler.scheduleImmediate()
        }
    }
}