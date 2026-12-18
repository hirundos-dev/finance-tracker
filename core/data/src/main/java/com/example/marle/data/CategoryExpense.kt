package com.example.marle.data

import androidx.compose.runtime.Stable

@Stable
data class CategoryExpense(
    val name: String,
    /** Сумма в минорных единицах (копейках). */
    val amountMinor: Long,
    /** Индекс палитры категории; [UNRESOLVED_COLOR_INDEX] — категория не найдена. */
    val colorIndex: Int,
    val iconName: String = "",
    val count: Int = 0
) {
    companion object {
        const val UNRESOLVED_COLOR_INDEX = -1
    }
}
