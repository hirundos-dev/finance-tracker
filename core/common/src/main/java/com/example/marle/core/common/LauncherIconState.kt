package com.example.marle.core.common

enum class LauncherIconState(val componentName: String) {
    DEFAULT("LauncherAliasDefault"),
    HAPPY("LauncherAliasHappy"),
    NORM("LauncherAliasNorm"),
    SAD("LauncherAliasSad");

    companion object {
        /** 15 000 ₽ в копейках. */
        const val HAPPY_THRESHOLD = 1_500_000L

        fun fromSummary(incomeMinor: Long, expenseMinor: Long): LauncherIconState {
            val delta = incomeMinor - expenseMinor
            return when {
                incomeMinor == 0L && expenseMinor == 0L -> DEFAULT
                delta < 0L -> SAD
                delta > HAPPY_THRESHOLD -> HAPPY
                else -> NORM
            }
        }
    }
}
