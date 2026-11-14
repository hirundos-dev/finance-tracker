package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Spacing

/**
 * Крупный заголовок экрана по компоненту дизайн-системы `header-h1` (Figma `7139:84337`):
 * название 28/32 SemiBold и опциональная иконка-действие 24 справа.
 *
 * [subtitle] — подпись под заголовком (16/24 Regular, `textSoft`): в компоненте
 * макета её нет, но так уже устроены Напоминания, и разметку проще не менять.
 * Иконка передаётся готовой, чтобы сама несла `contentDescription`.
 */
@Composable
fun AppHeaderH1(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTrailingClick: () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = title,
                style = FinanceTypography.h1,
                color = FinanceTheme.colors.textDefault
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textSoft
                )
            }
        }
        if (trailingIcon != null) {
            IconButton(
                onClick = onTrailingClick,
                modifier = Modifier.size(24.dp)
            ) {
                trailingIcon()
            }
        }
    }
}

@Preview
@Composable
private fun AppHeaderH1Preview_Title() {
    MarleTheme {
        AppHeaderH1(title = "Кешбэк")
    }
}

@Preview
@Composable
private fun AppHeaderH1Preview_TitleWithSubtitleAndAction() {
    MarleTheme {
        AppHeaderH1(
            title = "Напоминания",
            subtitle = "Напомним, если не записали трату",
            trailingIcon = { AddIcon() },
            onTrailingClick = {}
        )
    }
}
