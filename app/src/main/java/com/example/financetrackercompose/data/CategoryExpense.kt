package com.example.financetrackercompose.data

import androidx.compose.runtime.Stable

@Stable
data class CategoryExpense(
    val name: String,
    val amount: Double,
    val color: Long,
    val iconName: String = "",
    val count: Int = 0
) {
    companion object {
        const val UNRESOLVED_COLOR = Long.MIN_VALUE
    }
}
