package com.example.financetrackercompose.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String = "", val icon: ImageVector? = null) {
    object Overview : Screen("overview", "Обзор", Icons.Default.Home)
    object History : Screen("history", "История", Icons.AutoMirrored.Filled.List)
    object AddTransaction : Screen("add_transaction")
    object Search : Screen("search", "Поиск", Icons.Default.Search)
    object Categories : Screen("categories", "Категории", Icons.Default.Category)
    object Goals : Screen("goals", "Финансы", Icons.Default.AccountBalance)
    object Settings : Screen("settings", "Настройки", Icons.Default.Settings)

    object AddCategory : Screen("add_category")
    object AddGoal : Screen("add_goal")

    object Backup : Screen("backup")
    object About : Screen("about")
    object Theme : Screen("theme")
    object Language : Screen("language")

    data class EditGoal(val id: Long) : Screen("edit_goal/$id") {
        companion object {
            const val routePattern = "edit_goal/{id}"
        }
    }

    data class EditTransaction(val id: Long) : Screen("edit_transaction/$id") {
        companion object {
            const val routePattern = "edit_transaction/{id}"
        }
    }

    data class EditCategory(val id: Long) : Screen("edit_category/$id") {
        companion object {
            const val routePattern = "edit_category/{id}"
        }
    }

    data class GoalTransactions(val goalId: Long) : Screen("goal_transactions/$goalId") {
        companion object {
            const val routePattern = "goal_transactions/{goalId}"
        }
    }

    data class CategoryTransactions(
        val name: String,
        val year: Int,
        val month: Int
    ) : Screen("category_transactions/$name/$year/$month") {
        companion object {
            const val routePattern = "category_transactions/{name}/{year}/{month}"
        }
    }
}
