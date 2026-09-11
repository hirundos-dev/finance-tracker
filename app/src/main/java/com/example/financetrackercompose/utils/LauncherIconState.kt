package com.example.financetrackercompose.utils

enum class LauncherIconState(val componentName: String) {
    HAPPY("LauncherAliasHappy"),
    NORM("LauncherAliasNorm"),
    SAD("LauncherAliasSad");

    companion object {
        const val HAPPY_THRESHOLD = 15000.0

        fun fromDelta(delta: Double): LauncherIconState = when {
            delta < 0.0 -> SAD
            delta > HAPPY_THRESHOLD -> HAPPY
            else -> NORM
        }
    }
}