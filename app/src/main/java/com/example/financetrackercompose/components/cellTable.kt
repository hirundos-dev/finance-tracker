// com/example/financetrackercompose/components/UniversalCell.kt

package com.example.financetrackercompose.components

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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography


/**
 * Универсальная ячейка для списков
 * @param icon Иконка слева (или null)
 * @param iconBackground Цвет фона иконки
 * @param title Основной текст (заголовок)
 * @param subtitle Дополнительный текст (подзаголовок)
 * @param value Основное значение (сумма, число)
 * @param valueColor Цвет основного значения
 * @param tagText Текст тега (опционально)
 * @param tagColor Цвет тега
 * @param onClick Обработчик нажатия
 */
@Composable
fun UniversalCell(
    icon: (@Composable () -> Unit)? = null,
    iconBackground: Color = FinanceTheme.colors.brandMuted,
    title: String,
    subtitle: String? = null,
    value: String,
    valueColor: Color = FinanceTheme.colors.textDefault,
    tagText: String? = null,
    tagColor: Color = FinanceTheme.colors.warningDefault,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    startPadding: Dp = 16.dp,
    endPadding: Dp = 16.dp,
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable { onClick() }
    } else {
        modifier
    }

    Card(
        modifier = cardModifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),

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
                    end = endPadding
                ),
            verticalAlignment = Alignment.Top
        ) {

            // Левая часть: иконка
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 16.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(iconBackground),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
                Spacer(modifier = Modifier.width(12.dp))
            }


            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically

            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top

                ) {

                    // Центральная часть: заголовок и подзаголовок
                    Column(
                        modifier = if (icon != null) Modifier.weight(1f) else Modifier,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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

                    // Правая часть: значение, тег, кнопка удаления
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = value,
                                style = FinanceTypography.label1_strong,
                                color = valueColor
                            )

                            if (tagText != null) {
                                Tag(
                                    text = tagText,
                                    color = tagColor
                                )
                            }
                        }

                        if (onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(36.dp)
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
    }
}

// Компонент тега (таблетка)
@Composable
fun Tag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val bgColor = color.copy(alpha = 0.15f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            style = FinanceTypography.caption,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
