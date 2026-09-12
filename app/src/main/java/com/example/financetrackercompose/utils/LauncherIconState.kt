package com.example.financetrackercompose.utils

enum class LauncherIconState(val componentName: String) {
    DEFAULT("LauncherAliasDefault"),
    HAPPY("LauncherAliasHappy"),
    NORM("LauncherAliasNorm"),
    SAD("LauncherAliasSad");

    companion object {
        const val HAPPY_THRESHOLD = 15000.0

        fun fromSummary(income: Double, expense: Double): LauncherIconState {
            val delta = income - expense
            return when {
                income == 0.0 && expense == 0.0 -> DEFAULT
                delta < 0.0 -> SAD
                delta > HAPPY_THRESHOLD -> HAPPY
                else -> NORM
            }
        }
    }
}