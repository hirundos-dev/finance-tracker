package com.example.financetrackercompose.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.time.LocalDate
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.financetrackercompose.screens.*
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.viewmodels.BackupViewModel
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.GoalsViewModel
import com.example.financetrackercompose.viewmodels.LanguageViewModel
import com.example.financetrackercompose.viewmodels.RemindersViewModel
import com.example.financetrackercompose.viewmodels.SettingsViewModel
import com.example.financetrackercompose.viewmodels.ThemeViewModel

private val forwardTransition: AnimatedContentTransitionScope<*>.() -> androidx.compose.animation.EnterTransition = {
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300)) + fadeIn(tween(300))
}

private val backwardTransition: AnimatedContentTransitionScope<*>.() -> androidx.compose.animation.ExitTransition = {
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300)) + fadeOut(tween(300))
}

private val popForwardTransition: AnimatedContentTransitionScope<*>.() -> androidx.compose.animation.ExitTransition = {
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300)) + fadeOut(tween(300))
}

private val popBackwardTransition: AnimatedContentTransitionScope<*>.() -> androidx.compose.animation.EnterTransition = {
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300)) + fadeIn(tween(300))
}

@Composable
fun FinanceTrackerNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel,
    settingsViewModel: SettingsViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Overview.route,
        modifier = modifier
    ) {
        composable(Screen.Overview.route) {
            Dashboard(
                viewModel = viewModel,
                settingsViewModel = settingsViewModel,
                navController = navController
            )
        }

        composable(Screen.History.route) {
            HistoryScreen(
                viewModel = viewModel,
                navController = navController,
                categoriesViewModel = categoriesViewModel,
                settingsViewModel = settingsViewModel
            )
        }

        composable(Screen.Goals.route) {
            GoalsScreen(
                goalsViewModel = goalsViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.AddTransaction.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            AddTransaction(
                financeViewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                onSaved = { navController.popBackStack() }
            )
        }

        composable(Screen.Search.route) {
            SearchScreen(
                navController = navController,
                viewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                settingsViewModel = settingsViewModel
            )
        }

        composable(Screen.Categories.route) {
            CategoriesScreen(
                navController = navController,
                viewModel = categoriesViewModel
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                navController = navController,
                settingsViewModel = settingsViewModel
            )
        }

        composable(
            route = Screen.Backup.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            BackupScreen(
                navController = navController,
                backupViewModel = backupViewModel
            )
        }

        composable(
            route = Screen.About.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            AboutScreen(navController = navController)
        }

        composable(
            route = Screen.Theme.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            ThemeScreen(
                themeViewModel = themeViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.Language.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            val languageViewModel: LanguageViewModel = hiltViewModel()
            LanguageScreen(
                languageViewModel = languageViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.Reminders.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            val remindersViewModel: RemindersViewModel = hiltViewModel()
            RemindersScreen(
                remindersViewModel = remindersViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.CategoryTransactions.routePattern,
            arguments = listOf(
                navArgument("name") { type = NavType.StringType },
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType }
            ),
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) { backStackEntry ->
            val name = backStackEntry.arguments?.getString("name") ?: ""
            val year = backStackEntry.arguments?.getInt("year") ?: LocalDate.now().year
            val month = backStackEntry.arguments?.getInt("month") ?: 1
            CategoryTransactionsScreen(
                categoryName = name,
                year = year,
                month = month,
                viewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                navController = navController,
                settingsViewModel = settingsViewModel
            )
        }

        composable(
            route = Screen.EditTransaction.routePattern,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@composable
            EditTransactionScreen(
                transactionId = id,
                viewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.EditCategory.routePattern,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@composable
            EditCategoryScreen(
                categoryId = id,
                categoriesViewModel = categoriesViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.AddCategory.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            AddCategoryScreen(
                categoriesViewModel = categoriesViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.AddGoal.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            AddGoalScreen(
                goalsViewModel = goalsViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.EditGoal.routePattern,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@composable
            EditGoalScreen(
                goalId = id,
                goalsViewModel = goalsViewModel,
                navController = navController
            )
        }

        composable(
            route = Screen.GoalTransactions.routePattern,
            arguments = listOf(navArgument("goalId") { type = NavType.LongType }),
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) { backStackEntry ->
            val goalId = backStackEntry.arguments?.getLong("goalId") ?: return@composable
            GoalTransactionsScreen(
                goalId = goalId,
                goalsViewModel = goalsViewModel,
                financeViewModel = viewModel,
                navController = navController,
                settingsViewModel = settingsViewModel
            )
        }
    }
}