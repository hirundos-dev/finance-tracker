package com.example.financetrackercompose.utils

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class SnackbarType {
    SUCCESS, ERROR, INFO, WARNING
}

object SnackbarManager {
    private val _messages = MutableSharedFlow<SnackbarMessage>(
        extraBufferCapacity = 5
    )
    val messages: SharedFlow<SnackbarMessage> = _messages.asSharedFlow()

    suspend fun show(message: String, type: SnackbarType = SnackbarType.INFO) {
        _messages.emit(SnackbarMessage(message, type))
    }
}

data class SnackbarMessage(
    val message: String,
    val type: SnackbarType
)