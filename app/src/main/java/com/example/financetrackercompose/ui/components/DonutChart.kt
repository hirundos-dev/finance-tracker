package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

@Composable
fun DonutChart(
    label: String?,
    slices: List<Pair<Color, Float>>,
    modifier: Modifier = Modifier,
    containerHeight: Dp = 180.dp,
    canvasSize: Dp = 200.dp,
    strokeWidth: Float = 72f,
    gapAngle: Float = 2f
) {
    Box(
        modifier = modifier.height(containerHeight),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .clearAndSetSemantics {}
                .size(canvasSize)
                .padding(8.dp)
        ) {
            val diameter = size.minDimension - strokeWidth * 1.5f
            val nonZero = slices.filter { it.second > 0f }
            val numSegments = nonZero.size
            val availableSweep = (360f - numSegments * gapAngle).coerceAtLeast(0f)
            var startAngle = -90f

            nonZero.forEach { (color, share) ->
                val fullSweep = share * availableSweep
                val topLeft = Offset(
                    (size.width - diameter) / 2f,
                    (size.height - diameter) / 2f
                )
                if (fullSweep > 0f) {
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = fullSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth)
                    )
                }
                startAngle += fullSweep + gapAngle
            }
        }

        if (label != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = FinanceTypography.h4,
                    color = FinanceTheme.colors.textDefault
                )
            }
        }
    }
}

@Preview
@Composable
private fun DonutChartPreview() {
    FinanceTrackerTheme {
        DonutChart(
            label = "12 500 ₽",
            slices = listOf(
                FinanceTheme.colors.brandDefault to 0.4f,
                FinanceTheme.colors.successDefault to 0.35f,
                FinanceTheme.colors.warningDefault to 0.25f
            )
        )
    }
}
