package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.common.GoalInterval
import com.example.marle.core.common.GoalStatus
import com.example.marle.core.designsystem.theme.ElevationLevel
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.elevationShadow
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.R

/**
 * Человекочитаемый интервал: нулевые части опускаются, остальные соединяются «и».
 * Например, `GoalInterval(1, 3, 24)` → «1 год 3 месяца и 24 дня».
 */
@Composable
fun formatGoalInterval(interval: GoalInterval): String {
    val parts = buildList {
        if (interval.years > 0) {
            add(pluralStringResource(R.plurals.goal_interval_year, interval.years, interval.years))
        }
        if (interval.months > 0) {
            add(pluralStringResource(R.plurals.goal_interval_month, interval.months, interval.months))
        }
        if (interval.days > 0) {
            add(pluralStringResource(R.plurals.goal_interval_day, interval.days, interval.days))
        }
    }
    return when (parts.size) {
        0 -> ""
        1 -> parts.single()
        else -> parts.dropLast(1).joinToString(" ") +
            " ${stringResource(R.string.goal_interval_and)} " + parts.last()
    }
}

/** Внешний вид плашки статуса по макетам виджетов цели `7293:…`. */
private data class StatusVisual(
    val background: Color,
    val icon: ImageVector?,
    val iconTint: Color
)

@Composable
private fun statusVisual(status: GoalStatus): StatusVisual = when (status) {
    GoalStatus.Completed, GoalStatus.CompletedOnTime -> StatusVisual(
        background = FinanceTheme.colors.successMuted,
        icon = Icons.Rounded.CheckCircle,
        iconTint = FinanceTheme.colors.successDefault
    )

    GoalStatus.AlmostReached -> StatusVisual(
        background = FinanceTheme.colors.extraMuted,
        icon = Icons.Rounded.AutoAwesome,
        iconTint = FinanceTheme.colors.infoDefault
    )

    GoalStatus.LongTimeNoContribution, is GoalStatus.Overdue -> StatusVisual(
        background = FinanceTheme.colors.warningMuted,
        icon = Icons.Rounded.Schedule,
        iconTint = FinanceTheme.colors.warningDefault
    )

    is GoalStatus.TimeLeft -> StatusVisual(
        background = FinanceTheme.colors.neutralMuted,
        icon = null,
        iconTint = FinanceTheme.colors.textDefault
    )

    GoalStatus.None -> StatusVisual(
        background = FinanceTheme.colors.neutralMuted,
        icon = null,
        iconTint = FinanceTheme.colors.textDefault
    )
}

/**
 * Плашка статуса 68 dp под карточкой цели из Figma `7275:83166`: верхние 24 dp
 * перекрываются карточкой 102 dp, поэтому вызывающий экран выделяет под карточку с плашкой 146 dp.
 */
@Composable
fun GoalStatusBanner(status: GoalStatus, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(
        topStart = 0.dp,
        topEnd = 0.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp
    )
    val visual = statusVisual(status)
    val text = when (status) {
        GoalStatus.Completed -> stringResource(R.string.goal_status_completed)
        GoalStatus.CompletedOnTime -> stringResource(R.string.goal_status_completed_on_time)
        is GoalStatus.Overdue -> {
            val interval = formatGoalInterval(status.interval)
            if (interval.isEmpty()) {
                stringResource(R.string.goal_status_overdue_today)
            } else {
                stringResource(R.string.goal_status_overdue, interval)
            }
        }
        is GoalStatus.TimeLeft -> {
            val interval = formatGoalInterval(status.interval)
            if (interval.isEmpty()) {
                stringResource(R.string.goal_status_due_today)
            } else {
                stringResource(R.string.goal_status_time_left, interval)
            }
        }
        GoalStatus.LongTimeNoContribution -> stringResource(R.string.goal_status_long_time)
        GoalStatus.AlmostReached -> stringResource(R.string.goal_status_almost)
        GoalStatus.None -> return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .elevationShadow(ElevationLevel.SMALL, shape)
            .background(visual.background, shape)
    ) {
        Column {
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = Spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (visual.icon != null) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(Spacing.sm))
                }
                Text(
                    text = text,
                    style = FinanceTypography.body1,
                    color = FinanceTheme.colors.textDefault,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview
@Composable
private fun GoalStatusBannerPreview() {
    MarleTheme {
        GoalStatusBanner(status = GoalStatus.TimeLeft(GoalInterval(1, 3, 24)))
    }
}
