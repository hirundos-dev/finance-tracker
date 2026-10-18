package com.example.marle.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.R
import com.example.marle.data.Bank
import com.example.marle.data.CashbackCategory
import com.example.marle.data.availableColors
import com.example.marle.ui.components.AppTextField
import com.example.marle.ui.components.BackIcon
import com.example.marle.ui.components.BankAvatar
import com.example.marle.ui.components.BarBackground
import com.example.marle.ui.components.BarCloud
import com.example.marle.ui.components.Button
import com.example.marle.ui.components.ButtonBar
import com.example.marle.ui.components.ButtonSize
import com.example.marle.ui.components.ButtonVariant
import com.example.marle.ui.components.CustomNavigationBar
import com.example.marle.ui.components.DeleteIcon
import com.example.marle.ui.components.ModalCard
import com.example.marle.ui.components.ModalCardAction
import com.example.marle.ui.components.ModalCardActionType
import com.example.marle.ui.theme.FinanceTheme
import com.example.marle.ui.theme.FinanceTypography
import com.example.marle.ui.tokens.Radius
import com.example.marle.ui.tokens.Spacing
import com.example.marle.utils.formatAmountEdit
import com.example.marle.utils.parsePercentInput
import com.example.marle.viewmodels.CashbackViewModel
import com.example.marle.viewmodels.CategoryPercent

private const val NoBank = 0L
private const val NoId = 0L

@Composable
fun AddCashbackScreen(navController: NavController, viewModel: CashbackViewModel) {
    val banks = viewModel.banks.collectAsStateWithLifecycle().value
    val categories = viewModel.categories.collectAsStateWithLifecycle().value
    val groups = viewModel.selectedGroups.collectAsStateWithLifecycle().value

    var selectedBankId by rememberSaveable { mutableStateOf(NoBank) }
    var percentInputs by remember { mutableStateOf(emptyMap<Long, String>()) }
    var prefilledBankId by remember { mutableStateOf(NoBank) }

    var showBankDialog by remember { mutableStateOf(false) }
    var newBankName by remember { mutableStateOf("") }
    var newBankColorIndex by remember { mutableStateOf(0) }
    var deleteBankId by remember { mutableStateOf(NoId) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var deleteCategoryId by remember { mutableStateOf(NoId) }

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
                        onDelete = if (category.isCustom) {
                            { deleteCategoryId = category.id }
                        } else null
                    )
                }

                AddRow(
                    text = stringResource(R.string.cashback_add_category),
                    onClick = {
                        newCategoryName = ""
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
                viewModel.addCustomCategory(newCategoryName)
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
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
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
