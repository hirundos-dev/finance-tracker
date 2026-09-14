package com.example.financetrackercompose.viewmodels

import androidx.compose.runtime.Stable
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.CategoryExpense
import com.example.financetrackercompose.data.availableColorLongs

private const val DEFAULT_FALLBACK_COLOR = 0xFF9E9E9E.toLong()

@Stable
data class MonthData(
    val label: String,
    val year: Int,
    val month: Int,
    val income: Double,
    val expense: Double,
    val categories: List<CategoryExpense>
)

fun buildMonthData(
    summaries: List<FinanceViewModel.MonthSummary>,
    categories: List<Category>
): List<MonthData> {
    val catMap = categories.associateBy { it.name }
    val colorMap = categories.associate { it.name to (availableColorLongs.getOrNull(it.colorIndex) ?: DEFAULT_FALLBACK_COLOR) }
    return summaries.map { ms ->
        val expenseCats = ms.expenseCategories.map { ct ->
            val cat = catMap[ct.category]
            CategoryExpense(
                name = ct.category,
                amount = -ct.totalAmount,
                color = cat?.let { colorMap[ct.category] } ?: CategoryExpense.UNRESOLVED_COLOR,
                iconName = cat?.iconName ?: "",
                count = ct.count
            )
        }
        val incomeCats = ms.incomeCategories.map { ct ->
            val cat = catMap[ct.category]
            CategoryExpense(
                name = ct.category,
                amount = ct.totalAmount,
                color = cat?.let { colorMap[ct.category] } ?: CategoryExpense.UNRESOLVED_COLOR,
                iconName = cat?.iconName ?: "",
                count = ct.count
            )
        }
        val allCats = (expenseCats + incomeCats).sortedByDescending { kotlin.math.abs(it.amount) }
        MonthData(
            label = ms.label,
            year = ms.year,
            month = ms.month,
            income = ms.income,
            expense = ms.expense,
            categories = allCats
        )
    }
}

fun buildYearData(
    summaries: List<FinanceViewModel.YearSummary>,
    categories: List<Category>
): List<MonthData> {
    val catMap = categories.associateBy { it.name }
    val colorMap = categories.associate { it.name to (availableColorLongs.getOrNull(it.colorIndex) ?: DEFAULT_FALLBACK_COLOR) }
    return summaries.map { ys ->
        val expenseCats = ys.expenseCategories.map { ct ->
            val cat = catMap[ct.category]
            CategoryExpense(
                name = ct.category,
                amount = -ct.totalAmount,
                color = cat?.let { colorMap[ct.category] } ?: CategoryExpense.UNRESOLVED_COLOR,
                iconName = cat?.iconName ?: "",
                count = ct.count
            )
        }
        val incomeCats = ys.incomeCategories.map { ct ->
            val cat = catMap[ct.category]
            CategoryExpense(
                name = ct.category,
                amount = ct.totalAmount,
                color = cat?.let { colorMap[ct.category] } ?: CategoryExpense.UNRESOLVED_COLOR,
                iconName = cat?.iconName ?: "",
                count = ct.count
            )
        }
        val allCats = (expenseCats + incomeCats).sortedByDescending { kotlin.math.abs(it.amount) }
        MonthData(
            label = ys.label,
            year = ys.year,
            month = -1,
            income = ys.income,
            expense = ys.expense,
            categories = allCats
        )
    }
}