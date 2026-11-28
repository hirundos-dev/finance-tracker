package com.example.marle.feature.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.core.common.computeAvailableCard
import com.example.marle.core.common.formatMoney
import com.example.marle.core.common.overallGoalsProgress
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.presentation.TasksViewModel
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.rememberCategoryVisuals
import com.example.marle.feature.overview.components.ActionCard
import com.example.marle.feature.overview.components.ActiveTasksCard
import com.example.marle.feature.overview.components.CashbackCard
import com.example.marle.feature.overview.components.FinanceWidget
import com.example.marle.feature.overview.components.MetricTile
import com.example.marle.feature.overview.components.OverviewTopBar
import com.example.marle.feature.overview.components.RecentTransactionsCard
import com.example.marle.utils.MonthNames
import com.example.marle.utils.getMonthName
import com.example.marle.utils.getMonthNamePrepositional
import java.time.LocalDate

/**
 * Главный экран (Figma «Главный экран», `7081:37377`): панель профиля,
 * виджет баланса, кешбэк, две плитки, задачи, недавние операции и события.
 *
 * Блоки без данных (умные траты, события) остаются пустыми и не нажимаются;
 * блок задач показывает число «В процессе» и ведёт на экран задач.
 */
@Composable
fun OverviewScreen(
    viewModel: FinanceViewModel,
    goalsViewModel: GoalsViewModel,
    cashbackViewModel: CashbackViewModel,
    tasksViewModel: TasksViewModel,
    navController: NavController,
    masked: Boolean,
) {
    val months by viewModel.allMonthsData.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val currentMonth = months?.firstOrNull { it.year == today.year && it.month == today.monthValue - 1 }
    val available = remember(currentMonth) {
        computeAvailableCard(
            incomeMinor = currentMonth?.incomeMinor ?: 0L,
            expenseMinor = currentMonth?.expenseMinor ?: 0L,
            today = today
        )
    }

    var perDayMode by rememberSaveable { mutableStateOf(false) }

    val goals by goalsViewModel.goalsWithProgress.collectAsStateWithLifecycle()
    val recentTransactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val categoryVisuals = rememberCategoryVisuals(categories, null)
    val merchantVisuals by viewModel.merchantVisuals.collectAsStateWithLifecycle()
    val cashbackGroups by cashbackViewModel.currentGroups.collectAsStateWithLifecycle()
    val inProgressCount by tasksViewModel.inProgressCount.collectAsStateWithLifecycle()
    val hasBacklogTasks by tasksViewModel.hasBacklogTasks.collectAsStateWithLifecycle()

    val currency = LocalCurrency.current
    val context = LocalContext.current
    val monthNames = remember(context) { MonthNames.from(context.resources) }
    val currentMonthIndex = today.monthValue - 1

    val shownAmount = if (perDayMode) available.perDayMinor else available.availableMinor
    val amountLabel = if (perDayMode) {
        stringResource(R.string.overview_available_per_day)
    } else {
        stringResource(
            R.string.overview_available_in,
            getMonthNamePrepositional(currentMonthIndex, monthNames)
        )
    }

    val goalCount = goals?.size ?: 0
    val goalsSubtitle = if (goalCount > 0) {
        pluralStringResource(R.plurals.overview_goals_count, goalCount, goalCount)
    } else {
        stringResource(R.string.overview_goals_empty)
    }
    val overallGoalsProgressValue = overallGoalsProgress(
        goals.orEmpty().map { it.currentAmountMinor to it.goal.targetAmountMinor }
    )

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            OverviewTopBar(
                title = stringResource(R.string.overview_profile),
                onProfileClick = {
                    navController.navigate(Screen.Settings.route) { launchSingleTop = true }
                },
                onNotificationsClick = {
                    navController.navigate(Screen.Reminders.route) { launchSingleTop = true }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md)
        ) {
            Spacer(Modifier.height(Spacing.ms))

            FinanceWidget(
                label = amountLabel,
                amountText = formatMoney(
                    shownAmount,
                    showSign = shownAmount < 0,
                    currency = currency
                ),
                incomeText = formatMoney(available.incomeMinor, currency = currency),
                expenseText = formatMoney(available.expenseMinor, currency = currency),
                incomeShare = available.incomeShare,
                expenseShare = available.expenseShare,
                masked = masked,
                isNegative = shownAmount < 0,
                onToggleMode = { perDayMode = !perDayMode }
            )

            Spacer(Modifier.height(Spacing.md))

            CashbackCard(
                groups = cashbackGroups.orEmpty(),
                onOpen = { navController.navigate(Screen.Cashback.route) { launchSingleTop = true } }
            )

            Spacer(Modifier.height(Spacing.sm))

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                MetricTile(
                    title = stringResource(R.string.overview_tile_goal),
                    subtitle = goalsSubtitle,
                    progress = overallGoalsProgressValue,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        navController.navigate(Screen.Goals.route) { launchSingleTop = true }
                    }
                )
                MetricTile(
                    title = stringResource(R.string.overview_tile_smart_spending),
                    subtitle = stringResource(R.string.overview_tile_smart_spending_empty),
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(Spacing.sm))

            ActiveTasksCard(
                inProgressCount = inProgressCount,
                hasBacklogTasks = hasBacklogTasks,
                onOpen = { navController.navigate(Screen.Tasks.route) { launchSingleTop = true } }
            )

            val recent = recentTransactions
            if (recent != null && recent.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.sm))
                RecentTransactionsCard(
                    transactions = recent,
                    masked = masked,
                    categoryVisuals = categoryVisuals,
                    merchantVisuals = merchantVisuals,
                    onSeeAll = {
                        navController.navigate(Screen.History.route) { launchSingleTop = true }
                    },
                    onTransactionClick = { transaction ->
                        navController.navigate(Screen.EditTransaction(transaction.id).route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            Spacer(Modifier.height(Spacing.sm))

            ActionCard(
                title = stringResource(R.string.overview_upcoming_events),
                subtitle = stringResource(
                    R.string.overview_upcoming_events_subtitle,
                    getMonthName(currentMonthIndex, monthNames)
                ),
                icon = Icons.Rounded.Event
            )

            Spacer(Modifier.height(Spacing.lg))
        }
    }
}
