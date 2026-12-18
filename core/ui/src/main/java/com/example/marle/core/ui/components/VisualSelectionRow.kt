package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.categoryColors
import com.example.marle.core.ui.R as CoreUiR
import com.example.marle.core.ui.availableIconsByName

/** Превью выбранного оформления и вход в пикер — один блок на формы добавления и правки. */
@Composable
fun VisualSelectionRow(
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
    val (background, foreground) = categoryColors(colorIndex)
    Row(verticalAlignment = Alignment.CenterVertically) {
        EntityAvatar(
            imageModel = imageModel,
            icon = availableIconsByName[iconName]?.icon ?: Icons.Rounded.Category,
            background = background,
            size = 64.dp,
            tint = foreground,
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
