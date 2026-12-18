@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.marle.feature.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.core.common.DateMask
import com.example.marle.core.ui.rememberCategoryVisuals
import com.example.marle.core.ui.CategoryVisuals
import com.example.marle.core.ui.MerchantVisuals
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.MaskedAmountText
import com.example.marle.core.ui.components.SwipeTransactionRow
import com.example.marle.core.ui.components.LoadingBlock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.marle.core.ui.components.rememberSwipeState
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.common.formatMoney
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.presentation.GoalWithProgress
import com.example.marle.core.presentation.GoalsViewModel
import androidx.compose.foundation.layout.PaddingValues
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.core.ui.R as CoreUiR
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun GoalTransactionsScreen(
    goalId: Long,
    goalsViewModel: GoalsViewModel,
    financeViewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    navController: NavController,
    privacyHideEnabled: Boolean,
    privacyHidden: Boolean
) {
    val goalsWithProgress by goalsViewModel.goalsWithProgress.collectAsStateWithLifecycle()
    val goalWithProgress = remember(goalsWithProgress, goalId) {
        goalsWithProgress?.firstOrNull { it.goal.id == goalId }
    }

    val masked = privacyHideEnabled && privacyHidden
    val merchantVisuals by financeViewModel.merchantVisuals.collectAsStateWithLifecycle()
    val expenseCategories by categoriesViewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by categoriesViewModel.incomeCategories.collectAsStateWithLifecycle()
    val categoryVisuals = rememberCategoryVisuals(expenseCategories.orEmpty(), incomeCategories.orEmpty())

    GoalTransactionsScreenContent(
        goalWithProgress = goalWithProgress,
        masked = masked,
        merchantVisuals = merchantVisuals,
        categoryVisuals = categoryVisuals,
        txFlowFactory = goalsViewModel::getGoalContributions,
        onDeleteTransaction = financeViewModel::deleteTransaction,
        navController = navController
    )
}

@Composable
private fun GoalTransactionsScreenContent(
    goalWithProgress: GoalWithProgress?,
    masked: Boolean,
    merchantVisuals: MerchantVisuals?,
    categoryVisuals: CategoryVisuals,
    txFlowFactory: (keyword: String) -> Flow<List<Transaction>>,
    onDeleteTransaction: (Transaction) -> Unit,
    navController: NavController
) {
    val progress = goalWithProgress
    if (progress == null) {
        LoadingBlock(modifier = Modifier.fillMaxSize())
        return
    }

    val g = progress.goal
    val txFlow = remember(g.keyword) { txFlowFactory(g.keyword) }
    // null = Flow ещё не выдал первое значение: «загружено» определяется первым
    // эмитом, а не initialValue, иначе ветка LoadingBlock недостижима.
    val transactionsOrNull by txFlow.collectAsStateWithLifecycle(initialValue = null)
    val transactions = transactionsOrNull.orEmpty()
    val loaded = transactionsOrNull != null

    val todayEpochDay = remember { LocalDate.now().toEpochDay() }
    val dayGroups = remember(transactions) {
        transactions
            .groupBy { Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay() }
            .toList()
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = g.name,
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = g.name,
                        style = FinanceTypography.h4,
                        color = FinanceTheme.colors.textDefault
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaskedAmountText(
                            text = formatMoney(progress.currentAmountMinor, currency = LocalCurrency.current),
                            masked = masked,
                            style = FinanceTypography.label1_strong,
                            color = if (progress.currentAmountMinor >= 0) FinanceTheme.colors.successDefault else FinanceTheme.colors.errorDefault
                        )
                        MaskedAmountText(
                            text = stringResource(R.string.of_target, formatMoney(g.targetAmountMinor, currency = LocalCurrency.current)),
                            masked = masked,
                            style = FinanceTypography.label1,
                            color = FinanceTheme.colors.textSoft
                        )
                    }
                }
            }

            if (!loaded) {
                LoadingBlock(modifier = Modifier.fillMaxSize())
            } else if (transactions.isEmpty()) {
                EmptyState(
                    painter = painterResource(CoreUiR.drawable.empty_state),
                    title = stringResource(CoreUiR.string.empty_no_category_transactions),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val swipeState = rememberSwipeState()
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dayGroups.forEach { (epochDay, dayTransactions) ->
                            item(key = "day_$epochDay") {
                                val label = when {
                                    epochDay == todayEpochDay -> stringResource(R.string.goal_transactions_today)
                                    epochDay == todayEpochDay - 1 -> stringResource(R.string.goal_transactions_yesterday)
                                    else -> DateMask.formatMillis(dayTransactions.first().date)
                                }
                                Text(
                                    text = label,
                                    style = FinanceTypography.h4,
                                    color = FinanceTheme.colors.textDefault,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                            }
                            items(dayTransactions, key = { it.id }, contentType = { "transaction" }) { transaction ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .figmaShadow(
                                            shape = RoundedCornerShape(24.dp),
                                            style = FigmaShadowStyle.SHADOW_1
                                        ),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                                ) {
                                    SwipeTransactionRow(
                                        transaction = transaction,
                                        swipeState = swipeState,
                                        categoryVisuals = categoryVisuals,
                                        onEdit = { navController.navigate(Screen.EditTransaction(transaction.id).route) { launchSingleTop = true } },
                                        onDelete = { onDeleteTransaction(transaction) },
                                        masked = masked,
                                        merchantVisual = merchantVisuals?.visualFor(transaction.note)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun GoalTransactionsScreenPreview() {
    MarleTheme {
        val navController = rememberNavController()
        GoalTransactionsScreenContent(
            goalWithProgress = GoalWithProgress(
                goal = Goal(id = 1, name = "Отпуск", keyword = "отпуск", targetAmountMinor = 20_000_000L),
                currentAmountMinor = 0L
            ),
            masked = false,
            merchantVisuals = null,
            categoryVisuals = CategoryVisuals(iconMap = emptyMap(), colorMap = emptyMap()),
            txFlowFactory = { _ -> MutableStateFlow(emptyList<Transaction>()).asStateFlow() },
            onDeleteTransaction = {},
            navController = navController
        )
    }
}
