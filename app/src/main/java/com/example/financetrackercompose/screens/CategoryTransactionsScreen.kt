@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.financetrackercompose.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

import kotlinx.coroutines.flow.drop
import androidx.compose.foundation.shape.RoundedCornerShape

import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.EmptyState
import com.example.financetrackercompose.ui.components.MaskedAmountText
import com.example.financetrackercompose.ui.components.SwipeTransactionRow
import com.example.financetrackercompose.ui.components.rememberSwipeState
import com.example.financetrackercompose.ui.components.CellTag
import com.example.financetrackercompose.ui.components.LoadingBlock
import com.example.financetrackercompose.ui.components.UniversalCell
import com.example.financetrackercompose.ui.components.SwipeState
import com.example.financetrackercompose.ui.CategoryVisuals
import com.example.financetrackercompose.ui.tokens.Radius

import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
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

    val txFlow = remember(decodedName, year, month) { viewModel.getTransactionsByCategoryAndDate(decodedName, year, month) }
    val transactions by txFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        snapshotFlow { transactions }
            .drop(1)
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
    val buckets = remember(transactions, otherLabel, category?.keywords) {
        aggregateNoteBuckets(transactions, keywords = category?.keywords.orEmpty(), otherLabel = otherLabel)
    }

    var comparisonBase by remember { mutableStateOf(0.0) }
    LaunchedEffect(decodedName, year, month, categoryType) {
        if (month == -1) {
            comparisonBase = viewModel.getCategorySumByTypeAndPeriod(
                decodedName,
                categoryType,
                startOfYear(year - 1),
                endOfYear(year - 1)
            )
            return@LaunchedEffect
        }
        val prevMonth = if (month == 0) 11 else month - 1
        val prevYear = if (month == 0) year - 1 else year
        val prev2Month = if (prevMonth == 0) 11 else prevMonth - 1
        val prev2Year = if (prevMonth == 0) prevYear - 1 else prevYear
        val prev3Month = if (prev2Month == 0) 11 else prev2Month - 1
        val prev3Year = if (prev2Month == 0) prev2Year - 1 else prev2Year
        val start = startOfMonth(prev3Month, prev3Year)
        val end = endOfMonth(prevMonth, prevYear)
        comparisonBase = viewModel.getAverageMonthlyAmount(decodedName, categoryType, start, end)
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
                if (!masked && buckets.size >= 2) {
                    LeaderboardCard(
                        buckets = buckets,
                        catIcon = catIcon,
                        catColor = catColor,
                        catVisuals = catVisuals,
                        otherLabel = otherLabel,
                        onEdit = { id ->
                            navController.navigate(Screen.EditTransaction(id).route) { launchSingleTop = true }
                        },
                        onDelete = { transaction -> viewModel.deleteTransaction(transaction) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                val swipeState = rememberSwipeState()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions, key = { it.id }, contentType = { "transaction" }) { transaction ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = FinanceTheme.colors.backgroundElevated01
                            )
                        ) {
                            SwipeTransactionRow(
                                transaction = transaction,
                                swipeState = swipeState,
                                categoryVisuals = catVisuals,
                                subtitle = formatDateTime(transaction.date),
                                valueColorOverride = FinanceTheme.colors.textDefault,
                                contentDescription = null,
                                masked = masked,
                                onEdit = {
                                    navController.navigate(
                                        Screen.EditTransaction(transaction.id).route
                                    ) { launchSingleTop = true }
                                },
                                onDelete = { viewModel.deleteTransaction(transaction) }
                            )
                        }
                    }
                }
        }
    }


}
    }

@Composable
private fun LeaderboardCard(
    buckets: List<NoteBucket>,
    catIcon: ImageVector,
    catColor: Color,
    catVisuals: CategoryVisuals,
    otherLabel: String,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val expandDesc = stringResource(R.string.leaderboard_expand)
    val collapseDesc = stringResource(R.string.leaderboard_collapse)
    val expandedKeys = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf() }
    val swipeState = rememberSwipeState()

    Card(
        modifier = modifier.elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
    ) {
        Column(Modifier.padding(16.dp)) {
            buckets.forEach { bucket ->
                val key = if (bucket.isOther) "other:$otherLabel" else bucket.label
                val expanded = key in expandedKeys
                AccordionRow(
                    bucket = bucket,
                    catIcon = catIcon,
                    catColor = catColor,
                    catVisuals = catVisuals,
                    expanded = expanded,
                    onToggle = {
                        if (expanded) expandedKeys.remove(key) else expandedKeys.add(key)
                    },
                    expandDesc = expandDesc,
                    collapseDesc = collapseDesc,
                    swipeState = swipeState,
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun AccordionRow(
    bucket: NoteBucket,
    catIcon: ImageVector,
    catColor: Color,
    catVisuals: CategoryVisuals,
    expanded: Boolean,
    onToggle: () -> Unit,
    expandDesc: String,
    collapseDesc: String,
    swipeState: SwipeState,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "leaderboardChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.lg))
                .toggleable(
                    value = expanded,
                    role = Role.Button,
                    onValueChange = { onToggle() }
                )
                .semantics {
                    contentDescription = buildString {
                        append(bucket.label).append(", ").append(formatMoney(bucket.amount))
                    }
                    stateDescription = if (expanded) collapseDesc else expandDesc
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radius.lg))
                    .background(catColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = catIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = bucket.label,
                style = FinanceTypography.label2,
                color = FinanceTheme.colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatMoney(bucket.amount),
                style = FinanceTypography.label2_strong,
                color = FinanceTheme.colors.textSoft
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier.rotate(chevronRotation),
                tint = FinanceTheme.colors.textSoft
            )
        }

        if (expanded) {
            Column(
                modifier = Modifier.padding(start = 56.dp, top = 4.dp, bottom = 4.dp)
            ) {
                bucket.transactions.forEach { transaction ->
                    SwipeTransactionRow(
                        transaction = transaction,
                        swipeState = swipeState,
                        categoryVisuals = catVisuals,
                        subtitle = formatDateTime(transaction.date),
                        valueColorOverride = FinanceTheme.colors.textDefault,
                        contentDescription = null,
                        masked = false,
                        onEdit = { onEdit(transaction.id) },
                        onDelete = { onDelete(transaction) }
                    )
                }
            }
        }
    }
}
