package com.example.marle.core.common

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    fun isDark(followSystem: Boolean): Boolean = when (this) {
        SYSTEM -> followSystem
        LIGHT -> false
        DARK -> true
    }
}
