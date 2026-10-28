package com.example.marle.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Палитра категорий — из Figma (frame `palettes`, узел `71:649`): 17 палитр по 25 ступеней.
 * Здесь только 4 ступени на палитру, остальные не нужны: светлая тема берёт
 * фон 200 / иконку 25, тёмная — фон 900 / иконку 750.
 *
 * Пара «фон / иконка» — не константа: ступени легко поменять по одной,
 * форма не завязана на конкретные значения.
 */
@Immutable
data class CategoryColors(
    val lightBackground: Color,
    val lightForeground: Color,
    val darkBackground: Color,
    val darkForeground: Color
)

/** Порядок палитр — как в Figma. Категория берёт цвет по кругу: `index mod palette.size`. */
val categoryPalette: List<CategoryColors> = listOf(
    CategoryColors( // Ruby
        lightBackground = Color(0xFFFBBECF), lightForeground = Color(0xFFFFF5F7),
        darkBackground = Color(0xFF381521), darkForeground = Color(0xFF772E49)
    ),
    CategoryColors( // Carmine
        lightBackground = Color(0xFFFEBFC1), lightForeground = Color(0xFFFFF5F5),
        darkBackground = Color(0xFF3A1519), darkForeground = Color(0xFF7A2E37)
    ),
    CategoryColors( // Vermilion
        lightBackground = Color(0xFFFDC1B3), lightForeground = Color(0xFFFFF5F3),
        darkBackground = Color(0xFF3A170F), darkForeground = Color(0xFF7A3121)
    ),
    CategoryColors( // Copper
        lightBackground = Color(0xFFF8C5A5), lightForeground = Color(0xFFFEF6F1),
        darkBackground = Color(0xFF371A04), darkForeground = Color(0xFF753800)
    ),
    CategoryColors( // Saffron
        lightBackground = Color(0xFFECCC9C), lightForeground = Color(0xFFFCF7EF),
        darkBackground = Color(0xFF301F00), darkForeground = Color(0xFF654400)
    ),
    CategoryColors( // Lichen
        lightBackground = Color(0xFFDCD39C), lightForeground = Color(0xFFF9F8EF),
        darkBackground = Color(0xFF292300), darkForeground = Color(0xFF564C00)
    ),
    CategoryColors( // Moss
        lightBackground = Color(0xFFCBD9A4), lightForeground = Color(0xFFF6F9F0),
        darkBackground = Color(0xFF1F2602), darkForeground = Color(0xFF455200)
    ),
    CategoryColors( // Fern
        lightBackground = Color(0xFFB9DEB1), lightForeground = Color(0xFFF4FAF2),
        darkBackground = Color(0xFF12290D), darkForeground = Color(0xFF27581C)
    ),
    CategoryColors( // Viridian
        lightBackground = Color(0xFFABE0BE), lightForeground = Color(0xFFF2FAF4),
        darkBackground = Color(0xFF032B16), darkForeground = Color(0xFF005B33)
    ),
    CategoryColors( // Jade
        lightBackground = Color(0xFF9EE2D0), lightForeground = Color(0xFFF0FAF7),
        darkBackground = Color(0xFF002A22), darkForeground = Color(0xFF00594A)
    ),
    CategoryColors( // Lagoon
        lightBackground = Color(0xFF98E1E3), lightForeground = Color(0xFFEFFAFA),
        darkBackground = Color(0xFF00292A), darkForeground = Color(0xFF005759)
    ),
    CategoryColors( // Glacier
        lightBackground = Color(0xFF9BDEF1), lightForeground = Color(0xFFF0FAFD),
        darkBackground = Color(0xFF002831), darkForeground = Color(0xFF005566)
    ),
    CategoryColors( // Cobalt
        lightBackground = Color(0xFFA9D8FE), lightForeground = Color(0xFFF2F9FF),
        darkBackground = Color(0xFF04253C), darkForeground = Color(0xFF004F7E)
    ),
    CategoryColors( // Iris
        lightBackground = Color(0xFFBED1FF), lightForeground = Color(0xFFF5F8FF),
        darkBackground = Color(0xFF17213E), darkForeground = Color(0xFF334784)
    ),
    CategoryColors( // Violet
        lightBackground = Color(0xFFD2CAFE), lightForeground = Color(0xFFF8F7FF),
        darkBackground = Color(0xFF241D3C), darkForeground = Color(0xFF4D3E7F)
    ),
    CategoryColors( // Orchid
        lightBackground = Color(0xFFE6C3F1), lightForeground = Color(0xFFFBF5FD),
        darkBackground = Color(0xFF2E1934), darkForeground = Color(0xFF633670)
    ),
    CategoryColors( // Cerise
        lightBackground = Color(0xFFF4BFDF), lightForeground = Color(0xFFFEF5FA),
        darkBackground = Color(0xFF35162A), darkForeground = Color(0xFF70305B)
    )
)
