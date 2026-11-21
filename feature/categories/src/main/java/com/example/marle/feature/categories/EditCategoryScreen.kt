package com.example.marle.feature.categories

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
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
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.ui.openVisualPicker
import com.example.marle.core.ui.rememberVisualSelectionResult
import com.example.marle.data.Category
import com.example.marle.data.TransactionType
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.R as CoreUiR

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditCategoryScreen(
    categoryId: Long,
    categoriesViewModel: CategoriesViewModel,
    navController: NavController
) {
    var currentCategory by remember { mutableStateOf<Category?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(categoryId) {
        val cat = categoriesViewModel.getCategoryById(categoryId)
        if (cat != null) {
            currentCategory = cat
        }
        loaded = true
    }

    EditCategoryScreenContent(
        categoryId = categoryId,
        category = currentCategory,
        loaded = loaded,
        navController = navController,
        onUpdate = { edited, imageUri ->
            categoriesViewModel.updateCategory(
                edited,
                oldName = currentCategory?.name ?: edited.name,
                newImageUri = imageUri
            )
            navController.popBackStack()
        },
        onDelete = { cat ->
            categoriesViewModel.deleteCategory(cat)
            navController.popBackStack()
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EditCategoryScreenContent(
    categoryId: Long,
    category: Category?,
    loaded: Boolean,
    navController: NavController,
    onUpdate: (Category, Uri?) -> Unit,
    onDelete: (Category) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var keywords by rememberSaveable { mutableStateOf("") }
    var selectedIconName by rememberSaveable { mutableStateOf("") }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }
    var imagePath by rememberSaveable { mutableStateOf("") }
    var pickedImageUri by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val visualResult = rememberVisualSelectionResult(navController)
    LaunchedEffect(visualResult) {
        val selection = visualResult ?: return@LaunchedEffect
        selectedIconName = selection.iconName
        selectedColorIndex = selection.colorIndex
        imagePath = selection.imagePath
        pickedImageUri = selection.pickedImageUri
    }

    // Заполнение из БД — один раз на категорию: иначе поворот экрана затирает
    // несохранённые правки (category перезагружается, поля восстановлены из saveable).
    var filledForCategoryId by rememberSaveable { mutableLongStateOf(-1L) }

    LaunchedEffect(category?.id) {
        val cat = category ?: return@LaunchedEffect
        if (filledForCategoryId == cat.id) return@LaunchedEffect
        name = cat.name
        keywords = cat.keywords
        selectedIconName = cat.iconName
        selectedColorIndex = cat.colorIndex
        imagePath = cat.imagePath
        filledForCategoryId = cat.id
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            val cat = category
            CustomNavigationBar(
                title = stringResource(R.string.category_edit),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() },
                rightIcon1 = if (cat != null && !cat.isDefault) {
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
                            val trimmedName = name.trim()
                            if (trimmedName.isNotBlank()) {
                                val cat = category
                                if (cat != null) {
                                    onUpdate(
                                        cat.copy(
                                            name = trimmedName,
                                            keywords = keywords,
                                            iconName = selectedIconName,
                                            colorIndex = selectedColorIndex,
                                            imagePath = imagePath
                                        ),
                                        pickedImageUri?.let(Uri::parse)
                                    )
                                } else {
                                    navController.popBackStack()
                                }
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
                label = stringResource(R.string.category_name_label),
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

            Spacer(modifier = Modifier.height(12.dp))
            AppTextField(
                value = keywords,
                onValueChange = { keywords = it },
                label = stringResource(R.string.category_keywords_label),
                placeholder = stringResource(R.string.category_keywords_placeholder),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false
            )

        }
    }

    if (showDeleteDialog) {
        val cat = category
        val haptics = LocalHaptics.current
        ModalCard(
            visible = showDeleteDialog,
            onDismiss = { showDeleteDialog = false },
            title = stringResource(R.string.category_delete_dialog_title),
            description = stringResource(R.string.category_delete_dialog_message),
            heroImage = {
                // Разрушающее подтверждение — герой в цветах ошибки, а не бренда.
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
                    if (cat != null) {
                        onDelete(cat)
                    }
                }
            ),
            secondaryAction = ModalCardAction(
                text = stringResource(CoreUiR.string.cancel),
                // Отмена ничего не фиксирует — тактильного отклика не получает.
                onClick = { showDeleteDialog = false }
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun EditCategoryScreenPreview() {
    MarleTheme {
        EditCategoryScreenContent(
            categoryId = 1,
            category = Category(
                id = 1,
                name = "Продукты",
                keywords = "еда продукты супермаркет",
                type = TransactionType.EXPENSE,
                isDefault = false,
                iconName = "",
                colorIndex = 2
            ),
            loaded = true,
            navController = rememberNavController(),
            onUpdate = { _, _ -> },
            onDelete = {}
        )
    }
}
