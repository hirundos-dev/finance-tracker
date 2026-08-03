package com.example.financetrackercompose.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

private val SwitchThumbSize = 18.dp
private val SwitchTrackWidth = 44.dp
private val SwitchTrackHeight = 24.dp
private val SwitchThumbCheckedOffset = 22.dp
private val SwitchThumbUncheckedOffset = 4.dp

@Composable
fun Switch(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true
) {
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> FinanceTheme.colors.neutralMuted
            checked -> FinanceTheme.colors.brandDefault
            else -> FinanceTheme.colors.neutralMuted
        },
        label = "switchTrack"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) SwitchThumbCheckedOffset else SwitchThumbUncheckedOffset,
        label = "thumbOffset"
    )

    Row(
        modifier = modifier
            .semantics { role = Role.Switch }
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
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
                    .offset(x = thumbOffset)
                    .size(SwitchThumbSize)
                    .clip(CircleShape)
                    .background(FinanceTheme.colors.backgroundSurface01)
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
    FinanceTrackerTheme {
        Switch(checked = true, onClick = {}, label = "Включено")
    }
}

@Preview
@Composable
private fun SwitchPreview_Off() {
    FinanceTrackerTheme {
        Switch(checked = false, onClick = {}, label = "Выключено")
    }
}
