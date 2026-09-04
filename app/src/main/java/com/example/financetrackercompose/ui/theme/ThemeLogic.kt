package com.example.financetrackercompose.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

// CompositionLocal для хранения текущей темы
val LocalTheme = staticCompositionLocalOf { LightTheme }
val LocalElevations = staticCompositionLocalOf { LightElevations }

@Composable
fun FinanceTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkTheme else LightTheme
    val elevations = LightElevations
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(
            LocalTheme provides colors,
            LocalElevations provides elevations
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = colors.backgroundSurface02
            ) {
                content()
            }
        }
    }
}

// Удобный доступ к цветам и теням
object FinanceTheme {
    val colors: SemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTheme.current

    val elevations: ElevationTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalElevations.current
}

