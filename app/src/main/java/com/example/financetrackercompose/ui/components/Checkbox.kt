package com.example.financetrackercompose.ui.components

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
import androidx.compose.material.icons.filled.Check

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
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius

private val CheckboxBoxSize = 24.dp
private val CheckboxBorderWidth = 2.dp

@Composable
fun Checkbox(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true
) {
    val backgroundColor by animateColorAsState(
        targetValue = when {
            !enabled -> FinanceTheme.colors.neutralMuted
            selected -> FinanceTheme.colors.brandDefault
            else -> Color.Transparent
        },
        label = "checkboxBg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> FinanceTheme.colors.neutralMuted
            selected -> FinanceTheme.colors.brandDefault
            else -> FinanceTheme.colors.outlineDefault
        },
        label = "checkboxBorder"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.xs))
            .toggleable(
                value = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onClick() }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(CheckboxBoxSize)
                .clip(RoundedCornerShape(Radius.xs))
                .background(backgroundColor)
                .border(CheckboxBorderWidth, borderColor, RoundedCornerShape(Radius.xs)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                AppIcon16(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = FinanceTheme.colors.brandOnDefault
                )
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
    FinanceTrackerTheme {
        Checkbox(selected = true, onClick = {}, label = "Р’С‹Р±СЂР°РЅРѕ")
    }
}

@Preview
@Composable
private fun CheckboxPreview_Unchecked() {
    FinanceTrackerTheme {
        Checkbox(selected = false, onClick = {}, label = "РќРµ РІС‹Р±СЂР°РЅРѕ")
    }
}