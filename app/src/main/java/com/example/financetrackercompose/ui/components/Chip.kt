package com.example.financetrackercompose.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    showResetIcon: Boolean = true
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
            .clip(RoundedCornerShape(Radius.full))
            .background(
                color = if (selected) FinanceTheme.colors.brandDefault else FinanceTheme.colors.backgroundSurface03
            )
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = { onClick() }
            )
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = text,
            style = if (selected) FinanceTypography.caption_strong else FinanceTypography.caption,
            color = if (selected) FinanceTheme.colors.brandOnDefault else FinanceTheme.colors.textDefault
        )

        if (onReset != null) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .then(
                        if (selected) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onReset() }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected && showResetIcon) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.reset),
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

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
            .clip(RoundedCornerShape(Radius.full))
            .background(
                color = if (selected) FinanceTheme.colors.brandDefault else FinanceTheme.colors.backgroundSurface03
            )
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = { if (!selected || !showResetIcon) onClick() }
            )
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = text,
            style = if (selected) FinanceTypography.caption_strong else FinanceTypography.caption,
            color = if (selected) FinanceTheme.colors.brandOnDefault else FinanceTheme.colors.textDefault
        )

        if (selected && showResetIcon && onReset != null) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onReset() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.reset),
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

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
    BarCloud(modifier = modifier.fillMaxWidth()) {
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
    Bar(modifier = modifier.fillMaxWidth()) {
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

@Preview
@Composable
private fun ChipPreview_Selected() {
    FinanceTrackerTheme {
        Chip(text = "Продукты", selected = true, onClick = {})
    }
}

@Preview
@Composable
private fun ChipPreview_Unselected() {
    FinanceTrackerTheme {
        Chip(text = "Транспорт", selected = false, onClick = {})
    }
}

@Preview
@Composable
private fun ChipFlowPreview() {
    FinanceTrackerTheme {
        ChipFlow(
            items = listOf("Продукты", "Транспорт", "Развлечения", "Здоровье"),
            selectedItem = "Продукты",
            onItemClick = {}
        )
    }
}
