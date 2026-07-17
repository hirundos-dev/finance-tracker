package com.example.financetrackercompose.data

data class MonthCategoryDto(
    val year: Int,
    val month: Int,
    val type: TransactionType,
    val category: String,
    val totalAmount: Double,
    val count: Int
)
