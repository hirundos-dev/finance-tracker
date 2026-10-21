package com.example.marle.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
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
    "groceries" to Icons.Rounded.ShoppingCart,
    "restaurants" to Icons.Rounded.Restaurant,
    "beauty" to Icons.Rounded.Spa,
    "medicine" to Icons.Rounded.LocalPharmacy,
    "sport" to Icons.Rounded.FitnessCenter,
    "transport" to Icons.Rounded.DirectionsCar,
    "fuel" to Icons.Rounded.LocalGasStation,
    "clothes" to Icons.Rounded.Checkroom,
    "electronics" to Icons.Rounded.Smartphone,
    "travel" to Icons.Rounded.Luggage,
    "all" to Icons.AutoMirrored.Rounded.ReceiptLong
)

/** Иконка преднастроенной категории, иначе — нейтральный фолбэк. */
fun cashbackCategoryIcon(category: CashbackCategory): ImageVector =
    iconByPresetKey[category.presetKey] ?: Icons.Rounded.Category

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
