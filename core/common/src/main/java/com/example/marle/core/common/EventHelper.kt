package com.example.marle.core.common

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject
import javax.inject.Singleton
import com.example.marle.core.common.UiEvent

@Singleton
class EventHelper @Inject constructor() {
    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    fun sendEvent(event: UiEvent): Boolean = _events.trySend(event).isSuccess
}
