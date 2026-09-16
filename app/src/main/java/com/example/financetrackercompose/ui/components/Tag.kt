package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.compositeOver
import com.example.financetrackercompose.ui.theme.ensureTextContrast
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

enum class TagStyle { NO_ACCENT, ACCENT, CUSTOM }

enum class TagColorScheme { SUCCESS, ERROR, WARNING, INFO, BASE }

data class TagThemeColors(val default: Color, val soft: Color, val onDefault: Color)

data class TagColors(val containerColor: Color, val labelColor: Color)

fun resolveTagColors(
    style: TagStyle,
    customColor: Color,
    colors: TagThemeColors
): TagColors = when (style) {
    TagStyle.NO_ACCENT -> TagColors(colors.soft, colors.default)
    TagStyle.ACCENT -> TagColors(colors.default, colors.onDefault)
    TagStyle.CUSTOM -> TagColors(customColor.copy(alpha = 0.15f), customColor)
}

@Composable
fun schemePalette(scheme: TagColorScheme): TagThemeColors {
    val c = FinanceTheme.colors
    return when (scheme) {
        TagColorScheme.SUCCESS -> TagThemeColors(c.successDefault, c.successSoft, c.successOnDefault)
        TagColorScheme.ERROR -> TagThemeColors(c.errorDefault, c.errorSoft, c.errorOnDefault)
        TagColorScheme.WARNING -> TagThemeColors(c.warningDefault, c.warningSoft, c.warningOnDefault)
        TagColorScheme.INFO -> TagThemeColors(c.infoDefault, c.infoSoft, c.infoOnDefault)
        TagColorScheme.BASE -> TagThemeColors(c.neutralDefault, c.neutralSoft, c.neutralOnDefault)
    }
}

@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    style: TagStyle = TagStyle.NO_ACCENT,
    scheme: TagColorScheme = TagColorScheme.BASE,
    customColor: Color = FinanceTheme.colors.brandDefault,
    icon: (@Composable () -> Unit)? = null,
    showSkeleton: Boolean = false,
    maxWidth: Dp = Dp.Unspecified
) {
    val palette = schemePalette(scheme)
    val resolved = resolveTagColors(style, customColor, palette)
    val container = compositeOver(resolved.containerColor, MaterialTheme.colorScheme.surface)
    val labelColor = ensureTextContrast(resolved.labelColor, container)

    val modifierWithWidth =
        if (maxWidth != Dp.Unspecified) modifier.widthIn(max = maxWidth) else modifier

    Box(
        modifier = modifierWithWidth
            .height(24.dp)
            .clip(RoundedCornerShape(Radius.full))
            .then(
                if (showSkeleton) Modifier.shimmer()
                else Modifier.background(container)
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Spacing.sm)
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(Spacing.xs))
            }
            if (!showSkeleton) {
                Text(
                    text = text,
                    style = FinanceTypography.caption,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CellTag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Tag(
        text = text,
        style = TagStyle.CUSTOM,
        customColor = color,
        modifier = modifier
    )
}

@Preview
@Composable
private fun TagPreview_AccentSuccess() {
    FinanceTrackerTheme {
        Tag(text = "Доход", style = TagStyle.ACCENT, scheme = TagColorScheme.SUCCESS)
    }
}

@Preview
@Composable
private fun TagPreview_NoAccentInfo() {
    FinanceTrackerTheme {
        Tag(text = "Инфо", style = TagStyle.NO_ACCENT, scheme = TagColorScheme.INFO)
    }
}

@Preview
@Composable
private fun TagPreview_Skeleton() {
    FinanceTrackerTheme {
        Tag(text = "Ожидание", showSkeleton = true)
    }
}