package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.tokens.Spacing
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.designsystem.theme.MarleTheme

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
                    // Figma `buttonBar` → `wrapperContent` 8 сверху/снизу + `fsu.buttonGroup`
                    // 16 по горизонтали; зазор между кнопками — 8.
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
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
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                // Figma `fsu.buttonGroup` (vertical=no): вторичная кнопка слева, основная справа.
                if (secondaryButton != null) {
                    Box(Modifier.weight(1f)) { secondaryButton() }
                }
                Box(Modifier.weight(1f)) { primaryButton() }
            }
        }
    }
}

@Preview
@Composable
private fun ButtonBarPreview_Vertical() {
    MarleTheme {
        ButtonBar(
            primaryButton = { Button(onClick = {}) { Text("Сохранить") } },
            secondaryButton = { Button(onClick = {}, variant = ButtonVariant.SECONDARY) { Text("Отмена") } }
        )
    }
}
