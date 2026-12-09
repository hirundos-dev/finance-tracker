package com.example.marle.feature.cashback

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.ModalCard
import com.example.marle.core.ui.components.ModalCardAction
import com.example.marle.core.ui.components.ModalHero
import com.example.marle.core.ui.components.VisualSelectionRow
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.ui.openVisualPicker
import com.example.marle.core.ui.rememberVisualSelectionResult
import com.example.marle.data.CashbackCategory
import kotlinx.coroutines.launch
import com.example.marle.core.ui.R as CoreUiR

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CashbackCategoryFormScreen(
    categoryId: Long?,
    viewModel: CashbackViewModel,
    navController: NavController
) {
    var category by remember { mutableStateOf<CashbackCategory?>(null) }
    var loaded by remember { mutableStateOf(categoryId == null) }
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    var pendingCreatedName by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(categoryId) {
        if (categoryId != null) category = viewModel.getCategory(categoryId)
        loaded = true
    }

    // Создание идёт fire-and-forget: закрываем форму только когда новая категория
    // появилась в потоке. Дубликат остаётся на экране с предупреждением от VM.
    LaunchedEffect(categories, pendingCreatedName) {
        val pending = pendingCreatedName ?: return@LaunchedEffect
        if (categories.orEmpty().any { it.name == pending }) {
            pendingCreatedName = null
            navController.popBackStack()
        }
    }

    CashbackCategoryFormScreenContent(
        categoryId = categoryId,
        category = category,
        loaded = loaded,
        navController = navController,
        onSave = { edited, imageUri, clearImage ->
            if (categoryId == null) {
                val trimmed = edited.name.trim()
                if (categories.orEmpty().none { it.name == trimmed }) pendingCreatedName = trimmed
                viewModel.addCustomCategory(trimmed, edited.iconName, edited.colorIndex, imageUri)
            } else {
                scope.launch {
                    // Дубликат/ошибка отклонены ViewModel — закрываем форму только после успеха.
                    if (viewModel.updateCategory(edited, imageUri, clearImage)) {
                        navController.popBackStack()
                    }
                }
            }
        },
        onDelete = { edited ->
            viewModel.deleteCategory(edited.id)
            navController.popBackStack()
        }
    )
}

/** `internal` — чтобы экранные тесты видели состояние без ViewModel и навигации. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun CashbackCategoryFormScreenContent(
    categoryId: Long?,
    category: CashbackCategory?,
    loaded: Boolean,
    navController: NavController,
    onSave: (CashbackCategory, Uri?, Boolean) -> Unit,
    onDelete: (CashbackCategory) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var selectedIconName by rememberSaveable {
        mutableStateOf(availableIcons.firstOrNull()?.name.orEmpty())
    }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }
    var imagePath by rememberSaveable { mutableStateOf("") }
    var pickedImageUri by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var filledForCategoryId by rememberSaveable { mutableLongStateOf(-1L) }

    val visualResult = rememberVisualSelectionResult(navController)
    LaunchedEffect(visualResult) {
        val selection = visualResult ?: return@LaunchedEffect
        selectedIconName = selection.iconName
        selectedColorIndex = selection.colorIndex
        imagePath = selection.imagePath
        pickedImageUri = selection.pickedImageUri
    }

    // Заполнение из БД — один раз на категорию: поворот экрана не затирает правки.
    LaunchedEffect(category?.id) {
        val current = category ?: return@LaunchedEffect
        if (filledForCategoryId == current.id) return@LaunchedEffect
        name = current.name
        selectedIconName = current.iconName
        selectedColorIndex = current.colorIndex
        imagePath = current.imagePath
        filledForCategoryId = current.id
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(
                    if (categoryId == null) R.string.cashback_categories_new_title
                    else R.string.cashback_categories_edit_title
                ),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() },
                rightIcon1 = if (category?.isCustom == true) {
                    {
                        AppIcon24(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(CoreUiR.string.delete),
                            tint = FinanceTheme.colors.errorDefault
                        )
                    }
                } else {
                    null
                },
                rightAction1 = { showDeleteDialog = true }
            )
        },
        bottomBar = {
            ButtonBar(
                background = BarBackground.SEMI_TRANSPARENT,
                primaryButton = {
                    Button(
                        onClick = {
                            val current = category
                            when {
                                categoryId == null -> onSave(
                                    CashbackCategory(
                                        name = name.trim(),
                                        iconName = selectedIconName,
                                        colorIndex = selectedColorIndex,
                                        imagePath = imagePath
                                    ),
                                    pickedImageUri?.let(Uri::parse),
                                    false
                                )
                                current != null -> {
                                    val clearImage = pickedImageUri == null &&
                                        imagePath.isEmpty() && current.imagePath.isNotEmpty()
                                    onSave(
                                        current.copy(
                                            name = name.trim(),
                                            iconName = selectedIconName,
                                            colorIndex = selectedColorIndex,
                                            imagePath = imagePath
                                        ),
                                        pickedImageUri?.let(Uri::parse),
                                        clearImage
                                    )
                                }
                                else -> navController.popBackStack()
                            }
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        enabled = name.isNotBlank()
                    ) { Text(stringResource(CoreUiR.string.save)) }
                },
                secondaryButton = {
                    Button(
                        onClick = { navController.popBackStack() },
                        size = ButtonSize.L,
                        variant = ButtonVariant.SECONDARY
                    ) { Text(stringResource(CoreUiR.string.cancel)) }
                }
            )
        }
    ) { paddingValues ->
        if (!loaded) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.cashback_category_name_hint),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))
            VisualSelectionRow(
                iconName = selectedIconName,
                colorIndex = selectedColorIndex,
                imagePath = imagePath,
                pickedImageUri = pickedImageUri,
                onClick = {
                    navController.openVisualPicker(
                        VisualSelection(
                            iconName = selectedIconName,
                            colorIndex = selectedColorIndex,
                            imagePath = imagePath,
                            pickedImageUri = pickedImageUri
                        )
                    )
                }
            )
        }
    }

    if (showDeleteDialog) {
        val current = category
        val haptics = LocalHaptics.current
        ModalCard(
            visible = showDeleteDialog,
            onDismiss = { showDeleteDialog = false },
            title = stringResource(R.string.cashback_delete_category_title),
            description = stringResource(R.string.cashback_delete_category_message),
            heroImage = {
                ModalHero(
                    imageVector = Icons.Rounded.Delete,
                    backgroundColor = FinanceTheme.colors.errorSoft,
                    tint = FinanceTheme.colors.errorDefault
                )
            },
            primaryAction = ModalCardAction(
                text = stringResource(CoreUiR.string.delete),
                onClick = {
                    haptics.confirm()
                    showDeleteDialog = false
                    if (current != null) onDelete(current)
                }
            ),
            secondaryAction = ModalCardAction(
                text = stringResource(CoreUiR.string.cancel),
                onClick = { showDeleteDialog = false }
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CashbackCategoryFormScreenPreview() {
    MarleTheme {
        CashbackCategoryFormScreenContent(
            categoryId = null,
            category = null,
            loaded = true,
            navController = rememberNavController(),
            onSave = { _, _, _ -> },
            onDelete = {}
        )
    }
}
