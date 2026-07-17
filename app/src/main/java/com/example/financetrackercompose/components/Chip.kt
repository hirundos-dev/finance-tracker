package com.example.financetrackercompose.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "chip_scale"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(32.dp))
            .background(
                color = if (selected) FinanceTheme.colors.brandDefault else FinanceTheme.colors.backgroundSurface03
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = text,
            style = if (selected) FinanceTypography.caption_strong else FinanceTypography.caption,
            color = if (selected) FinanceTheme.colors.brandOnDefault else FinanceTheme.colors.textDefault,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
        )

        if (selected && onReset != null) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.reset),
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onReset() }
            )
        }
    }
}

/**
 * Внутренний компонент для ChipContainer
 */
@Composable
private fun ChipItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showResetIcon: Boolean = false,
    onReset: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "chip_scale"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(32.dp))
            .background(
                color = if (selected) FinanceTheme.colors.brandDefault else FinanceTheme.colors.backgroundSurface03
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (!selected || !showResetIcon) {
                    onClick()
                }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = text,
            style = if (selected) FinanceTypography.caption_strong else FinanceTypography.caption,
            color = if (selected) FinanceTheme.colors.brandOnDefault else FinanceTheme.colors.textDefault
        )

        if (selected && showResetIcon && onReset != null) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.reset),
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .size(16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onReset() }
            )
        }
    }
}

/**
 * Режимы отображения чипсов
 */
enum class ChipLayoutMode {
    FLOW,      // Перенос на новую строку (каскад)
    HORIZONTAL // Горизонтальный скролл
}

/**
 * Универсальный контейнер для чипсов
 * @param allowReset - разрешить сброс выбранного элемента через крестик
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun <T> ChipContainer(
    items: List<T>,
    selectedItem: T?,
    onItemClick: (T) -> Unit,
    mode: ChipLayoutMode = ChipLayoutMode.FLOW,
    modifier: Modifier = Modifier,
    textMapper: (T) -> String = { it.toString() },
    allowReset: Boolean = false,
    onReset: (() -> Unit)? = null
) {
    when (mode) {
        ChipLayoutMode.FLOW -> {
            androidx.compose.foundation.layout.FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { item ->
                    val isSelected = selectedItem == item
                    ChipItem(
                        text = textMapper(item),
                        selected = isSelected,
                        onClick = { onItemClick(item) },
                        showResetIcon = allowReset && isSelected,
                        onReset = onReset
                    )
                }
            }
        }
        ChipLayoutMode.HORIZONTAL -> {
            LazyRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                items(items) { item ->
                    val isSelected = selectedItem == item
                    ChipItem(
                        text = textMapper(item),
                        selected = isSelected,
                        onClick = { onItemClick(item) },
                        showResetIcon = allowReset && isSelected,
                        onReset = onReset
                    )
                }
            }
        }
    }
}

// Обновленные функции для обратной совместимости
@Composable
fun <T> ChipFlow(
    items: List<T>,
    selectedItem: T?,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    textMapper: (T) -> String = { it.toString() },
    allowReset: Boolean = false,
    onReset: (() -> Unit)? = null
) {
    ChipContainer(
        items = items,
        selectedItem = selectedItem,
        onItemClick = onItemClick,
        mode = ChipLayoutMode.FLOW,
        modifier = modifier,
        textMapper = textMapper,
        allowReset = allowReset,
        onReset = onReset
    )
}

@Composable
fun <T> ChipBar(
    items: List<T>,
    selectedItem: T?,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    textMapper: (T) -> String = { it.toString() },
    allowReset: Boolean = false,
    onReset: (() -> Unit)? = null
) {
    ChipContainer(
        items = items,
        selectedItem = selectedItem,
        onItemClick = onItemClick,
        mode = ChipLayoutMode.HORIZONTAL,
        modifier = modifier,
        textMapper = textMapper,
        allowReset = allowReset,
        onReset = onReset
    )
}