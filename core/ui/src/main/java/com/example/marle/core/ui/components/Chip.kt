package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.R
import com.example.marle.core.ui.haptics.LocalHaptics

/**
 * Чип по компоненту Figma `chip` (6814:36772), вариант `iconOnly=no`:
 * высота 40, r12, padding 8, подпись `h6` с горизонтальным отступом 4.
 *
 * - выбран: заливка `brand/default`, контент `elements/default`;
 * - не выбран: заливка `neutral/muted`, контент `elements/default`;
 * - disabled: заливка `state-props/disable-bg`, контент `state-props/disable-сontent`.
 */
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val haptics = LocalHaptics.current
    val contentColor = chipContentColor(enabled)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.md))
            .background(chipContainerColor(selected, enabled))
            .toggleable(
                value = selected,
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = { haptics.select(); onClick() }
            )
            .heightIn(min = 40.dp)
            .padding(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingIcon?.let {
            AppIcon24(
                imageVector = it,
                contentDescription = null,
                tint = contentColor
            )
        }

        Text(
            text = text,
            style = FinanceTypography.h6,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.xs)
        )
    }
}

/**
 * Чип-фильтр: та же геометрия, что у [Chip], плюс счётчик и правый слот.
 * В выбранном состоянии справа крестик сброса, в невыбранном — шеврон.
 */
@Composable
fun ChipSelect(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    showResetIcon: Boolean = true,
    selectedCount: Int? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val resetAction = onReset?.takeIf { selected && showResetIcon && enabled }
    val showCountBadge = selected && (selectedCount ?: 0) > 1
    val isUnselected = !selected

    val haptics = LocalHaptics.current
    val contentColor = chipContentColor(enabled)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.md))
            .background(chipContainerColor(selected, enabled))
            .toggleable(
                value = selected,
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = { haptics.select(); onClick() }
            )
            .heightIn(min = 40.dp)
            .padding(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingIcon?.let {
            AppIcon24(
                imageVector = it,
                contentDescription = null,
                tint = contentColor
            )
        }

        Text(
            text = text,
            style = FinanceTypography.h6,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.xs)
        )

        if (showCountBadge) {
            Box(
                modifier = Modifier
                    .height(16.dp)
                    .widthIn(min = 16.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(FinanceTheme.colors.neutralDefault)
                    .padding(horizontal = Spacing.xs),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = selectedCount.toString(),
                    style = FinanceTypography.caption_strong,
                    color = FinanceTheme.colors.neutralOnDefault,
                    maxLines = 1
                )
            }
        }

        if (resetAction != null) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(24.dp)
                    .padding(end = 2.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { resetAction() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AppIcon16(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.reset),
                    tint = contentColor
                )
            }
        } else if (isUnselected) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(24.dp)
                    .padding(end = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                AppIcon16(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = contentColor
                )
            }
        }
    }
}

@Composable
private fun chipContainerColor(selected: Boolean, enabled: Boolean): Color = when {
    !enabled -> FinanceTheme.colors.statePropsDisableBg
    selected -> FinanceTheme.colors.brandDefault
    else -> FinanceTheme.colors.neutralMuted
}

@Composable
private fun chipContentColor(enabled: Boolean): Color =
    if (enabled) FinanceTheme.colors.textDefault else FinanceTheme.colors.statePropsDisableText

@Composable
fun <T> ChipFlow(
    items: List<T>,
    selectedItem: T?,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    textMapper: (T) -> String = { it.toString() },
    trailingContent: @Composable () -> Unit = {}
) {
    ChipsBar(
        modifier = modifier.fillMaxWidth(),
        scrollable = false
    ) {
        items.forEach { item ->
            val isSelected = selectedItem == item
            Chip(
                text = textMapper(item),
                selected = isSelected,
                onClick = { onItemClick(item) }
            )
        }
        trailingContent()
    }
}

@Preview
@Composable
private fun ChipPreview_Selected() {
    MarleTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Chip(text = "Продукты", selected = true, onClick = {})
            Chip(text = "Транспорт", selected = false, onClick = {})
            Chip(text = "Здоровье", selected = false, onClick = {}, enabled = false)
        }
    }
}

@Preview
@Composable
private fun ChipPreview_WithLeadingIcon() {
    MarleTheme {
        Chip(
            text = "Продукты",
            selected = true,
            onClick = {},
            leadingIcon = Icons.Rounded.Star
        )
    }
}

@Preview
@Composable
private fun ChipSelectPreview() {
    MarleTheme {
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
                leadingIcon = Icons.Rounded.Star
            )
        }
    }
}

@Preview
@Composable
private fun ChipFlowPreview() {
    MarleTheme {
        ChipFlow(
            items = listOf("Продукты", "Транспорт", "Развлечения", "Здоровье"),
            selectedItem = "Продукты",
            onItemClick = {}
        )
    }
}
