package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.MaskedAmountText
import com.example.marle.feature.overview.R

/**
 * Виджет баланса (Figma `financeWidget`, `7081:37381`): тёмная карточка 328×154,
 * сумма, полоса доходов/расходов и легенда. В тёмной теме инвертируется через
 * нейтральную пару — см. docs/design-system/foundations/theming.md.
 */
@Composable
fun FinanceWidget(
    label: String,
    amountText: String,
    incomeText: String,
    expenseText: String,
    incomeShare: Float,
    expenseShare: Float,
    masked: Boolean,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier,
    isNegative: Boolean = false,
) {
    val colors = FinanceTheme.colors
    val shape = RoundedCornerShape(Radius.btn)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
            .background(colors.neutralDefault, shape)
            .padding(Spacing.md)
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(end = 48.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Text(
                    text = label,
                    style = FinanceTypography.caption,
                    color = colors.neutralSoft
                )
                MaskedAmountText(
                    text = amountText,
                    masked = masked,
                    style = FinanceTypography.numberXXL_strong,
                    color = if (isNegative) colors.errorDefault else colors.neutralOnDefault,
                    blurRadius = 12.dp
                )
            }

            // Тач-таргет 48, чип 24 в правом верхнем углу — как в макете.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onToggleMode),
                contentAlignment = Alignment.TopEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(Radius.lg))
                        .background(colors.staticLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cached,
                        contentDescription = stringResource(R.string.overview_toggle_mode),
                        tint = colors.staticDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            if (incomeShare + expenseShare > 0f) {
                if (incomeShare > 0f) {
                    Box(
                        Modifier
                            .weight(incomeShare)
                            .fillMaxHeight()
                            .background(colors.brandDefault, RoundedCornerShape(Radius.full))
                    )
                }
                if (expenseShare > 0f) {
                    Box(
                        Modifier
                            .weight(expenseShare)
                            .fillMaxHeight()
                            .background(colors.extraDefault, RoundedCornerShape(Radius.full))
                    )
                }
            } else {
                // Нулевое состояние (макет 7128:38106): полоса делится ровно
                // пополам брендовым и дополнительным цветом, а не остаётся серой.
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(colors.brandDefault, RoundedCornerShape(Radius.full))
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(colors.extraDefault, RoundedCornerShape(Radius.full))
                )
            }
        }

        Spacer(Modifier.height(Spacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            LegendItem(
                dotColor = colors.brandDefault,
                label = stringResource(R.string.income_title),
                amount = incomeText,
                masked = masked,
                modifier = Modifier.weight(1f)
            )
            LegendItem(
                dotColor = colors.extraDefault,
                label = stringResource(R.string.expense_title),
                amount = expenseText,
                masked = masked,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LegendItem(
    dotColor: Color,
    label: String,
    amount: String,
    masked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.height(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = label,
                style = FinanceTypography.caption,
                color = colors.neutralSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        MaskedAmountText(
            text = amount,
            masked = masked,
            style = FinanceTypography.numberM_strong,
            color = colors.neutralOnDefault
        )
    }
}
