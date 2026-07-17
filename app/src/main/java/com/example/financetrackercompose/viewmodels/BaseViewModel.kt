package com.example.financetrackercompose.viewmodels

import androidx.lifecycle.ViewModel
import com.example.financetrackercompose.utils.UiEvent
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

abstract class BaseViewModel : ViewModel() {

    protected val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    protected fun sendEvent(event: UiEvent) {
        _events.trySend(event)
    }
}
