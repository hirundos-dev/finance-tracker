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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.categoryColors
import com.example.marle.core.designsystem.theme.categoryPalette
import com.example.marle.core.designsystem.theme.categoryPickerColors
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.R
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.ui.availableIconsByName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Экран выбора оформления: сетка фото из галереи, первая ячейка — переход
 * к выбору иконки и цвета (единый паттерн для банков, категорий и остальных
 * сущностей). Выбор фото применяется сразу и закрывает экран; экран иконки
 * подтверждается кнопкой «Выбрать».
 */
@Composable
fun VisualPickerScreen(
    initial: VisualSelection,
    onBack: () -> Unit,
    onDone: (VisualSelection) -> Unit
) {
    var iconName by rememberSaveable { mutableStateOf(initial.iconName) }
    var colorIndex by rememberSaveable {
        mutableIntStateOf(initial.colorIndex.mod(categoryPalette.size))
    }
    var imagePath by rememberSaveable { mutableStateOf(initial.imagePath) }
    var pickedUri by rememberSaveable { mutableStateOf(initial.pickedImageUri) }
    var editingIcon by rememberSaveable { mutableStateOf(false) }
    // Трогал ли пользователь иконку/цвет: «Выбрать» без правок не должен снимать фото.
    var iconTouched by rememberSaveable { mutableStateOf(false) }

    // Выбор иконки и фото взаимоисключающие: иконка снимает фото.
    val clearPhoto = {
        imagePath = ""
        pickedUri = null
    }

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
            onDone(
                VisualSelection(
                    iconName = iconName,
                    colorIndex = colorIndex,
                    imagePath = "",
                    pickedImageUri = uri.toString()
                )
            )
        }
    }

    val photos by produceState(initialValue = emptyList<Uri>(), granted, partial) {
        value = if (granted) withContext(Dispatchers.IO) { queryRecentPhotos(context) } else emptyList()
    }

    val (selectedColor, selectedForeground) = categoryColors(colorIndex)
    val selectedIcon = availableIconsByName[iconName]?.icon ?: Icons.Rounded.Category

    BackHandler(enabled = editingIcon) { editingIcon = false }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = if (editingIcon) null else stringResource(R.string.visual_picker_title),
                leftIcon = { BackIcon() },
                leftAction = { if (editingIcon) editingIcon = false else onBack() }
            )
        },
        bottomBar = {
            if (editingIcon) {
                ButtonBar(
                    primaryButton = {
                        Button(
                            onClick = {
                                onDone(
                                    VisualSelection(
                                        iconName = iconName,
                                        colorIndex = colorIndex,
                                        imagePath = if (iconTouched) "" else imagePath,
                                        pickedImageUri = if (iconTouched) null else pickedUri
                                    )
                                )
                            },
                            size = ButtonSize.L,
                            variant = ButtonVariant.PRIMARY
                        ) { Text(stringResource(R.string.visual_picker_choose)) }
                    }
                )
            }
        }
    ) { paddingValues ->
        if (editingIcon) {
            IconScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                iconName = iconName,
                colorIndex = colorIndex,
                onSelectIcon = {
                    iconName = it
                    iconTouched = true
                    clearPhoto()
                },
                onSelectColor = {
                    colorIndex = it
                    iconTouched = true
                    clearPhoto()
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
                icon = selectedIcon,
                color = selectedColor,
                tint = selectedForeground,
                onIconCell = { editingIcon = true },
                onPhoto = { uri ->
                    onDone(
                        VisualSelection(
                            iconName = iconName,
                            colorIndex = colorIndex,
                            imagePath = "",
                            pickedImageUri = uri.toString()
                        )
                    )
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
    icon: ImageVector,
    color: Color,
    tint: Color,
    onIconCell: () -> Unit,
    onPhoto: (Uri) -> Unit,
    onRequestAccess: () -> Unit,
    onPickOne: () -> Unit,
    onSelectMore: () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = modifier,
        contentPadding = PaddingValues(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item(key = "icon") {
            IconCell(icon = icon, color = color, tint = tint, onClick = onIconCell)
        }
        if (!granted && !partial) {
            item(key = "access", span = { GridItemSpan(maxLineSpan) }) {
                NoAccessBlock(onRequestAccess = onRequestAccess, onPickOne = onPickOne)
            }
        }
        items(photos, key = { it.toString() }) { uri ->
            PhotoCell(uri = uri, onClick = { onPhoto(uri) })
        }
        if (partial) {
            item(key = "more") {
                MorePhotosCell(onClick = onSelectMore)
            }
        }
    }
}

/** Первая плитка сетки: выбранная иконка на выбранном цвете. */
@Composable
private fun IconCell(
    icon: ImageVector,
    color: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(R.string.visual_picker_icon_title),
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun NoAccessBlock(onRequestAccess: () -> Unit, onPickOne: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.md),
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
}

@Composable
private fun PhotoCell(uri: Uri, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(CircleShape)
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
            .clip(CircleShape)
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

/** Экран иконки и цвета по кадру 1.2.1: аватар 96, две белые карточки, «Выбрать». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconScreen(
    modifier: Modifier,
    iconName: String,
    colorIndex: Int,
    onSelectIcon: (String) -> Unit,
    onSelectColor: (Int) -> Unit
) {
    val (color, foreground) = categoryColors(colorIndex)
    val icon = availableIconsByName[iconName]?.icon ?: Icons.Rounded.Category
    val colorOptions = categoryPickerColors()
    val colorLabel = stringResource(R.string.category_color_label)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        EntityAvatar(
            imageModel = null,
            icon = icon,
            background = color,
            size = 96.dp,
            shape = CircleShape,
            tint = foreground,
            contentDescription = stringResource(R.string.category_icon_label)
        )
        PickerSection(title = stringResource(R.string.visual_picker_background_color)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                colorOptions.forEachIndexed { index, option ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(option)
                            .then(
                                if (index == colorIndex) {
                                    Modifier.border(2.dp, FinanceTheme.colors.brandDefault, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectColor(index) }
                            .semantics { contentDescription = "$colorLabel ${index + 1}" }
                    )
                }
            }
        }
        PickerSection(title = stringResource(R.string.category_icon_label)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 6,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                availableIcons.forEach { option ->
                    val isSelected = option.name == iconName
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    FinanceTheme.colors.brandDefault
                                } else {
                                    FinanceTheme.colors.backgroundSurface03
                                }
                            )
                            .clickable { onSelectIcon(option.name) },
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon24(
                            option.icon,
                            contentDescription = null,
                            tint = if (isSelected) FinanceTheme.colors.staticLight else FinanceTheme.colors.textDefault
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerSection(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Text(
            text = title,
            style = FinanceTypography.h4,
            color = FinanceTheme.colors.textDefault
        )
        val shape = RoundedCornerShape(Radius.xl)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
                .clip(shape)
                .background(FinanceTheme.colors.backgroundElevated01)
                .padding(Spacing.md)
        ) {
            content()
        }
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
