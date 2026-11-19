package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.common.formatMoney
import com.example.marle.core.common.goalProgressFraction
import com.example.marle.core.common.isGoalAlmostReached
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.ui.R

/**
 * Содержимое карточки цели из Figma `7262:82237` — 330×102, отступ 16:
 * заголовок 18/24, строка «текущая / целевая» 14/20 и взнос за месяц 12/16,
 * полоса прогресса 8 с radius 999. Плашка «Вы почти у цели» рисуется
 * вызывающим экраном поверх нижней части карточки (Figma `7275:83166`).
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(102.dp)
            .padding(Spacing.md)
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

        Spacer(Modifier.height(10.dp))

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
                    modifier = Modifier.padding(start = Spacing.xs, end = Spacing.xs)
                )
                Text(
                    text = formatMoney(targetAmountMinor, currency = currency),
                    style = FinanceTypography.body2,
                    color = FinanceTheme.colors.textMuted
                )
            }
            if (!isAlmostReached && monthContributionMinor > 0) {
                Spacer(Modifier.width(32.dp))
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

        Spacer(Modifier.height(8.dp))

        ProgressBar(
            progress = progress,
            modifier = Modifier.fillMaxWidth(),
            color = FinanceTheme.colors.infoSoft,
            trackColor = FinanceTheme.colors.infoMuted
        )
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
