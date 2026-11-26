package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.feature.overview.R

/**
 * Блок «Задачи в процессе» на главном экране: заголовок, число и подпись.
 * Вся карточка — одна кнопка (Role.Button для TalkBack), включая ноль;
 * списка задач и чекбоксов на главной нет.
 */
@Composable
fun ActiveTasksCard(
    inProgressCount: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.btn))
            .background(colors.backgroundElevated01)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(Spacing.md)
    ) {
        Text(
            text = stringResource(R.string.overview_active_tasks),
            style = FinanceTypography.h5,
            color = colors.textDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = inProgressCount.toString(),
            style = FinanceTypography.numberXXL_strong,
            color = colors.textDefault
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = pluralStringResource(R.plurals.overview_tasks_in_progress, inProgressCount, inProgressCount),
            style = FinanceTypography.body2,
            color = colors.textSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
