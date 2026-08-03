package com.example.financetrackercompose.data

import androidx.compose.runtime.Stable

@Stable
data class MonthTotalDto(
    val year: Int,
    val month: Int,
    val type: TransactionType,
    val total: Double
)
