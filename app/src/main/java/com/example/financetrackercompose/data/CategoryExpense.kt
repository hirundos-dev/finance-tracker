package com.example.financetrackercompose.data

data class CategoryExpense(
    val name: String,
    val amount: Double,
    val color: Long,
    val iconName: String = "",
    val count: Int = 0
)
