package com.example.marle.feature.overview.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing

/**
 * Компактная плитка главного экрана (Figma `7081:37434`, 160×72, r24):
 * круглый визуал 40 слева, заголовок 16/24 SemiBold и подпись 12/16 справа.
 * Для плитки цели вместо иконки передаётся [progress] — кольцо общего прогресса.
 */
@Composable
fun MetricTile(
    title: String,
    subtitle: String,
    icon: ImageVector? = null,
    progress: Float? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = FinanceTheme.colors
    val shape = RoundedCornerShape(Radius.xl)
    Row(
        modifier = modifier
            .height(72.dp)
            .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
            .clip(shape)
            .background(colors.backgroundElevated01)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (progress != null) {
            GoalProgressRing(progress = progress, modifier = Modifier.size(40.dp))
        } else if (icon != null) {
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
        }
        Spacer(Modifier.width(Spacing.sm))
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
                style = FinanceTypography.caption,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Кольцо общего прогресса по всем целям: светлый трек и зелёное заполнение. */
@Composable
private fun GoalProgressRing(progress: Float, modifier: Modifier = Modifier) {
    val colors = FinanceTheme.colors
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val stroke = 8.dp.toPx()
        val inset = stroke / 2f
        val arcTopLeft = Offset(inset, inset)
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(
            color = colors.successMuted,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = stroke)
        )
        if (progress > 0f) {
            drawArc(
                color = colors.successDefault,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke)
            )
        }
    }
}
