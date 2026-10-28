package com.example.marle.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Палитра для выбора цвета категории/цели/банка.
 *
 * Живёт в `:core:ui`, потому что используется и UI-пикерами (цветные кружки),
 * и presentation-слоем (`:core:presentation`), который хранит только индекс цвета.
 * Порядок важен: индекс сохраняется в БД, поэтому менять/переставлять цвета
 * можно только вместе с миграцией.
 */
val availableColors = listOf(
    Color(0xFFEF4444),  // Red 500
    Color(0xFFF97316),  // Orange 500
    Color(0xFFF59E0B),  // Amber 500
    Color(0xFFEAB308),  // Yellow 500
    Color(0xFF84CC16),  // Lime 500
    Color(0xFF22C55E),  // Green 500
    Color(0xFF10B981),  // Emerald 500
    Color(0xFF14B8A6),  // Teal 500
    Color(0xFF06B6D4),  // Cyan 500
    Color(0xFF0EA5E9),  // Sky 500
    Color(0xFF3B82F6),  // Blue 500
    Color(0xFF6366F1),  // Indigo 500
    Color(0xFF8B5CF6),  // Violet 500
    Color(0xFFA855F7),  // Purple 500
    Color(0xFFD946EF),  // Fuchsia 500
    Color(0xFFEC4899),  // Pink 500
    Color(0xFFF43F5E),  // Rose 500
    Color(0xFF64748B),  // Slate 500
    Color(0xFF78716C),  // Stone 500
    Color(0xFF71717A),  // Zinc 500
    Color(0xFFA3A3A3),  // Neutral
    Color(0xFF52525B)   // Zinc 600
)

/** Тот же порядок, что и [availableColors], но в ARGB для не-Compose слоёв. */
val availableColorLongs: List<Long> = availableColors.map { it.toArgb().toLong() }
