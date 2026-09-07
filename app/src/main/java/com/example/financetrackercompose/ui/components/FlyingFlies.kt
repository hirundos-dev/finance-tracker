package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import kotlin.math.sin

@Composable
fun FlyingFlies(
    modifier: Modifier = Modifier,
    flyCount: Int = 6
) {
    val color = FinanceTheme.colors.textDefault
    var timeNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { now -> timeNanos = now }
        }
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val t = timeNanos / 1_000_000_000f

        repeat(flyCount) { i ->
            val seed = i * 12.9898f
            val flySize = 3.5f + (seed % 3f)
            val speed = 0.7f + (seed % 0.5f)
            val x = (sin(t * speed + seed) * 0.5f + 0.5f) * width
            val y = (sin(t * speed * 0.7f + seed * 1.7f) * 0.5f + 0.5f) * height
            val rotation = (seed * 40f) % 360f
            val alpha = 0.55f + ((seed % 10f) / 10f) * 0.45f

            rotate(
                degrees = rotation,
                pivot = Offset(x, y)
            ) {
                drawOval(
                    color = color.copy(alpha = alpha),
                    topLeft = Offset(x - flySize / 2f, y - flySize / 2f),
                    size = Size(flySize, flySize * 0.55f)
                )
            }
        }
    }
}

@Preview
@Composable
private fun FlyingFliesPreview() {
    FinanceTrackerTheme {
        Box(modifier = Modifier.fillMaxWidth().height(40.dp)) {
            FlyingFlies(modifier = Modifier.fillMaxWidth().height(40.dp))
        }
    }
}