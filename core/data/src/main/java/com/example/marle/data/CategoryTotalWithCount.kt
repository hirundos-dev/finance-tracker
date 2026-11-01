package com.example.marle.data

import androidx.compose.runtime.Stable

@Stable
data class CategoryTotalWithCount(
    val category: String,
    /** Сумма в минорных единицах (копейках). */
    val totalAmountMinor: Long,
    val count: Int
)
