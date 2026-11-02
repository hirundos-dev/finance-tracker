package com.example.marle.data

data class PeriodSummaryDto(
    /** Доходы в минорных единицах (копейках). */
    val incomeMinor: Long,
    /** Расходы в минорных единицах (копейках). */
    val expenseMinor: Long
)
