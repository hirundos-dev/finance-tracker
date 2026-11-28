package com.example.marle.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.marle.core.ui.components.merchantLogoResOrNull
import com.example.marle.data.CashbackCategory
import com.example.marle.data.merchantPresets

/**
 * Ищет ключ предустановки по одному из её имён. Пара — `ключ к name-алиасу`:
 * поиск идёт по второму элементу, регистр и крайние пробелы не важны.
 */
internal fun merchantPresetKeyByLabel(label: String, aliases: List<Pair<String, String>>): String? =
    aliases.firstOrNull { (_, candidate) -> candidate.equals(label.trim(), ignoreCase = true) }?.first

/**
 * Логотип мерчанта для категории кешбэка с совпадающим названием. Фото категории
 * и пользовательские имена не подходят под алиасы, поэтому подстановка не
 * перезаписывает ни фото, ни имя пользователя.
 */
@Composable
fun cashbackCategoryLogoRes(category: CashbackCategory): Int? {
    val aliases = mutableListOf<Pair<String, String>>()
    for (preset in merchantPresets) {
        val resId = localizedMerchantLabelRes(preset.presetKey)
        if (resId != null) aliases.add(preset.presetKey to stringResource(resId))
        aliases.add(preset.presetKey to preset.name)
        aliases.add(preset.presetKey to preset.presetKey.replace('_', ' '))
    }
    val key = merchantPresetKeyByLabel(cashbackCategoryLabel(category), aliases) ?: return null
    return merchantLogoResOrNull(key)
}
