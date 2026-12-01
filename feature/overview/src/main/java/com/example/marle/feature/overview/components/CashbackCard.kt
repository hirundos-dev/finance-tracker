package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.buildAvatarRowLayout
import com.example.marle.core.ui.cashbackCategoryColorsOf
import com.example.marle.core.ui.cashbackCategoryIcon
import com.example.marle.core.ui.cashbackCategoryLabel
import com.example.marle.feature.overview.R
import com.example.marle.utils.CashbackGroup
import com.example.marle.utils.sortGroupsByBestPercent

/**
 * Виджет кешбэка по макету `widgetCashback` (Figma `7138:22957`, состояния
 * `7139:72852`, `7139:72932`, `7139:72972`): карточка 328×92, `pad=16`, r20,
 * заголовок 16/24, описание 12/16 в две строки, стопка из трёх круглых аватаров
 * 40 (r999, шаг 24) и бейдж скрытых категорий `+N`. Карточка целиком открывает
 * экран кешбэка.
 */
@Composable
fun CashbackCard(
    groups: List<CashbackGroup>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    val shape = RoundedCornerShape(Radius.btn)
    val sorted = remember(groups) { sortGroupsByBestPercent(groups) }
    val layout = buildAvatarRowLayout(sorted.size, maxSlots = 4)
    val description = if (sorted.isEmpty()) {
        stringResource(R.string.cashback_widget_empty)
    } else {
        sorted.map { cashbackCategoryLabel(it.category) }.joinToString(", ")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
            .clip(shape)
            .background(colors.backgroundElevated01)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = stringResource(R.string.cashback_widget_title),
                style = FinanceTypography.h5,
                color = colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = FinanceTypography.caption,
                color = colors.textSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (sorted.isNotEmpty()) {
            Spacer(Modifier.width(Spacing.sm))
            Row(
                horizontalArrangement = Arrangement.spacedBy((-16).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                sorted.take(layout.visible).forEach { group ->
                    val (background, foreground) = cashbackCategoryColorsOf(group.category)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(background),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = cashbackCategoryIcon(group.category),
                            contentDescription = null,
                            tint = foreground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                if (layout.overflow > 0) {
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .widthIn(min = 40.dp)
                            .clip(CircleShape)
                            .background(colors.neutralMuted)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+${layout.overflow}",
                            style = FinanceTypography.numberXL_strong,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}
