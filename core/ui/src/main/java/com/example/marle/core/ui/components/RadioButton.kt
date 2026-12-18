package com.example.marle.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.ui.haptics.LocalHaptics

private val RadioBoxSize = 24.dp
private val RadioDotSize = 12.dp
private val RadioBorderWidth = 2.dp
private val RadioLabelGap = 8.dp

@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true
) {
    val haptics = LocalHaptics.current
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> FinanceTheme.colors.neutralMuted
            selected -> FinanceTheme.colors.brandDefault
            else -> FinanceTheme.colors.outlineDefault
        },
        label = "radioBorder"
    )

    val dotSize by animateDpAsState(
        targetValue = if (selected) RadioDotSize else 0.dp,
        label = "dotSize"
    )

    // onClick = null — визуальный режим: радиокнопка внутри кликабельного контейнера
    // (семантику роли/selected несёт родитель, чтобы не плодить фокус-таргеты).
    val rowModifier = if (onClick != null) {
        modifier
            .clip(CircleShape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = { haptics.select(); onClick() }
            )
    } else {
        modifier.clip(CircleShape)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(RadioBoxSize)
                .clip(CircleShape)
                .background(
                    if (selected && enabled) FinanceTheme.colors.brandDefault
                    else FinanceTheme.colors.backgroundNone
                )
                .border(RadioBorderWidth, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(FinanceTheme.colors.brandOnDefault)
            )
        }

        if (label != null) {
            Spacer(modifier = Modifier.width(RadioLabelGap))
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
private fun RadioButtonPreview_Selected() {
    MarleTheme {
        RadioButton(selected = true, onClick = {}, label = "Выбрано")
    }
}

@Preview
@Composable
private fun RadioButtonPreview_Unselected() {
    MarleTheme {
        RadioButton(selected = false, onClick = {}, label = "Не выбрано")
    }
}
