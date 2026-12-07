package com.example.marle.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.marle.data.Merchant

/**
 * Имя мерчанта: у предустановленных — локализованное по `presetKey`, у своих — имя, введённое пользователем.
 */
@Composable
fun merchantLabel(merchant: Merchant): String {
    val resId = localizedMerchantLabelRes(merchant.presetKey)
    return resolvedEntityName(merchant.isCustom, merchant.name, resId?.let { stringResource(it) })
}
