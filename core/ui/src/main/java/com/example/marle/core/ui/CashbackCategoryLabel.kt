package com.example.marle.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.marle.data.CashbackCategory

/**
 * Имя категории: у предустановленных — локализованное по `presetKey`, у своих — имя, введённое пользователем.
 */
@Composable
fun cashbackCategoryLabel(category: CashbackCategory): String {
    val resId = localizedCashbackCategoryLabelRes(category.presetKey)
    return resolvedEntityName(category.isCustom, category.name, resId?.let { stringResource(it) })
}
