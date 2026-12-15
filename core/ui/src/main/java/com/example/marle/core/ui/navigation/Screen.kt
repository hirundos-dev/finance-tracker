package com.example.marle.core.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val icon: ImageVector? = null) {
    object Overview : Screen("overview", Icons.Rounded.Home)
    object History : Screen("history", Icons.AutoMirrored.Rounded.List)
    object AddTransaction : Screen("add_transaction")
    object Categories : Screen("categories", Icons.Rounded.Category)
    object Goals : Screen("goals", Icons.Rounded.AccountBalance)
    object Settings : Screen("settings", Icons.Rounded.Settings)

    object AddCategory : Screen("add_category")
    object AddGoal : Screen("add_goal")

    object Backup : Screen("backup")
    object About : Screen("about")
    object Theme : Screen("theme")
    object Language : Screen("language")
    object Currency : Screen("currency")
    object Reminders : Screen("reminders")
    object Tasks : Screen("tasks")
    object AddTask : Screen("add_task")

    object Car : Screen("car")
    object CarSpec : Screen("car_spec")

    data class AddCarRecord(val carId: Long) : Screen("add_car_record/$carId") {
        companion object {
            const val routePattern = "add_car_record/{carId}"
        }
    }

    data class EditTask(val id: Long) : Screen("edit_task/$id") {
        companion object {
            const val routePattern = "edit_task/{id}"
        }
    }
    object OverviewBeta : Screen("overview_beta")
    object Cashback : Screen("cashback")
    object AddCashback : Screen("add_cashback")
    object CashbackCategories : Screen("cashback_categories")
    object AddCashbackCategory : Screen("add_cashback_category")

    data class EditCashbackCategory(val id: Long) : Screen("edit_cashback_category/$id") {
        companion object {
            const val routePattern = "edit_cashback_category/{id}"
        }
    }

    object Merchants : Screen("merchants")
    object AddMerchant : Screen("add_merchant")

    /** Выбор оформления: иконка + цвет или фото. Seed/результат — через SavedStateHandle. */
    object VisualPicker : Screen("visual_picker")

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

    data class EditMerchant(val id: Long) : Screen("edit_merchant/$id") {
        companion object {
            const val routePattern = "edit_merchant/{id}"
        }
    }

    data class GoalTransactions(val goalId: Long) : Screen("goal_transactions/$goalId") {
        companion object {
            const val routePattern = "goal_transactions/{goalId}"
        }
    }

    data class GoalDetail(val goalId: Long) : Screen("goal_detail/$goalId") {
        companion object {
            const val routePattern = "goal_detail/{goalId}"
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
