package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

@Composable
fun AppIcon24(
    imageVector: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier.size(24.dp),
        tint = tint
    )
}

@Composable
fun AppIcon24(
    painter: Painter,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    Icon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier.size(24.dp),
        tint = tint
    )
}

@Composable
fun AppIcon16(
    imageVector: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier.size(16.dp),
        tint = tint
    )
}

@Composable
fun AppIcon16(
    painter: Painter,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    Icon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier.size(16.dp),
        tint = tint
    )
}

@Preview
@Composable
private fun AppIcon24Preview() {
    FinanceTrackerTheme {
        AppIcon24(imageVector = Icons.Default.Star, contentDescription = "Звезда")
    }
}

@Preview
@Composable
private fun AppIcon16Preview() {
    FinanceTrackerTheme {
        AppIcon16(imageVector = Icons.Default.Star, contentDescription = "Звезда")
    }
}