package com.example.financetrackercompose.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.example.financetrackercompose.R
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.navigation.NavController
import com.example.financetrackercompose.ui.components.*
import com.example.financetrackercompose.ui.components.Button
import com.example.financetrackercompose.ui.components.SwipeTransactionRow
import com.example.financetrackercompose.ui.components.ButtonSize
import com.example.financetrackercompose.ui.components.ButtonVariant
import com.example.financetrackercompose.ui.components.RadioButton
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.data.PeriodSummaryDto
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.utils.*
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.SettingsViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.financetrackercompose.ui.theme.ElevationLevel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.tokens.Spacing
import java.util.concurrent.TimeUnit

private val transactionTypeSaver = Saver<TransactionType?, String>(
    save = { it?.name },
    restore = { it?.let { TransactionType.valueOf(it) } }
)

private data class DayGroup(
    val firstIndex: Int,
    val lastIndex: Int,
    val label: String,
    val transactions: List<Transaction>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun History(
    viewModel: FinanceViewModel,
    navController: NavController,
    categoriesViewModel: CategoriesViewModel,
    settingsViewModel: SettingsViewModel
) {
    val colors = FinanceTheme.colors

    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
    val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
    val masked = privacyHideEnabled && privacyHidden

    // ===== СОСТОЯНИЯ ФИЛЬТРОВ =====
    var selectedType by rememberSaveable(stateSaver = transactionTypeSaver) { mutableStateOf<TransactionType?>(null) }
    var selectedPeriodLabel by rememberSaveable { mutableStateOf(getCurrentMonthLabel()) }
    var selectedStartDate by rememberSaveable { mutableStateOf(startOfCurrentMonth()) }
    var selectedEndDate by rememberSaveable { mutableStateOf(endOfCurrentMonth()) }
    var showPeriodPicker by rememberSaveable { mutableStateOf(false) }
    var showTypePicker by rememberSaveable { mutableStateOf(false) }

    val isPeriodDefault by remember {
        derivedStateOf {
            selectedStartDate == startOfCurrentMonth() && selectedEndDate == endOfCurrentMonth()
        }
    }

    val pagedTransactionsFlow = remember(selectedStartDate, selectedEndDate, selectedType) {
        viewModel.getTransactionsForPeriodPaged(
            startDate = selectedStartDate,
            endDate = selectedEndDate,
            type = selectedType
        )
    }
    val pagedTransactions = pagedTransactionsFlow.collectAsLazyPagingItems()

    val dbExpenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val dbIncomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()
    val visuals = com.example.financetrackercompose.ui.rememberCategoryVisuals(dbExpenseCategories, dbIncomeCategories)

    val periodSummaryFlow = remember(selectedStartDate, selectedEndDate) {
        viewModel.getPeriodSummary(selectedStartDate, selectedEndDate)
    }
    val periodSummary by periodSummaryFlow.collectAsStateWithLifecycle(initialValue = PeriodSummaryDto(0.0, 0.0))

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top),
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.nav_history),
                rightIcon1 = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.nav_search)) },
                rightAction1 = { navController.navigate(Screen.Search.route) { launchSingleTop = true } },
                rightIcon2 = { Icon(Icons.Default.Category, contentDescription = stringResource(R.string.nav_categories)) },
                rightAction2 = { navController.navigate(Screen.Categories.route) { launchSingleTop = true } }
            )
        },
        containerColor = colors.backgroundSurface02
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp
                )
        ) {
            // ===== ЧИПСЫ ФИЛЬТРОВ =====
            BarCloud(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = 8.dp,
                        bottom = 16.dp
                    )
            ) {
                // Чипс периода
                Chip(
                    text = selectedPeriodLabel,
                    selected = true,
                    onClick = { showPeriodPicker = true },
                    onReset = if (!isPeriodDefault) {
                        {
                            selectedStartDate = startOfCurrentMonth()
                            selectedEndDate = endOfCurrentMonth()
                            selectedPeriodLabel = getCurrentMonthLabel()
                        }
                    } else null
                )

                // Чипс типа операций
                val typeLabel = when (selectedType) {
                    null -> stringResource(R.string.filter_type_all)
                    TransactionType.INCOME -> stringResource(R.string.filter_income)
                    TransactionType.EXPENSE -> stringResource(R.string.filter_expense)
                }

                Chip(
                    text = typeLabel,
                    selected = selectedType != null,
                    onClick = { showTypePicker = true },
                    onReset = if (selectedType != null) {
                        { selectedType = null }
                    } else null
                )
            }

            // ===== СВОДКА ДОХОДЫ/РАСХОДЫ =====
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .elevationShadow(ElevationLevel.LARGE, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.neutralDefault)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.income_title),
                            style = FinanceTypography.label2,
                            color = FinanceTheme.colors.neutralOnDefault
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        MaskedAmountText(
                            text = formatMoney(periodSummary.income),
                            masked = masked,
                            style = FinanceTypography.h3,
                            color = FinanceTheme.colors.neutralOnDefault
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.expense_title),
                            style = FinanceTypography.label2,
                            color = FinanceTheme.colors.neutralOnDefault
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        MaskedAmountText(
                            text = formatMoney(periodSummary.expense),
                            masked = masked,
                            style = FinanceTypography.h3,
                            color = FinanceTheme.colors.neutralOnDefault
                        )
                    }
                }
            }

            when {
                pagedTransactions.loadState.refresh is LoadState.Loading && pagedTransactions.itemCount == 0 -> {
                    LoadingBlock(modifier = Modifier.fillMaxSize())
                }

                pagedTransactions.loadState.refresh is LoadState.Error -> {
                    EmptyState(
                        painter = painterResource(R.drawable.empty_state),
                        title = stringResource(R.string.error_load),
                        buttonText = stringResource(R.string.retry),
                        onButtonClick = { pagedTransactions.retry() },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                pagedTransactions.itemCount == 0 && pagedTransactions.loadState.refresh !is LoadState.Loading -> {
                    EmptyState(
                        painter = painterResource(R.drawable.empty_state),
                        title = stringResource(R.string.empty_no_transactions_period),
                        description = stringResource(R.string.empty_advise),
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    val dayGroups = remember(pagedTransactions.itemCount, pagedTransactions.loadState.refresh) {
                        val snapshot = pagedTransactions.itemSnapshotList
                        val groups = mutableListOf<DayGroup>()
                        var currentTransactions = mutableListOf<Transaction>()
                        var currentLabel: String? = null
                        var currentStart = 0
                        for (i in 0 until snapshot.size) {
                            val transaction = snapshot.get(i) ?: continue
                            val label = toHistoryDateLabel(transaction.date)
                            if (label != currentLabel) {
                                if (currentTransactions.isNotEmpty()) {
                                    groups += DayGroup(
                                        firstIndex = currentStart,
                                        lastIndex = i - 1,
                                        label = currentLabel.orEmpty(),
                                        transactions = currentTransactions.toList()
                                    )
                                }
                                currentTransactions = mutableListOf()
                                currentLabel = label
                                currentStart = i
                            }
                            currentTransactions += transaction
                        }
                        if (currentTransactions.isNotEmpty()) {
                            groups += DayGroup(
                                firstIndex = currentStart,
                                lastIndex = snapshot.size - 1,
                                label = currentLabel.orEmpty(),
                                transactions = currentTransactions.toList()
                            )
                        }
                        groups
                    }

                    val swipeState = rememberSwipeState()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = Spacing.lg,
                            bottom = Spacing.lg
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        itemsIndexed(dayGroups, key = { _, group -> group.firstIndex }) { index, group ->
                            val lastAccessibleIndex = pagedTransactions.itemCount - 1
                            if (group.firstIndex <= lastAccessibleIndex) {
                                for (i in group.firstIndex..minOf(group.lastIndex, lastAccessibleIndex)) {
                                    pagedTransactions[i]
                                }
                            }

                            Text(
                                text = group.label,
                                style = FinanceTypography.h3,
                                color = colors.textDefault,
                                modifier = Modifier.padding(top = if (index == 0) 0.dp else 24.dp, bottom = 8.dp)
                            )

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                            ) {
                                Column(Modifier.padding(vertical = 4.dp)) {
                                    group.transactions.forEach { transaction ->
                                        SwipeTransactionRow(
                                            transaction = transaction,
                                            swipeState = swipeState,
                                            categoryVisuals = visuals,
                                            onEdit = { navController.navigate(Screen.EditTransaction(transaction.id).route) { launchSingleTop = true } },
                                            onDelete = { viewModel.deleteTransaction(transaction) },
                                            masked = masked
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (pagedTransactions.loadState.append is LoadState.Loading) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ===== BOTTOM SHEET ДЛЯ ВЫБОРА ПЕРИОДА =====
    UniversalBottomSheet(
        isOpen = showPeriodPicker,
        onDismiss = { showPeriodPicker = false },
        skipPartiallyExpanded = true,
        isScrollable = false,
        fillMaxHeight = true
    ) {
        val dateRangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = selectedStartDate,
            initialSelectedEndDateMillis = selectedEndDate
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.select_period),
                style = FinanceTypography.h2
            )
            IconButton(onClick = { showPeriodPicker = false }) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
            }
        }

        Bar(
            modifier = Modifier.fillMaxWidth()
        ) {
            Chip(
                text = stringResource(R.string.period_today),
                selected = false,
                onClick = {
                    selectedStartDate = startOfToday()
                    selectedEndDate = endOfToday()
                    selectedPeriodLabel = formatPeriodShort(selectedStartDate, selectedEndDate)
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_week),
                selected = false,
                onClick = {
                    selectedStartDate = startOfToday() - TimeUnit.DAYS.toMillis(6)
                    selectedEndDate = endOfToday()
                    selectedPeriodLabel = formatPeriodShort(selectedStartDate, selectedEndDate)
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_month),
                selected = false,
                onClick = {
                    selectedStartDate = startOfToday() - TimeUnit.DAYS.toMillis(29)
                    selectedEndDate = endOfToday()
                    selectedPeriodLabel = formatPeriodShort(selectedStartDate, selectedEndDate)
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_half_year),
                selected = false,
                onClick = {
                    selectedStartDate = startOfToday() - TimeUnit.DAYS.toMillis(179)
                    selectedEndDate = endOfToday()
                    selectedPeriodLabel = formatPeriodShort(selectedStartDate, selectedEndDate)
                    showPeriodPicker = false
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        DateRangePicker(
            state = dateRangeState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            title = null,
            headline = null,
            showModeToggle = false
        )

        Spacer(modifier = Modifier.height(16.dp))

        ButtonBar(
            orientation = BarOrientation.HORIZONTAL,
            primaryButton = {
                Button(
                    onClick = {
                        val start = dateRangeState.selectedStartDateMillis
                        val end = dateRangeState.selectedEndDateMillis
                        if (start != null && end != null) {
                            selectedStartDate = start
                            selectedEndDate = end
                            selectedPeriodLabel = formatPeriodLabel(start, end)
                        }
                        showPeriodPicker = false
                    },
                    size = ButtonSize.M,
                    variant = ButtonVariant.PRIMARY
                ) { Text(stringResource(R.string.apply)) }
            },
            secondaryButton = {
                Button(
                    onClick = { showPeriodPicker = false },
                    size = ButtonSize.M,
                    variant = ButtonVariant.SECONDARY
                ) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    // ===== BOTTOM SHEET ДЛЯ ВЫБОРА ТИПА =====
    UniversalBottomSheet(
        isOpen = showTypePicker,
        onDismiss = { showTypePicker = false }
    ) {
        Text(
            text = stringResource(R.string.select_type),
            style = FinanceTypography.h4,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    selectedType = TransactionType.INCOME
                    showTypePicker = false
                }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.filter_income)}",
                style = if (selectedType == TransactionType.INCOME) FinanceTypography.label1_strong else FinanceTypography.label1,
            )
            RadioButton(
                selected = selectedType == TransactionType.INCOME,
                onClick = {
                    selectedType = TransactionType.INCOME
                    showTypePicker = false
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    selectedType = TransactionType.EXPENSE
                    showTypePicker = false
                }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.filter_expense)}",
                style = if (selectedType == TransactionType.EXPENSE) FinanceTypography.label1_strong else FinanceTypography.label1,
            )
            RadioButton(
                selected = selectedType == TransactionType.EXPENSE,
                onClick = {
                    selectedType = TransactionType.EXPENSE
                    showTypePicker = false
                }
            )
        }
    }
}