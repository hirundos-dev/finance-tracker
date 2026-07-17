package com.example.financetrackercompose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme

enum class BarBackground {
    TRANSPARENT,
    SEMI_TRANSPARENT,
    OPAQUE
}

enum class BarOrientation { VERTICAL, HORIZONTAL }

@Composable
fun ButtonBar(
    modifier: Modifier = Modifier,
    background: BarBackground = BarBackground.TRANSPARENT,
    orientation: BarOrientation = BarOrientation.VERTICAL,
    primaryButton: @Composable () -> Unit,
    secondaryButton: @Composable (() -> Unit)? = null
) {
    val bgColor: Color = when (background) {
        BarBackground.TRANSPARENT -> Color.Transparent
        BarBackground.SEMI_TRANSPARENT -> FinanceTheme.colors.alphaWhiteSoft
        BarBackground.OPAQUE -> FinanceTheme.colors.backgroundSurface01
    }
    val bgMod = if (bgColor != Color.Transparent) Modifier.background(bgColor) else Modifier

    when (orientation) {
        BarOrientation.VERTICAL -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .then(bgMod)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.fillMaxWidth()) { primaryButton() }
                if (secondaryButton != null) {
                    Box(Modifier.fillMaxWidth()) { secondaryButton() }
                }
            }
        }
        BarOrientation.HORIZONTAL -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .then(bgMod)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.weight(1f)) { primaryButton() }
                if (secondaryButton != null) {
                    Box(Modifier.weight(1f)) { secondaryButton() }
                }
            }
        }
    }
}
