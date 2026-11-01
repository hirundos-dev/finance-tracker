package com.example.marle.core.presentation

import com.example.marle.data.CategoryTotalWithCount
import com.example.marle.data.MonthCategoryDto
import com.example.marle.data.MonthTotalDto
import com.example.marle.data.TransactionType

fun buildMonthSummaries(
    totals: List<MonthTotalDto>,
    categoryTotals: List<MonthCategoryDto>
): List<FinanceViewModel.MonthSummary> {
    if (totals.isEmpty() && categoryTotals.isEmpty()) return emptyList()

    val totalMap = totals.groupBy { it.year to it.month }.mapValues { entry ->
        val income = entry.value.firstOrNull { it.type == TransactionType.INCOME }?.totalMinor ?: 0L
        val expense = entry.value.firstOrNull { it.type == TransactionType.EXPENSE }?.totalMinor ?: 0L
        income to expense
    }

    val catMap = categoryTotals.groupBy { it.year to it.month }.mapValues { entry ->
        val expenseCats = entry.value
            .filter { it.type == TransactionType.EXPENSE }
            .map { CategoryTotalWithCount(it.category, it.totalAmountMinor, it.count) }
        val incomeCats = entry.value
            .filter { it.type == TransactionType.INCOME }
            .map { CategoryTotalWithCount(it.category, it.totalAmountMinor, it.count) }
        expenseCats to incomeCats
    }

    val keys = (totalMap.keys + catMap.keys).sortedWith(
        compareBy({ it.first }, { it.second })
    )

    return keys.map { (year, month) ->
        val m0 = month - 1
        val (income, expense) = totalMap[year to month] ?: (0L to 0L)
        val (expenseCats, incomeCats) = catMap[year to month] ?: (emptyList<CategoryTotalWithCount>() to emptyList<CategoryTotalWithCount>())
        FinanceViewModel.MonthSummary(
            year = year,
            month = m0,
            incomeMinor = income,
            expenseMinor = expense,
            expenseCategories = expenseCats,
            incomeCategories = incomeCats
        )
    }
}
