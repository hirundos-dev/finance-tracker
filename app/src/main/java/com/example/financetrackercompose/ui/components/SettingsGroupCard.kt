package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

@Composable
fun SettingsGroupCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg)),
        colors = CardDefaults.cardColors(
            containerColor = FinanceTheme.colors.backgroundSurface01
        ),
        elevation = CardDefaults.cardElevation(FinanceTheme.elevations.xsmall)
    ) {
        Column(Modifier.padding(vertical = Spacing.sm)) {
            Text(
                text = title,
                style = FinanceTypography.label1_strong,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.padding(horizontal = Spacing.md)
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            content()
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true
) {
    val rowModifier = if (onClick != null) {
        modifier.clickable { onClick() }
    } else {
        modifier
    }
    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .padding(
                start = Spacing.md,
                end = Spacing.md,
                top = Spacing.ms,
                bottom = Spacing.ms
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radius.lg))
                    .background(FinanceTheme.colors.neutralMuted),
                contentAlignment = Alignment.Center
            ) {
                AppIcon24(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FinanceTheme.colors.neutralDefault
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = title,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = FinanceTypography.caption,
                    color = FinanceTheme.colors.textSoft
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            if (trailing != null) {
                trailing()
            }
            if (showChevron) {
                AppIcon24(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textMuted
                )
            }
        }
    }
}

@Preview
@Composable
private fun SettingsGroupCardPreview() {
    FinanceTrackerTheme {
        SettingsGroupCard(title = "Общие") {
            SettingsRow(
                title = "Тема",
                subtitle = "Светлая, тёмная или системная",
                icon = Icons.Default.DarkMode,
                trailing = {
                    Switch(checked = true, onClick = {})
                },
                showChevron = false
            )
            SettingsRow(
                title = "Язык",
                subtitle = "Русский, английский или системный",
                icon = Icons.Default.Language
            )
        }
    }
}
