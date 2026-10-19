package com.example.marle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.example.marle.R
import com.example.marle.data.Bank
import com.example.marle.data.availableColors
import com.example.marle.ui.theme.FinanceTheme
import com.example.marle.ui.theme.FinanceTypography
import com.example.marle.utils.avatarOverflowCount
import com.example.marle.utils.bankStackWidthPx
import kotlin.math.roundToInt

/** Логотип банка: ассет по [Bank.logoKey], иначе фолбэк — круг с первой буквой названия. */
@Composable
fun BankAvatar(bank: Bank, size: Dp, modifier: Modifier = Modifier) {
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
            if (overflow > 0) {
                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(FinanceTheme.colors.backgroundSurface03),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text(
                        text = "+$overflow",
                        style = FinanceTypography.caption,
                        color = FinanceTheme.colors.textSoft
                    )
                }
            }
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
 * Имена файлов совпадают с ключами, которые пишет `bankPresetLogoKey`, но
 * `getIdentifier`-рефлексия не используется — сопоставление задано явно.
 */
private val bankLogoRes: Map<String, Int> = mapOf(
    "logo_tbank" to R.drawable.logo_tbank,
    "logo_sberbank" to R.drawable.logo_sberbank,
    "logo_vtb" to R.drawable.logo_vtb,
    "logo_alfa" to R.drawable.logo_alfa,
    "logo_gazprom" to R.drawable.logo_gazprom,
    "logo_ozon" to R.drawable.logo_ozon,
    "logo_yandex_pay" to R.drawable.logo_yandex_pay,
    "logo_tochka" to R.drawable.logo_tochka,
    "logo_raiffeisen" to R.drawable.logo_raiffeisen,
    "logo_sovcom" to R.drawable.logo_sovcom
)

/** Ассет по ключу; у своих банков ключ пустой → null → фолбэк «цвет + буква». */
private fun bankLogoResOrNull(logoKey: String): Int? = bankLogoRes[logoKey]

private fun bankColor(bank: Bank): Color =
    availableColors[bank.colorIndex.mod(availableColors.size)]
