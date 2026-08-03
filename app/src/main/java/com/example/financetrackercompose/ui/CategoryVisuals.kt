package com.example.financetrackercompose.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.availableColors
import com.example.financetrackercompose.data.availableIconsByName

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
            cat.name to (availableIconsByName[cat.iconName]?.icon ?: Icons.Default.Category)
        },
        colorMap = combined.associate { cat ->
            cat.name to (if (cat.colorIndex < availableColors.size) availableColors[cat.colorIndex] else availableColors[0])
        }
    )
}
