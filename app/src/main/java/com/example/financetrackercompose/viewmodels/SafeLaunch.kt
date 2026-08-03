package com.example.financetrackercompose.viewmodels

import com.example.financetrackercompose.utils.EventHelper
import com.example.financetrackercompose.utils.SnackbarType
import com.example.financetrackercompose.utils.UiEvent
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
