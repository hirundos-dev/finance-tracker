package com.example.financetrackercompose.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.tokens.Radius
import kotlin.math.PI
import kotlin.math.cos

private const val LoaderDotsPeriodMillis = 1432
private const val LoaderDotsStaggerScale = 0.20f
private const val LoaderDotsPeakScale = 1.5f

@Composable
fun LoaderDots(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp
) {
    val transition = rememberInfiniteTransition(label = "loaderDots")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = LoaderDotsPeriodMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loaderDotsProgress"
    )

    val activeColor = FinanceTheme.colors.brandDefault
    val inactiveColor = FinanceTheme.colors.textSoft
    val pillColor = FinanceTheme.colors.backgroundSurface02

    val dotSize = size * 0.10f
    val density = LocalDensity.current
    val peakHeightPx = with(density) { (dotSize * 0.60f).toPx() }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(Radius.full))
            .background(pillColor),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = size * 0.08f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                val phase = (progress + 0.5f - index * LoaderDotsStaggerScale + 1f) % 1f
                val pulse = (1f - cos(2f * PI.toFloat() * phase)) / 2f
                val dotColor = lerp(inactiveColor, activeColor, pulse)
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .graphicsLayer {
                            translationY = -pulse * peakHeightPx
                            scaleX = 1f + pulse * (LoaderDotsPeakScale - 1f)
                            scaleY = 1f + pulse * (LoaderDotsPeakScale - 1f)
                        }
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Preview
@Composable
private fun LoaderDotsPreview() {
    FinanceTrackerTheme {
        LoaderDots()
    }
}