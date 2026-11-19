package com.example.marle.core.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Снимает фокус с текстового поля по тапу в пустую область контейнера.
 *
 * Вешается один раз на корневой контейнер экрана. Интерактивные потомки
 * (поля, кнопки) потребляют событие нажатия, поэтому их тапы до детектора
 * не доходят и фокус сохраняется.
 */
@Composable
fun Modifier.clearFocusOnOutsideTap(): Modifier {
    val focusManager = LocalFocusManager.current
    return this.pointerInput(focusManager) {
        detectTapGestures {
            focusManager.clearFocus()
        }
    }
}
