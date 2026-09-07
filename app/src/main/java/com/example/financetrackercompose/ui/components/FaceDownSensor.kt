package com.example.financetrackercompose.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

object FaceDownDetector {
    const val HIDE_THRESHOLD_Z = -8f
    const val SHOW_THRESHOLD_Z = -6f
    const val SHOW_DELAY_MS = 1000L

    fun nextHidden(z: Float, currentlyHidden: Boolean): Boolean =
        if (currentlyHidden) z < SHOW_THRESHOLD_Z else z < HIDE_THRESHOLD_Z
}

@Composable
fun rememberIsFacingDown(enabled: Boolean): State<Boolean> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val raw = remember { mutableStateOf(false) }
    val announced = remember { mutableStateOf(false) }

    LaunchedEffect(raw.value) {
        if (raw.value) {
            announced.value = true
        } else {
            delay(FaceDownDetector.SHOW_DELAY_MS)
            announced.value = false
        }
    }

    DisposableEffect(enabled, lifecycleOwner) {
        if (!enabled) {
            raw.value = false
            announced.value = false
            return@DisposableEffect onDispose { }
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        if (gravitySensor == null) {
            return@DisposableEffect onDispose { }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val z = event.values[2]
                raw.value = FaceDownDetector.nextHidden(z, raw.value)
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

    return announced
}