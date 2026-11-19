package com.example.marle.feature.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.common.isGoalAlmostReached
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.LoadingBlock
import com.example.marle.core.ui.components.GoalProgressCell
import com.example.marle.core.ui.components.SwipeButtonLayoutBase
import com.example.marle.core.ui.components.rememberSwipeState
import com.example.marle.data.Goal
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.designsystem.theme.ElevationLevel
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.elevationShadow
import com.example.marle.core.presentation.GoalWithProgress
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.ui.R as CoreUiR
import com.example.marle.core.ui.components.SwipeState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    goalsViewModel: GoalsViewModel,
    navController: NavController
) {
    val goalsWithProgress by goalsViewModel.goalsWithProgress.collectAsStateWithLifecycle()
    GoalsScreenContent(
        navController = navController,
        goalsWithProgress = goalsWithProgress,
        onDeleteGoal = goalsViewModel::deleteGoal
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalsScreenContent(
    navController: NavController,
    goalsWithProgress: List<GoalWithProgress>?,
    onDeleteGoal: (Goal) -> Unit
) {

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(CoreUiR.string.goals_title),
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
            val goals = goalsWithProgress
            if (goals == null) {
                LoadingBlock(modifier = Modifier.weight(1f).fillMaxWidth())
            } else if (goals.isEmpty()) {
                EmptyState(
                    painter = painterResource(CoreUiR.drawable.empty_state),
                    title = stringResource(R.string.goals_empty_title),
                    description = stringResource(R.string.goals_empty_description),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
                val swipeState = rememberSwipeState()
                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(goals, key = { it.goal.id }) { goalWithProgress ->
                            val almostReached = isGoalAlmostReached(
                                goalWithProgress.currentAmountMinor,
                                goalWithProgress.goal.targetAmountMinor
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (almostReached) 146.dp else 102.dp)
                            ) {
                                if (almostReached) {
                                    val bannerShape = RoundedCornerShape(
                                        topStart = 0.dp,
                                        topEnd = 0.dp,
                                        bottomStart = 24.dp,
                                        bottomEnd = 24.dp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(68.dp)
                                            .elevationShadow(ElevationLevel.SMALL, bannerShape)
                                            .background(FinanceTheme.colors.warningMuted, bannerShape)
                                    ) {
                                        Column {
                                            Spacer(Modifier.height(20.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .padding(horizontal = Spacing.md),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Info,
                                                    contentDescription = null,
                                                    tint = FinanceTheme.colors.warningHard,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(Modifier.width(Spacing.sm))
                                                Text(
                                                    text = stringResource(CoreUiR.string.goal_almost_reached),
                                                    style = FinanceTypography.body1,
                                                    color = FinanceTheme.colors.textDefault
                                                )
                                            }
                                        }
                                    }
                                }
                                Card(
                                    onClick = { navController.navigate(Screen.GoalTransactions(goalWithProgress.goal.id).route) { launchSingleTop = true } },
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(102.dp)
                                        .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                                ) {
                                    SwipeButtonLayoutBase(
                                        swipeKey = goalWithProgress.goal.id,
                                        swipeState = swipeState,
                                        onEdit = { navController.navigate(Screen.EditGoal(goalWithProgress.goal.id).route) },
                                        onDelete = { onDeleteGoal(goalWithProgress.goal) },
                                        containerColor = FinanceTheme.colors.backgroundElevated01
                                    ) {
                                        GoalProgressCell(
                                            name = goalWithProgress.goal.name,
                                            currentAmountMinor = goalWithProgress.currentAmountMinor,
                                            targetAmountMinor = goalWithProgress.goal.targetAmountMinor,
                                            monthContributionMinor = goalWithProgress.monthContributionMinor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ButtonBar(
                primaryButton = {
                    Button(
                        onClick = { navController.navigate(Screen.AddGoal.route) { launchSingleTop = true } },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        icon = { AppIcon24(Icons.Rounded.Add, contentDescription = stringResource(CoreUiR.string.add)) }
                    ) { Text(stringResource(R.string.goal_add_button)) }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun GoalsScreenPreview() {
    MarleTheme {
        val navController = rememberNavController()
        GoalsScreenContent(
            navController = navController,
            goalsWithProgress = listOf(
                GoalWithProgress(
                    goal = Goal(
                        id = 1,
                        name = "Отпуск",
                        keyword = "отпуск",
                        targetAmountMinor = 20_000_000L,
                        iconName = "",
                        colorIndex = 0
                    ),
                    currentAmountMinor = 8_500_000L
                ),
                GoalWithProgress(
                    goal = Goal(
                        id = 2,
                        name = "Новый ноутбук",
                        keyword = "ноутбук",
                        targetAmountMinor = 12_000_000L
                    ),
                    currentAmountMinor = 0L
                )
            ),
            onDeleteGoal = {}
        )
    }
}
