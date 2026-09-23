package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.components.AppIcon24
import com.example.financetrackercompose.ui.components.Button
import com.example.financetrackercompose.ui.components.ButtonBar
import com.example.financetrackercompose.ui.components.ButtonSize
import com.example.financetrackercompose.ui.components.ButtonVariant
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.EmptyState
import com.example.financetrackercompose.ui.components.LoadingBlock
import com.example.financetrackercompose.ui.components.PullToRefresh
import com.example.financetrackercompose.ui.components.GoalProgressCell
import com.example.financetrackercompose.ui.components.SwipeButtonLayoutBase
import com.example.financetrackercompose.ui.components.rememberSwipeState
import com.example.financetrackercompose.data.Goal
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIconsByName
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.elevationShadow
import com.example.financetrackercompose.viewmodels.GoalWithProgress
import com.example.financetrackercompose.viewmodels.GoalsViewModel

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

    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.goals_title)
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
                    painter = painterResource(R.drawable.empty_state),
                    title = stringResource(R.string.goals_empty_title),
                    description = stringResource(R.string.goals_empty_description),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
                val swipeState = rememberSwipeState()
                PullToRefresh(
                    modifier = Modifier.weight(1f),
                    isRefreshing = isRefreshing,
                    onRefresh = { scope.launch { isRefreshing = true; delay(600); isRefreshing = false } }
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(goals, key = { it.goal.id }) { goalWithProgress ->
                            val goalIcon = availableIconsByName[goalWithProgress.goal.iconName]
                            Card(
                                onClick = { navController.navigate(Screen.GoalTransactions(goalWithProgress.goal.id).route) { launchSingleTop = true } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
                            ) {
                                SwipeButtonLayoutBase(
                                    swipeKey = goalWithProgress.goal.id,
                                    swipeState = swipeState,
                                    onEdit = { navController.navigate(Screen.EditGoal(goalWithProgress.goal.id).route) },
                                    onDelete = { onDeleteGoal(goalWithProgress.goal) }
                                ) {
                                    GoalProgressCell(
                                        name = goalWithProgress.goal.name,
                                        keyword = goalWithProgress.goal.keyword,
                                        currentAmount = goalWithProgress.currentAmount,
                                        targetAmount = goalWithProgress.goal.targetAmount,
                                        icon = goalIcon?.icon ?: Icons.Default.AccountBalance,
                                        iconBackgroundColor = availableColors.getOrNull(goalWithProgress.goal.colorIndex) ?: availableColors[0]
                                    )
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
                        icon = { AppIcon24(Icons.Default.Add, contentDescription = stringResource(R.string.add)) }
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
    FinanceTrackerTheme {
        val navController = rememberNavController()
        GoalsScreenContent(
            navController = navController,
            goalsWithProgress = listOf(
                GoalWithProgress(
                    goal = Goal(
                        id = 1,
                        name = "РћС‚РїСѓСЃРє",
                        keyword = "РѕС‚РїСѓСЃРє",
                        targetAmount = 200_000.0,
                        iconName = "",
                        colorIndex = 0
                    ),
                    currentAmount = 85_000.0
                ),
                GoalWithProgress(
                    goal = Goal(
                        id = 2,
                        name = "РќРѕРІС‹Р№ РЅРѕСѓС‚Р±СѓРє",
                        keyword = "РЅРѕСѓС‚Р±СѓРє",
                        targetAmount = 120_000.0
                    ),
                    currentAmount = 0.0
                )
            ),
            onDeleteGoal = {}
        )
    }
}
