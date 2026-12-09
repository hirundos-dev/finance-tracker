package com.example.marle.feature.transactions

import com.example.marle.core.ui.R as CoreUiR

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.BarOrientation
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.ChipFlow
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.AppHeaderH4
import com.example.marle.core.ui.components.UniversalBottomSheet
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.common.formatMoneyEdit
import com.example.marle.core.common.parseMoneyEdit
import com.example.marle.core.common.DateMask
import com.example.marle.core.ui.components.AppDateField
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.presentation.FinanceViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.core.ui.haptics.Haptics

private val amountInputRegex = Regex("^[\\d\\s.,]*$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionScreen(
    transactionId: Long,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    navController: NavController
) {
    val expenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()

    var transaction by remember { mutableStateOf<Transaction?>(null) }
    var loaded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(transactionId) {
        val t = viewModel.getTransactionById(transactionId)
        if (t != null) {
            transaction = t
            loaded = true
        }
    }

    EditTransactionScreenContent(
        transaction = transaction,
        loaded = loaded,
        incomeCategoryNames = incomeCategories.orEmpty().map { it.name }.toSet(),
        allCategoryNames = incomeCategories.orEmpty().map { it.name } + expenseCategories.orEmpty().map { it.name },
        navController = navController,
        onUpdate = { updated ->
            viewModel.updateTransaction(updated)
            navController.popBackStack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTransactionScreenContent(
    transaction: Transaction?,
    loaded: Boolean,
    incomeCategoryNames: Set<String>,
    allCategoryNames: List<String>,
    navController: NavController,
    onUpdate: (Transaction) -> Unit
) {
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var selectedDate by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var dateText by rememberSaveable { mutableStateOf("") }
    var dateError by rememberSaveable { mutableStateOf(false) }
    var amountError by rememberSaveable { mutableStateOf(false) }

    val haptics = LocalHaptics.current

    // Заполнение из БД должно случиться один раз на запись. Без этого поворот экрана
    // затирал несохранённые правки: `transaction` живёт в `remember` и после
    // пересоздания Activity загружается заново, ключ эффекта меняется null → id,
    // и эффект перезаписывает поля (они-то как раз восстановлены из saveable).
    var filledForTransactionId by rememberSaveable { mutableLongStateOf(-1L) }

    LaunchedEffect(transaction?.id) {
        val t = transaction ?: return@LaunchedEffect
        if (filledForTransactionId == t.id) return@LaunchedEffect
        amount = formatMoneyEdit(t.amountMinor)
        note = t.note
        category = t.category
        selectedDate = t.date
        dateText = DateMask.formatMillis(t.date)
        filledForTransactionId = t.id
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.transaction_edit_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        bottomBar = {
            if (loaded) {
                ButtonBar(
                    background = BarBackground.SEMI_TRANSPARENT,
                    primaryButton = {
                        Button(
                            onClick = {
                                val amountMinor = parseMoneyEdit(amount)
                                dateError = !DateMask.isValid(dateText)
                                amountError = amountMinor == null || amountMinor <= 0
                                if (amountMinor != null && amountMinor > 0 && category.isNotEmpty() && DateMask.isValid(dateText)) {
                                    val t = transaction
                                    if (t != null) {
                                        val transactionType = if (category in incomeCategoryNames)
                                            TransactionType.INCOME
                                        else TransactionType.EXPENSE
                                        onUpdate(
                                            t.copy(
                                                amountMinor = amountMinor,
                                                category = category,
                                                type = transactionType,
                                                note = note,
                                                date = selectedDate
                                            )
                                        )
                                        haptics.confirm()
                                    }
                                } else {
                                    haptics.error()
                                }
                            },
                            size = ButtonSize.L,
                            variant = ButtonVariant.PRIMARY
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
                value = amount,
                onValueChange = {
                    if (it.isEmpty() || it.matches(amountInputRegex)) {
                        amount = it
                        amountError = false
                    }
                },
                label = stringResource(R.string.transaction_amount_label),
                modifier = Modifier.fillMaxWidth(),
                isError = amountError,
                supportingText = if (amountError) stringResource(R.string.transaction_amount_invalid) else null,
                isClearable = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            AppHeaderH4(title = stringResource(R.string.transaction_category_label))

            Spacer(modifier = Modifier.height(8.dp))

            ChipFlow(
                items = allCategoryNames,
                selectedItem = if (category.isEmpty()) null else category,
                onItemClick = { category = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            AppDateField(
                value = dateText,
                onValueChange = { newValue ->
                    dateText = newValue
                    dateError = false
                    DateMask.toEpochMillisOrNull(newValue, selectedDate)?.let { selectedDate = it }
                },
                label = stringResource(R.string.transaction_date_label),
                isError = dateError,
                supportingText = if (dateError) stringResource(R.string.transaction_date_invalid) else null,
                modifier = Modifier.fillMaxWidth(),
                onCalendarClick = { showDatePicker = true }
            )

            Spacer(modifier = Modifier.height(8.dp))

            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = stringResource(R.string.transaction_note_label),
                modifier = Modifier.fillMaxWidth(),
                isClearable = true,
                singleLine = false
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        UniversalBottomSheet(
            isOpen = showDatePicker,
            onDismiss = { showDatePicker = false },
            isScrollable = false,
            fillMaxHeight = true,
            title = stringResource(R.string.transaction_date_label)
        ) {
            // Пикер забирает свободную высоту — бар прижимается к низу шторки,
            // как в шторке периода (`History`).
            DatePicker(
                state = datePickerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            ButtonBar(
                orientation = BarOrientation.HORIZONTAL,
                primaryButton = {
                    Button(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { newMillis ->
                                selectedDate = DateMask.dateMillisWithTimeOf(newMillis, selectedDate)
                                dateText = DateMask.formatMillis(selectedDate)
                            }
                            showDatePicker = false
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY
                    ) { Text(stringResource(R.string.apply)) }
                },
                secondaryButton = {
                    Button(
                        onClick = { showDatePicker = false },
                        size = ButtonSize.L,
                        variant = ButtonVariant.SECONDARY
                    ) { Text(stringResource(CoreUiR.string.cancel)) }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun EditTransactionScreenPreview() {
    MarleTheme {
        EditTransactionScreenContent(
            transaction = Transaction(
                id = 1,
                amountMinor = 120_000L,
                category = "Продукты",
                type = TransactionType.EXPENSE,
                date = System.currentTimeMillis(),
                note = "Супермаркет"
            ),
            loaded = true,
            incomeCategoryNames = setOf("Зарплата"),
            allCategoryNames = listOf("Зарплата", "Продукты"),
            navController = rememberNavController(),
            onUpdate = {}
        )
    }
}