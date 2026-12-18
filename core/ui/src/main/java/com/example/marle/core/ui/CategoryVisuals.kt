package com.example.marle.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.marle.core.designsystem.theme.categoryColors
import com.example.marle.core.designsystem.theme.categoryPalette
import com.example.marle.data.Category

@Stable
data class CategoryVisuals(
    val iconMap: Map<String, ImageVector>,
    val colorMap: Map<String, Color>,
    /** Имя категории → относительный путь к фото в `filesDir` (пусто = фото нет). */
    val imagePathMap: Map<String, String> = emptyMap(),
    /** Имя категории → цвет иконки на подложке `colorMap`. */
    val foregroundMap: Map<String, Color> = emptyMap()
)

@Composable
fun rememberCategoryVisuals(
    expenseCategories: List<Category>?,
    incomeCategories: List<Category>?
): CategoryVisuals {
    val palette = categoryPaletteColors()
    return remember(expenseCategories, incomeCategories, palette) {
        val combined = expenseCategories.orEmpty() + incomeCategories.orEmpty()
        CategoryVisuals(
            iconMap = combined.associate { cat ->
                cat.name to (availableIconsByName[cat.iconName]?.icon ?: Icons.Rounded.Category)
            },
            colorMap = combined.associate { cat ->
                cat.name to categoryColorsOf(palette, cat.colorIndex).first
            },
            imagePathMap = combined
                .filter { it.imagePath.isNotEmpty() }
                .associate { it.name to it.imagePath },
            foregroundMap = combined.associate { cat ->
                cat.name to categoryColorsOf(palette, cat.colorIndex).second
            }
        )
    }
}

@Composable
private fun categoryPaletteColors(): List<Pair<Color, Color>> =
    List(categoryPalette.size) { categoryColors(it) }

private fun categoryColorsOf(palette: List<Pair<Color, Color>>, colorIndex: Int): Pair<Color, Color> =
    palette[colorIndex.mod(palette.size)]
