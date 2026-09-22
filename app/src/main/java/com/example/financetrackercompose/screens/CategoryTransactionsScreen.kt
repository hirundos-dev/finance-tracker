@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.financetrackercompose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape

import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.EmptyState
import com.example.financetrackercompose.ui.components.MaskedAmountText
import com.example.financetrackercompose.ui.components.AccordionItem
import com.example.financetrackercompose.ui.components.SwipeTransactionRow
import com.example.financetrackercompose.ui.components.rememberSwipeState
import com.example.financetrackercompose.ui.components.CellTag
import com.example.financetrackercompose.ui.components.LoadingBlock
import com.example.financetrackercompose.ui.components.PullToRefresh
import com.example.financetrackercompose.ui.components.UniversalCell
import com.example.financetrackercompose.ui.components.SwipeState
import com.example.financetrackercompose.ui.CategoryVisuals
import com.example.financetrackercompose.ui.tokens.Radius

import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.utils.formatMoney
import com.example.financetrackercompose.utils.NoteBucket
import com.example.financetrackercompose.utils.aggregateNoteBuckets
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.SettingsViewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import com.example.financetrackercompose.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.utils.formatDateTime
import com.example.financetrackercompose.utils.startOfMonth
import com.example.financetrackercompose.utils.endOfMonth
import com.example.financetrackercompose.utils.startOfYear
import com.example.financetrackercompose.utils.endOfYear
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.availableColors


@Composable
fun CategoryTransactionsScreen(
    categoryName: String,
    year: Int,
    month: Int,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    navController: NavController,
    settingsViewModel: SettingsViewModel
) {
    val decodedName = categoryName

    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
    val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
    val masked = privacyHideEnabled && privacyHidden

    val expenseCats by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCats by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()

    val category: Category? = remember(decodedName, expenseCats, incomeCats) {
        (expenseCats.orEmpty() + incomeCats.orEmpty()).find { it.name == decodedName }
    }

    val catColor = remember(category) {
        if (category != null && category.colorIndex < availableColors.size) availableColors[category.colorIndex]
        else Color(0xFF9E9E9E)
    }

    val catIcon = remember(category) {
        if (category != null) availableIconsByName[category.iconName]?.icon ?: Icons.Default.Category
        else Icons.Default.Category
    }

    val catVisuals = remember(category, catColor, catIcon) {
        val name = category?.name ?: ""
        com.example.financetrackercompose.ui.CategoryVisuals(
            iconMap = mapOf(name to catIcon),
            colorMap = mapOf(name to catColor)
        )
    }

    CategoryTransactionsScreenContent(
        categoryName = categoryName,
        year = year,
        month = month,
        masked = masked,
        category = category,
        catColor = catColor,
        catIcon = catIcon,
        catVisuals = catVisuals,
        txFlowFactory = viewModel::getTransactionsByCategoryAndDate,
        computeComparisonBase = { name, type, y, m ->
            if (m == -1) {
                viewModel.getCategorySumByTypeAndPeriod(name, type, startOfYear(y - 1), endOfYear(y - 1))
            } else {
                val prevMonth = if (m == 0) 11 else m - 1
                val prevYear = if (m == 0) y - 1 else y
                val prev2Month = if (prevMonth == 0) 11 else prevMonth - 1
                val prev2Year = if (prevMonth == 0) prevYear - 1 else prevYear
                val prev3Month = if (prev2Month == 0) 11 else prev2Month - 1
                val prev3Year = if (prev2Month == 0) prev2Year - 1 else prev2Year
                val start = startOfMonth(prev3Month, prev3Year)
                val end = endOfMonth(prevMonth, prevYear)
                viewModel.getAverageMonthlyAmount(name, type, start, end)
            }
        },
        onDeleteTransaction = viewModel::deleteTransaction,
        navController = navController
    )
}

@Composable
private fun CategoryTransactionsScreenContent(
    categoryName: String,
    year: Int,
    month: Int,
    masked: Boolean,
    category: Category?,
    catColor: Color,
    catIcon: ImageVector,
    catVisuals: CategoryVisuals,
    txFlowFactory: (name: String, year: Int, month: Int) -> Flow<List<Transaction>>,
    computeComparisonBase: suspend (name: String, type: TransactionType, year: Int, month: Int) -> Double,
    onDeleteTransaction: (Transaction) -> Unit,
    navController: NavController
) {
    val decodedName = categoryName

    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val txFlow = remember(decodedName, year, month) { txFlowFactory(decodedName, year, month) }
    val transactions by txFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        snapshotFlow { transactions }
            .collect { loaded = true }
    }

    val total = remember(transactions) {
        val expenseSum = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val incomeSum = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        incomeSum - expenseSum
    }

    val categoryType = category?.type ?: TransactionType.EXPENSE

    val currentAmount = remember(transactions, categoryType) {
        transactions.filter { it.type == categoryType }.sumOf { it.amount }
    }

    val otherLabel = stringResource(R.string.donut_other)
    val swipeState = rememberSwipeState()
    val buckets = remember(transactions, otherLabel, category?.keywords) {
        aggregateNoteBuckets(transactions, keywords = category?.keywords.orEmpty(), otherLabel = otherLabel)
    }

    var comparisonBase by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(decodedName, year, month, categoryType) {
        comparisonBase = computeComparisonBase(decodedName, categoryType, year, month)
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = categoryName,
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
        ) {
            // Total expense for the month
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MaskedAmountText(
                    text = formatMoney(total),
                    masked = masked,
                    style = FinanceTypography.h1,
                    color = FinanceTheme.colors.textDefault,
                    blurRadius = 12.dp
                )

                val diff = currentAmount - comparisonBase
                if (comparisonBase > 0 && diff != 0.0) {
                    val arrow = if (diff > 0) "↑" else "↓"
                    val absDiff = if (diff > 0) diff else -diff
                    val isBad = if (categoryType == TransactionType.EXPENSE) diff > 0 else diff < 0
                    val diffColor = if (isBad) FinanceTheme.colors.errorDefault else FinanceTheme.colors.successDefault

                    Spacer(modifier = Modifier.width(12.dp)) // Отступ между суммой и тегом

                    CellTag(
                        text = if (masked) "$arrow ${stringResource(R.string.privacy_amount_placeholder)}" else "$arrow ${formatMoney(absDiff)}",
                        color = diffColor,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = categoryName,
                style = FinanceTypography.label2_strong,
                color = FinanceTheme.colors.textSoft,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (!loaded) {
                LoadingBlock(modifier = Modifier.fillMaxSize())
            } else if (transactions.isEmpty()) {
                EmptyState(
                    painter = painterResource(R.drawable.empty_state),
                    title = stringResource(R.string.empty_no_category_transactions),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                if (buckets.isNotEmpty()) {
                    PullToRefresh(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        isRefreshing = isRefreshing,
                        onRefresh = { scope.launch { isRefreshing = true; delay(600); isRefreshing = false } }
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = buckets,
                                key = { if (it.isOther) "other:$otherLabel" else it.label }
                            ) { bucket ->
                                LeaderboardCard(
                                    bucket = bucket,
                                    catVisuals = catVisuals,
                                    masked = masked,
                                    swipeState = swipeState,
                                    onEdit = { id ->
                                        navController.navigate(Screen.EditTransaction(id).route) { launchSingleTop = true }
                                    },
                                    onDelete = onDeleteTransaction,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardCard(
    bucket: NoteBucket,
    catVisuals: CategoryVisuals,
    masked: Boolean,
    swipeState: SwipeState,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val expandDesc = stringResource(R.string.leaderboard_expand)
    val collapseDesc = stringResource(R.string.leaderboard_collapse)
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showAllOther by rememberSaveable { mutableStateOf(false) }

    val otherLineLimit = 8
    val isOtherOverflow = bucket.isOther && bucket.transactions.size > otherLineLimit
    val visibleTransactions = if (isOtherOverflow && !showAllOther) {
        bucket.transactions.take(otherLineLimit)
    } else {
        bucket.transactions
    }

    Card(
        modifier = modifier.elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(vertical = 8.dp)
        ) {
            AccordionItem(
                title = bucket.label,
                value = formatMoney(bucket.amount),
                masked = masked,
                expanded = expanded,
                onToggle = { expanded = !expanded },
                expandDesc = expandDesc,
                collapseDesc = collapseDesc
            ) {
                visibleTransactions.forEach { transaction ->
                    SwipeTransactionRow(
                        transaction = transaction,
                        swipeState = swipeState,
                        categoryVisuals = catVisuals,
                        subtitle = formatDateTime(transaction.date),
                        valueColorOverride = FinanceTheme.colors.textDefault,
                        contentDescription = null,
                        masked = masked,
                        showIcon = false,
                        horizontalPadding = 0.dp,
                        onEdit = { onEdit(transaction.id) },
                        onDelete = { onDelete(transaction) }
                    )
                }
                if (isOtherOverflow) {
                    Text(
                        text = if (showAllOther) {
                            stringResource(R.string.leaderboard_collapse)
                        } else {
                            stringResource(
                                R.string.leaderboard_show_more,
                                bucket.transactions.size - otherLineLimit
                            )
                        },
                        style = FinanceTypography.label2_strong,
                        color = FinanceTheme.colors.brandDefault,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAllOther = !showAllOther }
                            .padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun CategoryTransactionsScreenPreview() {
    FinanceTrackerTheme {
        val navController = rememberNavController()
        CategoryTransactionsScreenContent(
            categoryName = "Продукты",
            year = 2026,
            month = 9,
            masked = false,
            category = Category(
                id = 1,
                name = "Продукты",
                keywords = "магнит",
                type = TransactionType.EXPENSE,
                colorIndex = 0
            ),
            catColor = Color(0xFF9E9E9E),
            catIcon = Icons.Default.Category,
            catVisuals = CategoryVisuals(iconMap = emptyMap(), colorMap = emptyMap()),
            txFlowFactory = { _, _, _ -> MutableStateFlow(emptyList<Transaction>()).asStateFlow() },
            computeComparisonBase = { _, _, _, _ -> 0.0 },
            onDeleteTransaction = {},
            navController = navController
        )
    }
}

