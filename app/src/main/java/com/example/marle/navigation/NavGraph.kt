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
import com.example.marle.feature.goals.GoalDetailScreen
import com.example.marle.feature.goals.GoalTransactionsScreen
import com.example.marle.feature.goals.GoalsScreen

import com.example.marle.feature.car.CarRecordScreen
import com.example.marle.feature.car.CarScreen
import com.example.marle.feature.car.CarSpecScreen

import com.example.marle.feature.cashback.AddCashbackScreen
import com.example.marle.feature.cashback.CashbackScreen
import com.example.marle.feature.cashback.CashbackCategoriesScreen
import com.example.marle.feature.cashback.CashbackCategoryFormScreen

import com.example.marle.feature.overview.Dashboard
import com.example.marle.feature.overview.OverviewScreen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import java.time.LocalDate
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.presentation.MerchantViewModel
import com.example.marle.core.presentation.TasksViewModel
import com.example.marle.feature.settings.LanguageViewModel
import com.example.marle.feature.settings.LanguageScreen
import com.example.marle.feature.settings.ThemeScreen
import com.example.marle.feature.settings.SettingsScreen
import com.example.marle.feature.settings.MerchantsScreen
import com.example.marle.feature.settings.MerchantFormScreen
import com.example.marle.feature.reminders.RemindersViewModel
import com.example.marle.feature.reminders.RemindersScreen
import com.example.marle.feature.settings.SettingsViewModel
import com.example.marle.feature.settings.CurrencyScreen
import com.example.marle.feature.settings.AboutScreen
import com.example.marle.feature.settings.ThemeViewModel
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.VISUAL_SELECTION_KEY
import com.example.marle.core.ui.VisualSelection
import com.example.marle.core.ui.components.VisualPickerScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.feature.backup.BackupViewModel
import com.example.marle.feature.backup.BackupScreen
import com.example.marle.feature.tasks.TaskFormScreen
import com.example.marle.feature.tasks.TasksScreen

@Composable
fun MarleNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel,
    settingsViewModel: SettingsViewModel,
    cashbackViewModel: CashbackViewModel,
    merchantViewModel: MerchantViewModel,
    tasksViewModel: TasksViewModel
) {
    NavHost(
        navController = navController,
        startDestination = MARLE_START_ROUTE,
        modifier = modifier
    ) {
        // Табы нижней панели — дефолтные переходы NavHost, без slide-анимаций.
        composable(Screen.Overview.route) {
            val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
            val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
            OverviewScreen(
                viewModel = viewModel,
                goalsViewModel = goalsViewModel,
                cashbackViewModel = cashbackViewModel,
                tasksViewModel = tasksViewModel,
                navController = navController,
                masked = privacyHideEnabled && privacyHidden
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
            val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
            val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
            GoalsScreen(
                goalsViewModel = goalsViewModel,
                navController = navController,
                privacyHideEnabled = privacyHideEnabled,
                privacyHidden = privacyHidden
            )
        }

        composable(Screen.Categories.route) {
            CategoriesScreen(
                navController = navController,
                viewModel = categoriesViewModel
            )
        }

        composable(Screen.Settings.route) {
            val cashbackCategoriesCount by settingsViewModel.cashbackCategoriesCount
                .collectAsStateWithLifecycle()
            SettingsScreen(
                navController = navController,
                settingsViewModel = settingsViewModel,
                cashbackCategoriesCount = cashbackCategoriesCount
            )
        }

        // Остальные маршруты — реестр `MarleDestination` + стандартный slide-переход
        // через `screen` (core/ui/navigation/ScreenTransitions.kt). Регистрация
        // обходит `entries`, поэтому новый маршрут нельзя забыть добавить в граф.
        marleScreens { destination, backStackEntry ->
            when (destination) {
                MarleDestination.ADD_TRANSACTION -> AddTransaction(
                    financeViewModel = viewModel,
                    categoriesViewModel = categoriesViewModel,
                    onAddCategory = { navController.navigate(Screen.AddCategory.route) },
                    onSaved = { navController.popBackStack() }
                )

                MarleDestination.BACKUP -> BackupScreen(
                    navController = navController,
                    backupViewModel = backupViewModel
                )

                MarleDestination.TASKS -> TasksScreen(
                    tasksViewModel = tasksViewModel,
                    navController = navController
                )

                MarleDestination.CAR -> CarScreen(navController = navController)

                MarleDestination.CAR_SPEC -> CarSpecScreen(navController = navController)

                MarleDestination.ADD_CAR_RECORD -> {
                    val carId = backStackEntry.arguments?.getLong("carId") ?: return@marleScreens
                    CarRecordScreen(carId = carId, navController = navController)
                }

                MarleDestination.ADD_TASK -> TaskFormScreen(
                    taskId = null,
                    tasksViewModel = tasksViewModel,
                    navController = navController
                )

                MarleDestination.EDIT_TASK -> {
                    val id = backStackEntry.arguments?.getLong("id") ?: return@marleScreens
                    TaskFormScreen(
                        taskId = id,
                        tasksViewModel = tasksViewModel,
                        navController = navController
                    )
                }

                MarleDestination.ABOUT -> AboutScreen(navController = navController)

                MarleDestination.THEME -> {
                    val themeViewModel: ThemeViewModel = hiltViewModel()
                    ThemeScreen(
                        themeViewModel = themeViewModel,
                        navController = navController
                    )
                }

                MarleDestination.LANGUAGE -> {
                    val languageViewModel: LanguageViewModel = hiltViewModel()
                    LanguageScreen(
                        languageViewModel = languageViewModel,
                        navController = navController
                    )
                }

                MarleDestination.CURRENCY -> CurrencyScreen(
                    settingsViewModel = settingsViewModel,
                    navController = navController
                )

                MarleDestination.REMINDERS -> {
                    val remindersViewModel: RemindersViewModel = hiltViewModel()
                    RemindersScreen(
                        remindersViewModel = remindersViewModel,
                        navController = navController
                    )
                }

                MarleDestination.OVERVIEW_BETA -> {
                    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
                    val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
                    Dashboard(
                        viewModel = viewModel,
                        navController = navController,
                        privacyHideEnabled = privacyHideEnabled,
                        privacyHidden = privacyHidden
                    )
                }

                MarleDestination.CASHBACK -> CashbackScreen(
                    navController = navController,
                    viewModel = cashbackViewModel
                )

                MarleDestination.ADD_CASHBACK -> AddCashbackScreen(
                    navController = navController,
                    viewModel = cashbackViewModel
                )

                MarleDestination.CASHBACK_CATEGORIES -> CashbackCategoriesScreen(
                    navController = navController,
                    viewModel = cashbackViewModel
                )

                MarleDestination.ADD_CASHBACK_CATEGORY -> CashbackCategoryFormScreen(
                    categoryId = null,
                    viewModel = cashbackViewModel,
                    navController = navController
                )

                MarleDestination.EDIT_CASHBACK_CATEGORY -> {
                    val id = backStackEntry.arguments?.getLong("id") ?: return@marleScreens
                    CashbackCategoryFormScreen(
                        categoryId = id,
                        viewModel = cashbackViewModel,
                        navController = navController
                    )
                }

                MarleDestination.CATEGORY_TRANSACTIONS -> {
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

                MarleDestination.EDIT_TRANSACTION -> {
                    val id = backStackEntry.arguments?.getLong("id") ?: return@marleScreens
                    EditTransactionScreen(
                        transactionId = id,
                        viewModel = viewModel,
                        categoriesViewModel = categoriesViewModel,
                        navController = navController
                    )
                }

                MarleDestination.EDIT_CATEGORY -> {
                    val id = backStackEntry.arguments?.getLong("id") ?: return@marleScreens
                    EditCategoryScreen(
                        categoryId = id,
                        categoriesViewModel = categoriesViewModel,
                        navController = navController
                    )
                }

                MarleDestination.VISUAL_PICKER -> {
                    val initial = navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.get<VisualSelection>(VISUAL_SELECTION_KEY)
                        ?: VisualSelection()
                    VisualPickerScreen(
                        initial = initial,
                        onBack = { navController.popBackStack() },
                        onDone = { selection ->
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set(VISUAL_SELECTION_KEY, selection)
                            navController.popBackStack()
                        }
                    )
                }

                MarleDestination.ADD_CATEGORY -> AddCategoryScreen(
                    categoriesViewModel = categoriesViewModel,
                    navController = navController
                )

                MarleDestination.MERCHANTS -> MerchantsScreen(
                    merchantViewModel = merchantViewModel,
                    navController = navController
                )

                MarleDestination.ADD_MERCHANT -> MerchantFormScreen(
                    merchantId = null,
                    merchantViewModel = merchantViewModel,
                    navController = navController
                )

                MarleDestination.EDIT_MERCHANT -> {
                    val id = backStackEntry.arguments?.getLong("id") ?: return@marleScreens
                    MerchantFormScreen(
                        merchantId = id,
                        merchantViewModel = merchantViewModel,
                        navController = navController
                    )
                }

                MarleDestination.ADD_GOAL -> AddGoalScreen(
                    goalsViewModel = goalsViewModel,
                    navController = navController
                )

                MarleDestination.EDIT_GOAL -> {
                    val id = backStackEntry.arguments?.getLong("id") ?: return@marleScreens
                    EditGoalScreen(
                        goalId = id,
                        goalsViewModel = goalsViewModel,
                        navController = navController
                    )
                }

                MarleDestination.GOAL_TRANSACTIONS -> {
                    val goalId = backStackEntry.arguments?.getLong("goalId") ?: return@marleScreens
                    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
                    val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
                    GoalTransactionsScreen(
                        goalId = goalId,
                        goalsViewModel = goalsViewModel,
                        financeViewModel = viewModel,
                        categoriesViewModel = categoriesViewModel,
                        navController = navController,
                        privacyHideEnabled = privacyHideEnabled,
                        privacyHidden = privacyHidden
                    )
                }

                MarleDestination.GOAL_DETAIL -> {
                    val goalId = backStackEntry.arguments?.getLong("goalId") ?: return@marleScreens
                    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
                    val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
                    GoalDetailScreen(
                        goalId = goalId,
                        goalsViewModel = goalsViewModel,
                        navController = navController,
                        privacyHideEnabled = privacyHideEnabled,
                        privacyHidden = privacyHidden
                    )
                }
            }
        }
    }
}
