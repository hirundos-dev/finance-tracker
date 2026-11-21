package com.example.marle.feature.settings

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
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.presentation.MerchantViewModel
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
import com.example.marle.core.ui.merchantLabel
import com.example.marle.core.ui.openVisualPicker
import com.example.marle.core.ui.rememberVisualSelectionResult
import com.example.marle.data.Merchant
import kotlinx.coroutines.launch
import com.example.marle.core.ui.R as CoreUiR

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MerchantFormScreen(
    merchantViewModel: MerchantViewModel,
    merchantId: Long?,
    navController: NavController
) {
    var merchant by remember { mutableStateOf<Merchant?>(null) }
    var loaded by remember { mutableStateOf(merchantId == null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(merchantId) {
        if (merchantId != null) merchant = merchantViewModel.getById(merchantId)
        loaded = true
    }

    MerchantFormScreenContent(
        merchantId = merchantId,
        merchant = merchant,
        loaded = loaded,
        navController = navController,
        onSave = { edited, imageUri, clearImage ->
            scope.launch {
                // Дубликат/ошибка отклонены ViewModel — закрываем форму только после успеха,
                // иначе пользователь теряет введённые правки.
                val saved = if (merchantId == null) {
                    merchantViewModel.add(
                        name = edited.name,
                        keywords = edited.keywords,
                        iconName = edited.iconName,
                        colorIndex = edited.colorIndex,
                        imageUri = imageUri
                    )
                } else {
                    merchantViewModel.update(edited, newImageUri = imageUri, clearImage = clearImage)
                }
                if (saved) navController.popBackStack()
            }
        },
        onDelete = { edited ->
            merchantViewModel.delete(edited)
            navController.popBackStack()
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun MerchantFormScreenContent(
    merchantId: Long?,
    merchant: Merchant?,
    loaded: Boolean,
    navController: NavController,
    onSave: (Merchant, Uri?, Boolean) -> Unit,
    onDelete: (Merchant) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var keywords by rememberSaveable { mutableStateOf("") }
    var selectedIconName by rememberSaveable { mutableStateOf(availableIcons.firstOrNull()?.name ?: "") }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }
    var imagePath by rememberSaveable { mutableStateOf("") }
    var pickedImageUri by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var filledForMerchantId by rememberSaveable { mutableLongStateOf(-1L) }

    val visualResult = rememberVisualSelectionResult(navController)
    LaunchedEffect(visualResult) {
        val selection = visualResult ?: return@LaunchedEffect
        selectedIconName = selection.iconName
        selectedColorIndex = selection.colorIndex
        imagePath = selection.imagePath
        pickedImageUri = selection.pickedImageUri
    }

    // Заполнение из БД — один раз на мерчант: иначе поворот экрана затирает
    // несохранённые правки (мерчант перезагружается, поля восстановлены из saveable).
    LaunchedEffect(merchant?.id) {
        val current = merchant ?: return@LaunchedEffect
        if (filledForMerchantId == current.id) return@LaunchedEffect
        name = current.name
        keywords = current.keywords
        selectedIconName = current.iconName
        selectedColorIndex = current.colorIndex
        imagePath = current.imagePath
        filledForMerchantId = current.id
    }

    val isPreset = merchant != null && !merchant.isCustom
    val presetLabel = if (merchant != null) merchantLabel(merchant) else ""

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(
                    if (merchantId == null) R.string.merchant_form_new_title
                    else R.string.merchant_form_edit_title
                ),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() },
                rightIcon1 = if (merchant != null && merchant.isCustom) {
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
                            val current = merchant
                            when {
                                merchantId == null -> onSave(
                                    Merchant(
                                        name = name.trim(),
                                        keywords = keywords,
                                        iconName = selectedIconName,
                                        colorIndex = selectedColorIndex,
                                        imagePath = imagePath
                                    ),
                                    pickedImageUri?.let(Uri::parse),
                                    false
                                )
                                current != null -> {
                                    val clearImage =
                                        pickedImageUri == null && imagePath.isEmpty() && current.imagePath.isNotEmpty()
                                    onSave(
                                        current.copy(
                                            // У предустановки каноническое имя не меняется —
                                            // пользователь правит только ключевые слова и оформление.
                                            name = if (current.isCustom) name.trim() else current.name,
                                            keywords = keywords,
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
                        enabled = isPreset || name.isNotBlank()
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
                value = if (isPreset) presetLabel else name,
                onValueChange = { name = it },
                label = stringResource(R.string.merchant_form_name_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isPreset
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
                label = stringResource(R.string.merchant_form_keywords_label),
                placeholder = stringResource(R.string.merchant_form_keywords_placeholder),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false
            )
        }
    }

    if (showDeleteDialog) {
        val current = merchant
        val haptics = LocalHaptics.current
        ModalCard(
            visible = showDeleteDialog,
            onDismiss = { showDeleteDialog = false },
            title = stringResource(R.string.merchant_form_delete_title),
            description = stringResource(R.string.merchant_form_delete_message),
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
private fun MerchantFormScreenPreview() {
    MarleTheme {
        MerchantFormScreenContent(
            merchantId = null,
            merchant = null,
            loaded = true,
            navController = rememberNavController(),
            onSave = { _, _, _ -> },
            onDelete = {}
        )
    }
}
