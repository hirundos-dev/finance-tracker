package com.example.marle.navigation

import org.junit.Assert.assertEquals
import org.junit.Test
import com.example.marle.core.ui.navigation.Screen

class MarleNavGraphTest {
    @Test
    fun screenRoutes_haveExpectedStart() {
        assertEquals("overview", Screen.Overview.route)
        assertEquals("add_transaction", Screen.AddTransaction.route)
        assertEquals("settings", Screen.Settings.route)
        assertEquals("overview_beta", Screen.OverviewBeta.route)
        assertEquals("cashback", Screen.Cashback.route)
    }

    @Test
    fun screenRoutePatterns_forArgs() {
        assertEquals("edit_transaction/{id}", Screen.EditTransaction.routePattern)
        assertEquals("edit_goal/{id}", Screen.EditGoal.routePattern)
        assertEquals("category_transactions/{name}/{year}/{month}", Screen.CategoryTransactions.routePattern)
    }
}
