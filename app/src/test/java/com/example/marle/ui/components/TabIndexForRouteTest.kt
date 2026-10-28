package com.example.marle.ui.components

import com.example.marle.core.ui.navigation.Screen
import io.kotest.matchers.shouldBe
import org.junit.Test
import com.example.marle.core.ui.components.tabIndexForRoute

class TabIndexForRouteTest {

    private val tabs = listOf(Screen.Overview, Screen.History, Screen.Goals, Screen.Settings)

    @Test
    fun `exact route match returns its index`() {
        tabIndexForRoute("overview", tabs) shouldBe 0
        tabIndexForRoute("history", tabs) shouldBe 1
        tabIndexForRoute("goals", tabs) shouldBe 2
        tabIndexForRoute("settings", tabs) shouldBe 3
    }

    @Test
    fun `null route returns minus one`() {
        tabIndexForRoute(null, tabs) shouldBe -1
    }

    @Test
    fun `unmatched route returns minus one`() {
        tabIndexForRoute("add_transaction", tabs) shouldBe -1
        tabIndexForRoute("edit_goal/{id}", tabs) shouldBe -1
    }

    @Test
    fun `empty tab list returns minus one`() {
        tabIndexForRoute("overview", emptyList()) shouldBe -1
    }
}