package com.example.marle.feature.cashback

import android.net.Uri

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.data.Bank
import com.example.marle.core.ui.VisualPickerMode
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.components.AppSearchField
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BankAvatar
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.DeleteIcon
import com.example.marle.core.ui.components.EntityAvatar
import com.example.marle.core.ui.components.ModalCard
import com.example.marle.core.ui.components.ModalCardAction
import com.example.marle.core.ui.components.ModalCardActionType
import com.example.marle.core.ui.components.rememberPickedImageModel
import com.example.marle.core.ui.components.rememberVisualImageModel
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.ui.openVisualPicker
import com.example.marle.core.ui.rememberVisualSelectionResult
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.presentation.CashbackViewModel

private const val NoBank = 0L

/** Шаги визарда добавления кешбэка: банк → категории → процент. */
private enum class WizardStep { BANK, NEW_BANK, CATEGORIES, NEW_CATEGORY, FINAL }

@Composable
fun AddCashbackScreen(navController: NavController, viewModel: CashbackViewModel) {
    val banks by viewModel.banks.collectAsStateWithLifecycle()
    val haptics = LocalHaptics.current

    var step by rememberSaveable { mutableStateOf(WizardStep.BANK) }
    var selectedBankId by rememberSaveable { mutableStateOf(NoBank) }
    var search by rememberSaveable { mutableStateOf("") }
    var newBankName by rememberSaveable { mutableStateOf("") }
    var newBankVisual by rememberSaveable { mutableStateOf(VisualSelection()) }
    var pendingBankName by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingBankId by rememberSaveable { mutableStateOf(NoBank) }

    val visualResult = rememberVisualSelectionResult(navController)
    LaunchedEffect(visualResult) {
        if (visualResult != null) newBankVisual = visualResult
    }

    // Созданный банк появляется в потоке асинхронно — ловим его по имени
    // и сразу ведём дальше по визарду.
    LaunchedEffect(banks, pendingBankName) {
        val pending = pendingBankName ?: return@LaunchedEffect
        val created = banks.orEmpty().firstOrNull { it.name == pending } ?: return@LaunchedEffect
        selectedBankId = created.id
        pendingBankName = null
        newBankName = ""
        newBankVisual = VisualSelection()
        search = ""
        step = WizardStep.CATEGORIES
    }

    val onBack: () -> Unit = {
        val target = when (step) {
            WizardStep.BANK -> null
            WizardStep.NEW_BANK, WizardStep.CATEGORIES -> WizardStep.BANK
            WizardStep.NEW_CATEGORY, WizardStep.FINAL -> WizardStep.CATEGORIES
        }
        search = ""
        if (target == null) {
            navController.popBackStack()
        } else {
            // Возврат на шаг банка сбрасывает незавершённое создание: иначе
            // неудачное сохранение оставило бы кнопку «Сохранить» выключенной.
            if (step == WizardStep.NEW_BANK) pendingBankName = null
            step = target
        }
    }

    val title = stringResource(
        when (step) {
            WizardStep.BANK -> R.string.cashback_wizard_bank_title
            WizardStep.NEW_BANK -> R.string.cashback_wizard_new_bank_title
            WizardStep.CATEGORIES -> R.string.cashback_wizard_categories_title
            WizardStep.NEW_CATEGORY -> R.string.cashback_wizard_new_category_title
            WizardStep.FINAL -> R.string.cashback_wizard_final_title
        }
    )

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = title,
                leftIcon = { BackIcon() },
                leftAction = onBack
            )
        },
        bottomBar = {
            if (step == WizardStep.NEW_BANK) {
                ButtonBar(
                    background = BarBackground.SEMI_TRANSPARENT,
                    primaryButton = {
                        Button(
                            onClick = {
                                val name = newBankName.trim()
                                pendingBankName = name
                                haptics.confirm()
                                viewModel.addCustomBank(
                                    name = name,
                                    colorIndex = newBankVisual.colorIndex,
                                    imageUri = newBankVisual.pickedImageUri?.let(Uri::parse)
                                )
                            },
                            size = ButtonSize.L,
                            variant = ButtonVariant.PRIMARY,
                            enabled = newBankName.isNotBlank() && pendingBankName == null
                        ) { Text(stringResource(R.string.cashback_save)) }
                    }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (step) {
                WizardStep.BANK -> BankStep(
                    banks = banks.orEmpty(),
                    search = search,
                    onSearchChange = { search = it },
                    onSelect = { bank ->
                        selectedBankId = bank.id
                        search = ""
                        step = WizardStep.CATEGORIES
                    },
                    onAdd = {
                        newBankName = ""
                        newBankVisual = VisualSelection()
                        pendingBankName = null
                        step = WizardStep.NEW_BANK
                    },
                    onDelete = { deletingBankId = it }
                )
                WizardStep.NEW_BANK -> NewBankStep(
                    name = newBankName,
                    onNameChange = { value ->
                        newBankName = value
                        // Пока фото не выбрано, цвет банка выводится из названия.
                        if (newBankVisual.pickedImageUri == null) {
                            newBankVisual = newBankVisual.copy(colorIndex = colorForName(value))
                        }
                    },
                    visual = newBankVisual,
                    onPickPhoto = {
                        navController.openVisualPicker(newBankVisual, VisualPickerMode.PHOTO_ONLY)
                    }
                )
                // Задачи 7–8 наполняют эти шаги.
                WizardStep.CATEGORIES, WizardStep.NEW_CATEGORY, WizardStep.FINAL -> Unit
            }
        }
    }

    ModalCard(
        visible = deletingBankId != NoBank,
        onDismiss = { deletingBankId = NoBank },
        title = stringResource(R.string.cashback_delete_bank_title),
        description = stringResource(R.string.cashback_delete_bank_message),
        primaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_delete_confirm),
            onClick = {
                haptics.confirm()
                viewModel.deleteBank(deletingBankId)
                if (deletingBankId == selectedBankId) selectedBankId = NoBank
                deletingBankId = NoBank
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_cancel),
            type = ModalCardActionType.SECONDARY,
            onClick = { deletingBankId = NoBank }
        )
    )
}

@Composable
private fun BankStep(
    banks: List<Bank>,
    search: String,
    onSearchChange: (String) -> Unit,
    onSelect: (Bank) -> Unit,
    onAdd: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val filtered = remember(banks, search) {
        val query = search.trim()
        if (query.isEmpty()) banks else banks.filter { it.name.contains(query, ignoreCase = true) }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = Spacing.sm, start = Spacing.md, end = Spacing.md)
    ) {
        AppSearchField(
            value = search,
            onValueChange = onSearchChange,
            placeholder = stringResource(R.string.cashback_search_bank_placeholder)
        )
        Spacer(modifier = Modifier.height(Spacing.md))
        if (filtered.isEmpty() && search.isNotBlank()) {
            WizardSearchEmpty(
                title = stringResource(R.string.cashback_search_bank_empty_title),
                description = stringResource(R.string.cashback_search_bank_empty_description),
                onAdd = onAdd,
                modifier = Modifier.weight(1f)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                if (filtered.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.lg))
                            .background(FinanceTheme.colors.backgroundSurface01)
                            .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                    ) {
                        filtered.forEach { bank ->
                            WizardRow(
                                avatar = { BankAvatar(bank = bank, size = 40.dp) },
                                title = bank.name,
                                trailing = {
                                    if (bank.isCustom) {
                                        DeleteButton(onClick = { onDelete(bank.id) })
                                    }
                                },
                                onClick = { onSelect(bank) }
                            )
                        }
                    }
                }
                WizardAddRow(
                    text = stringResource(R.string.cashback_add_bank),
                    onClick = onAdd
                )
            }
        }
    }
}

@Composable
private fun NewBankStep(
    name: String,
    onNameChange: (String) -> Unit,
    visual: VisualSelection,
    onPickPhoto: () -> Unit
) {
    val imageModel = if (visual.pickedImageUri != null) {
        rememberPickedImageModel(visual.pickedImageUri)
    } else {
        rememberVisualImageModel(visual.imagePath)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.sm, start = Spacing.md, end = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        EntityAvatar(
            imageModel = imageModel,
            icon = Icons.Rounded.AddAPhoto,
            background = FinanceTheme.colors.brandMuted,
            size = 56.dp,
            shape = CircleShape,
            tint = FinanceTheme.colors.brandHard,
            contentDescription = stringResource(R.string.cashback_visual_change),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onPickPhoto)
        )
        AppTextField(
            value = name,
            onValueChange = onNameChange,
            label = stringResource(R.string.cashback_bank_name_hint),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DeleteButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        DeleteIcon()
    }
}

/** Стабильный цвет банка из названия: одинаковое имя — одинаковый цвет. */
private fun colorForName(name: String): Int =
    Math.floorMod(name.trim().hashCode(), availableColors.size)
