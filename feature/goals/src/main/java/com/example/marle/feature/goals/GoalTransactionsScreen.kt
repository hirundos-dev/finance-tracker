@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.marle.feature.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.data.Goal
import com.example.marle.data.Transaction
import com.example.marle.data.TransactionType
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.core.ui.MerchantVisuals
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.MaskedAmountText
import com.example.marle.core.ui.components.SwipeTransactionRow
import com.example.marle.core.ui.components.LoadingBlock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import com.example.marle.core.ui.components.rememberSwipeState
import com.example.marle.core.designsystem.theme.ElevationLevel
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.elevationShadow
import com.example.marle.utils.formatDateTime
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.common.formatMoney
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.presentation.GoalsViewModel
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.core.ui.R as CoreUiR
import com.example.marle.core.ui.components.SwipeState

@Composable
fun GoalTransactionsScreen(
    goalId: Long,
    goalsViewModel: GoalsViewModel,
    financeViewModel: FinanceViewModel,
    navController: NavController,
    privacyHideEnabled: Boolean,
    privacyHidden: Boolean
) {
    var goal by remember { mutableStateOf<Goal?>(null) }
    LaunchedEffect(goalId) { goal = goalsViewModel.getGoalById(goalId) }

    val masked = privacyHideEnabled && privacyHidden
    val merchantVisuals by financeViewModel.merchantVisuals.collectAsStateWithLifecycle()

    GoalTransactionsScreenContent(
        goal = goal,
        masked = masked,
        merchantVisuals = merchantVisuals,
        txFlowFactory = goalsViewModel::getTransactionsForGoal,
        onDeleteTransaction = financeViewModel::deleteTransaction,
        navController = navController
    )
}

@Composable
private fun GoalTransactionsScreenContent(
    goal: Goal?,
    masked: Boolean,
    merchantVisuals: MerchantVisuals?,
    txFlowFactory: (keyword: String) -> Flow<List<Transaction>>,
    onDeleteTransaction: (Transaction) -> Unit,
    navController: NavController
) {
    val g = goal
    if (g == null) {
        LoadingBlock(modifier = Modifier.fillMaxSize())
        return
    }

    val txFlow = remember(g.keyword) { txFlowFactory(g.keyword) }
    // null = Flow ещё не выдал первое значение: «загружено» определяется первым
    // эмитом, а не initialValue, иначе ветка LoadingBlock недостижима.
    val transactionsOrNull by txFlow.collectAsStateWithLifecycle(initialValue = null)
    val transactions = transactionsOrNull.orEmpty()
    val loaded = transactionsOrNull != null

    val totalMinor = remember(transactions, g.initialAmountMinor) {
        val expenseSum = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
        val incomeSum = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
        incomeSum - expenseSum + g.initialAmountMinor
    }

    val goalColor = availableColors.getOrNull(g.colorIndex) ?: FinanceTheme.colors.brandDefault
    val catIcon = availableIconsByName[g.iconName]?.icon ?: Icons.Rounded.EmojiEvents

    val goalVisuals = remember(g, goalColor, catIcon) {
        com.example.marle.core.ui.CategoryVisuals(
            iconMap = mapOf(g.keyword to catIcon),
            colorMap = mapOf(g.keyword to goalColor)
        )
    }

    val progressPercent = if (g.targetAmountMinor > 0) (totalMinor * 100 / g.targetAmountMinor).toInt().coerceIn(0, 100) else 0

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(goalColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon24(
                        imageVector = catIcon,
                        contentDescription = g.name,
                        tint = goalColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = g.name,
                        style = FinanceTypography.h4,
                        color = FinanceTheme.colors.textDefault
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaskedAmountText(
                            text = formatMoney(totalMinor, currency = LocalCurrency.current),
                            masked = masked,
                            style = FinanceTypography.label1_strong,
                            color = if (totalMinor >= 0) FinanceTheme.colors.successDefault else FinanceTheme.colors.errorDefault
                        )
                        MaskedAmountText(
                            text = stringResource(R.string.of_target, formatMoney(g.targetAmountMinor, currency = LocalCurrency.current)),
                            masked = masked,
                            style = FinanceTypography.label1,
                            color = FinanceTheme.colors.textSoft
                        )
                    }
                    Text(
                        text = stringResource(R.string.percent_completed, progressPercent),
                        style = FinanceTypography.caption,
                        color = if (progressPercent >= 100) FinanceTheme.colors.successDefault else FinanceTheme.colors.textSoft
                    )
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
                        items(transactions, key = { it.id }, contentType = { "transaction" }) { transaction ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                            ) {
                                SwipeTransactionRow(
                                    transaction = transaction,
                                    swipeState = swipeState,
                                    categoryVisuals = goalVisuals,
                                    subtitle = formatDateTime(transaction.date),
                                    valueColorOverride = FinanceTheme.colors.textDefault,
                                    contentDescription = null,
                                    masked = masked,
                                    merchantVisual = merchantVisuals?.visualFor(transaction.note),
                                    onEdit = { navController.navigate(Screen.EditTransaction(transaction.id).route) { launchSingleTop = true } },
                                    onDelete = { onDeleteTransaction(transaction) }
                                )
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
            goal = Goal(id = 1, name = "Отпуск", keyword = "отпуск", targetAmountMinor = 20_000_000L, colorIndex = 0),
            masked = false,
            merchantVisuals = null,
            txFlowFactory = { _ -> MutableStateFlow(emptyList<Transaction>()).asStateFlow() },
            onDeleteTransaction = {},
            navController = navController
        )
    }
}
