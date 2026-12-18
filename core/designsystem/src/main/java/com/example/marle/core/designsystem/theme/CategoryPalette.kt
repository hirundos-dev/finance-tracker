package com.example.marle.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Палитра категорий — из группы Figma `additional` (см. [AdditionalPalette]):
 * 17 оттенков, каждый по 2 ступени на тему.
 *
 * Светлая тема берёт фон `mute` / иконку `soft`, тёмная — те же роли из dark-режима:
 * подложка всегда `mute`, иконка всегда `soft` (как в `widgetCashback`).
 *
 * Пара «фон / иконка» — не константа: роли легко поменять по одной,
 * форма не завязана на конкретные значения.
 */
@Immutable
data class CategoryColors(
    val lightBackground: Color,
    val lightForeground: Color,
    val darkBackground: Color,
    val darkForeground: Color
)

private fun AdditionalColors.toCategoryColors() = CategoryColors(
    lightBackground = lightMute,
    lightForeground = lightSoft,
    darkBackground = darkMute,
    darkForeground = darkSoft
)

/** Порядок палитр — как в Figma. Категория берёт цвет по кругу: `index mod palette.size`. */
val categoryPalette: List<CategoryColors> = AdditionalPalette.all.map { it.toCategoryColors() }

/** Цвета кружка сущности для текущей темы: фон (`mute`) и иконка (`soft`). */
@Composable
@ReadOnlyComposable
fun categoryColors(colorIndex: Int): Pair<Color, Color> {
    val colors = categoryPalette[colorIndex.mod(categoryPalette.size)]
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (dark) colors.darkBackground to colors.darkForeground
    else colors.lightBackground to colors.lightForeground
}

/** Фоны палитры по индексу — для пикера цвета. */
@Composable
@ReadOnlyComposable
fun categoryPickerColors(): List<Color> =
    List(categoryPalette.size) { categoryColors(it).first }
