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
import com.example.financetrackercompose.components.*
import com.example.financetrackercompose.components.Button
import com.example.financetrackercompose.components.ButtonSize
import com.example.financetrackercompose.components.ButtonVariant
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.utils.*
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.financetrackercompose.ui.theme.ElevationLevel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.navigation.Screen
import java.util.concurrent.TimeUnit

private val transactionTypeSaver = Saver<TransactionType?, String>(
    save = { it?.name },
    restore = { it?.let { TransactionType.valueOf(it) } }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun History(
    viewModel: FinanceViewModel,
    navController: NavController,
    categoriesViewModel: CategoriesViewModel
) {
    val colors = FinanceTheme.colors

    // ===== СОСТОЯНИЯ ФИЛЬТРОВ =====
    var selectedType by rememberSaveable(stateSaver = transactionTypeSaver) { mutableStateOf<TransactionType?>(null) }
    var selectedPeriodLabel by rememberSaveable { mutableStateOf(getCurrentMonthLabel()) }
    var selectedStartDate by rememberSaveable { mutableStateOf(startOfCurrentMonth()) }
    var selectedEndDate by rememberSaveable { mutableStateOf(endOfCurrentMonth()) }
    var showPeriodPicker by rememberSaveable { mutableStateOf(false) }
    var showTypePicker by rememberSaveable { mutableStateOf(false) }

    val isPeriodDefault = selectedStartDate == startOfCurrentMonth() && selectedEndDate == endOfCurrentMonth()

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
    val categoryIconMap = remember(dbExpenseCategories, dbIncomeCategories) {
        (dbExpenseCategories + dbIncomeCategories).associate { cat ->
            cat.name to (availableIconsByName[cat.iconName]?.icon ?: Icons.Default.Category)
        }
    }
    val categoryColorMap = remember(dbExpenseCategories, dbIncomeCategories) {
        (dbExpenseCategories + dbIncomeCategories).associate { cat ->
            cat.name to (if (cat.colorIndex < availableColors.size) availableColors[cat.colorIndex] else availableColors[0])
        }
    }

    val periodIncomeFlow = remember(selectedStartDate, selectedEndDate) {
        viewModel.getPeriodIncome(selectedStartDate, selectedEndDate)
    }
    val periodIncome by periodIncomeFlow.collectAsStateWithLifecycle(initialValue = 0.0)

    val periodExpenseFlow = remember(selectedStartDate, selectedEndDate) {
        viewModel.getPeriodExpense(selectedStartDate, selectedEndDate)
    }
    val periodExpense by periodExpenseFlow.collectAsStateWithLifecycle(initialValue = 0.0)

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
        ) {
            // ===== ЧИПСЫ ФИЛЬТРОВ =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 24.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Чипс периода
                Chip(
                    text = selectedPeriodLabel,
                    selected = !isPeriodDefault,
                    onClick = { showPeriodPicker = true },
                    onReset = {
                        selectedStartDate = startOfCurrentMonth()
                        selectedEndDate = endOfCurrentMonth()
                        selectedPeriodLabel = getCurrentMonthLabel()
                    }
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .elevationShadow(ElevationLevel.LARGE, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column (

                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.income_title),
                            style = FinanceTypography.label2,
                            color = FinanceTheme.colors.textSoft
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(periodIncome),
                            style = FinanceTypography.h3,
                            color = FinanceTheme.colors.successDefault
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.expense_title),
                            style = FinanceTypography.label2,
                            color = FinanceTheme.colors.textSoft
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(periodExpense),
                            style = FinanceTypography.h3,
                            color = FinanceTheme.colors.errorDefault
                        )
                    }
                }
            }

            when {
                pagedTransactions.loadState.refresh is LoadState.Loading && pagedTransactions.itemCount == 0 -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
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
                        pagedTransactions.itemSnapshotList.items.filterNotNull().let { items ->
                            if (items.isEmpty()) emptyList()
                            else {
                                val groups = mutableListOf<Pair<String, List<Transaction>>>()
                                var currentDate = toHistoryDateLabel(items[0].date)
                                var currentList = mutableListOf<Transaction>()
                                for (item in items) {
                                    val date = toHistoryDateLabel(item.date)
                                    if (date != currentDate) {
                                        groups.add(currentDate to currentList.toList())
                                        currentDate = date
                                        currentList = mutableListOf()
                                    }
                                    currentList.add(item)
                                }
                                if (currentList.isNotEmpty()) groups.add(currentDate to currentList.toList())
                                groups
                            }
                        }
                    }

                    val swipeState = rememberSwipeState()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 80.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        itemsIndexed(dayGroups, key = { _, group -> group.first }) { index, (date, transactions) ->
                            Text(
                                text = date,
                                style = FinanceTypography.h3,
                                color = colors.textDefault,
                                modifier = Modifier.padding(top = if (index == 0) 0.dp else 24.dp, bottom = 8.dp)
                            )

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                            )  {
                                Column {
                                    transactions.forEach { transaction ->
                                        SwipeButtonLayoutBase(
                                            swipeKey = transaction.id,
                                            swipeState = swipeState,
                                            onEdit = { navController.navigate(Screen.EditTransaction(transaction.id).route) { launchSingleTop = true } },
                                            onDelete = { viewModel.deleteTransaction(transaction) }
                                        ) {
                                            val amountColor = if (transaction.type == TransactionType.INCOME)
                                                colors.successDefault
                                            else
                                                colors.textDefault

                                            val formattedAmount = if (transaction.type == TransactionType.INCOME) {
                                                formatMoney(transaction.amount, showSign = true)
                                            } else {
                                                formatMoney(-transaction.amount, showSign = true)
                                            }

                                            UniversalCell(
                                                icon = {
                                                    Icon(
                                                        imageVector = categoryIconMap[transaction.category]                                                             ?: com.example.financetrackercompose.data.getCategoryIcon(transaction.category),
                                                        contentDescription = transaction.category,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                },
                                                iconBackground = categoryColorMap[transaction.category] ?: FinanceTheme.colors.brandMuted,
                                                title = if (transaction.note.isNotEmpty()) transaction.note else transaction.category,
                                                subtitle = transaction.category,
                                                value = formattedAmount,
                                                valueColor = amountColor,
                                                startPadding = 16.dp,
                                                endPadding = 16.dp
                                            )
                                        }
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Chip(
                text = stringResource(R.string.period_today),
                selected = false,
                onClick = {
                    selectedStartDate = startOfToday()
                    selectedEndDate = endOfToday()
                    selectedPeriodLabel = formatPeriodLabel(selectedStartDate, selectedEndDate)
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_week),
                selected = false,
                onClick = {
                    selectedStartDate = startOfToday() - TimeUnit.DAYS.toMillis(6)
                    selectedEndDate = endOfToday()
                    selectedPeriodLabel = formatPeriodLabel(selectedStartDate, selectedEndDate)
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_month),
                selected = false,
                onClick = {
                    selectedStartDate = startOfCurrentMonth()
                    selectedEndDate = endOfCurrentMonth()
                    selectedPeriodLabel = formatPeriodLabel(selectedStartDate, selectedEndDate)
                    showPeriodPicker = false
                }
            )
            Chip(
                text = stringResource(R.string.period_half_year),
                selected = false,
                onClick = {
                    selectedStartDate = startOfToday() - TimeUnit.DAYS.toMillis(182)
                    selectedEndDate = endOfToday()
                    selectedPeriodLabel = formatPeriodLabel(selectedStartDate, selectedEndDate)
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

