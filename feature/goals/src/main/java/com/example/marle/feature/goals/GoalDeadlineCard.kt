package com.example.marle.feature.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.Switch

private val DeadlineShape = RoundedCornerShape(20.dp)

/**
 * Плашка срока из макетов `7293:53551` / `7294:53889`: 72 dp, радиус 20,
 * белый фон, тень `32 / 8 / 0.05`, внутри строка 16 Regular и переключатель.
 * Включение переключателя открывает календарь; выключение сбрасывает дату.
 */
@Composable
fun GoalDeadlineCard(
    deadlineSet: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .figmaShadow(
                shape = DeadlineShape,
                style = FigmaShadowStyle.SHADOW_1
            )
            .background(FinanceTheme.colors.backgroundElevated01, DeadlineShape)
            .padding(horizontal = Spacing.md, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.goal_deadline_not_set),
                style = FinanceTypography.body1,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = deadlineSet, onClick = onToggle)
        }
    }
}

@Preview
@Composable
private fun GoalDeadlineCardPreview() {
    MarleTheme {
        GoalDeadlineCard(deadlineSet = true, onToggle = {})
    }
}
