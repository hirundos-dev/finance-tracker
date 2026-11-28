package com.example.marle.navigation

import com.example.marle.core.ui.navigation.Screen
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import org.junit.Test

class NavigationTest {

    @Test
    fun `cashback category editor routes are registered`() {
        val routes = MarleDestination.entries.map { it.route }

        routes shouldContain Screen.CashbackCategories.route
        routes shouldContain Screen.AddCashbackCategory.route
        routes shouldContain Screen.EditCashbackCategory.routePattern
        MarleDestination.EDIT_CASHBACK_CATEGORY.arguments.single().name shouldBe "id"
    }

    @Test
    fun `task form routes are registered`() {
        val routes = MarleDestination.entries.map { it.route }

        routes shouldContain Screen.Tasks.route
        routes shouldContain Screen.AddTask.route
        routes shouldContain Screen.EditTask.routePattern
        MarleDestination.EDIT_TASK.arguments.single().name shouldBe "id"
    }
}
