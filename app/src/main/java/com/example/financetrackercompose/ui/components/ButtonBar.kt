package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.tokens.Spacing
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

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
                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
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
                    .padding(vertical = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Box(Modifier.weight(1f)) { primaryButton() }
                if (secondaryButton != null) {
                    Box(Modifier.weight(1f)) { secondaryButton() }
                }
            }
        }
    }
}

@Preview
@Composable
private fun ButtonBarPreview_Vertical() {
    FinanceTrackerTheme {
        ButtonBar(
            primaryButton = { Button(onClick = {}) { Text("Сохранить") } },
            secondaryButton = { Button(onClick = {}, variant = ButtonVariant.SECONDARY) { Text("Отмена") } }
        )
    }
}
