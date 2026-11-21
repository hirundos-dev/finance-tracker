package com.example.marle.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.marle.data.Merchant

/**
 * Имя мерчанта: у предустановленных — локализованное по `presetKey`, у своих — имя, введённое пользователем.
 */
@Composable
fun merchantLabel(merchant: Merchant): String = when (merchant.presetKey) {
    "pyaterochka" -> stringResource(R.string.merchant_preset_pyaterochka)
    "magnit" -> stringResource(R.string.merchant_preset_magnit)
    "pharmacy" -> stringResource(R.string.merchant_preset_pharmacy)
    "ozon" -> stringResource(R.string.merchant_preset_ozon)
    "wildberries" -> stringResource(R.string.merchant_preset_wildberries)
    "yandex_taxi" -> stringResource(R.string.merchant_preset_yandex_taxi)
    "coffee" -> stringResource(R.string.merchant_preset_coffee)
    "gas_station" -> stringResource(R.string.merchant_preset_gas_station)
    else -> merchant.name
}
