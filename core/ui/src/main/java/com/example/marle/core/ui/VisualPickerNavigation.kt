package com.example.marle.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.core.ui.navigation.Screen

/**
 * Результат пикера, положенный на `SavedStateHandle` экрана-владельца.
 * Значение снимается после применения, чтобы поворот экрана не перезаписал
 * уже изменённые пользователем поля старым результатом.
 */
@Composable
fun rememberVisualSelectionResult(navController: NavController): VisualSelection? {
    val entry = navController.currentBackStackEntry ?: return null
    val state = remember(entry) {
        entry.savedStateHandle.getStateFlow<VisualSelection?>(VISUAL_SELECTION_KEY, null)
    }
    val selection by state.collectAsStateWithLifecycle()
    LaunchedEffect(selection) {
        if (selection != null) entry.savedStateHandle.remove<VisualSelection>(VISUAL_SELECTION_KEY)
    }
    return selection
}

/**
 * Seed и переход в пикер. Аргументы идут через `SavedStateHandle`, а не через
 * query-параметры: путь к фото содержит `/`, и URL-кодирование стало бы ещё
 * одним местом для рассинхронизации.
 */
fun NavController.openVisualPicker(
    selection: VisualSelection
) {
    currentBackStackEntry?.savedStateHandle?.apply {
        set(VISUAL_SELECTION_KEY, selection)
    }
    navigate(Screen.VisualPicker.route) { launchSingleTop = true }
}
