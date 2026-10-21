package com.example.marle.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.marle.data.CashbackCategory
import com.example.marle.ui.theme.categoryPalette
import kotlin.math.absoluteValue

/**
 * Иконка категории кешбэка. У [CashbackCategory] нет своей иконки в БД, поэтому
 * преднастроенные получают её по `presetKey`, а созданные пользователем —
 * общий фолбэк. Выбор иконки пользователем — отдельная задача (backlog 9.25).
 */
private val iconByPresetKey: Map<String, ImageVector> = mapOf(
    "groceries" to Icons.Default.ShoppingCart,
    "restaurants" to Icons.Default.Restaurant,
    "beauty" to Icons.Default.Spa,
    "medicine" to Icons.Default.LocalPharmacy,
    "sport" to Icons.Default.FitnessCenter,
    "transport" to Icons.Default.DirectionsCar,
    "fuel" to Icons.Default.LocalGasStation,
    "clothes" to Icons.Default.Checkroom,
    "electronics" to Icons.Default.Smartphone,
    "travel" to Icons.Default.Luggage,
    "all" to Icons.Default.ReceiptLong
)

/** Иконка преднастроенной категории, иначе — нейтральный фолбэк. */
fun cashbackCategoryIcon(category: CashbackCategory): ImageVector =
    iconByPresetKey[category.presetKey] ?: Icons.Default.Category

/** Цвет по кругу: категорий может быть больше, чем палитр, повторы принимаются осознанно. */
fun cashbackCategoryColorIndex(categoryId: Long): Int =
    (categoryId.absoluteValue % categoryPalette.size).toInt()

/**
 * Цвета кружка категории для текущей темы: фон и иконка.
 * Признак тёмной темы вычисляется так же, как в тенях темы (`Theme.kt`),
 * чтобы не открывать наружу приватный `isDarkTheme` и не дублировать логику переключения.
 */
@Composable
@ReadOnlyComposable
fun cashbackCategoryColors(colorIndex: Int): Pair<Color, Color> {
    val colors = categoryPalette[colorIndex.mod(categoryPalette.size)]
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (dark) colors.darkBackground to colors.darkForeground
    else colors.lightBackground to colors.lightForeground
}

/** Цвета кружка по категории — сокращение для вызовов из UI. */
@Composable
@ReadOnlyComposable
fun cashbackCategoryColorsOf(category: CashbackCategory): Pair<Color, Color> =
    cashbackCategoryColors(cashbackCategoryColorIndex(category.id))
