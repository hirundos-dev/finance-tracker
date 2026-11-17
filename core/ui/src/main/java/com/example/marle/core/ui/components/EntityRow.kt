package com.example.marle.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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

/** `fsu.cellLeft`: аватар 40 и 12 dp до текста. */
private val LeftSlotWidth = 52.dp

/** `fsu.cellRight`: 16 dp от текста, содержимое 24 и 12 dp до края строки. */
private val RightSlotWidth = 52.dp
private val RightSlotEndPadding = Spacing.ms

/**
 * Строка сущности по компоненту дизайн-системы `actionCard` (Figma `6986:32572`):
 * слева аватар 40, в центре название 16/24 Regular, справа опциональный хвост
 * (чекбокс 24, кнопка удаления 40).
 *
 * Ширины слотов взяты у макета: 52 dp слева (аватар + зазор) и 52 dp справа
 * (зазор 16 + содержимое 24 + поле 12). На карточке шириной 328 с полями 16
 * у названия остаётся 224 dp без хвоста и 176 dp с ним. Высота строки 64 dp.
 * Кнопка удаления занимает всю ширину правого слота (40), поэтому её круг
 * стоит в 12 dp от края.
 *
 * [onClick] и [onLongClick] необязательны: без них строка остаётся статичной
 * карточкой (например, банк в итоговом шаге визарда).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EntityRow(
    avatar: @Composable () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickModifier = when {
        onClick == null -> Modifier
        onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        else -> Modifier.clickable(onClick = onClick)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(clickModifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(LeftSlotWidth),
            contentAlignment = Alignment.CenterStart
        ) {
            avatar()
        }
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
                modifier = Modifier
                    .width(RightSlotWidth)
                    .padding(end = RightSlotEndPadding),
                contentAlignment = Alignment.CenterEnd
            ) {
                trailing()
            }
        }
    }
}
