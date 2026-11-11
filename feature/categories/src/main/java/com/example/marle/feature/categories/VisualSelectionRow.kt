package com.example.marle.feature.categories

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.core.ui.VISUAL_SELECTION_KEY
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.EntityAvatar
import com.example.marle.core.ui.components.rememberPickedImageModel
import com.example.marle.core.ui.components.rememberVisualImageModel
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.R as CoreUiR

/**
 * Результат пикера, положенный на `SavedStateHandle` экрана-владельца.
 * Значение снимается после применения, чтобы поворот экрана не перезаписал
 * уже изменённые пользователем поля старым результатом.
 */
@Composable
internal fun rememberVisualSelectionResult(navController: NavController): VisualSelection? {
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
internal fun NavController.openVisualPicker(selection: VisualSelection) {
    currentBackStackEntry?.savedStateHandle?.set(VISUAL_SELECTION_KEY, selection)
    navigate(Screen.VisualPicker.route) { launchSingleTop = true }
}

/** Превью выбранного оформления и вход в пикер — один блок на формы добавления и правки. */
@Composable
internal fun VisualSelectionRow(
    iconName: String,
    colorIndex: Int,
    imagePath: String,
    pickedImageUri: String?,
    onClick: () -> Unit
) {
    val imageModel = if (pickedImageUri != null) {
        rememberPickedImageModel(pickedImageUri)
    } else {
        rememberVisualImageModel(imagePath)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        EntityAvatar(
            imageModel = imageModel,
            icon = availableIconsByName[iconName]?.icon ?: Icons.Rounded.Category,
            background = availableColors.getOrElse(colorIndex) { availableColors.first() },
            size = 64.dp,
            contentDescription = stringResource(CoreUiR.string.avatar)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Button(
            onClick = onClick,
            size = ButtonSize.M,
            variant = ButtonVariant.SECONDARY
        ) { Text(stringResource(CoreUiR.string.visual_picker_change)) }
    }
}
