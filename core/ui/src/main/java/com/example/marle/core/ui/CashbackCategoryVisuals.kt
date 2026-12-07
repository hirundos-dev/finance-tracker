package com.example.marle.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.marle.data.CashbackCategory
import com.example.marle.data.CashbackColorPaletteSize
import com.example.marle.data.CashbackColorUnset
import com.example.marle.core.designsystem.theme.categoryPalette

/**
 * Иконка категории кешбэка.
 *
 * Берётся из БД (`iconName`), которую заполняет миграция 14→15 у преднастроек
 * и пользователь — у своих категорий. Фолбэк на `presetKey` оставлен для строк
 * с пустым `iconName` (такие существуют, если миграция не проставила значение,
 * например у своих категорий старой версии) и на случай, когда выбранная
 * иконка исчезла из `availableIcons`.
 */
fun cashbackCategoryIcon(category: CashbackCategory): ImageVector =
    availableIconsByName[category.iconName]?.icon
        ?: legacyIconByPresetKey[category.presetKey]
        ?: Icons.Rounded.Category

/**
 * Прежний маппинг «presetKey → иконка». Источник истины теперь в `iconName`
 * (`data/CashbackPresets.kt`), но старые строки без него должны выглядеть как
 * раньше, поэтому маппинг сохраняется как фолбэк.
 */
private val legacyIconByPresetKey: Map<String, ImageVector> = mapOf(
    "groceries" to Icons.Rounded.ShoppingCart,
    "restaurants" to Icons.Rounded.Restaurant,
    "beauty" to Icons.Rounded.Spa,
    "medicine" to Icons.Rounded.LocalPharmacy,
    "sport" to Icons.Rounded.FitnessCenter,
    "transport" to Icons.Rounded.DirectionsCar,
    "fuel" to Icons.Rounded.LocalGasStation,
    "clothes" to Icons.Rounded.Checkroom,
    // "Phone", а не Smartphone: маппинг обязан совпадать с `presetIconNames`
    // в data/CashbackPresets.kt, иначе обновлённые и неразмеченные строки
    // выглядели бы по-разному.
    "electronics" to Icons.Rounded.Phone,
    "travel" to Icons.Rounded.Luggage,
    "all" to Icons.AutoMirrored.Rounded.ReceiptLong
)

/**
 * Индекс палитры категории: сохранённый, а если он не задан
 * ([CashbackColorUnset] — так было до миграции 14→15) — по кругу от `id`.
 * Повторы принимаются осознанно: категорий может быть больше, чем палитр.
 */
fun cashbackCategoryColorIndex(category: CashbackCategory): Int =
    if (category.colorIndex == CashbackColorUnset) {
        (category.id % CashbackColorPaletteSize).toInt().let { if (it < 0) it + CashbackColorPaletteSize else it }
    } else {
        category.colorIndex
    }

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
    cashbackCategoryColors(cashbackCategoryColorIndex(category))

/** Фон палитры по индексу — для пикера цвета, где нужен один кружок на индекс. */
@Composable
@ReadOnlyComposable
fun cashbackPickerColors(): List<Color> =
    List(categoryPalette.size) { cashbackCategoryColors(it).first }
