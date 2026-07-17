package com.example.financetrackercompose.data

data class MonthTotalDto(
    val year: Int,
    val month: Int,
    val type: TransactionType,
    val total: Double
)
