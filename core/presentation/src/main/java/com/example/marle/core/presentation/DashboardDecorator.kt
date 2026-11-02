package com.example.marle.core.presentation

import androidx.compose.runtime.Stable
import com.example.marle.data.Category
import com.example.marle.data.CategoryExpense
import com.example.marle.core.ui.availableColorLongs

private const val DEFAULT_FALLBACK_COLOR = 0xFF9E9E9E

@Stable
data class MonthData(
    val year: Int,
    val month: Int,
    /** Доходы в минорных единицах (копейках). */
    val incomeMinor: Long,
    /** Расходы в минорных единицах (копейках). */
    val expenseMinor: Long,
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
                amountMinor = -ct.totalAmountMinor,
                color = cat?.let { colorMap[ct.category] } ?: CategoryExpense.UNRESOLVED_COLOR,
                iconName = cat?.iconName ?: "",
                count = ct.count
            )
        }
        val incomeCats = ms.incomeCategories.map { ct ->
            val cat = catMap[ct.category]
            CategoryExpense(
                name = ct.category,
                amountMinor = ct.totalAmountMinor,
                color = cat?.let { colorMap[ct.category] } ?: CategoryExpense.UNRESOLVED_COLOR,
                iconName = cat?.iconName ?: "",
                count = ct.count
            )
        }
        val allCats = (expenseCats + incomeCats).sortedByDescending { kotlin.math.abs(it.amountMinor) }
        MonthData(
            year = ms.year,
            month = ms.month,
            incomeMinor = ms.incomeMinor,
            expenseMinor = ms.expenseMinor,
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
                amountMinor = -ct.totalAmountMinor,
                color = cat?.let { colorMap[ct.category] } ?: CategoryExpense.UNRESOLVED_COLOR,
                iconName = cat?.iconName ?: "",
                count = ct.count
            )
        }
        val incomeCats = ys.incomeCategories.map { ct ->
            val cat = catMap[ct.category]
            CategoryExpense(
                name = ct.category,
                amountMinor = ct.totalAmountMinor,
                color = cat?.let { colorMap[ct.category] } ?: CategoryExpense.UNRESOLVED_COLOR,
                iconName = cat?.iconName ?: "",
                count = ct.count
            )
        }
        val allCats = (expenseCats + incomeCats).sortedByDescending { kotlin.math.abs(it.amountMinor) }
        MonthData(
            year = ys.year,
            month = -1,
            incomeMinor = ys.incomeMinor,
            expenseMinor = ys.expenseMinor,
            categories = allCats
        )
    }
}
