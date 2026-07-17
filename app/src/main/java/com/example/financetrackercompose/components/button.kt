package com.example.financetrackercompose.components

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
import com.example.financetrackercompose.utils.shimmer

enum class ButtonSize(
    val height: Dp,
    val typography: TextStyle
) {
    S(40.dp, FinanceTypography.label2_strong),
    M(48.dp, FinanceTypography.label1_strong),
    L(56.dp, FinanceTypography.label1_strong)
}

enum class ButtonVariant { PRIMARY, SECONDARY }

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
    val shape: Shape = RoundedCornerShape(20.dp)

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
                .padding(horizontal = 16.dp)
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
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        content()
                    }
                }
            }
        }
    }
}
