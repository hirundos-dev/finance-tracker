package com.example.marle.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.marle.data.Category
import com.example.marle.core.ui.availableColors
import com.example.marle.data.availableIconsByName

@Stable
data class CategoryVisuals(
    val iconMap: Map<String, ImageVector>,
    val colorMap: Map<String, Color>
)

@Composable
fun rememberCategoryVisuals(
    expenseCategories: List<Category>?,
    incomeCategories: List<Category>?
): CategoryVisuals = remember(expenseCategories, incomeCategories) {
    val combined = expenseCategories.orEmpty() + incomeCategories.orEmpty()
    CategoryVisuals(
        iconMap = combined.associate { cat ->
            cat.name to (availableIconsByName[cat.iconName]?.icon ?: Icons.Rounded.Category)
        },
        colorMap = combined.associate { cat ->
            cat.name to (if (cat.colorIndex < availableColors.size) availableColors[cat.colorIndex] else availableColors[0])
        }
    )
}
