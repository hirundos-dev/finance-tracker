package com.example.marle.data

import androidx.compose.runtime.Stable

@Stable
data class MonthCategoryDto(
    val year: Int,
    val month: Int,
    val type: TransactionType,
    val category: String,
    /** Сумма в минорных единицах (копейках). */
    val totalAmountMinor: Long,
    val count: Int
)
