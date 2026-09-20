package com.example.financetrackercompose.ui.components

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
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import com.example.financetrackercompose.ui.components.shimmer
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

enum class ButtonSize(
    val height: Dp,
    val typography: TextStyle
) {
    S(40.dp, FinanceTypography.label2_strong),
    M(48.dp, FinanceTypography.label1_strong),
    L(56.dp, FinanceTypography.label1_strong)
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
        else -> FinanceTheme.colors.brandDefault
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
                .padding(horizontal = Spacing.lg)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(size.height * 0.12f),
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
                            Spacer(modifier = Modifier.width(Spacing.xs))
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
    FinanceTrackerTheme {
        Button(onClick = {}) { Text("Основная") }
    }
}

@Preview
@Composable
private fun ButtonPreview_Secondary() {
    FinanceTrackerTheme {
        Button(onClick = {}, variant = ButtonVariant.SECONDARY) { Text("Вторичная") }
    }
}

@Preview
@Composable
private fun ButtonPreview_Disabled() {
    FinanceTrackerTheme {
        Button(onClick = {}, enabled = false) { Text("Отключена") }
    }
}
