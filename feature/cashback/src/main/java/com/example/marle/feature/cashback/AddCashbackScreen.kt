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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Category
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.core.ui.VisualPickerMode
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.core.ui.cashbackCategoryColorIndex
import com.example.marle.core.ui.cashbackCategoryLabel
import com.example.marle.core.ui.components.AppSearchField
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
import com.example.marle.core.ui.components.Checkbox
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
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.presentation.CategoryPercent
import com.example.marle.core.common.formatAmountEdit
import com.example.marle.utils.parsePercentInput
import java.io.Serializable

private const val NoBank = 0L
private const val NoId = 0L

/** Шаги визарда добавления кешбэка: банк → категории → процент. */
private enum class WizardStep { BANK, NEW_BANK, CATEGORIES, NEW_CATEGORY, FINAL }

/** Куда вернуть результат пикера оформления. */
private enum class PickerTarget { NONE, NEW_BANK, NEW_CATEGORY, EXISTING_CATEGORY }

/** Процент одной категории: чип 1–5 % либо своё значение из поля ввода. */
private data class PercentInput(
    val preset: Double? = null,
    val custom: String = "",
    val customMode: Boolean = false
) : Serializable

/** Процент, пригодный для сохранения; `null` — не задан или вне диапазона. */
private fun PercentInput.value(): Double? = if (customMode) parsePercentInput(custom) else preset

/** Сохранённый процент банка: целый 1–5 % — чип, остальное — своё значение. */
private fun percentInputOf(percent: Double): PercentInput {
    val isPreset = percent == percent.toInt().toDouble() && percent in 1.0..5.0
    return if (isPreset) {
        PercentInput(preset = percent)
    } else {
        PercentInput(custom = formatAmountEdit(percent), customMode = true)
    }
}

@Composable
fun AddCashbackScreen(navController: NavController, viewModel: CashbackViewModel) {
    val banks by viewModel.banks.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val groups by viewModel.selectedGroups.collectAsStateWithLifecycle()
    val haptics = LocalHaptics.current

    var step by rememberSaveable { mutableStateOf(WizardStep.BANK) }
    var selectedBankId by rememberSaveable { mutableStateOf(NoBank) }
    var search by rememberSaveable { mutableStateOf("") }

    var newBankName by rememberSaveable { mutableStateOf("") }
    var newBankVisual by rememberSaveable { mutableStateOf(VisualSelection()) }
    var pendingBankName by rememberSaveable { mutableStateOf<String?>(null) }

    var selectedCategoryIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    var percentByCategory by rememberSaveable { mutableStateOf<Map<Long, PercentInput>>(emptyMap()) }
    var activeCategoryId by rememberSaveable { mutableStateOf(NoId) }
    var prefilledBankId by rememberSaveable { mutableStateOf(NoBank) }

    var newCategoryName by rememberSaveable { mutableStateOf("") }
    var newCategoryVisual by rememberSaveable {
        mutableStateOf(VisualSelection(iconName = availableIcons.first().name))
    }
    var pendingCategoryName by rememberSaveable { mutableStateOf<String?>(null) }

    var deletingBankId by rememberSaveable { mutableStateOf(NoBank) }
    var deletingCategoryId by rememberSaveable { mutableStateOf(NoId) }

    var pickerTarget by rememberSaveable { mutableStateOf(PickerTarget.NONE) }
    var editingCategoryId by rememberSaveable { mutableStateOf(NoId) }

    val visualResult = rememberVisualSelectionResult(navController)
    LaunchedEffect(visualResult) {
        val selection = visualResult ?: return@LaunchedEffect
        when (pickerTarget) {
            PickerTarget.NEW_BANK -> newBankVisual = selection
            PickerTarget.NEW_CATEGORY -> newCategoryVisual = selection
            PickerTarget.EXISTING_CATEGORY -> {
                if (editingCategoryId != NoId) {
                    viewModel.updateCategoryVisuals(
                        id = editingCategoryId,
                        iconName = selection.iconName,
                        colorIndex = selection.colorIndex,
                        imagePath = selection.imagePath,
                        imageUri = selection.pickedImageUri?.let(Uri::parse)
                    )
                }
            }
            PickerTarget.NONE -> Unit
        }
        pickerTarget = PickerTarget.NONE
        editingCategoryId = NoId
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

    // Созданная категория сразу попадает в выбранные.
    LaunchedEffect(categories, pendingCategoryName) {
        val pending = pendingCategoryName ?: return@LaunchedEffect
        val created = categories.orEmpty().firstOrNull { it.name == pending } ?: return@LaunchedEffect
        selectedCategoryIds = selectedCategoryIds + created.id
        pendingCategoryName = null
        newCategoryName = ""
        newCategoryVisual = VisualSelection(iconName = availableIcons.first().name)
        search = ""
        step = WizardStep.CATEGORIES
    }

    // Повторный вход с тем же банком не перетирает выбор пользователя.
    LaunchedEffect(selectedBankId, groups) {
        val currentGroups = groups
        if (selectedBankId == NoBank || selectedBankId == prefilledBankId || currentGroups == null) {
            return@LaunchedEffect
        }
        val saved = currentGroups.mapNotNull { group ->
            group.banks.firstOrNull { it.bank.id == selectedBankId }
                ?.let { group.category.id to it.percent }
        }
        selectedCategoryIds = saved.map { it.first }.toSet()
        percentByCategory = saved.associate { (id, percent) -> id to percentInputOf(percent) }
        activeCategoryId = saved.firstOrNull()?.first ?: NoId
        prefilledBankId = selectedBankId
    }

    // Активной всегда остаётся одна из выбранных категорий: процент ставится именно ей.
    LaunchedEffect(selectedCategoryIds) {
        if (activeCategoryId !in selectedCategoryIds) {
            activeCategoryId = categories.orEmpty()
                .firstOrNull { it.id in selectedCategoryIds }
                ?.id ?: NoId
        }
    }

    val onBack: () -> Unit = {
        val target = when (step) {
            WizardStep.BANK -> null
            WizardStep.NEW_BANK, WizardStep.CATEGORIES -> WizardStep.BANK
            WizardStep.NEW_CATEGORY, WizardStep.FINAL -> WizardStep.CATEGORIES
        }
        search = ""
        // Незавершённое создание не должно «догнать» пользователя на другом шаге.
        pendingBankName = null
        pendingCategoryName = null
        if (target == null) {
            navController.popBackStack()
        } else {
            step = target
        }
    }

    // Правка оформления категории живёт на шаге выбора категорий: тап по аватару.
    val editCategoryVisual: (CashbackCategory) -> Unit = { category ->
        editingCategoryId = category.id
        pickerTarget = PickerTarget.EXISTING_CATEGORY
        navController.openVisualPicker(
            VisualSelection(
                iconName = category.iconName,
                colorIndex = cashbackCategoryColorIndex(category),
                imagePath = category.imagePath
            ),
            VisualPickerMode.ICON_OR_PHOTO
        )
    }

    val selectedBank = banks.orEmpty().firstOrNull { it.id == selectedBankId }
    val selectedCategories = categories.orEmpty().filter { it.id in selectedCategoryIds }
    val activePercent = percentByCategory[activeCategoryId] ?: PercentInput()
    // Сохранение не теряет выбранные категории: процент нужен каждой.
    val canSave = selectedBank != null &&
        selectedCategories.isNotEmpty() &&
        selectedCategories.all { percentByCategory[it.id]?.value() != null }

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
            when (step) {
                WizardStep.NEW_BANK -> ButtonBar(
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
                WizardStep.CATEGORIES -> ButtonBar(
                    background = BarBackground.SEMI_TRANSPARENT,
                    primaryButton = {
                        Button(
                            onClick = { step = WizardStep.FINAL },
                            size = ButtonSize.L,
                            variant = ButtonVariant.PRIMARY,
                            enabled = selectedCategoryIds.isNotEmpty()
                        ) { Text(stringResource(R.string.cashback_continue)) }
                    }
                )
                WizardStep.NEW_CATEGORY -> ButtonBar(
                    background = BarBackground.SEMI_TRANSPARENT,
                    primaryButton = {
                        Button(
                            onClick = {
                                val name = newCategoryName.trim()
                                pendingCategoryName = name
                                haptics.confirm()
                                viewModel.addCustomCategory(
                                    name = name,
                                    iconName = newCategoryVisual.iconName,
                                    colorIndex = newCategoryVisual.colorIndex,
                                    imageUri = newCategoryVisual.pickedImageUri?.let(Uri::parse)
                                )
                            },
                            size = ButtonSize.L,
                            variant = ButtonVariant.PRIMARY,
                            enabled = newCategoryName.isNotBlank() && pendingCategoryName == null
                        ) { Text(stringResource(R.string.cashback_save)) }
                    }
                )
                WizardStep.FINAL -> ButtonBar(
                    background = BarBackground.SEMI_TRANSPARENT,
                    primaryButton = {
                        Button(
                            onClick = {
                                haptics.confirm()
                                viewModel.saveEntries(
                                    bankId = selectedBankId,
                                    entries = selectedCategories.mapNotNull { category ->
                                        percentByCategory[category.id]?.value()?.let { value ->
                                            CategoryPercent(category.id, value)
                                        }
                                    }
                                )
                                navController.popBackStack()
                            },
                            size = ButtonSize.L,
                            variant = ButtonVariant.PRIMARY,
                            enabled = canSave
                        ) { Text(stringResource(R.string.cashback_save)) }
                    }
                )
                WizardStep.BANK -> Unit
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
                        pickerTarget = PickerTarget.NEW_BANK
                        navController.openVisualPicker(newBankVisual, VisualPickerMode.PHOTO_ONLY)
                    }
                )
                WizardStep.CATEGORIES -> CategoriesStep(
                    categories = categories.orEmpty(),
                    search = search,
                    onSearchChange = { search = it },
                    selectedIds = selectedCategoryIds,
                    onToggle = { id ->
                        selectedCategoryIds = if (id in selectedCategoryIds) {
                            selectedCategoryIds - id
                        } else {
                            selectedCategoryIds + id
                        }
                    },
                    onEditVisual = editCategoryVisual,
                    onDelete = { deletingCategoryId = it },
                    onAdd = {
                        newCategoryName = ""
                        newCategoryVisual = VisualSelection(iconName = availableIcons.first().name)
                        pendingCategoryName = null
                        step = WizardStep.NEW_CATEGORY
                    }
                )
                WizardStep.NEW_CATEGORY -> NewCategoryStep(
                    name = newCategoryName,
                    onNameChange = { value ->
                        newCategoryName = value
                        if (newCategoryVisual.pickedImageUri == null) {
                            newCategoryVisual = newCategoryVisual.copy(colorIndex = colorForName(value))
                        }
                    },
                    visual = newCategoryVisual,
                    onPickVisual = {
                        pickerTarget = PickerTarget.NEW_CATEGORY
                        navController.openVisualPicker(
                            newCategoryVisual,
                            VisualPickerMode.ICON_OR_PHOTO
                        )
                    }
                )
                WizardStep.FINAL -> FinalStep(
                    bank = selectedBank,
                    categories = selectedCategories,
                    activeCategoryId = activeCategoryId,
                    percent = activePercent,
                    onSelectCategory = { activeCategoryId = it },
                    onPreset = { value ->
                        if (activeCategoryId != NoId) {
                            percentByCategory = percentByCategory + (activeCategoryId to
                                activePercent.copy(preset = value, customMode = false))
                        }
                    },
                    onCustomMode = {
                        if (activeCategoryId != NoId) {
                            percentByCategory = percentByCategory + (activeCategoryId to
                                activePercent.copy(customMode = true))
                        }
                    },
                    onCustomPercentChange = { value ->
                        if (activeCategoryId != NoId) {
                            percentByCategory = percentByCategory + (activeCategoryId to
                                activePercent.copy(custom = value))
                        }
                    }
                )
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
                if (deletingBankId == selectedBankId) {
                    selectedBankId = NoBank
                    prefilledBankId = NoBank
                    step = WizardStep.BANK
                }
                deletingBankId = NoBank
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_cancel),
            type = ModalCardActionType.SECONDARY,
            onClick = { deletingBankId = NoBank }
        )
    )

    ModalCard(
        visible = deletingCategoryId != NoId,
        onDismiss = { deletingCategoryId = NoId },
        title = stringResource(R.string.cashback_delete_category_title),
        description = stringResource(R.string.cashback_delete_category_message),
        primaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_delete_confirm),
            onClick = {
                haptics.confirm()
                viewModel.deleteCategory(deletingCategoryId)
                selectedCategoryIds = selectedCategoryIds - deletingCategoryId
                deletingCategoryId = NoId
            }
        ),
        secondaryAction = ModalCardAction(
            text = stringResource(R.string.cashback_cancel),
            type = ModalCardActionType.SECONDARY,
            onClick = { deletingCategoryId = NoId }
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
                    WizardCard {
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
private fun CategoriesStep(
    categories: List<CashbackCategory>,
    search: String,
    onSearchChange: (String) -> Unit,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
    onEditVisual: (CashbackCategory) -> Unit,
    onDelete: (Long) -> Unit,
    onAdd: () -> Unit
) {
    val query = search.trim()
    val filtered = categories.filter {
        query.isEmpty() || cashbackCategoryLabel(it).contains(query, ignoreCase = true)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = Spacing.sm, start = Spacing.md, end = Spacing.md)
    ) {
        AppSearchField(
            value = search,
            onValueChange = onSearchChange,
            placeholder = stringResource(R.string.cashback_search_category_placeholder)
        )
        Spacer(modifier = Modifier.height(Spacing.md))
        if (selectedIds.isNotEmpty()) {
            Text(
                text = pluralStringResource(
                    R.plurals.cashback_selected_categories,
                    selectedIds.size,
                    selectedIds.size
                ),
                style = FinanceTypography.h4,
                color = FinanceTheme.colors.textDefault
            )
            Spacer(modifier = Modifier.height(Spacing.sm))
        }
        if (filtered.isEmpty() && search.isNotBlank()) {
            WizardSearchEmpty(
                title = stringResource(R.string.cashback_search_category_empty_title),
                description = stringResource(R.string.cashback_search_category_empty_description),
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
                    WizardCard {
                        filtered.forEach { category ->
                            WizardRow(
                                avatar = {
                                    CategoryAvatar(
                                        category = category,
                                        size = 40.dp,
                                        modifier = Modifier.clickable { onEditVisual(category) }
                                    )
                                },
                                title = cashbackCategoryLabel(category),
                                trailing = {
                                    Checkbox(
                                        selected = category.id in selectedIds,
                                        onClick = { onToggle(category.id) }
                                    )
                                },
                                onClick = { onToggle(category.id) },
                                onLongClick = if (category.isCustom) {
                                    { onDelete(category.id) }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
                WizardAddRow(
                    text = stringResource(R.string.cashback_add_category),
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
private fun NewCategoryStep(
    name: String,
    onNameChange: (String) -> Unit,
    visual: VisualSelection,
    onPickVisual: () -> Unit
) {
    val imageModel = if (visual.pickedImageUri != null) {
        rememberPickedImageModel(visual.pickedImageUri)
    } else {
        rememberVisualImageModel(visual.imagePath)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        AppTextField(
            value = name,
            onValueChange = onNameChange,
            label = stringResource(R.string.cashback_category_name_hint),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            EntityAvatar(
                imageModel = imageModel,
                icon = availableIconsByName[visual.iconName]?.icon ?: Icons.Rounded.Category,
                background = availableColors.getOrElse(visual.colorIndex) { availableColors.first() },
                size = 64.dp,
                contentDescription = stringResource(R.string.cashback_visual_change)
            )
            Button(
                onClick = onPickVisual,
                size = ButtonSize.M,
                variant = ButtonVariant.SECONDARY
            ) { Text(stringResource(R.string.cashback_visual_change)) }
        }
    }
}

@Composable
private fun FinalStep(
    bank: Bank?,
    categories: List<CashbackCategory>,
    activeCategoryId: Long,
    percent: PercentInput,
    onSelectCategory: (Long) -> Unit,
    onPreset: (Double) -> Unit,
    onCustomMode: () -> Unit,
    onCustomPercentChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        bank?.let {
            WizardCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BankAvatar(bank = it, size = 40.dp)
                    Text(
                        text = it.name,
                        style = FinanceTypography.label1,
                        color = FinanceTheme.colors.textDefault
                    )
                }
            }
        }
        Column {
            WizardSectionTitle(stringResource(R.string.cashback_final_categories))
            Spacer(modifier = Modifier.height(Spacing.sm))
            BarCloud(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                categories.forEach { category ->
                    WizardChip(
                        text = cashbackCategoryLabel(category),
                        selected = category.id == activeCategoryId,
                        onClick = { onSelectCategory(category.id) }
                    )
                }
            }
        }
        val percentInvalid = percent.custom.isNotBlank() && percent.value() == null
        Column {
            WizardSectionTitle(stringResource(R.string.cashback_final_percent))
            Spacer(modifier = Modifier.height(Spacing.sm))
            BarCloud(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                (1..5).forEach { value ->
                    WizardChip(
                        text = stringResource(R.string.cashback_percent_value, value),
                        selected = !percent.customMode && percent.preset == value.toDouble(),
                        onClick = { onPreset(value.toDouble()) }
                    )
                }
                WizardChip(
                    text = stringResource(R.string.cashback_percent_custom),
                    selected = percent.customMode,
                    onClick = onCustomMode
                )
            }
            if (percent.customMode) {
                Spacer(modifier = Modifier.height(Spacing.md))
                AppTextField(
                    value = percent.custom,
                    onValueChange = onCustomPercentChange,
                    label = stringResource(R.string.cashback_percent_input_label),
                    isError = percentInvalid,
                    supportingText = if (percentInvalid) {
                        stringResource(R.string.cashback_percent_error)
                    } else {
                        null
                    },
                    isClearable = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }
    }
}

@Composable
private fun WizardCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg))
            .background(FinanceTheme.colors.backgroundSurface01)
            .padding(horizontal = Spacing.md, vertical = Spacing.xs)
    ) {
        content()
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

/** Стабильный цвет сущности из названия: одинаковое имя — одинаковый цвет. */
private fun colorForName(name: String): Int =
    Math.floorMod(name.trim().hashCode(), availableColors.size)
