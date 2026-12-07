package com.example.marle.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.ui.haptics.LocalHaptics

private val CheckboxBoxSize = 24.dp
// Figma `checkbox` (`6992:33933`): внешний бокс 24, поле 20×20 с отступом 2 — рамка
// 2 dp рисуется по 20-й плашке, а не по всей области касания.
private val CheckboxFieldSize = 20.dp
private val CheckboxBorderWidth = 2.dp

@Composable
fun Checkbox(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    error: Boolean = false
) {
    val haptics = LocalHaptics.current
    val backgroundColor by animateColorAsState(
        targetValue = when {
            // В макете disabled-варианты (и выбранный, и пустой) — `state-props/disable-bg`.
            !enabled -> FinanceTheme.colors.statePropsDisableBg
            selected -> FinanceTheme.colors.brandDefault
            else -> Color.Transparent
        },
        label = "checkboxBg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> FinanceTheme.colors.outlineDefault
            error -> FinanceTheme.colors.errorHard
            selected -> FinanceTheme.colors.brandDefault
            else -> FinanceTheme.colors.outlineDefault
        },
        label = "checkboxBorder"
    )

    val checkColor = if (enabled) {
        FinanceTheme.colors.brandOnDefault
    } else {
        FinanceTheme.colors.statePropsDisableText
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.xs))
            .toggleable(
                value = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { haptics.select(); onClick() }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(CheckboxBoxSize),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(CheckboxFieldSize)
                    .clip(RoundedCornerShape(Radius.xs))
                    .background(backgroundColor)
                    .border(CheckboxBorderWidth, borderColor, RoundedCornerShape(Radius.xs)),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    AppIcon16(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = checkColor
                    )
                }
            }
        }

        if (label != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = FinanceTypography.body2,
                color = if (enabled) FinanceTheme.colors.textDefault else FinanceTheme.colors.textMuted
            )
        }
    }
}

@Preview
@Composable
private fun CheckboxPreview_Checked() {
    MarleTheme {
        Checkbox(selected = true, onClick = {}, label = "Выбрано")
    }
}

@Preview
@Composable
private fun CheckboxPreview_Unchecked() {
    MarleTheme {
        Checkbox(selected = false, onClick = {}, label = "Не выбрано")
    }
}