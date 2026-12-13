package com.example.marle.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.compositeOver
import com.example.marle.core.designsystem.theme.ensureTextContrast
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.CellTag
import com.example.marle.core.ui.R as CoreUiR

@Composable
fun UniversalCell(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    iconBackground: Color = FinanceTheme.colors.brandMuted,
    /** Фото оформления (файл или content://). Приоритетнее [icon]. */
    imageModel: Any? = null,
    /** Локальный логотип предустановки. Приоритетнее [icon], но ниже [imageModel]. */
    imageRes: Int? = null,
    subtitle: String? = null,
    /** Типографика подписи. По умолчанию `caption`; списки операций передают `label2` (макет: 14/20). */
    subtitleStyle: TextStyle = FinanceTypography.caption,
    valueColor: Color = FinanceTheme.colors.textDefault,
    /** Типографика суммы. По умолчанию `label1_strong`; списки операций — `numberL_strong`. */
    valueStyle: TextStyle = FinanceTypography.label1_strong,
    valueContent: (@Composable () -> Unit)? = null,
    tagText: String? = null,
    tagColor: Color = FinanceTheme.colors.warningDefault,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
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
            containerColor = FinanceTheme.colors.backgroundElevated01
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
            if (icon != null || imageModel != null || imageRes != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(iconBackground),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        imageModel != null -> AsyncImage(
                            model = imageModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        imageRes != null -> Image(
                            painter = painterResource(id = imageRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> icon?.invoke()
                    }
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
                        style = subtitleStyle,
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
                            style = valueStyle,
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
                        AppIcon24(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(CoreUiR.string.delete),
                            tint = FinanceTheme.colors.errorDefault
                        )
                    }
                }
            }
        }
    }
}


@Preview
@Composable
private fun UniversalCellPreview_WithIcon() {
    MarleTheme {
        UniversalCell(
            icon = { AppIcon24(Icons.Rounded.Delete, null) },
            title = "Продукты",
            subtitle = "Вчера",
            value = "1 250 ₽"
        )
    }
}

@Preview
@Composable
private fun UniversalCellPreview_Simple() {
    MarleTheme {
        UniversalCell(
            title = "Зарплата",
            value = "85 000 ₽",
            tagText = "Доход",
            tagColor = FinanceTheme.colors.successDefault
        )
    }
}
