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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Spacing

/**
 * Заголовки экранов и секций по компонентам дизайн-системы `header-h1`…`header-h4`
 * (Figma `7121:36796`, `7121:36824`, `7121:36839`, `7121:36854`).
 *
 * Анатомия: название SemiBold `elements/default`, опциональная подпись Regular
 * `elements/soft` и опциональная иконка-действие 24 справа. Уровни различаются
 * только типографикой и зазором до подписи (4 dp у h1/h2, 2 dp у h3/h4).
 * Иконка передаётся готовой, чтобы сама несла `contentDescription`.
 *
 * Отступ иконки сверху (6 / 6 / 4 / 0 dp в макете) не воспроизводится:
 * `IconButton` Material3 держит область касания 48 dp и перебивает 24-й размер,
 * поэтому иконка всё равно встаёт ниже строки названия — см. backlog 15.4.
 */
@Composable
private fun AppHeader(
    title: String,
    headingStyle: TextStyle,
    subheadingStyle: TextStyle,
    contentGap: Dp,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTrailingClick: () -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(contentGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = headingStyle,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.weight(1f)
            )
            if (trailingIcon != null) {
                IconButton(
                    onClick = onTrailingClick,
                    modifier = Modifier.size(24.dp)
                ) {
                    trailingIcon()
                }
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = subheadingStyle,
                color = FinanceTheme.colors.textSoft
            )
        }
    }
}

/** `header-h1`: название 28/32 SemiBold, подпись 16/24. */
@Composable
fun AppHeaderH1(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTrailingClick: () -> Unit = {}
) {
    AppHeader(
        title = title,
        headingStyle = FinanceTypography.h1,
        subheadingStyle = FinanceTypography.label1,
        contentGap = Spacing.xs,
        modifier = modifier,
        subtitle = subtitle,
        trailingIcon = trailingIcon,
        onTrailingClick = onTrailingClick
    )
}

/** `header-h2`: название 24/32 SemiBold, подпись 16/24. */
@Composable
fun AppHeaderH2(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTrailingClick: () -> Unit = {}
) {
    AppHeader(
        title = title,
        headingStyle = FinanceTypography.h2,
        subheadingStyle = FinanceTypography.label1,
        contentGap = Spacing.xs,
        modifier = modifier,
        subtitle = subtitle,
        trailingIcon = trailingIcon,
        onTrailingClick = onTrailingClick
    )
}

/** `header-h3`: название 20/28 SemiBold, подпись 14/20. */
@Composable
fun AppHeaderH3(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTrailingClick: () -> Unit = {}
) {
    AppHeader(
        title = title,
        headingStyle = FinanceTypography.h3,
        subheadingStyle = FinanceTypography.body2,
        contentGap = 2.dp,
        modifier = modifier,
        subtitle = subtitle,
        trailingIcon = trailingIcon,
        onTrailingClick = onTrailingClick
    )
}

/** `header-h4`: название 18/24 SemiBold, подпись 14/20. */
@Composable
fun AppHeaderH4(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onTrailingClick: () -> Unit = {}
) {
    AppHeader(
        title = title,
        headingStyle = FinanceTypography.h4,
        subheadingStyle = FinanceTypography.body2,
        contentGap = 2.dp,
        modifier = modifier,
        subtitle = subtitle,
        trailingIcon = trailingIcon,
        onTrailingClick = onTrailingClick
    )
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

@Preview
@Composable
private fun AppHeaderH4Preview() {
    MarleTheme {
        AppHeaderH4(
            title = "Кешбэк",
            subtitle = "8 вариантов · 4 банка · 1 – 5%",
            trailingIcon = { AddIcon() },
            onTrailingClick = {}
        )
    }
}
