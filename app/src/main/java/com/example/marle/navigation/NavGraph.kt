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
import com.example.marle.core.ui.navigation.screen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.feature.backup.BackupViewModel
import com.example.marle.feature.backup.BackupScreen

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
        // Табы нижней панели — дефолтные переходы NavHost, без slide-анимаций.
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

        // Остальные маршруты — стандартный slide-переход через хелпер `screen`
        // (core/ui/navigation/ScreenTransitions.kt): повторов transition-блока больше нет.
        screen(Screen.AddTransaction.route) {
            AddTransaction(
                financeViewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                onSaved = { navController.popBackStack() }
            )
        }

        screen(Screen.Backup.route) {
            BackupScreen(
                navController = navController,
                backupViewModel = backupViewModel
            )
        }

        screen(Screen.About.route) {
            AboutScreen(navController = navController)
        }

        screen(Screen.Theme.route) {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            ThemeScreen(
                themeViewModel = themeViewModel,
                navController = navController
            )
        }

        screen(Screen.Language.route) {
            val languageViewModel: LanguageViewModel = hiltViewModel()
            LanguageScreen(
                languageViewModel = languageViewModel,
                navController = navController
            )
        }

        screen(Screen.Currency.route) {
            CurrencyScreen(
                settingsViewModel = settingsViewModel,
                navController = navController
            )
        }

        screen(Screen.Reminders.route) {
            val remindersViewModel: RemindersViewModel = hiltViewModel()
            RemindersScreen(
                remindersViewModel = remindersViewModel,
                navController = navController
            )
        }

        screen(Screen.OverviewBeta.route) {
            val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
            val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
            OverviewBetaScreen(
                navController = navController,
                viewModel = viewModel,
                cashbackViewModel = cashbackViewModel,
                masked = privacyHideEnabled && privacyHidden
            )
        }

        screen(Screen.Cashback.route) {
            CashbackScreen(
                navController = navController,
                viewModel = cashbackViewModel
            )
        }

        screen(Screen.AddCashback.route) {
            AddCashbackScreen(
                navController = navController,
                viewModel = cashbackViewModel
            )
        }

        screen(
            route = Screen.CategoryTransactions.routePattern,
            arguments = listOf(
                navArgument("name") { type = NavType.StringType },
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType }
            )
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

        screen(
            route = Screen.EditTransaction.routePattern,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@screen
            EditTransactionScreen(
                transactionId = id,
                viewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                navController = navController
            )
        }

        screen(
            route = Screen.EditCategory.routePattern,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@screen
            EditCategoryScreen(
                categoryId = id,
                categoriesViewModel = categoriesViewModel,
                navController = navController
            )
        }

        screen(Screen.AddCategory.route) {
            AddCategoryScreen(
                categoriesViewModel = categoriesViewModel,
                navController = navController
            )
        }

        screen(Screen.AddGoal.route) {
            AddGoalScreen(
                goalsViewModel = goalsViewModel,
                navController = navController
            )
        }

        screen(
            route = Screen.EditGoal.routePattern,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@screen
            EditGoalScreen(
                goalId = id,
                goalsViewModel = goalsViewModel,
                navController = navController
            )
        }

        screen(
            route = Screen.GoalTransactions.routePattern,
            arguments = listOf(navArgument("goalId") { type = NavType.LongType })
        ) { backStackEntry ->
            val goalId = backStackEntry.arguments?.getLong("goalId") ?: return@screen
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
