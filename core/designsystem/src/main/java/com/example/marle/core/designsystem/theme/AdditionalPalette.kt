package com.example.marle.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Дополнительная палитра — группа `additional` из Figma Palka UI:
 * 17 оттенков по 2 ступени (`soft`, `mute`) в двух темах.
 *
 * Назначение — окрашивание сущностей, у которых нет семантической роли:
 * категории, иконки кэшбэка и т.п. В Figma пара используется как
 * подложка `mute` + иконка `soft`.
 *
 * Как и примитивы `simple`, эти цвета не используются в фичах напрямую —
 * только через `categoryPalette` и подобные сборки.
 */
@Immutable
data class AdditionalColors(
    val lightSoft: Color,
    val lightMute: Color,
    val darkSoft: Color,
    val darkMute: Color
)

/** Порядок оттенков — как в Figma. */
object AdditionalPalette {
    val ruby = AdditionalColors(
        lightSoft = Color(0xFFFBBECF), lightMute = Color(0xFFFEE6EC),
        darkSoft = Color(0xFF772E49), darkMute = Color(0xFF381521)
    )
    val carmine = AdditionalColors(
        lightSoft = Color(0xFFFEBFC1), lightMute = Color(0xFFFFE6E7),
        darkSoft = Color(0xFF7A2E37), darkMute = Color(0xFF3A1519)
    )
    val vermilion = AdditionalColors(
        lightSoft = Color(0xFFFDC1B3), lightMute = Color(0xFFFFE7E1),
        darkSoft = Color(0xFF7A3121), darkMute = Color(0xFF3A170F)
    )
    val copper = AdditionalColors(
        lightSoft = Color(0xFFF8C5A5), lightMute = Color(0xFFFDE9DC),
        darkSoft = Color(0xFF753800), darkMute = Color(0xFF371A04)
    )
    val saffron = AdditionalColors(
        lightSoft = Color(0xFFECCC9C), lightMute = Color(0xFFF8EBD9),
        darkSoft = Color(0xFF654400), darkMute = Color(0xFF301F00)
    )
    val lichen = AdditionalColors(
        lightSoft = Color(0xFFDCD39C), lightMute = Color(0xFFF1EED9),
        darkSoft = Color(0xFF564C00), darkMute = Color(0xFF292300)
    )
    val moss = AdditionalColors(
        lightSoft = Color(0xFFCBD9A4), lightMute = Color(0xFFEAF0DB),
        darkSoft = Color(0xFF455200), darkMute = Color(0xFF1F2602)
    )
    val fern = AdditionalColors(
        lightSoft = Color(0xFFB9DEB1), lightMute = Color(0xFFE4F2E0),
        darkSoft = Color(0xFF27581C), darkMute = Color(0xFF12290D)
    )
    val viridian = AdditionalColors(
        lightSoft = Color(0xFFABE0BE), lightMute = Color(0xFFDFF3E5),
        darkSoft = Color(0xFF005B33), darkMute = Color(0xFF032B16)
    )
    val jade = AdditionalColors(
        lightSoft = Color(0xFF9EE2D0), lightMute = Color(0xFFDAF4EC),
        darkSoft = Color(0xFF00594A), darkMute = Color(0xFF002A22)
    )
    val lagoon = AdditionalColors(
        lightSoft = Color(0xFF98E1E3), lightMute = Color(0xFFD8F3F4),
        darkSoft = Color(0xFF005759), darkMute = Color(0xFF00292A)
    )
    val glacier = AdditionalColors(
        lightSoft = Color(0xFF9BDEF1), lightMute = Color(0xFFD9F2FA),
        darkSoft = Color(0xFF005566), darkMute = Color(0xFF002831)
    )
    val cobalt = AdditionalColors(
        lightSoft = Color(0xFFA9D8FE), lightMute = Color(0xFFDEF0FF),
        darkSoft = Color(0xFF004F7E), darkMute = Color(0xFF04253C)
    )
    val iris = AdditionalColors(
        lightSoft = Color(0xFFBED1FF), lightMute = Color(0xFFE6EDFF),
        darkSoft = Color(0xFF334784), darkMute = Color(0xFF17213E)
    )
    val violet = AdditionalColors(
        lightSoft = Color(0xFFD2CAFE), lightMute = Color(0xFFEDEAFF),
        darkSoft = Color(0xFF4D3E7F), darkMute = Color(0xFF241D3C)
    )
    val orchid = AdditionalColors(
        lightSoft = Color(0xFFE6C3F1), lightMute = Color(0xFFF5E7FA),
        darkSoft = Color(0xFF633670), darkMute = Color(0xFF2E1934)
    )
    val cerise = AdditionalColors(
        lightSoft = Color(0xFFF4BFDF), lightMute = Color(0xFFFBE6F2),
        darkSoft = Color(0xFF70305B), darkMute = Color(0xFF35162A)
    )

    val all: List<AdditionalColors> = listOf(
        ruby, carmine, vermilion, copper, saffron, lichen, moss, fern, viridian,
        jade, lagoon, glacier, cobalt, iris, violet, orchid, cerise
    )
}
