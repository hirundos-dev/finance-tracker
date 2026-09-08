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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

val DonutSegmentPalette = listOf(
    Color(0xFFEF4444),  // Red 500
    Color(0xFF22C55E),  // Green 500
    Color(0xFF0EA5E9),  // Sky 500
    Color(0xFF6366F1),  // Indigo 500
    Color(0xFFF59E0B),  // Amber 500
    Color(0xFFD946EF),  // Fuchsia 500
    Color(0xFF06B6D4)   // Cyan 500
)

val DonutNeutralColor = Color(0xFF9E9E9E)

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
        Canvas(modifier = Modifier.size(canvasSize).padding(8.dp)) {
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
