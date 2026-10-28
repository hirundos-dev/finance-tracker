package com.example.marle.feature.cashback

import com.example.marle.core.ui.cashbackCategoryLabel

import com.example.marle.core.ui.R as CoreUiR

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.ui.iconLabelRes
import com.example.marle.core.ui.cashbackCategoryColorIndex
import com.example.marle.core.ui.cashbackCategoryColors
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BankAvatar
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.BarCloud
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CategoryAvatar
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.DeleteIcon
import com.example.marle.core.ui.components.ModalCard
import com.example.marle.core.ui.components.ModalCardAction
import com.example.marle.core.ui.components.ModalCardActionType
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.categoryPalette
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.common.formatAmountEdit
import com.example.marle.utils.parsePercentInput
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.presentation.CategoryPercent
import com.example.marle.core.ui.haptics.Haptics

private const val NoBank = 0L
private const val NoId = 0L

@Composable
fun AddCashbackScreen(navController: NavController, viewModel: CashbackViewModel) {
    val banks = viewModel.banks.collectAsStateWithLifecycle().value
    val categories = viewModel.categories.collectAsStateWithLifecycle().value
    val groups = viewModel.selectedGroups.collectAsStateWithLifecycle().value
    val haptics = LocalHaptics.current

    var selectedBankId by rememberSaveable { mutableStateOf(NoBank) }
    var percentInputs by remember { mutableStateOf(emptyMap<Long, String>()) }
    var prefilledBankId by remember { mutableStateOf(NoBank) }

    var showBankDialog by remember { mutableStateOf(false) }
    var newBankName by remember { mutableStateOf("") }
    var newBankColorIndex by remember { mutableStateOf(0) }
    var deleteBankId by remember { mutableStateOf(NoId) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryIcon by remember { mutableStateOf(availableIcons.firstOrNull()?.name.orEmpty()) }
    var newCategoryColor by remember { mutableStateOf(0) }
    var deleteCategoryId by remember { mutableStateOf(NoId) }

    // Правка визуала существующей категории (в т.ч. преднастроенной).
    var editCategoryId by remember { mutableStateOf(NoId) }
    var editCategoryIcon by remember { mutableStateOf("") }
    var editCategoryColor by remember { mutableStateOf(0) }

    // Предзаполнение процентов выбранного банка из загруженного месяца.
    LaunchedEffect(selectedBankId, groups) {
        val loaded = groups
        if (selectedBankId != NoBank && selectedBankId != prefilledBankId && loaded != null) {
            percentInputs = buildMap {
                loaded.forEach { group ->
                    group.banks.firstOrNull { it.bank.id == selectedBankId }?.let { bankPercent ->
                        put(group.category.id, formatAmountEdit(bankPercent.percent))
                    }
                }
            }
            prefilledBankId = selectedBankId
        }
    }

    val categoryList = categories.orEmpty()
    val entries = categoryList.mapNotNull { category ->
        val raw = percentInputs[category.id].orEmpty()
        if (raw.isBlank()) null else parsePercentInput(raw)?.let { CategoryPercent(category.id, it) }
    }
    val hasInvalidInput = categoryList.any { category ->
        val raw = percentInputs[category.id].orEmpty()
        raw.isNotBlank() && parsePercentInput(raw) == null
    }
    val canSave = selectedBankId != NoBank && categories != null && !hasInvalidInput

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.cashback_add_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        bottomBar = {
            ButtonBar(
                background = BarBackground.SEMI_TRANSPARENT,
                primaryButton = {
                    Button(
                        onClick = {
                            viewModel.saveEntries(selectedBankId, entries)
                            navController.popBackStack()
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        enabled = canSave
                    ) { Text(stringResource(R.string.cashback_save)) }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            banks.orEmpty().forEach { bank ->
                BankRow(
                    bank = bank,
                    selected = bank.id == selectedBankId,
                    onSelect = { selectedBankId = bank.id },
                    onDelete = { deleteBankId = bank.id }
                )
            }

            AddRow(
                text = stringResource(R.string.cashback_add_bank),
                onClick = {
                    newBankName = ""
                    newBankColorIndex = 0
                    showBankDialog = true
                }
            )

            if (selectedBankId != NoBank) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                categoryList.forEach { category ->
                    PercentRow(
                        category = category,
                        value = percentInputs[category.id].orEmpty(),
                        onValueChange = { percentInputs = percentInputs + (category.id to it) },
                        onEdit = {
                            editCategoryIcon = category.iconName
                            editCategoryColor = cashbackCategoryColorIndex(category)
                            editCategoryId = category.id
                        },
                        onDelete = if (category.isCustom) {
                            { deleteCategoryId = category.id }
                        } else null
                    )
                }

                AddRow(
                    text = stringResource(R.string.cashback_add_category),
                    onClick = {
                        newCategoryName = ""
                        newCategoryIcon = availableIcons.firstOrNull()?.name.orEmpty()
                        newCategoryColor = 0
                        showCategoryDialog = true
                    }
                )
            }
        }
    }

    ModalCard(
        visible = showBankDialog,
        onDismiss = { showBankDialog = false },
        title = stringResource(R.string.cashback_add_bank),
        primaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_save),
            enabled = newBankName.isNotBlank(),
            onClick = {
                haptics.confirm()
                viewModel.addCustomBank(newBankName, newBankColorIndex)
                showBankDialog = false
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_cancel),
            type = ModalCardActionType.SECONDARY,
            onClick = { showBankDialog = false }
        ),
        extraContent = {
            AppTextField(
                value = newBankName,
                onValueChange = { newBankName = it },
                label = stringResource(R.string.cashback_bank_name_hint),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            ColorPicker(
                selectedIndex = newBankColorIndex,
                onSelect = { newBankColorIndex = it }
            )
        }
    )

    ModalCard(
        visible = showCategoryDialog,
        onDismiss = { showCategoryDialog = false },
        title = stringResource(R.string.cashback_add_category),
        primaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_save),
            enabled = newCategoryName.isNotBlank(),
            onClick = {
                haptics.confirm()
                viewModel.addCustomCategory(newCategoryName, newCategoryIcon, newCategoryColor)
                showCategoryDialog = false
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_cancel),
            type = ModalCardActionType.SECONDARY,
            onClick = { showCategoryDialog = false }
        ),
        extraContent = {
            AppTextField(
                value = newCategoryName,
                onValueChange = { newCategoryName = it },
                label = stringResource(R.string.cashback_category_name_hint),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            CategoryIconPicker(
                selectedIconName = newCategoryIcon,
                onSelect = { newCategoryIcon = it }
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            CategoryColorPicker(
                selectedIndex = newCategoryColor,
                onSelect = { newCategoryColor = it }
            )
        }
    )

    // Правка визуала уже существующей категории: имя не меняется — только
    // иконка и цвет, поэтому диалог без текстового поля.
    ModalCard(
        visible = editCategoryId != NoId,
        onDismiss = { editCategoryId = NoId },
        title = stringResource(R.string.cashback_edit_category),
        primaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_save),
            onClick = {
                haptics.confirm()
                viewModel.updateCategoryVisuals(editCategoryId, editCategoryIcon, editCategoryColor)
                editCategoryId = NoId
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_cancel),
            type = ModalCardActionType.SECONDARY,
            onClick = { editCategoryId = NoId }
        ),
        extraContent = {
            CategoryIconPicker(
                selectedIconName = editCategoryIcon,
                onSelect = { editCategoryIcon = it }
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            CategoryColorPicker(
                selectedIndex = editCategoryColor,
                onSelect = { editCategoryColor = it }
            )
        }
    )

    ModalCard(
        visible = deleteBankId != NoId,
        onDismiss = { deleteBankId = NoId },
        title = stringResource(R.string.cashback_delete_bank_title),
        description = stringResource(R.string.cashback_delete_bank_message),
        primaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_delete_confirm),
            onClick = {
                haptics.confirm()
                viewModel.deleteBank(deleteBankId)
                if (deleteBankId == selectedBankId) selectedBankId = NoBank
                deleteBankId = NoId
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_cancel),
            type = ModalCardActionType.SECONDARY,
            onClick = { deleteBankId = NoId }
        )
    )

    ModalCard(
        visible = deleteCategoryId != NoId,
        onDismiss = { deleteCategoryId = NoId },
        title = stringResource(R.string.cashback_delete_category_title),
        description = stringResource(R.string.cashback_delete_category_message),
        primaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_delete_confirm),
            onClick = {
                haptics.confirm()
                viewModel.deleteCategory(deleteCategoryId)
                deleteCategoryId = NoId
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_cancel),
            type = ModalCardActionType.SECONDARY,
            onClick = { deleteCategoryId = NoId }
        )
    )
}

@Composable
private fun BankRow(
    bank: Bank,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(
                if (selected) FinanceTheme.colors.backgroundSurface03 else Color.Transparent
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        BankAvatar(bank = bank, size = 40.dp)
        Text(
            text = bank.name,
            style = FinanceTypography.label2_strong,
            color = FinanceTheme.colors.textDefault,
            modifier = Modifier.weight(1f)
        )
        if (bank.isCustom) {
            DeleteButton(onClick = { onDelete() })
        }
    }
}

@Composable
private fun PercentRow(
    category: CashbackCategory,
    value: String,
    onValueChange: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        // Кружок категории — вход в правку иконки/цвета. Отдельная цель нажатия,
        // поэтому не внутри `onEdit` у всей строки: поле процента кликать нельзя.
        CategoryAvatar(
            category = category,
            size = 40.dp,
            modifier = Modifier.clickable(onClick = onEdit)
        )
        Text(
            text = cashbackCategoryLabel(category),
            style = FinanceTypography.body1,
            color = FinanceTheme.colors.textDefault,
            modifier = Modifier.weight(1f)
        )
        AppTextField(
            value = value,
            onValueChange = onValueChange,
            label = "%",
            modifier = Modifier.width(96.dp),
            isError = value.isNotBlank() && parsePercentInput(value) == null,
            supportingText = if (value.isNotBlank() && parsePercentInput(value) == null) {
                stringResource(R.string.cashback_percent_error)
            } else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        if (onDelete != null) {
            DeleteButton(onClick = onDelete)
        }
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

@Composable
private fun AddRow(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = "+",
            style = FinanceTypography.label2_strong,
            color = FinanceTheme.colors.brandDefault
        )
        Text(
            text = text,
            style = FinanceTypography.body1,
            color = FinanceTheme.colors.brandDefault
        )
    }
}

@Composable
private fun ColorPicker(selectedIndex: Int, onSelect: (Int) -> Unit) {
    BarCloud(modifier = Modifier.fillMaxWidth()) {
        availableColors.forEachIndexed { index, color ->
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        if (index == selectedIndex) {
                            Modifier.border(2.dp, Color.White, CircleShape)
                        } else Modifier
                    )
                    .clickable { onSelect(index) }
            )
        }
    }
}

/**
 * Пикер иконки категории: тот же список, что у категорий трат (`availableIcons`).
 * Иконка показывается нейтральным цветом — выбор цвета здесь отдельно, а
 * совмещать их в превью значило бы показывать неверный цвет до его выбора.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryIconPicker(selectedIconName: String, onSelect: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        availableIcons.forEach { option ->
            val isSelected = option.name == selectedIconName
            val iconLabel = stringResource(iconLabelRes(option.name))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) FinanceTheme.colors.brandDefault
                        else FinanceTheme.colors.backgroundSurface03
                    )
                    .clickable { onSelect(option.name) }
                    .semantics { contentDescription = iconLabel },
                contentAlignment = Alignment.Center
            ) {
                AppIcon24(
                    option.icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else FinanceTheme.colors.textDefault
                )
            }
        }
    }
}

/**
 * Пикер цвета категории — 17 палитр из `categoryPalette`, а не 22 цвета
 * `availableColors` у трат: только у палитры есть пара «фон/иконка» на тему,
 * и только она совпадает с виджетом кешбэка на Обзоре.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryColorPicker(selectedIndex: Int, onSelect: (Int) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        categoryPalette.forEachIndexed { index, palette ->
            val isSelected = index == selectedIndex
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(cashbackCategoryColors(index).first)
                    .then(
                        if (isSelected) Modifier.border(2.dp, Color.White, CircleShape)
                        else Modifier
                    )
                    .clickable { onSelect(index) }
            )
        }
    }
}
