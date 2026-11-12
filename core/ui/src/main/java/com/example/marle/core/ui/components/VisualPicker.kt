package com.example.marle.core.ui.components

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.R
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.VisualPickerMode
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.availableIconsByName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Экран выбора оформления: сетка фото из галереи, первая ячейка — иконка.
 * Иконка и цвет редактируются внутри этого же маршрута: отдельный экран ради
 * двух пикеров дублировал бы навигацию и возврат результата.
 */
@Composable
fun VisualPickerScreen(
    initial: VisualSelection,
    mode: VisualPickerMode,
    onBack: () -> Unit,
    onDone: (VisualSelection) -> Unit
) {
    val iconEditingEnabled = mode == VisualPickerMode.ICON_OR_PHOTO
    var iconName by rememberSaveable { mutableStateOf(initial.iconName) }
    var colorIndex by rememberSaveable { mutableIntStateOf(initial.colorIndex) }
    var imagePath by rememberSaveable { mutableStateOf(initial.imagePath) }
    var pickedUri by rememberSaveable { mutableStateOf(initial.pickedImageUri) }
    var editingIcon by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    var granted by remember { mutableStateOf(context.hasImageAccess()) }
    val partial = context.hasPartialImageAccess()

    val permissions = remember { imagePermissions() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted = context.hasImageAccess() }

    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri.toString()
            imagePath = ""
        }
    }

    val photos by produceState(initialValue = emptyList<Uri>(), granted, partial) {
        value = if (granted) withContext(Dispatchers.IO) { queryRecentPhotos(context) } else emptyList()
    }

    val selectedColor = availableColors.getOrElse(colorIndex) { availableColors.first() }
    val selectedIcon = availableIconsByName[iconName]?.icon ?: Icons.Rounded.Category
    val currentPhotoModel = if (pickedUri != null) {
        rememberPickedImageModel(pickedUri)
    } else {
        rememberVisualImageModel(imagePath)
    }

    BackHandler(enabled = editingIcon) { editingIcon = false }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(
                    when {
                        editingIcon -> R.string.visual_picker_icon_title
                        mode == VisualPickerMode.PHOTO_ONLY -> R.string.visual_picker_photo_title
                        else -> R.string.visual_picker_title
                    }
                ),
                leftIcon = { BackIcon() },
                leftAction = { if (editingIcon) editingIcon = false else onBack() }
            )
        },
        bottomBar = {
            ButtonBar(
                background = BarBackground.SEMI_TRANSPARENT,
                primaryButton = {
                    Button(
                        onClick = {
                            onDone(
                                VisualSelection(
                                    iconName = iconName,
                                    colorIndex = colorIndex,
                                    imagePath = imagePath,
                                    pickedImageUri = pickedUri
                                )
                            )
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY
                    ) { Text(stringResource(R.string.save)) }
                }
            )
        }
    ) { paddingValues ->
        if (editingIcon) {
            IconEditor(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                iconName = iconName,
                colorIndex = colorIndex,
                onSelectIcon = {
                    iconName = it
                    // Иконка и фото взаимоисключающие: выбор иконки снимает фото.
                    imagePath = ""
                    pickedUri = null
                },
                onSelectColor = {
                    colorIndex = it
                    imagePath = ""
                    pickedUri = null
                }
            )
        } else {
            PhotoGrid(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                granted = granted,
                partial = partial,
                photos = photos,
                currentPhotoModel = currentPhotoModel,
                icon = selectedIcon,
                color = selectedColor,
                pickedUri = pickedUri,
                showIconCell = iconEditingEnabled,
                onIconCell = { if (iconEditingEnabled) editingIcon = true },
                onPhoto = {
                    pickedUri = it.toString()
                    imagePath = ""
                },
                onRequestAccess = { permissionLauncher.launch(permissions) },
                onPickOne = {
                    pickLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onSelectMore = { permissionLauncher.launch(permissions) }
            )
        }
    }
}

@Composable
private fun PhotoGrid(
    modifier: Modifier,
    granted: Boolean,
    partial: Boolean,
    photos: List<Uri>,
    currentPhotoModel: Any?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    pickedUri: String?,
    showIconCell: Boolean,
    onIconCell: () -> Unit,
    onPhoto: (Uri) -> Unit,
    onRequestAccess: () -> Unit,
    onPickOne: () -> Unit,
    onSelectMore: () -> Unit
) {
    if (!granted && !partial) {
        Column(
            modifier = modifier.padding(Spacing.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.visual_picker_access_hint),
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            Button(onClick = onRequestAccess, size = ButtonSize.M) {
                Text(stringResource(R.string.visual_picker_allow_access))
            }
            Spacer(modifier = Modifier.height(Spacing.sm))
            Button(onClick = onPickOne, size = ButtonSize.M, variant = ButtonVariant.SECONDARY) {
                Text(stringResource(R.string.visual_picker_pick_one))
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = modifier,
        contentPadding = PaddingValues(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showIconCell) {
            item(key = "icon") {
                SelectionCell(
                    model = currentPhotoModel,
                    icon = icon,
                    color = color,
                    onClick = onIconCell
                )
            }
        }
        items(photos, key = { it.toString() }) { uri ->
            PhotoCell(
                uri = uri,
                selected = pickedUri == uri.toString(),
                onClick = { onPhoto(uri) }
            )
        }
        if (partial) {
            item(key = "more") {
                MorePhotosCell(onClick = onSelectMore)
            }
        }
    }
}

@Composable
private fun SelectionCell(
    model: Any?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(Radius.md))
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(R.string.visual_picker_icon_title),
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .size(16.dp)
        )
    }
}

@Composable
private fun PhotoCell(uri: Uri, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(Radius.md))
            .then(
                if (selected) Modifier.border(3.dp, FinanceTheme.colors.brandDefault, RoundedCornerShape(Radius.md))
                else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun MorePhotosCell(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(Radius.md))
            .background(FinanceTheme.colors.backgroundSurface03)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.visual_picker_select_more),
            style = FinanceTypography.caption,
            color = FinanceTheme.colors.textSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(4.dp)
        )
    }
}

@Composable
private fun IconEditor(
    modifier: Modifier,
    iconName: String,
    colorIndex: Int,
    onSelectIcon: (String) -> Unit,
    onSelectColor: (Int) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.md)
    ) {
        val color = availableColors.getOrElse(colorIndex) { availableColors.first() }
        EntityAvatar(
            imageModel = null,
            icon = availableIconsByName[iconName]?.icon ?: Icons.Rounded.Category,
            background = color,
            size = 72.dp,
            contentDescription = stringResource(R.string.visual_picker_icon_title)
        )
        Spacer(modifier = Modifier.height(Spacing.md))
        IconPicker(selectedIconName = iconName, onSelect = onSelectIcon)
        Spacer(modifier = Modifier.height(Spacing.md))
        ColorPicker(selectedIndex = colorIndex, onSelect = onSelectColor)
    }
}

private fun Context.hasImageAccess(): Boolean =
    checkSelfPermission(imagePermission()) == PackageManager.PERMISSION_GRANTED

private fun Context.hasPartialImageAccess(): Boolean =
    Build.VERSION.SDK_INT >= 34 &&
        checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
        PackageManager.PERMISSION_GRANTED &&
        checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED

private fun imagePermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun imagePermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= 34) arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    ) else arrayOf(imagePermission())

/** Один запрос и срез до 500 снимков: для выбора обложки пагинация не нужна. */
private fun queryRecentPhotos(context: Context): List<Uri> {
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(MediaStore.Images.Media._ID)
    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
    return runCatching {
        context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            buildList {
                while (cursor.moveToNext() && size < MAX_PHOTOS) {
                    add(ContentUris.withAppendedId(collection, cursor.getLong(idColumn)))
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())
}

private const val MAX_PHOTOS = 500
