package com.example.marle.core.common

sealed interface UiEvent {
    data class ShowSnackbar(val message: String, val type: SnackbarType) : UiEvent
}

enum class SnackbarType {
    SUCCESS, ERROR, INFO, WARNING
}
