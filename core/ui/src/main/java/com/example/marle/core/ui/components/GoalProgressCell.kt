package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.common.formatMoney
import com.example.marle.core.ui.components.AppIcon16
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.ProgressBar

@Composable
fun GoalProgressCell(
    name: String,
    keyword: String,
    /** Текущая сумма в минорных единицах (копейках). */
    currentAmountMinor: Long,
    /** Целевая сумма в минорных единицах (копейках). */
    targetAmountMinor: Long,
    icon: ImageVector,
    iconBackgroundColor: Color,
    modifier: Modifier = Modifier
) {
    val progress = if (targetAmountMinor > 0) {
        (currentAmountMinor.toDouble() / targetAmountMinor).coerceIn(0.0, 1.0).toFloat()
    } else 0f
    val isCompleted = progress >= 1f

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = FinanceTheme.colors.backgroundSurface01
        ),
        elevation = CardDefaults.cardElevation(FinanceTheme.elevations.xsmall)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radius.lg))
                    .background(iconBackgroundColor),
                contentAlignment = Alignment.Center
            ) {
                AppIcon24(
                    imageVector = icon,
                    contentDescription = name,
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(Spacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        style = FinanceTypography.label1,
                        color = FinanceTheme.colors.textDefault,
                        maxLines = 1
                    )
                    if (isCompleted) {
                        Spacer(modifier = Modifier.width(Spacing.xs))
                        AppIcon16(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = FinanceTheme.colors.successDefault
                        )
                    }
                }
                Text(
                    text = keyword,
                    style = FinanceTypography.caption,
                    color = FinanceTheme.colors.textSoft
                )

                Spacer(modifier = Modifier.height(Spacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isCompleted) {
                        Text(
                            text = stringResource(R.string.goal_completed),
                            style = FinanceTypography.caption,
                            color = FinanceTheme.colors.successDefault
                        )
                    } else {
                        Text(
                            text = formatMoney(currentAmountMinor, currency = LocalCurrency.current),
                            style = FinanceTypography.caption,
                            color = FinanceTheme.colors.textSoft
                        )
                    }
                    Text(
                        text = formatMoney(targetAmountMinor, currency = LocalCurrency.current),
                        style = FinanceTypography.caption,
                        color = FinanceTheme.colors.textSoft
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.xs))

                ProgressBar(
                    progress = progress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = FinanceTheme.colors.successSoft,
                    trackColor = FinanceTheme.colors.backgroundSurface03
                )
            }
        }
    }
}

@Preview
@Composable
private fun GoalProgressCellPreview() {
    MarleTheme {
        GoalProgressCell(
            name = "Накопления",
            keyword = "Отпуск",
            currentAmountMinor = 4_500_000L,
            targetAmountMinor = 10_000_000L,
            icon = Icons.Rounded.CheckCircle,
            iconBackgroundColor = FinanceTheme.colors.successDefault
        )
    }
}

@Preview
@Composable
private fun GoalProgressCellPreview_Completed() {
    MarleTheme {
        GoalProgressCell(
            name = "Новая машина",
            keyword = "Авто",
            currentAmountMinor = 200_000_000L,
            targetAmountMinor = 200_000_000L,
            icon = Icons.Rounded.CheckCircle,
            iconBackgroundColor = FinanceTheme.colors.brandDefault
        )
    }
}
