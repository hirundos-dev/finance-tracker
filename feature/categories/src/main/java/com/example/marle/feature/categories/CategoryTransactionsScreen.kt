@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.marle.feature.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import androidx.compose.foundation.shape.RoundedCornerShape

import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.MaskedAmountText
import com.example.marle.core.ui.components.AccordionItem
import com.example.marle.core.ui.components.SwipeTransactionRow
import com.example.marle.core.ui.components.rememberSwipeState
import com.example.marle.core.ui.components.CellTag
import com.example.marle.core.ui.components.LoadingBlock
import com.example.marle.core.ui.components.UniversalCell
import com.example.marle.core.ui.components.SwipeState
import com.example.marle.core.ui.CategoryVisuals
import com.example.marle.core.ui.MerchantVisuals
import com.example.marle.core.designsystem.tokens.Radius

import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.categoryColors
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.common.formatMoney
import com.example.marle.data.NoteBucket
import com.example.marle.data.aggregateNoteBuckets
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.presentation.FinanceViewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.utils.formatDateTime
import com.example.marle.utils.startOfMonth
import com.example.marle.utils.endOfMonth
import com.example.marle.utils.startOfYear
import com.example.marle.utils.endOfYear
import com.example.marle.data.Category
import com.example.marle.core.ui.R as CoreUiR


@Composable
fun CategoryTransactionsScreen(
    categoryName: String,
    year: Int,
    month: Int,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    navController: NavController,
    privacyHideEnabled: Boolean,
    privacyHidden: Boolean
) {
    val decodedName = categoryName

    val masked = privacyHideEnabled && privacyHidden

    val expenseCats by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCats by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()
    val merchantVisuals by viewModel.merchantVisuals.collectAsStateWithLifecycle()

    val category: Category? = remember(decodedName, expenseCats, incomeCats) {
        (expenseCats.orEmpty() + incomeCats.orEmpty()).find { it.name == decodedName }
    }

    val (catBackground, catForeground) = if (category != null) {
        categoryColors(category.colorIndex)
    } else {
        FinanceTheme.colors.neutralMuted to FinanceTheme.colors.staticLight
    }

    val catIcon = remember(category) {
        if (category != null) availableIconsByName[category.iconName]?.icon ?: Icons.Rounded.Category
        else Icons.Rounded.Category
    }

    val catVisuals = remember(category, catBackground, catForeground, catIcon) {
        val name = category?.name ?: ""
        com.example.marle.core.ui.CategoryVisuals(
            iconMap = mapOf(name to catIcon),
            colorMap = mapOf(name to catBackground),
            imagePathMap = mapOf(name to category?.imagePath.orEmpty()),
            foregroundMap = mapOf(name to catForeground)
        )
    }

    CategoryTransactionsScreenContent(
        categoryName = categoryName,
        year = year,
        month = month,
        masked = masked,
        category = category,
        catIcon = catIcon,
        catVisuals = catVisuals,
        merchantVisuals = merchantVisuals,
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
    catIcon: ImageVector,
    catVisuals: CategoryVisuals,
    merchantVisuals: MerchantVisuals?,
    txFlowFactory: (name: String, year: Int, month: Int) -> Flow<List<Transaction>>,
    computeComparisonBase: suspend (name: String, type: TransactionType, year: Int, month: Int) -> Long,
    onDeleteTransaction: (Transaction) -> Unit,
    navController: NavController
) {
    val decodedName = categoryName

    val txFlow = remember(decodedName, year, month) { txFlowFactory(decodedName, year, month) }
    // null = Flow ещё не выдал первое значение. Раньше «загружено» выводилось из
    // `snapshotFlow { transactions }`, который срабатывал мгновенно на initialValue
    // (пустой список), поэтому ветка LoadingBlock была мёртвой и вместо загрузки
    // успевало мелькнуть «нет операций».
    val transactionsOrNull by txFlow.collectAsStateWithLifecycle(initialValue = null)
    val transactions = transactionsOrNull.orEmpty()
    val loaded = transactionsOrNull != null

    val totalMinor = remember(transactions) {
        val expenseSum = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
        val incomeSum = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
        incomeSum - expenseSum
    }

    val categoryType = category?.type ?: TransactionType.EXPENSE

    val currentAmountMinor = remember(transactions, categoryType) {
        transactions.filter { it.type == categoryType }.sumOf { it.amountMinor }
    }

    val otherLabel = stringResource(R.string.donut_other)
    val swipeState = rememberSwipeState()
    val buckets = remember(transactions, otherLabel, category?.keywords) {
        aggregateNoteBuckets(transactions, keywords = category?.keywords.orEmpty(), otherLabel = otherLabel)
    }

    var comparisonBase by remember { mutableLongStateOf(0L) }
    LaunchedEffect(decodedName, year, month, categoryType) {
        // Скалярные чтения (среднее/сумма за период) бросают при ошибке БД, иначе
        // подмена нулём выдавала бы неверное «сравнение». На ошибке тег сравнения
        // скрывается (base = 0), а причину пользователь видит в снакбаре onError.
        comparisonBase = try {
            computeComparisonBase(decodedName, categoryType, year, month)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            0L
        }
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
                    text = formatMoney(totalMinor, currency = LocalCurrency.current),
                    masked = masked,
                    style = FinanceTypography.h1,
                    color = FinanceTheme.colors.textDefault,
                    blurRadius = 12.dp
                )

                val diff = currentAmountMinor - comparisonBase
                if (comparisonBase > 0 && diff != 0L) {
                    val arrow = if (diff > 0) "↑" else "↓"
                    val absDiff = if (diff > 0) diff else -diff
                    val isBad = if (categoryType == TransactionType.EXPENSE) diff > 0 else diff < 0
                    val diffColor = if (isBad) FinanceTheme.colors.errorDefault else FinanceTheme.colors.successDefault

                    Spacer(modifier = Modifier.width(12.dp)) // Отступ между суммой и тегом

                    CellTag(
                        text = if (masked) "$arrow ${stringResource(CoreUiR.string.privacy_amount_placeholder)}" else "$arrow ${formatMoney(absDiff, currency = LocalCurrency.current)}",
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
                    painter = painterResource(CoreUiR.drawable.empty_state),
                    title = stringResource(CoreUiR.string.empty_no_category_transactions),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                if (buckets.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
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
                                    merchantVisuals = merchantVisuals,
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
    merchantVisuals: MerchantVisuals?,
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
        modifier = modifier.figmaShadow(
            shape = RoundedCornerShape(Radius.xl),
            style = FigmaShadowStyle.SHADOW_1
        ),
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
                value = formatMoney(bucket.amountMinor, currency = LocalCurrency.current),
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
                        merchantVisual = merchantVisuals?.visualFor(transaction.note),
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
    MarleTheme {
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
            catIcon = Icons.Rounded.Category,
            catVisuals = CategoryVisuals(iconMap = emptyMap(), colorMap = emptyMap()),
            merchantVisuals = null,
            txFlowFactory = { _, _, _ -> MutableStateFlow(emptyList<Transaction>()).asStateFlow() },
            computeComparisonBase = { _, _, _, _ -> 0L },
            onDeleteTransaction = {},
            navController = navController
        )
    }
}

