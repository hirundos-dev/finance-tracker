package com.example.marle.core.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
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
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing

/**
 * Группа настроек по макету 7121:31683: заголовок 20/600 стоит над белой
 * карточкой r=20, а не внутри неё. Внутренние отступы карточки — 4 по вертикали
 * и 16 по горизонтали; строки добирают вертикальный воздух сами.
 */
@Composable
fun SettingsGroupCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = title,
            style = FinanceTypography.h3,
            color = FinanceTheme.colors.textDefault
        )
        val shape = RoundedCornerShape(Radius.btn)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
                .clip(shape),
            shape = shape,
            colors = CardDefaults.cardColors(
                containerColor = FinanceTheme.colors.backgroundElevated01
            ),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(Modifier.padding(vertical = Spacing.xs, horizontal = Spacing.md)) {
                content()
            }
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
    showChevron: Boolean = false
) {
    val rowModifier = if (onClick != null) {
        modifier.clickable { onClick() }
    } else {
        modifier
    }
    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .padding(vertical = Spacing.ms),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(FinanceTheme.colors.neutralMuted),
                contentAlignment = Alignment.Center
            ) {
                AppIcon24(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textSoft
                )
            }
            Spacer(modifier = Modifier.width(Spacing.ms))
        }

        Column(modifier = Modifier.weight(1f)) {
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
                    style = FinanceTypography.body2,
                    color = FinanceTheme.colors.textSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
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
    MarleTheme {
        SettingsGroupCard(title = "Общие") {
            SettingsRow(
                title = "Тема оформления",
                subtitle = "Как в системе",
                icon = Icons.Rounded.DarkMode
            )
            SettingsRow(
                title = "Язык",
                subtitle = "Русский",
                icon = Icons.Rounded.Language,
                trailing = {
                    Switch(checked = true, onClick = {})
                }
            )
        }
    }
}
