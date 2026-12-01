package com.example.marle.feature.overview.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.feature.overview.R

/**
 * Блок «Активные задачи» на главной (Figma 7112:22391, wrapper/actionCard):
 * заголовок, подзаголовок по состоянию задач и иллюстрация справа.
 * Вся карточка — одна кнопка.
 */
@Composable
fun ActiveTasksCard(
    inProgressCount: Int,
    hasBacklogTasks: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    val shape = RoundedCornerShape(Radius.btn)
    val subtitle = when {
        inProgressCount > 0 -> pluralStringResource(
            R.plurals.overview_tasks_in_progress,
            inProgressCount,
            inProgressCount
        )
        hasBacklogTasks -> stringResource(R.string.overview_tasks_take_new)
        else -> stringResource(R.string.overview_tasks_empty)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
            .clip(shape)
            .background(colors.backgroundElevated01)
            .clickable(role = Role.Button, onClick = onOpen)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = Spacing.md, top = Spacing.ms, bottom = Spacing.md, end = 104.dp)
        ) {
            Text(
                text = stringResource(R.string.overview_active_tasks),
                style = FinanceTypography.h4,
                color = colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = FinanceTypography.body2,
                color = colors.textSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Image(
            painter = painterResource(R.drawable.active_tasks_illustration),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = 88.dp, height = 76.dp)
                .clip(RoundedCornerShape(topEnd = Radius.btn, bottomEnd = Radius.btn))
        )
    }
}
