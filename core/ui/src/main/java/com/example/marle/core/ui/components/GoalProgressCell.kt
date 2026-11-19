package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.common.formatMoney
import com.example.marle.core.common.goalProgressFraction
import com.example.marle.core.common.isGoalAlmostReached
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.ui.R

/**
 * Карточка цели из Figma `7253:61990`: заголовок 18/24, сумма и взнос за месяц,
 * полоса прогресса. Когда осталось ≤10%, вместо взноса показывается плашка
 * «Вы почти у цели».
 */
@Composable
fun GoalProgressCell(
    name: String,
    currentAmountMinor: Long,
    targetAmountMinor: Long,
    monthContributionMinor: Long,
    modifier: Modifier = Modifier
) {
    val progress = goalProgressFraction(currentAmountMinor, targetAmountMinor)
    val isCompleted = progress >= 1f
    val isAlmostReached = isGoalAlmostReached(currentAmountMinor, targetAmountMinor)
    val currency = LocalCurrency.current

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.xl),
        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundSurface01),
        elevation = CardDefaults.cardElevation(FinanceTheme.elevations.xsmall)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = FinanceTypography.h4,
                    color = FinanceTheme.colors.textDefault,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isCompleted) {
                    Spacer(Modifier.width(Spacing.xs))
                    AppIcon16(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = FinanceTheme.colors.successDefault
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatMoney(currentAmountMinor, currency = currency),
                        style = FinanceTypography.h6,
                        color = FinanceTheme.colors.textDefault
                    )
                    Text(
                        text = "/",
                        style = FinanceTypography.body2,
                        color = FinanceTheme.colors.textMuted,
                        modifier = Modifier.padding(horizontal = Spacing.xs)
                    )
                    Text(
                        text = formatMoney(targetAmountMinor, currency = currency),
                        style = FinanceTypography.body2,
                        color = FinanceTheme.colors.textMuted
                    )
                }
                if (!isAlmostReached && monthContributionMinor > 0) {
                    Spacer(Modifier.width(Spacing.xs))
                    Text(
                        text = stringResource(
                            R.string.goal_month_contribution,
                            formatMoney(monthContributionMinor, currency = currency)
                        ),
                        style = FinanceTypography.caption,
                        color = FinanceTheme.colors.successDefault,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            ProgressBar(
                progress = progress,
                modifier = Modifier.fillMaxWidth(),
                color = FinanceTheme.colors.infoSoft,
                trackColor = FinanceTheme.colors.infoMuted
            )

            if (isAlmostReached) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(bottomStart = Radius.xl, bottomEnd = Radius.xl))
                        .background(FinanceTheme.colors.warningMuted)
                        .padding(horizontal = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = FinanceTheme.colors.warningHard,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = stringResource(R.string.goal_almost_reached),
                        style = FinanceTypography.body1,
                        color = FinanceTheme.colors.textDefault
                    )
                }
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
            currentAmountMinor = 4_500_000L,
            targetAmountMinor = 10_000_000L,
            monthContributionMinor = 1_000_000L
        )
    }
}

@Preview
@Composable
private fun GoalProgressCellPreview_Almost() {
    MarleTheme {
        GoalProgressCell(
            name = "Отпуск",
            currentAmountMinor = 9_500_000L,
            targetAmountMinor = 10_000_000L,
            monthContributionMinor = 500_000L
        )
    }
}

@Preview
@Composable
private fun GoalProgressCellPreview_Completed() {
    MarleTheme {
        GoalProgressCell(
            name = "Новая машина",
            currentAmountMinor = 10_000_000L,
            targetAmountMinor = 10_000_000L,
            monthContributionMinor = 0L
        )
    }
}
