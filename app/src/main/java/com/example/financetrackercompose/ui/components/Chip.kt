package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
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
    leadingIcon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.full))
            .background(
                color = if (selected) FinanceTheme.colors.neutralDefault else FinanceTheme.colors.backgroundSurface03
            )
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onValueChange = { onClick() }
            )
            .padding(horizontal = Spacing.ms)
            .height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        leadingIcon?.let {
            AppIcon24(
                imageVector = it,
                contentDescription = null,
                tint = if (selected) FinanceTheme.colors.neutralOnDefault else FinanceTheme.colors.textDefault
            )
        }

        Text(
            text = text,
            style = FinanceTypography.caption,
            color = if (selected) FinanceTheme.colors.neutralOnDefault else FinanceTheme.colors.textDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ChipSelect(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    showResetIcon: Boolean = true,
    selectedCount: Int? = null,
    leadingIcon: ImageVector? = null
) {
    val resetAction = onReset?.takeIf { selected && showResetIcon }
    val showCountBadge = selected && (selectedCount ?: 0) > 1
    val isUnselected = !selected

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.full))
            .background(
                color = if (selected) FinanceTheme.colors.neutralDefault else FinanceTheme.colors.backgroundSurface03
            )
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onValueChange = { onClick() }
            )
            .padding(horizontal = Spacing.ms)
            .height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        leadingIcon?.let {
            AppIcon24(
                imageVector = it,
                contentDescription = null,
                tint = if (selected) FinanceTheme.colors.neutralOnDefault else FinanceTheme.colors.textDefault
            )
        }

        Text(
            text = text,
            style = FinanceTypography.caption,
            color = if (selected) FinanceTheme.colors.neutralOnDefault else FinanceTheme.colors.textDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (showCountBadge) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.full))
                    .background(FinanceTheme.colors.neutralOnDefault)
                    .padding(horizontal = Spacing.xs)
                    .height(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = selectedCount.toString(),
                    style = FinanceTypography.caption,
                    color = FinanceTheme.colors.neutralDefault,
                    maxLines = 1
                )
            }
        }

        if (resetAction != null) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = { resetAction() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AppIcon16(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.reset),
                    tint = FinanceTheme.colors.neutralOnDefault.copy(alpha = 0.7f)
                )
            }
        } else if (isUnselected) {
            AppIcon16(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = FinanceTheme.colors.textSoft
            )
        }
    }
}

@Composable
fun <T> ChipFlow(
    items: List<T>,
    selectedItem: T?,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    textMapper: (T) -> String = { it.toString() }
) {
    BarCloud(modifier = modifier.fillMaxWidth()) {
        items.forEach { item ->
            val isSelected = selectedItem == item
            Chip(
                text = textMapper(item),
                selected = isSelected,
                onClick = { onItemClick(item) }
            )
        }
    }
}

@Preview
@Composable
private fun ChipPreview_Selected() {
    FinanceTrackerTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Chip(text = "Продукты", selected = true, onClick = {})
            Chip(text = "Транспорт", selected = false, onClick = {})
        }
    }
}

@Preview
@Composable
private fun ChipPreview_WithLeadingIcon() {
    FinanceTrackerTheme {
        Chip(
            text = "Продукты",
            selected = true,
            onClick = {},
            leadingIcon = Icons.Default.Star
        )
    }
}

@Preview
@Composable
private fun ChipSelectPreview() {
    FinanceTrackerTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ChipSelect(text = "Все", selected = false, onClick = {})
            ChipSelect(text = "Универсальный", selected = true, onClick = {}, onReset = {})
            ChipSelect(text = "Тип операции", selected = true, onClick = {}, onReset = {}, selectedCount = 3)
            ChipSelect(
                text = "Категории",
                selected = true,
                onClick = {},
                onReset = {},
                selectedCount = 5,
                leadingIcon = Icons.Default.Star
            )
        }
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