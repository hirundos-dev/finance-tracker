package com.example.financetrackercompose.viewmodels

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.ui.components.FaceDownToggleGate
import com.example.financetrackercompose.utils.VibrationController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val context: Context,
    private val vibrationController: VibrationController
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

    private val _privacyHidden = MutableStateFlow(false)
    val privacyHidden: StateFlow<Boolean> = _privacyHidden.asStateFlow()

    private val gate = FaceDownToggleGate()
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private var privacyListener: SensorEventListener? = null

    init {
        viewModelScope.launch {
            privacyHideEnabled.collect { enabled ->
                if (enabled) {
                    registerSensor()
                } else {
                    unregisterSensor()
                    gate.reset()
                    _privacyHidden.value = false
                }
            }
        }
    }

    private fun registerSensor() {
        val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: return
        if (privacyListener != null) return
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (gate.onGravity(event.values[2])) {
                    _privacyHidden.value = !_privacyHidden.value
                    vibrationController.shortTick()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        privacyListener = listener
        sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun unregisterSensor() {
        privacyListener?.let { sensorManager?.unregisterListener(it) }
        privacyListener = null
    }

    fun onAppBackgrounded() {
        unregisterSensor()
        gate.reset()
    }

    fun onAppForegrounded() {
        if (privacyHideEnabled.value) registerSensor()
    }

    override fun onCleared() {
        unregisterSensor()
    }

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