package com.example.marle.core.common

import java.time.LocalDate

data class AvailableCardData(
    val income: Double,
    val expense: Double,
    val available: Double,
    val daysLeft: Int,
    val perDay: Double,
    val incomeShare: Float,
    val expenseShare: Float
)

// Чистый расчёт карточки «Доступно»: сумма месяца, остаток дней и доли полос.
fun computeAvailableCard(
    income: Double,
    expense: Double,
    today: LocalDate = LocalDate.now()
): AvailableCardData {
    val available = income - expense
    val daysLeft = (today.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
    val total = income + expense
    return AvailableCardData(
        income = income,
        expense = expense,
        available = available,
        daysLeft = daysLeft,
        perDay = available / daysLeft,
        incomeShare = if (total > 0) (income / total).toFloat() else 0f,
        expenseShare = if (total > 0) (expense / total).toFloat() else 0f
    )
}
