package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.compositeOver
import com.example.financetrackercompose.ui.theme.ensureTextContrast
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

@Composable
fun UniversalCell(
    icon: (@Composable () -> Unit)? = null,
    iconBackground: Color = FinanceTheme.colors.brandMuted,
    title: String,
    subtitle: String? = null,
    value: String,
    valueColor: Color = FinanceTheme.colors.textDefault,
    valueContent: (@Composable () -> Unit)? = null,
    tagText: String? = null,
    tagColor: Color = FinanceTheme.colors.warningDefault,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    startPadding: Dp = Spacing.md,
    endPadding: Dp = Spacing.md,
    verticalPadding: Dp = Spacing.ms,
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable { onClick() }
    } else {
        modifier
    }

    Card(
        modifier = cardModifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg)),
        colors = CardDefaults.cardColors(
            containerColor = FinanceTheme.colors.backgroundSurface01
        ),
        elevation = CardDefaults.cardElevation(FinanceTheme.elevations.xsmall)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = startPadding,
                    end = endPadding,
                    top = verticalPadding,
                    bottom = verticalPadding
                ),
            verticalAlignment = if (subtitle != null) Alignment.Top else Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(Radius.lg))
                        .background(iconBackground),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
                Spacer(modifier = Modifier.width(Spacing.sm))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Text(
                    text = title,
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textDefault,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = FinanceTypography.caption,
                        color = FinanceTheme.colors.textSoft
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    if (valueContent != null) {
                        valueContent()
                    } else {
                        Text(
                            text = value,
                            style = FinanceTypography.label1_strong,
                            color = valueColor
                        )
                    }
                    if (tagText != null) {
                        CellTag(text = tagText, color = tagColor)
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = FinanceTheme.colors.errorDefault,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun CellTag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val bgColor = color.copy(alpha = 0.15f)
    val effectiveBg = compositeOver(bgColor, MaterialTheme.colorScheme.surface)
    val textColor = ensureTextContrast(color, effectiveBg)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Radius.full),
        color = bgColor
    ) {
        Text(
            text = text,
            style = FinanceTypography.caption,
            color = textColor,
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs)
        )
    }
}

@Preview
@Composable
private fun UniversalCellPreview_WithIcon() {
    FinanceTrackerTheme {
        UniversalCell(
            icon = { Icon(Icons.Default.Delete, null) },
            title = "Продукты",
            subtitle = "Вчера",
            value = "1 250 ₽"
        )
    }
}

@Preview
@Composable
private fun UniversalCellPreview_Simple() {
    FinanceTrackerTheme {
        UniversalCell(
            title = "Зарплата",
            value = "85 000 ₽",
            tagText = "Доход",
            tagColor = FinanceTheme.colors.successDefault
        )
    }
}
