@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.financetrackercompose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.Goal
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.components.AppIcon24
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.EmptyState
import com.example.financetrackercompose.ui.components.MaskedAmountText
import com.example.financetrackercompose.ui.components.SwipeTransactionRow
import com.example.financetrackercompose.ui.components.LoadingBlock
import com.example.financetrackercompose.ui.components.PullToRefresh
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import com.example.financetrackercompose.ui.components.rememberSwipeState
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.utils.formatDateTime
import com.example.financetrackercompose.utils.formatMoney
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.GoalsViewModel
import com.example.financetrackercompose.viewmodels.SettingsViewModel
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun GoalTransactionsScreen(
    goalId: Long,
    goalsViewModel: GoalsViewModel,
    financeViewModel: FinanceViewModel,
    navController: NavController,
    settingsViewModel: SettingsViewModel
) {
    var goal by remember { mutableStateOf<Goal?>(null) }
    LaunchedEffect(goalId) { goal = goalsViewModel.getGoalById(goalId) }

    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
    val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
    val masked = privacyHideEnabled && privacyHidden

    GoalTransactionsScreenContent(
        goal = goal,
        masked = masked,
        txFlowFactory = goalsViewModel::getTransactionsForGoal,
        onDeleteTransaction = financeViewModel::deleteTransaction,
        navController = navController
    )
}

@Composable
private fun GoalTransactionsScreenContent(
    goal: Goal?,
    masked: Boolean,
    txFlowFactory: (keyword: String) -> Flow<List<Transaction>>,
    onDeleteTransaction: (Transaction) -> Unit,
    navController: NavController
) {
    val g = goal
    if (g == null) {
        LoadingBlock(modifier = Modifier.fillMaxSize())
        return
    }

    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val txFlow = remember(g.keyword) { txFlowFactory(g.keyword) }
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

    val goalColor = availableColors.getOrNull(g.colorIndex) ?: FinanceTheme.colors.brandDefault
    val catIcon = availableIconsByName[g.iconName]?.icon ?: Icons.Default.EmojiEvents

    val goalVisuals = remember(g, goalColor, catIcon) {
        com.example.financetrackercompose.ui.CategoryVisuals(
            iconMap = mapOf(g.keyword to catIcon),
            colorMap = mapOf(g.keyword to goalColor)
        )
    }

    val progressPercent = if (g.targetAmount > 0) (total / g.targetAmount * 100).toInt().coerceIn(0, 100) else 0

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
                            text = formatMoney(total),
                            masked = masked,
                            style = FinanceTypography.label1_strong,
                            color = if (total >= 0) FinanceTheme.colors.successDefault else FinanceTheme.colors.errorDefault
                        )
                        MaskedAmountText(
                            text = stringResource(R.string.of_target, formatMoney(g.targetAmount)),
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
                    painter = painterResource(R.drawable.empty_state),
                    title = stringResource(R.string.empty_no_category_transactions),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val swipeState = rememberSwipeState()
                PullToRefresh(
                    modifier = Modifier.fillMaxSize(),
                    isRefreshing = isRefreshing,
                    onRefresh = { scope.launch { isRefreshing = true; delay(600); isRefreshing = false } }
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
    FinanceTrackerTheme {
        val navController = rememberNavController()
        GoalTransactionsScreenContent(
            goal = Goal(id = 1, name = "РћС‚РїСѓСЃРє", keyword = "РѕС‚РїСѓСЃРє", targetAmount = 200_000.0, colorIndex = 0),
            masked = false,
            txFlowFactory = { _ -> MutableStateFlow(emptyList<Transaction>()).asStateFlow() },
            onDeleteTransaction = {},
            navController = navController
        )
    }
}
