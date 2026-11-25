package com.example.marle.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.marle.core.ui.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MarleNavGraphTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var navController: TestNavHostController? = null
    private var graphReady by mutableStateOf(false)

    /**
     * Собирает граф теми же регистрационными вызовами, что и `MarleNavGraph`:
     * табы — прямыми `composable`, второстепенные маршруты — через общий
     * `marleScreens`. Содержимое экранов заменено на no-op: проверяется
     * контракт навигации, а не рендер.
     */
    private fun buildGraph(): TestNavHostController {
        var controller: TestNavHostController? = null
        composeRule.setContent {
            val localController = TestNavHostController(LocalContext.current).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            controller = localController
            NavHost(
                navController = localController,
                startDestination = MARLE_START_ROUTE
            ) {
                composable(Screen.Overview.route) {}
                marleScreens { _, _ -> }
            }
            graphReady = true
        }
        composeRule.waitUntil { graphReady }
        return requireNotNull(controller)
    }

    private fun navigateAndWait(route: String) {
        val controller = requireNotNull(navController)
        composeRule.runOnUiThread { controller.navigate(route) }
        composeRule.waitForIdle()
    }

    @Test
    fun screenRoutes_haveExpectedStart() {
        assertEquals("overview", Screen.Overview.route)
        assertEquals("add_transaction", Screen.AddTransaction.route)
        assertEquals("settings", Screen.Settings.route)
        assertEquals("overview_beta", Screen.OverviewBeta.route)
        assertEquals("cashback", Screen.Cashback.route)
        assertEquals("tasks", Screen.Tasks.route)
    }

    @Test
    fun screenRoutePatterns_forArgs() {
        assertEquals("edit_transaction/{id}", Screen.EditTransaction.routePattern)
        assertEquals("edit_goal/{id}", Screen.EditGoal.routePattern)
        assertEquals("category_transactions/{name}/{year}/{month}", Screen.CategoryTransactions.routePattern)
    }

    @Test
    fun graph_registers_everySecondaryDestination() {
        navController = buildGraph()

        MarleDestination.entries.forEach { destination ->
            assertNotNull(
                "Маршрут ${destination.name} (${destination.route}) не зарегистрирован в графе",
                navController?.graph?.findNode(destination.route)
            )
        }
    }

    @Test
    fun graph_startsOnOverview() {
        navController = buildGraph()

        assertEquals(Screen.Overview.route, navController?.currentDestination?.route)
    }

    @Test
    fun navigating_forward_changesCurrentDestination() {
        navController = buildGraph()

        navigateAndWait(Screen.Backup.route)

        assertEquals(Screen.Backup.route, navController?.currentDestination?.route)
    }

    @Test
    fun backStack_pop_returnsToStartDestination() {
        navController = buildGraph()

        navigateAndWait(Screen.Backup.route)
        composeRule.runOnUiThread { navController?.popBackStack() }
        composeRule.waitForIdle()

        assertEquals(Screen.Overview.route, navController?.currentDestination?.route)
    }

    @Test
    fun longArgument_isParsedFromRoute() {
        navController = buildGraph()

        navigateAndWait(Screen.EditTransaction(42L).route)

        assertEquals(Screen.EditTransaction.routePattern, navController?.currentDestination?.route)
        assertEquals(42L, navController?.currentBackStackEntry?.arguments?.getLong("id"))
    }

    @Test
    fun goalTransactions_parseGoalIdArgument() {
        navController = buildGraph()

        navigateAndWait(Screen.GoalTransactions(7L).route)

        assertEquals(Screen.GoalTransactions.routePattern, navController?.currentDestination?.route)
        assertEquals(7L, navController?.currentBackStackEntry?.arguments?.getLong("goalId"))
    }

    @Test
    fun categoryTransactions_parseAllArguments() {
        navController = buildGraph()

        navigateAndWait(Screen.CategoryTransactions("food", 2026, 3).route)

        assertEquals(Screen.CategoryTransactions.routePattern, navController?.currentDestination?.route)
        val arguments = navController?.currentBackStackEntry?.arguments
        assertEquals("food", arguments?.getString("name"))
        assertEquals(2026, arguments?.getInt("year"))
        assertEquals(3, arguments?.getInt("month"))
    }
}
