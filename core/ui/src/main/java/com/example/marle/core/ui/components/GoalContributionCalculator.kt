package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.marle.core.common.GoalContributionEstimate
import com.example.marle.core.common.GoalStatus
import com.example.marle.core.common.MAX_MONTHLY_CONTRIBUTION_MINOR
import com.example.marle.core.common.MIN_MONTHLY_CONTRIBUTION_MINOR
import com.example.marle.core.common.MONTHLY_CONTRIBUTION_STEP_MINOR
import com.example.marle.core.common.estimateGoalContribution
import com.example.marle.core.common.formatMoney
import com.example.marle.core.common.goalStatus
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.ui.R
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import kotlin.math.roundToLong

/** Начальное значение слайдера: 5 000 ₽ — кратно шагу и внутри диапазона. */
private const val DEFAULT_MONTHLY_MINOR = 500_000L

/**
 * Виджет расчёта ежемесячного взноса: слайдер 3 000–250 000 ₽ с шагом 500 ₽,
 * дата закрытия и информатор о сроке. Диапазон и шаг — из `core:common`,
 * чтобы не расходиться с юнит-тестами калькулятора.
 *
 * @param showPlaceholder оставлен в сигнатуре для совместимости с планом, но намеренно
 *   не используется: скрытый плейсхолдер Figma `500 ₽` не показывается по решению
 *   пользователя. Скрытые слои `Frame 214` и `Subheading` тоже не рисуются.
 */
@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalContributionCalculator(
    currentAmountMinor: Long,
    targetAmountMinor: Long,
    deadlineEpochDay: Long?,
    masked: Boolean,
    showPlaceholder: Boolean = false,
    modifier: Modifier = Modifier
) {
    var monthlyMinor by rememberSaveable { mutableLongStateOf(DEFAULT_MONTHLY_MINOR) }
    val currency = LocalCurrency.current
    val todayEpochDay = LocalDate.now().toEpochDay()
    val estimate = estimateGoalContribution(
        currentMinor = currentAmountMinor,
        targetMinor = targetAmountMinor,
        monthlyMinor = monthlyMinor,
        deadlineEpochDay = deadlineEpochDay,
        todayEpochDay = todayEpochDay
    )
    val closing = estimate.closingYearMonth
    // Локаль берём из конфигурации, а не из `Locale.getDefault()`: язык
    // приложения меняется, и текст обязан перерисоваться (lint NonObservableLocale).
    val locale = LocalConfiguration.current.locales[0]
    val closingText = "${closing.month.getDisplayName(JavaTextStyle.FULL, locale)} ${closing.year}"

    // Figma `widgetCount` 7298:54831: та же тень 32 / 8 / 5%, что и у financeWidget.
    Card(
        modifier = modifier
            .fillMaxWidth()
            .figmaShadow(
                shape = RoundedCornerShape(Radius.xl),
                style = FigmaShadowStyle.SHADOW_1
            ),
        shape = RoundedCornerShape(Radius.xl),
        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Spacing.md)) {
            // Как в макете `7298:55957`: подпись 14 Regular и сумма 28 Bold
            // с трекингом −1.12 — разные строки с зазором 4 dp (`numberXXL_strong`).
            Text(
                text = stringResource(R.string.goal_calc_monthly_label),
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft
            )

            Spacer(Modifier.height(Spacing.xs))

            MaskedAmountText(
                text = formatMoney(monthlyMinor, currency = currency),
                masked = masked,
                style = FinanceTypography.numberXXL_strong,
                color = FinanceTheme.colors.textDefault
            )

            // Figma `barSlider`: дорожка 8 dp и ползунок 8×30 с тенью 40/8/10%.
            // Стандартные 4/20 не совпадают, поэтому меняем только track и thumb —
            // жесты, шаги и семантика остаются у Material Slider.
            // Ползунок 30 dp центрирован по дорожке, поэтому зазоры 5 + 30 + 5
            // дают те же 40 dp, что и 16 + 8 + 16 в макете.
            Spacer(Modifier.height(5.dp))
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                Slider(
                    value = monthlyMinor.toFloat(),
                    valueRange = MIN_MONTHLY_CONTRIBUTION_MINOR.toFloat()..MAX_MONTHLY_CONTRIBUTION_MINOR.toFloat(),
                    steps = 493,
                    modifier = Modifier.fillMaxWidth().height(30.dp),
                    onValueChange = { value ->
                        // Позиции Slider — float; без приведения к шагу копейки уезжают от 50 000.
                        monthlyMinor = (value / MONTHLY_CONTRIBUTION_STEP_MINOR).roundToLong() *
                            MONTHLY_CONTRIBUTION_STEP_MINOR
                    },
                    track = { state ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(Radius.full))
                                .background(FinanceTheme.colors.neutralMuted)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(state.coercedValueAsFraction)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(Radius.full))
                                    .background(FinanceTheme.colors.infoDefault)
                            )
                        }
                    },
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(width = 8.dp, height = 30.dp)
                                .figmaShadow(
                                    shape = RoundedCornerShape(Radius.full),
                                    style = FigmaShadowStyle.SHADOW_2
                                )
                                .background(
                                    FinanceTheme.colors.backgroundElevated01,
                                    RoundedCornerShape(Radius.full)
                                )
                                .border(
                                    1.dp,
                                    FinanceTheme.colors.textDefault,
                                    RoundedCornerShape(Radius.full)
                                )
                        )
                    }
                )
            }
            Spacer(Modifier.height(5.dp))

            Text(
                text = stringResource(R.string.goal_calc_closing, closingText),
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft
            )

            val informerText = contributionInformerText(
                estimate = estimate,
                currentAmountMinor = currentAmountMinor,
                targetAmountMinor = targetAmountMinor,
                deadlineEpochDay = deadlineEpochDay,
                todayEpochDay = todayEpochDay
            )
            if (informerText != null) {
                Spacer(Modifier.height(Spacing.ms))
                // Макет `7298:56004` / `7302:56970`: фон #FFECC2 / #D8FDEA,
                // иконка warning / check-circle 24 dp, заголовок 16 SemiBold
                // и описание 14 Regular, padding 16, radius 20.
                val informerBackground = if (estimate.isLate) {
                    FinanceTheme.colors.warningMuted
                } else {
                    FinanceTheme.colors.successMuted
                }
                val informerIcon = if (estimate.isLate) {
                    Icons.Rounded.Warning
                } else {
                    Icons.Rounded.CheckCircle
                }
                val informerIconTint = if (estimate.isLate) {
                    FinanceTheme.colors.warningDefault
                } else {
                    FinanceTheme.colors.successDefault
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(informerBackground)
                        .padding(Spacing.md),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = informerIcon,
                        contentDescription = null,
                        tint = informerIconTint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(Spacing.ms))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = informerText,
                            style = FinanceTypography.h5,
                            color = FinanceTheme.colors.textDefault
                        )
                        val needed = estimate.neededMonthlyMinor
                        if (needed != null) {
                            Spacer(Modifier.height(Spacing.xs))
                            MaskedAmountText(
                                text = stringResource(
                                    R.string.goal_calc_needed,
                                    formatMoney(needed, currency = currency)
                                ),
                                masked = masked,
                                style = FinanceTypography.body2,
                                color = FinanceTheme.colors.textDefault
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun contributionInformerText(
    estimate: GoalContributionEstimate,
    currentAmountMinor: Long,
    targetAmountMinor: Long,
    deadlineEpochDay: Long?,
    todayEpochDay: Long
): String? {
    if (estimate.remainingMinor == 0L || deadlineEpochDay == null) return null

    // Край срока: календарных месяцев ноль или меньше — месячный счётчик делить
    // нельзя, поэтому берём человекочитаемый интервал из статуса цели.
    val monthsToDeadline = estimate.monthsToDeadline
    if (monthsToDeadline != null && monthsToDeadline <= 0) {
        return when (
            val status = goalStatus(
                currentMinor = currentAmountMinor,
                targetMinor = targetAmountMinor,
                deadlineEpochDay = deadlineEpochDay,
                lastContributionDate = null,
                todayEpochDay = todayEpochDay
            )
        ) {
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

            else -> null
        }
    }

    val delta = estimate.deltaMonths ?: return null
    val months = pluralStringResource(R.plurals.goal_interval_month, delta, delta)
    return if (estimate.isLate) {
        stringResource(R.string.goal_calc_late, months)
    } else {
        stringResource(R.string.goal_calc_ontime, months)
    }
}
