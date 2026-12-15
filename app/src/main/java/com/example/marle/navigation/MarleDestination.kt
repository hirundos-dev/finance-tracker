package com.example.marle.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.navigation.screen

/**
 * Стартовый маршрут графа. Живёт рядом с реестром, чтобы `MarleNavGraph`
 * и тест навигации не расходились в том, с какого экрана стартует приложение.
 */
internal val MARLE_START_ROUTE = Screen.Overview.route

/**
 * Контракт второстепенных маршрутов (не табов): route + аргументы.
 *
 * Единственный источник регистрации: `marleScreens` обходит `entries`, поэтому
 * маршрут нельзя зарегистрировать в обход реестра, а аргументы невозможно
 * рассинхронизировать между экраном и навигацией. Добавление записи без ветки
 * в `MarleNavGraph`/`when` не скомпилируется (исчерпывающий `when`).
 */
internal enum class MarleDestination(
    val route: String,
    val arguments: List<NamedNavArgument> = emptyList()
) {
    ADD_TRANSACTION(Screen.AddTransaction.route),
    BACKUP(Screen.Backup.route),
    ABOUT(Screen.About.route),
    THEME(Screen.Theme.route),
    LANGUAGE(Screen.Language.route),
    CURRENCY(Screen.Currency.route),
    REMINDERS(Screen.Reminders.route),
    TASKS(Screen.Tasks.route),
    ADD_TASK(Screen.AddTask.route),
    CAR(Screen.Car.route),
    CAR_SPEC(Screen.CarSpec.route),
    ADD_CAR_RECORD(Screen.AddCarRecord.routePattern, longArgument("carId")),
    EDIT_TASK(Screen.EditTask.routePattern, longArgument("id")),
    OVERVIEW_BETA(Screen.OverviewBeta.route),
    CASHBACK(Screen.Cashback.route),
    ADD_CASHBACK(Screen.AddCashback.route),
    CASHBACK_CATEGORIES(Screen.CashbackCategories.route),
    ADD_CASHBACK_CATEGORY(Screen.AddCashbackCategory.route),
    EDIT_CASHBACK_CATEGORY(Screen.EditCashbackCategory.routePattern, longArgument("id")),
    VISUAL_PICKER(Screen.VisualPicker.route),
    CATEGORY_TRANSACTIONS(
        route = Screen.CategoryTransactions.routePattern,
        arguments = listOf(
            navArgument("name") { type = NavType.StringType },
            navArgument("year") { type = NavType.IntType },
            navArgument("month") { type = NavType.IntType }
        )
    ),
    EDIT_TRANSACTION(Screen.EditTransaction.routePattern, longArgument("id")),
    EDIT_CATEGORY(Screen.EditCategory.routePattern, longArgument("id")),
    ADD_CATEGORY(Screen.AddCategory.route),
    ADD_GOAL(Screen.AddGoal.route),
    MERCHANTS(Screen.Merchants.route),
    ADD_MERCHANT(Screen.AddMerchant.route),
    EDIT_MERCHANT(Screen.EditMerchant.routePattern, longArgument("id")),
    EDIT_GOAL(Screen.EditGoal.routePattern, longArgument("id")),
    GOAL_TRANSACTIONS(Screen.GoalTransactions.routePattern, longArgument("goalId")),
    GOAL_DETAIL(Screen.GoalDetail.routePattern, longArgument("goalId"))
}

private fun longArgument(name: String): List<NamedNavArgument> =
    listOf(navArgument(name) { type = NavType.LongType })

/**
 * Регистрирует все второстепенные маршруты со стандартными переходами.
 * Содержимое экранов передаётся снаружи: продовый `MarleNavGraph` рисует
 * экраны, тест навигации подставляет no-op и проверяет только контракт графа.
 */
internal fun NavGraphBuilder.marleScreens(
    content: @Composable (MarleDestination, NavBackStackEntry) -> Unit
) {
    MarleDestination.entries.forEach { destination ->
        screen(destination.route, destination.arguments) { backStackEntry ->
            content(destination, backStackEntry)
        }
    }
}
