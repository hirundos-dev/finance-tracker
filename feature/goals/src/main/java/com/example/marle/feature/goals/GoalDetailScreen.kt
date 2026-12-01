@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.marle.feature.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.core.common.formatMoney
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.ui.components.AppHeaderH1
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EditIcon
import com.example.marle.core.ui.components.GoalContributionCalculator
import com.example.marle.core.ui.components.LoadingBlock
import com.example.marle.core.ui.components.MaskedAmountText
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
    val goalsWithProgress by goalsViewModel.goalsWithProgress.collectAsStateWithLifecycle()
    val goal = goalsWithProgress?.firstOrNull { it.goal.id == goalId }?.goal
    val currentAmountMinor = remember(goalsWithProgress, goalId) {
        goalsWithProgress?.firstOrNull { it.goal.id == goalId }?.currentAmountMinor
    }
    val keyword = goal?.keyword.orEmpty()
    val quickAmounts by remember(keyword) {
        goalsViewModel.quickContributionAmounts(keyword)
    }.collectAsStateWithLifecycle(initialValue = null)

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
            // Как в макете `7297:54648`: навбар без заголовка, название — крупный h1 в контенте.
            CustomNavigationBar(
                title = null,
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
            AppHeaderH1(
                title = goal.name,
                modifier = Modifier.padding(top = Spacing.xs)
            )

            // `financeWidget` 7297:54648: 328×84, padding 16, сумма 28 Bold
            // и text button «Подробнее» 12 SemiBold по краям.
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .figmaShadow(
                        shape = RoundedCornerShape(Radius.xl),
                        style = FigmaShadowStyle.SHADOW_1
                    ),
                shape = RoundedCornerShape(Radius.xl),
                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .padding(Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Figma `7297:54648`: сумма 28 Bold и подпись 12 Regular
                    // с зазором 4 dp (unit 52 = 32 + 4 + 16).
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        MaskedAmountText(
                            text = formatMoney(currentAmountMinor, currency = currency),
                            masked = masked,
                            style = FinanceTypography.numberXXL_strong,
                            color = FinanceTheme.colors.textDefault
                        )
                        MaskedAmountText(
                            text = stringResource(
                                R.string.of_target,
                                formatMoney(goal.targetAmountMinor, currency = currency)
                            ),
                            masked = masked,
                            style = FinanceTypography.caption,
                            color = FinanceTheme.colors.textMuted
                        )
                    }
                    TextButton(
                        onClick = {
                            navController.navigate(Screen.GoalTransactions(goal.id).route) {
                                launchSingleTop = true
                            }
                        },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.height(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.goal_detail_more),
                            style = FinanceTypography.caption_strong,
                            color = FinanceTheme.colors.textDefault
                        )
                    }
                }
            }

            // Figma `7302:57049`: калькулятор и быстрые взносы — одна группа с зазором 8 dp.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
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
                                variant = ButtonVariant.SECONDARY,
                                shape = RoundedCornerShape(Radius.lg)
                            ) {
                                MaskedAmountText(
                                    text = stringResource(
                                        R.string.goal_quick_amount,
                                        formatMoney(amount, currency = currency)
                                    ),
                                    masked = masked,
                                    style = FinanceTypography.h6,
                                    color = FinanceTheme.colors.textDefault
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
