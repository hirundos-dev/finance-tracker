package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.example.marle.data.Bank
import com.example.marle.core.ui.availableColors
import com.example.marle.core.ui.availableIconsByName
import com.example.marle.core.ui.avatarOverflowCount
import com.example.marle.core.ui.bankStackWidthPx
import kotlin.math.roundToInt

/** Логотип банка: фото, иначе выбранная иконка, иначе ассет по [Bank.logoKey], иначе первая буква. */
@Composable
fun BankAvatar(bank: Bank, size: Dp, modifier: Modifier = Modifier) {
    val photo = rememberVisualImageModel(bank.imagePath)
    val icon = availableIconsByName[bank.iconName]?.icon
    if (photo != null || icon != null) {
        EntityAvatar(
            imageModel = photo,
            icon = icon,
            background = bankColor(bank),
            size = size,
            modifier = modifier,
            shape = CircleShape
        )
    } else {
        Box(modifier = modifier) {
            Avatar(
                imageRes = bankLogoResOrNull(bank.logoKey),
                text = bank.name.take(1),
                size = size.value.toInt(),
                backgroundColor = bankColor(bank),
                textColor = Color.White
            )
        }
    }
}

/** Стопка логотипов с нахлёстом: ширина — не `count × size`, а с учётом перекрытия. */
@Composable
fun BankAvatarStack(
    banks: List<Bank>,
    size: Dp,
    overlap: Dp,
    modifier: Modifier = Modifier,
    maxAvatars: Int = 4
) {
    if (banks.isEmpty()) return
    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx().roundToInt() }
    val overlapPx = with(density) { overlap.toPx().roundToInt() }
    val stepPx = sizePx - overlapPx
    val shown = banks.take(maxAvatars)
    val overflow = avatarOverflowCount(banks.size, maxAvatars)
    val widthPx = bankStackWidthPx(shown.size + if (overflow > 0) 1 else 0, sizePx, overlapPx)

    Layout(
        modifier = modifier
            .width(with(density) { widthPx.toDp() })
            .height(size),
        content = {
            shown.forEach { bank ->
                BankAvatar(bank = bank, size = size)
            }
            AvatarOverflow(count = overflow, size = size)
        }
    ) { measurables, _ ->
        val placeables = measurables.map { it.measure(Constraints.fixed(sizePx, sizePx)) }
        layout(widthPx, sizePx) {
            for (index in placeables.indices.reversed()) {
                placeables[index].placeRelative(x = index * stepPx, y = 0)
            }
        }
    }
}

/**
 * Логотипы преднастроенных банков (120×120 PNG: знак на брендовой плашке).
 * Карта «ключ -> ресурс» генерируется задачей `:app:generateBankLogoMap` из
 * файлов `drawable-nodpi/logo_*.png` и лежит в пакете
 * `com.example.marle.ui.components` (файл `BankLogoRes.kt`).
 */

private fun bankColor(bank: Bank): Color =
    availableColors[bank.colorIndex.mod(availableColors.size)]
