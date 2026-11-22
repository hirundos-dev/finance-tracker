package com.example.marle.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.marle.data.Merchant

/**
 * Имя мерчанта: у предустановленных — локализованное по `presetKey`, у своих — имя, введённое пользователем.
 */
@Composable
fun merchantLabel(merchant: Merchant): String = when (merchant.presetKey) {
    "avito" -> stringResource(R.string.merchant_preset_avito)
    "detskiy_mir" -> stringResource(R.string.merchant_preset_detskiy_mir)
    "dodo_pizza" -> stringResource(R.string.merchant_preset_dodo_pizza)
    "fix_price" -> stringResource(R.string.merchant_preset_fix_price)
    "fns" -> stringResource(R.string.merchant_preset_fns)
    "krasnoeibeloe" -> stringResource(R.string.merchant_preset_krasnoeibeloe)
    "ozon" -> stringResource(R.string.merchant_preset_ozon)
    "pyaterochka" -> stringResource(R.string.merchant_preset_pyaterochka)
    "sportmaster" -> stringResource(R.string.merchant_preset_sportmaster)
    "vkusno_i_tochka" -> stringResource(R.string.merchant_preset_vkusno_i_tochka)
    else -> merchant.name
}
