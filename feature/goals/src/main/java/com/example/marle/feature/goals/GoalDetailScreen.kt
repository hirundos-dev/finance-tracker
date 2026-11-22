@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.marle.feature.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.core.common.formatMoney
import com.example.marle.core.common.goalProgressFraction
import com.example.marle.core.designsystem.theme.ElevationLevel
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.elevationShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EditIcon
import com.example.marle.core.ui.components.GoalContributionCalculator
import com.example.marle.core.ui.components.LoadingBlock
import com.example.marle.core.ui.components.MaskedAmountText
import com.example.marle.core.ui.components.ProgressBar
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.data.Goal

@Composable
fun GoalDetailScreen(
    goalId: Long,
    goalsViewModel: GoalsViewModel,
    navController: NavController,
    privacyHideEnabled: Boolean,
    privacyHidden: Boolean
) {
    var goal by remember { mutableStateOf<Goal?>(null) }
    LaunchedEffect(goalId) {
        goal = goalsViewModel.getGoalById(goalId)
    }

    val goalsWithProgress by goalsViewModel.goalsWithProgress.collectAsStateWithLifecycle()
    val currentAmountMinor = remember(goalsWithProgress, goalId) {
        goalsWithProgress?.firstOrNull { it.goal.id == goalId }?.currentAmountMinor
    }
    val quickAmounts by goalsViewModel
        .quickContributionAmounts(goal?.keyword.orEmpty())
        .collectAsStateWithLifecycle(initialValue = null)

    GoalDetailScreenContent(
        goal = goal,
        currentAmountMinor = currentAmountMinor,
        quickAmounts = quickAmounts,
        masked = privacyHideEnabled && privacyHidden,
        navController = navController,
        onEdit = {
            navController.navigate(Screen.EditGoal(goalId).route) { launchSingleTop = true }
        },
        onQuickContribution = { amount ->
            goal?.let { goalsViewModel.addQuickContribution(it, amount) }
        }
    )
}

@Composable
private fun GoalDetailScreenContent(
    goal: Goal?,
    currentAmountMinor: Long?,
    quickAmounts: List<Long>?,
    masked: Boolean,
    navController: NavController,
    onEdit: () -> Unit,
    onQuickContribution: (Long) -> Unit
) {
    if (goal == null || currentAmountMinor == null) {
        LoadingBlock(modifier = Modifier.fillMaxSize())
        return
    }

    val currency = LocalCurrency.current
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = goal.name,
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() },
                rightIcon1 = { EditIcon() },
                rightAction1 = onEdit
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(Radius.xl)),
                shape = RoundedCornerShape(Radius.xl),
                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(Spacing.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MaskedAmountText(
                            text = formatMoney(currentAmountMinor, currency = currency),
                            masked = masked,
                            style = FinanceTypography.h4,
                            color = FinanceTheme.colors.textDefault
                        )
                        Spacer(Modifier.width(Spacing.xs))
                        MaskedAmountText(
                            text = stringResource(
                                R.string.of_target,
                                formatMoney(goal.targetAmountMinor, currency = currency)
                            ),
                            masked = masked,
                            style = FinanceTypography.body2,
                            color = FinanceTheme.colors.textMuted
                        )
                    }

                    Spacer(Modifier.height(Spacing.ms))

                    ProgressBar(
                        progress = goalProgressFraction(currentAmountMinor, goal.targetAmountMinor),
                        modifier = Modifier.fillMaxWidth(),
                        color = FinanceTheme.colors.infoSoft,
                        trackColor = FinanceTheme.colors.infoMuted
                    )

                    Spacer(Modifier.height(Spacing.md))

                    Button(
                        onClick = {
                            navController.navigate(Screen.GoalTransactions(goal.id).route) {
                                launchSingleTop = true
                            }
                        },
                        size = ButtonSize.M,
                        variant = ButtonVariant.SECONDARY
                    ) {
                        Text(stringResource(R.string.goal_detail_more))
                    }
                }
            }

            GoalContributionCalculator(
                currentAmountMinor = currentAmountMinor,
                targetAmountMinor = goal.targetAmountMinor,
                deadlineEpochDay = goal.deadlineEpochDay,
                masked = masked
            )

            if (!quickAmounts.isNullOrEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    quickAmounts.forEach { amount ->
                        Button(
                            onClick = { onQuickContribution(amount) },
                            modifier = Modifier.weight(1f),
                            size = ButtonSize.S,
                            variant = ButtonVariant.SECONDARY
                        ) {
                            MaskedAmountText(
                                text = formatMoney(amount, currency = currency),
                                masked = masked,
                                style = FinanceTypography.label2_strong,
                                color = FinanceTheme.colors.textDefault
                            )
                        }
                    }
                }
            }
        }
    }
}
