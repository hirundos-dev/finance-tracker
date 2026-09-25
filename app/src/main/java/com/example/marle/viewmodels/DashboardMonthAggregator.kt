package com.example.marle.viewmodels

import com.example.marle.data.CategoryTotalWithCount
import com.example.marle.data.MonthCategoryDto
import com.example.marle.data.MonthTotalDto
import com.example.marle.data.TransactionType
import com.example.marle.utils.getMonthName

fun buildMonthSummaries(
    totals: List<MonthTotalDto>,
    categoryTotals: List<MonthCategoryDto>
): List<FinanceViewModel.MonthSummary> {
    if (totals.isEmpty() && categoryTotals.isEmpty()) return emptyList()

    val totalMap = totals.groupBy { it.year to it.month }.mapValues { entry ->
        val income = entry.value.firstOrNull { it.type == TransactionType.INCOME }?.total ?: 0.0
        val expense = entry.value.firstOrNull { it.type == TransactionType.EXPENSE }?.total ?: 0.0
        income to expense
    }

    val catMap = categoryTotals.groupBy { it.year to it.month }.mapValues { entry ->
        val expenseCats = entry.value
            .filter { it.type == TransactionType.EXPENSE }
            .map { CategoryTotalWithCount(it.category, it.totalAmount, it.count) }
        val incomeCats = entry.value
            .filter { it.type == TransactionType.INCOME }
            .map { CategoryTotalWithCount(it.category, it.totalAmount, it.count) }
        expenseCats to incomeCats
    }

    val keys = (totalMap.keys + catMap.keys).sortedWith(
        compareBy({ it.first }, { it.second })
    )

    return keys.map { (year, month) ->
        val m0 = month - 1
        val (income, expense) = totalMap[year to month] ?: (0.0 to 0.0)
        val (expenseCats, incomeCats) = catMap[year to month] ?: (emptyList<CategoryTotalWithCount>() to emptyList<CategoryTotalWithCount>())
        FinanceViewModel.MonthSummary(
            label = getMonthName(m0),
            year = year,
            month = m0,
            income = income,
            expense = expense,
            expenseCategories = expenseCats,
            incomeCategories = incomeCats
        )
    }
}
