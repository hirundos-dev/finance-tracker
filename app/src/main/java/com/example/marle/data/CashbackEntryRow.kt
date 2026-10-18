package com.example.marle.data

import androidx.compose.runtime.Stable
import androidx.room.Embedded

/**
 * Запись кешбэка вместе с банком и категорией — то, что нужно экрану и виджету,
 * одним запросом. Колонки в проекции алиасятся префиксами `bank_` / `category_`
 * (см. `CashbackDao.observeEntries`).
 */
@Stable
data class CashbackEntryRow(
    @Embedded(prefix = "bank_") val bank: Bank,
    @Embedded(prefix = "category_") val category: CashbackCategory,
    val percent: Double
)
