package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.cashbackCategoryLabel
import com.example.marle.feature.overview.R
import com.example.marle.utils.CashbackGroup
import com.example.marle.utils.CashbackSummary
import com.example.marle.utils.buildCashbackSummary
import com.example.marle.utils.formatPercent
import com.example.marle.utils.sortGroupsByBestPercent

/**
 * Виджет кешбэка (Figma `Frame 2087328648`, 328×176, r20): заголовок 20/28,
 * сводка 14/16, чипы категорий 40 (r16) и список категорий 12/16 в две строки.
 * Карточка целиком открывает экран кешбэка.
 */
@Composable
fun CashbackCard(
    groups: List<CashbackGroup>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    val sorted = remember(groups) { sortGroupsByBestPercent(groups) }
    val summary = remember(groups) { buildCashbackSummary(groups) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.btn))
            .background(colors.backgroundElevated01)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(Spacing.md)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.cashback_widget_title),
                style = FinanceTypography.h3,
                color = colors.textDefault
            )
            if (groups.isEmpty()) {
                Text(
                    text = stringResource(R.string.cashback_widget_empty),
                    style = FinanceTypography.label2,
                    color = colors.textSoft
                )
            } else {
                Text(
                    text = cashbackSummaryText(summary),
                    style = FinanceTypography.label2,
                    color = colors.textSoft
                )
            }
        }

        if (groups.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            CategoryChipRow(categories = sorted.map { it.category })
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = sorted.map { cashbackCategoryLabel(it.category) }.joinToString(", "),
                style = FinanceTypography.caption,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Сводка виджета: «8 вариантов · 4 банка · 1 – 5%». */
@Composable
private fun cashbackSummaryText(summary: CashbackSummary): String {
    val categories = pluralStringResource(
        R.plurals.cashback_widget_categories, summary.categoryCount, summary.categoryCount
    )
    val banks = pluralStringResource(
        R.plurals.cashback_widget_banks, summary.bankCount, summary.bankCount
    )
    // В карточку попадаем только с непустым списком, поэтому разброс всегда определён.
    val min = summary.minPercent
    val max = summary.maxPercent
    val range = if (min != null && max != null && min == max) {
        formatPercent(min)
    } else {
        stringResource(
            R.string.cashback_widget_range,
            formatPercent(min ?: 0.0),
            formatPercent(max ?: 0.0)
        )
    }
    return stringResource(R.string.cashback_widget_summary, categories, banks, range)
}
