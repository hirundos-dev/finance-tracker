package com.example.marle.data

import androidx.compose.runtime.Stable

@Stable
data class MonthTotalDto(
    val year: Int,
    val month: Int,
    val type: TransactionType,
    val total: Double
)
