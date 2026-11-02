package com.example.marle.core.common

import java.time.LocalDate

data class AvailableCardData(
    val incomeMinor: Long,
    val expenseMinor: Long,
    val availableMinor: Long,
    val daysLeft: Int,
    val perDayMinor: Long,
    val incomeShare: Float,
    val expenseShare: Float
)

/**
 * Чистый расчёт карточки «Доступно»: сумма месяца, остаток дней и доли полос.
 * Деньги — в копейках; доли — безразмерные, поэтому остаются `Float`.
 */
fun computeAvailableCard(
    incomeMinor: Long,
    expenseMinor: Long,
    today: LocalDate = LocalDate.now()
): AvailableCardData {
    val availableMinor = incomeMinor - expenseMinor
    val daysLeft = (today.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
    val total = incomeMinor + expenseMinor
    return AvailableCardData(
        incomeMinor = incomeMinor,
        expenseMinor = expenseMinor,
        availableMinor = availableMinor,
        daysLeft = daysLeft,
        perDayMinor = availableMinor.divideRounding(daysLeft),
        incomeShare = if (total > 0) (incomeMinor.toDouble() / total).toFloat() else 0f,
        expenseShare = if (total > 0) (expenseMinor.toDouble() / total).toFloat() else 0f
    )
}
