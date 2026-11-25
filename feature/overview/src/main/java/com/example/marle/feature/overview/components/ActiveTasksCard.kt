package com.example.marle.feature.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.Checkbox
import com.example.marle.data.Task
import com.example.marle.feature.overview.R

/**
 * Блок «Активные задачи» на главном экране: заголовок, пустая подпись или
 * первые три незавершённые задачи. Вся карточка — одна кнопка (Role.Button
 * для TalkBack), открывающая экран задач; `Checkbox` — отдельный
 * `Role.Checkbox` и только переключает `isDone`.
 */
@Composable
fun ActiveTasksCard(
    tasks: List<Task>,
    onToggle: (Task) -> Unit,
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

        val active = tasks.take(3)
        if (active.isEmpty()) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.overview_active_tasks_empty),
                style = FinanceTypography.body2,
                color = colors.textSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            active.forEach { task ->
                Spacer(Modifier.height(Spacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = task.title,
                        style = FinanceTypography.label1,
                        color = colors.textDefault,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Checkbox(
                        selected = task.isDone,
                        onClick = { onToggle(task) }
                    )
                }
            }
        }
    }
}
