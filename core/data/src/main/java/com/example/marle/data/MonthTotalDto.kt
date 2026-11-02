package com.example.marle.data

import androidx.compose.runtime.Stable

@Stable
data class MonthTotalDto(
    val year: Int,
    val month: Int,
    val type: TransactionType,
    /** Сумма в минорных единицах (копейках). */
    val totalMinor: Long
)
