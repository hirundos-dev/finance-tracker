package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.shimmer
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.designsystem.theme.MarleTheme

// Подпись — Figma `button` (`6074:10027`): 16/24 SemiBold (`h5`) на всех размерах из макета;
// в компоненте есть только 56 dp, 40 и 48 остались ради мест вне `buttonBar`.
enum class ButtonSize(
    val height: Dp,
    val typography: TextStyle
) {
    S(40.dp, FinanceTypography.label2_strong),
    M(48.dp, FinanceTypography.h5),
    L(56.dp, FinanceTypography.h5)
}

enum class ButtonVariant { PRIMARY, SECONDARY }

@Suppress("ModifierParameter")
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    size: ButtonSize = ButtonSize.M,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    showSkeleton: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    icon: @Composable (() -> Unit)? = null,
    content: @Composable (() -> Unit)
) {
    val shape: Shape = RoundedCornerShape(Radius.btn)

    val resolvedContainerColor = containerColor ?: when {
        showSkeleton || !enabled -> FinanceTheme.colors.statePropsDisableBg
        variant == ButtonVariant.PRIMARY -> FinanceTheme.colors.brandDefault
        else -> FinanceTheme.colors.neutralMuted
    }
    val resolvedContentColor = contentColor ?: when {
        showSkeleton || !enabled -> FinanceTheme.colors.statePropsDisableText
        variant == ButtonVariant.PRIMARY -> FinanceTheme.colors.brandOnDefault
        // Figma `button` (вторичный вариант в `fsu.buttonGroup`): фон `neutral/muted`,
        // текст и иконка — `elements/default`, а не брендовый лайм.
        else -> FinanceTheme.colors.textDefault
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(size.height)
            .then(
                if (showSkeleton) Modifier.shimmer() else Modifier
            ),
        shape = shape,
        color = resolvedContainerColor,
        contentColor = resolvedContentColor,
        enabled = enabled && !showSkeleton
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                // Figma `button`: 16 dp слева и справа (padding слоя 0,16,0,16).
                .padding(horizontal = Spacing.md)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    // Figma `button` (pending=yes): лоадер 24×24 поверх подписи.
                    modifier = Modifier.size(24.dp),
                    color = resolvedContentColor,
                    strokeWidth = 2.dp
                )
            } else if (!showSkeleton) {
                CompositionLocalProvider(LocalTextStyle provides size.typography) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (icon != null) {
                            icon()
                            // Figma `fsu.buttonLabel`: `wrapLabel` с отступом 8 от иконки.
                            Spacer(modifier = Modifier.width(Spacing.sm))
                        }
                        content()
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun ButtonPreview_Primary() {
    MarleTheme {
        Button(onClick = {}) { Text("Основная") }
    }
}

@Preview
@Composable
private fun ButtonPreview_Secondary() {
    MarleTheme {
        Button(onClick = {}, variant = ButtonVariant.SECONDARY) { Text("Вторичная") }
    }
}

@Preview
@Composable
private fun ButtonPreview_Disabled() {
    MarleTheme {
        Button(onClick = {}, enabled = false) { Text("Отключена") }
    }
}
