package com.example.marle.navigation

import com.example.marle.feature.categories.AddCategoryScreen
import com.example.marle.feature.categories.EditCategoryScreen
import com.example.marle.feature.categories.CategoriesScreen
import com.example.marle.feature.categories.CategoryTransactionsScreen

import com.example.marle.feature.transactions.AddTransaction
import com.example.marle.feature.transactions.EditTransactionScreen
import com.example.marle.feature.transactions.HistoryScreen

import com.example.marle.feature.goals.AddGoalScreen
import com.example.marle.feature.goals.EditGoalScreen
import com.example.marle.feature.goals.GoalTransactionsScreen
import com.example.marle.feature.goals.GoalsScreen

import com.example.marle.feature.cashback.AddCashbackScreen
import com.example.marle.feature.cashback.CashbackScreen

import com.example.marle.feature.overview.Dashboard
import com.example.marle.feature.overview.OverviewBetaScreen

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import java.time.LocalDate
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.feature.backup.BackupViewModel
import com.example.marle.feature.backup.BackupScreen
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.feature.settings.LanguageViewModel
import com.example.marle.feature.settings.LanguageScreen
import com.example.marle.feature.settings.ThemeScreen
import com.example.marle.feature.settings.SettingsScreen
import com.example.marle.feature.reminders.RemindersViewModel
import com.example.marle.feature.reminders.RemindersScreen
import com.example.marle.feature.settings.SettingsViewModel
import com.example.marle.feature.settings.CurrencyScreen
import com.example.marle.feature.settings.AboutScreen
import com.example.marle.feature.settings.ThemeViewModel
import com.example.marle.core.ui.navigation.Screen
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
fun MarleNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel,
    settingsViewModel: SettingsViewModel,
    cashbackViewModel: CashbackViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Overview.route,
        modifier = modifier
    ) {
        composable(Screen.Overview.route) {
            val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
            val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
            Dashboard(
                viewModel = viewModel,
                navController = navController,
                privacyHideEnabled = privacyHideEnabled,
                privacyHidden = privacyHidden
            )
        }

        composable(Screen.History.route) {
            val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
            val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
            HistoryScreen(
                viewModel = viewModel,
                navController = navController,
                categoriesViewModel = categoriesViewModel,
                privacyHideEnabled = privacyHideEnabled,
                privacyHidden = privacyHidden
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
            route = Screen.Currency.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            CurrencyScreen(
                settingsViewModel = settingsViewModel,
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
            route = Screen.OverviewBeta.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
            val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
            OverviewBetaScreen(
                navController = navController,
                viewModel = viewModel,
                cashbackViewModel = cashbackViewModel,
                masked = privacyHideEnabled && privacyHidden
            )
        }

        composable(
            route = Screen.Cashback.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            CashbackScreen(
                navController = navController,
                viewModel = cashbackViewModel
            )
        }

        composable(
            route = Screen.AddCashback.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            AddCashbackScreen(
                navController = navController,
                viewModel = cashbackViewModel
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
            val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
            val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
            CategoryTransactionsScreen(
                categoryName = name,
                year = year,
                month = month,
                viewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                navController = navController,
                privacyHideEnabled = privacyHideEnabled,
                privacyHidden = privacyHidden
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
            val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
            val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
            GoalTransactionsScreen(
                goalId = goalId,
                goalsViewModel = goalsViewModel,
                financeViewModel = viewModel,
                navController = navController,
                privacyHideEnabled = privacyHideEnabled,
                privacyHidden = privacyHidden
            )
        }
    }
}