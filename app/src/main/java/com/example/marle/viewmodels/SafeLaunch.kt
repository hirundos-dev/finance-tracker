package com.example.marle.viewmodels

import com.example.marle.utils.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

inline fun CoroutineScope.safeLaunch(
    eventHelper: EventHelper,
    errorMessage: String,
    crossinline onFinally: () -> Unit = {},
    crossinline block: suspend CoroutineScope.() -> Unit
): Job = launch {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        eventHelper.sendEvent(UiEvent.ShowSnackbar(errorMessage, SnackbarType.ERROR))
    } finally {
        onFinally()
    }
}
