package com.example.marle.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.marle.data.CashbackCategory

/**
 * Имя категории: у предустановленных — локализованное по `presetKey`, у своих — имя, введённое пользователем.
 */
@Composable
fun cashbackCategoryLabel(category: CashbackCategory): String {
    val resId = when (category.presetKey) {
        "groceries" -> R.string.cashback_category_groceries
        "restaurants" -> R.string.cashback_category_restaurants
        "beauty" -> R.string.cashback_category_beauty
        "medicine" -> R.string.cashback_category_medicine
        "sport" -> R.string.cashback_category_sport
        "transport" -> R.string.cashback_category_transport
        "fuel" -> R.string.cashback_category_fuel
        "clothes" -> R.string.cashback_category_clothes
        "electronics" -> R.string.cashback_category_electronics
        "travel" -> R.string.cashback_category_travel
        "all" -> R.string.cashback_category_all
        else -> null
    }
    return resId?.let { stringResource(it) } ?: category.name
}
