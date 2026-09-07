package com.example.financetrackercompose.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

object FaceDownDetector {
    const val HIDE_THRESHOLD_Z = -8f
    const val SHOW_THRESHOLD_Z = -6f

    fun nextHidden(z: Float, currentlyHidden: Boolean): Boolean =
        if (currentlyHidden) z < SHOW_THRESHOLD_Z else z < HIDE_THRESHOLD_Z
}

@Composable
fun rememberPrivacyHidden(enabled: Boolean): State<Boolean> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val privacyHidden = remember { mutableStateOf(false) }

    DisposableEffect(enabled, lifecycleOwner) {
        if (!enabled) {
            privacyHidden.value = false
            return@DisposableEffect onDispose { }
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        if (gravitySensor == null) {
            return@DisposableEffect onDispose { }
        }

        var lastHidden = false
        var initialized = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val newHidden = FaceDownDetector.nextHidden(event.values[2], lastHidden)
                if (initialized && !lastHidden && newHidden) {
                    privacyHidden.value = !privacyHidden.value
                }
                lastHidden = newHidden
                initialized = true
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_NORMAL)
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> sensorManager.unregisterListener(listener)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.unregisterListener(listener)
        }
    }

    return privacyHidden
}