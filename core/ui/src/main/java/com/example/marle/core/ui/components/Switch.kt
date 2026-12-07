package com.example.marle.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.ui.haptics.LocalHaptics

private val SwitchThumbSize = 20.dp
private val SwitchTrackWidth = 40.dp
private val SwitchTrackHeight = 24.dp
private val SwitchThumbCheckedOffset = 18.dp
private val SwitchThumbUncheckedOffset = 2.dp

@Composable
fun Switch(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true
) {
    val haptics = LocalHaptics.current
    val trackColor by animateColorAsState(
        targetValue = when {
            // Figma `switch` (`7121:37238`): disabled — `state-props/disable-bg` в обеих позициях.
            !enabled -> FinanceTheme.colors.statePropsDisableBg
            checked -> FinanceTheme.colors.brandDefault
            else -> FinanceTheme.colors.neutralMuted
        },
        label = "switchTrack"
    )

    // Кружок — `semantic/static/light` (белый в обеих темах) и `disable-content` у disabled.
    val thumbColor by animateColorAsState(
        targetValue = if (enabled) {
            FinanceTheme.colors.staticLight
        } else {
            FinanceTheme.colors.statePropsDisableText
        },
        label = "switchThumb"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) SwitchThumbCheckedOffset else SwitchThumbUncheckedOffset,
        label = "thumbOffset"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { haptics.select(); onClick() }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
            .width(SwitchTrackWidth)
            .height(SwitchTrackHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                    .size(SwitchThumbSize)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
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
private fun SwitchPreview_On() {
    MarleTheme {
        Switch(checked = true, onClick = {}, label = "Включено")
    }
}

@Preview
@Composable
private fun SwitchPreview_Off() {
    MarleTheme {
        Switch(checked = false, onClick = {}, label = "Выключено")
    }
}
