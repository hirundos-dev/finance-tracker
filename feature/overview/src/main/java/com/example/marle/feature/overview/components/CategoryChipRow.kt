package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.ui.buildAvatarRowLayout
import com.example.marle.core.ui.cashbackCategoryColorsOf
import com.example.marle.core.ui.cashbackCategoryIcon
import com.example.marle.data.CashbackCategory

private val ChipSize = 40.dp
private val ChipOverlap = 8.dp
private val CounterHorizontalPadding = 6.dp

/**
 * Ряд чипов категорий кешбэка (Figma: 40×40, r16, шаг 32 — нахлёст 8)
 * с бейджем «+N» при переполнении ряда.
 *
 * [maxSlots] — сколько элементов помещается в ряд **вместе с бейджем**:
 * по макету максимум 6 — 5 категорий и блок «+N».
 */
@Composable
fun CategoryChipRow(
    categories: List<CashbackCategory>,
    modifier: Modifier = Modifier,
    maxSlots: Int = 6,
) {
    if (categories.isEmpty()) return
    val layout = buildAvatarRowLayout(categories.size, maxSlots)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(-ChipOverlap)
    ) {
        categories.take(layout.visible).forEach { category ->
            CategoryChip(category = category)
        }
        CounterBadge(count = layout.overflow)
    }
}

@Composable
private fun CategoryChip(category: CashbackCategory, size: Dp = ChipSize) {
    val (background, foreground) = cashbackCategoryColorsOf(category)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = cashbackCategoryIcon(category),
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Чип переполнения «+N»: тот же радиус и высота, что у категорий; шире 40 — по числу. */
@Composable
private fun CounterBadge(count: Int, size: Dp = ChipSize) {
    if (count <= 0) return
    val colors = FinanceTheme.colors
    Box(
        modifier = Modifier
            .height(size)
            .widthIn(min = size)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.neutralMuted)
            .padding(horizontal = CounterHorizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+$count",
            style = FinanceTypography.numberXL_strong,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}
