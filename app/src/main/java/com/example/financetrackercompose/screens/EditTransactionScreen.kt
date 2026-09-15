package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.BarBackground
import com.example.financetrackercompose.ui.components.BarOrientation
import com.example.financetrackercompose.ui.components.Button
import com.example.financetrackercompose.ui.components.ButtonBar
import com.example.financetrackercompose.ui.components.ButtonSize
import com.example.financetrackercompose.ui.components.ButtonVariant
import com.example.financetrackercompose.ui.components.ChipFlow
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.UniversalBottomSheet
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.utils.formatAmountEdit
import com.example.financetrackercompose.utils.parseAmountEdit
import com.example.financetrackercompose.utils.DateMask
import com.example.financetrackercompose.ui.components.AppDateField
import com.example.financetrackercompose.ui.components.AppTextField
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId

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

    val incomeCategoryNames = remember(incomeCategories) {
        incomeCategories.orEmpty().map { it.name }.toSet()
    }
    val allCategoryNames = remember(expenseCategories, incomeCategories) {
        incomeCategories.orEmpty().map { it.name } + expenseCategories.orEmpty().map { it.name }
    }

    var transaction by remember { mutableStateOf<Transaction?>(null) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var selectedDate by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var dateText by rememberSaveable { mutableStateOf("") }
    var dateError by rememberSaveable { mutableStateOf(false) }
    var loaded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(transactionId) {
        val t = viewModel.getTransactionById(transactionId)
        if (t != null) {
            transaction = t
            amount = formatAmountEdit(t.amount)
            note = t.note
            category = t.category
            selectedDate = t.date
            dateText = DateMask.formatMillis(t.date)
            loaded = true
        }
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
                                val amountValue = parseAmountEdit(amount)
                                dateError = !DateMask.isValid(dateText)
                                if (amountValue != null && amountValue > 0 && category.isNotEmpty() && DateMask.isValid(dateText)) {
                                    transaction?.let { t ->
                                        val transactionType = if (category in incomeCategoryNames)
                                            TransactionType.INCOME
                                        else TransactionType.EXPENSE
                                        viewModel.updateTransaction(
                                            t.copy(
                                                amount = amountValue,
                                                category = category,
                                                type = transactionType,
                                                note = note,
                                                date = selectedDate
                                            )
                                        )
                                        navController.popBackStack()
                                    }
                                }
                            },
                            size = ButtonSize.L,
                            variant = ButtonVariant.PRIMARY
                        ) { Text(stringResource(R.string.save)) }
                    },
                    secondaryButton = {
                        Button(
                            onClick = { navController.popBackStack() },
                            size = ButtonSize.L,
                            variant = ButtonVariant.SECONDARY
                        ) { Text(stringResource(R.string.cancel)) }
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
                    }
                },
                label = stringResource(R.string.transaction_amount_label),
                modifier = Modifier.fillMaxWidth(),
                isClearable = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.transaction_category_label),
                style = FinanceTypography.h4,
                modifier = Modifier.fillMaxWidth()
            )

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
                isClearable = true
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
            header = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.transaction_date_label),
                        style = FinanceTypography.h2
                    )
                    IconButton(onClick = { showDatePicker = false }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                    }
                }
            }
        ) {
            DatePicker(state = datePickerState)
            Spacer(modifier = Modifier.height(16.dp))
            ButtonBar(
                orientation = BarOrientation.HORIZONTAL,
                primaryButton = {
                    Button(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { newMillis ->
                                val oldInstant = Instant.ofEpochMilli(selectedDate)
                                val oldTime = oldInstant.atZone(ZoneId.systemDefault()).toLocalTime()
                                val newDate = Instant.ofEpochMilli(newMillis)
                                    .atZone(ZoneId.systemDefault()).toLocalDate()
                                selectedDate = newDate.atTime(oldTime)
                                    .atZone(ZoneId.systemDefault())
                                    .toInstant().toEpochMilli()
                                dateText = DateMask.formatMillis(selectedDate)
                            }
                            showDatePicker = false
                        },
                        size = ButtonSize.M,
                        variant = ButtonVariant.PRIMARY
                    ) { Text(stringResource(R.string.apply)) }
                },
                secondaryButton = {
                    Button(
                        onClick = { showDatePicker = false },
                        size = ButtonSize.M,
                        variant = ButtonVariant.SECONDARY
                    ) { Text(stringResource(R.string.cancel)) }
                }
            )
        }
    }
}
