package com.example.marle.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Spacing

/**
 * Строка сущности по компоненту дизайн-системы `actionCard` (Figma `6992:34027`):
 * аватар 40, название 16/24 Regular, опциональный хвост справа (чекбокс 24,
 * кнопка удаления 40).
 *
 * Высота 64, аватар занимает 52 dp вместе с зазором, хвост — столько же,
 * поэтому на карточке шириной 328 с полями 16 у названия ровно 192 dp.
 * [onLongClick] нужен категориям и банкам, где удаление живёт на долгом нажатии.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EntityRow(
    avatar: @Composable () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null
) {
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.ms)
    ) {
        avatar()
        Text(
            text = title,
            style = FinanceTypography.label1,
            color = FinanceTheme.colors.textDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Box(
                modifier = Modifier.width(40.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                trailing()
            }
        }
    }
}
