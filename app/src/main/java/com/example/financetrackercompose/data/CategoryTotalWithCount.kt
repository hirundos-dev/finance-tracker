package com.example.financetrackercompose.data

import androidx.compose.runtime.Stable

@Stable
data class CategoryTotalWithCount(
    val category: String,
    val totalAmount: Double,
    val count: Int
)
