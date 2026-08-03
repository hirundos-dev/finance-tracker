package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import com.example.financetrackercompose.utils.formatMoney

@Composable
fun GoalProgressCell(
    name: String,
    keyword: String,
    currentAmount: Double,
    targetAmount: Double,
    icon: ImageVector,
    iconBackgroundColor: Color,
    modifier: Modifier = Modifier
) {
    val progress = if (targetAmount > 0) (currentAmount / targetAmount).coerceIn(0.0, 1.0).toFloat() else 0f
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
                Icon(
                    imageVector = icon,
                    contentDescription = name,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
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
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = FinanceTheme.colors.successDefault,
                            modifier = Modifier.size(16.dp)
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
                            text = formatMoney(currentAmount),
                            style = FinanceTypography.caption,
                            color = FinanceTheme.colors.textSoft
                        )
                    }
                    Text(
                        text = formatMoney(targetAmount),
                        style = FinanceTypography.caption,
                        color = FinanceTheme.colors.textSoft
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.xs))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(Radius.sm)),
                    color = FinanceTheme.colors.successSoft,
                    trackColor = FinanceTheme.colors.backgroundSurface03,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Preview
@Composable
private fun GoalProgressCellPreview() {
    FinanceTrackerTheme {
        GoalProgressCell(
            name = "Накопления",
            keyword = "Отпуск",
            currentAmount = 45000.0,
            targetAmount = 100000.0,
            icon = Icons.Default.CheckCircle,
            iconBackgroundColor = FinanceTheme.colors.successDefault
        )
    }
}

@Preview
@Composable
private fun GoalProgressCellPreview_Completed() {
    FinanceTrackerTheme {
        GoalProgressCell(
            name = "Новая машина",
            keyword = "Авто",
            currentAmount = 2000000.0,
            targetAmount = 2000000.0,
            icon = Icons.Default.CheckCircle,
            iconBackgroundColor = FinanceTheme.colors.brandDefault
        )
    }
}
