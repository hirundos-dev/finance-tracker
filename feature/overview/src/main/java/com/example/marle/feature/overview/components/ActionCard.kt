package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing

/**
 * Карточка-действие (Figma `wrapper`, 328×76, r20): иконка 40, заголовок 16/24
 * SemiBold, подпись 14/20. Пока не нажимается — блоки без данных пустые.
 */
@Composable
fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    val shape = RoundedCornerShape(Radius.btn)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
            .clip(shape)
            .background(colors.backgroundElevated01)
            .padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.neutralMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textDefault,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(Spacing.ms))
        Column {
            Text(
                text = title,
                style = FinanceTypography.h5,
                color = colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = FinanceTypography.body2,
                color = colors.textSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
