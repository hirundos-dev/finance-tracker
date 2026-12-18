package com.example.marle.core.designsystem.theme

import android.graphics.Paint
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ==================== СЕМАНТИЧЕСКИЕ ЦВЕТА ====================
// Значения — из Figma Palka UI, см. docs/design-system/foundations/colors.md
data class SemanticColors(
    // brand
    val brandDefault: Color,
    val brandHard: Color,
    val brandSoft: Color,
    val brandMuted: Color,
    val brandOnDefault: Color,

    // neutral
    val neutralDefault: Color,
    val neutralSoft: Color,
    val neutralMuted: Color,
    val neutralOnDefault: Color,

    // support error
    val errorDefault: Color,
    val errorHard: Color,
    val errorSoft: Color,
    val errorMuted: Color,
    val errorOnDefault: Color,

    // support success
    val successDefault: Color,
    val successHard: Color,
    val successSoft: Color,
    val successMuted: Color,
    val successOnDefault: Color,

    // support info
    val infoDefault: Color,
    val infoHard: Color,
    val infoSoft: Color,
    val infoMuted: Color,
    val infoOnDefault: Color,

    // support warning
    val warningDefault: Color,
    val warningHard: Color,
    val warningSoft: Color,
    val warningMuted: Color,
    val warningOnDefault: Color,

    // support extra
    val extraDefault: Color,
    val extraHard: Color,
    val extraSoft: Color,
    val extraMuted: Color,
    val extraOnDefault: Color,

    // outline
    val outlineDefault: Color,
    val outlineSoft: Color,
    val outlineMuted: Color,

    // text (Figma: elements/*)
    val textDefault: Color,
    val textSoft: Color,
    val textMuted: Color,
    val textInverted: Color,

    // background
    val backgroundSurface01: Color,
    val backgroundSurface02: Color,
    val backgroundSurface03: Color,

    val backgroundElevated01: Color,
    val backgroundElevated02: Color,
    val backgroundElevated03: Color,

    val backgroundNone: Color,

    // static — не меняются темой
    val staticLight: Color,
    val staticDark: Color,

    // state props
    val statePropsDisableBg: Color,
    val statePropsDisableText: Color,

    // alpha
    val alphaBrandDefault: Color,
    val alphaWhiteDefault: Color,
    val alphaWhiteSoft: Color,
    val alphaWhiteMuted: Color,
    val alphaBlackDefault: Color,
    val alphaBlackSoft: Color,
    val alphaBlackMuted: Color,
)

// ==================== ТОКЕНЫ ТЕНИ (ELEVATION) ====================
data class ElevationTokens(
    val none: Dp = 0.dp,
    val xsmall: Dp = 1.dp,
    val small: Dp = 2.dp,
    val medium: Dp = 4.dp,
    val large: Dp = 8.dp,
    val xlarge: Dp = 12.dp,
    val xxlarge: Dp = 16.dp,
)

val LightElevations = ElevationTokens()

// Тень элевации в светлой теме — тёмная (чёрная с alpha), Material-стандарт.
// В тёмной теме тень полностью отключается: нейтральные цвета там светлые,
// тень выглядела бы белёсой/светящейся.
private val ShadowColor = ColorPrimitives.Shadow

@Composable
private fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

@Composable
fun Modifier.smallShadow(shape: Shape = MaterialTheme.shapes.small): Modifier {
    if (isDarkTheme()) return this
    return this.shadow(
        elevation = LightElevations.small,
        shape = shape,
        clip = false,
        ambientColor = ShadowColor.copy(alpha = 0.30f),
        spotColor = ShadowColor.copy(alpha = 0.50f)
    )
}

@Composable
fun Modifier.mediumShadow(shape: Shape = MaterialTheme.shapes.medium): Modifier {
    if (isDarkTheme()) return this
    return this.shadow(
        elevation = LightElevations.medium,
        shape = shape,
        clip = false,
        ambientColor = ShadowColor.copy(alpha = 0.10f),
        spotColor = ShadowColor.copy(alpha = 0.14f)
    )
}

@Composable
fun Modifier.largeShadow(shape: Shape = MaterialTheme.shapes.large): Modifier {
    if (isDarkTheme()) return this
    return this.shadow(
        elevation = LightElevations.large,
        shape = shape,
        clip = false,
        ambientColor = ShadowColor.copy(alpha = 0.14f),
        spotColor = ShadowColor.copy(alpha = 0.20f)
    )
}

@Composable
fun Modifier.elevationShadow(
    level: ElevationLevel,
    shape: Shape = when (level) {
        ElevationLevel.SMALL -> MaterialTheme.shapes.small
        ElevationLevel.MEDIUM -> MaterialTheme.shapes.medium
        ElevationLevel.LARGE -> MaterialTheme.shapes.large
    }
): Modifier {
    return when (level) {
        ElevationLevel.SMALL -> this.smallShadow(shape)
        ElevationLevel.MEDIUM -> this.mediumShadow(shape)
        ElevationLevel.LARGE -> this.largeShadow(shape)
    }
}

enum class ElevationLevel { SMALL, MEDIUM, LARGE }

/**
 * Тени Figma (`effect styles`): у всех одна геометрия — dy = 8, spread 0,
 * цвет `#393939`; отличаются только blur и alpha. В тёмной теме alpha = 0,
 * поэтому [figmaShadow] там ничего не рисует.
 *
 * Источник: `docs/design-system/foundations/elevation.md`.
 */
enum class FigmaShadowStyle(
    val radius: Dp,
    val offsetY: Dp,
    val alpha: Float
) {
    NONE(0.dp, 0.dp, 0f),
    SHADOW_1(32.dp, 8.dp, 0.05f),
    SHADOW_2(40.dp, 8.dp, 0.10f),
    SHADOW_3(50.dp, 8.dp, 0.15f),
}

/**
 * Тень Figma с независимыми радиусом размытия и смещением: у elevation они
 * связаны, поэтому пару `radius 40 / offsetY 8` (карточка цели) или
 * `32 / 8` (карточка на плоскости) стандартной elevation не получить.
 */
@Composable
fun Modifier.figmaShadow(
    shape: RoundedCornerShape,
    style: FigmaShadowStyle
): Modifier {
    if (isDarkTheme() || style == FigmaShadowStyle.NONE) return this
    val shadowColor = ShadowColor.copy(alpha = style.alpha)
    return this.drawBehind {
        val corner = shape.topStart.toPx(size, this)
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = CornerRadius(corner)
                )
            )
        }
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                setShadowLayer(
                    style.radius.toPx(),
                    0f,
                    style.offsetY.toPx(),
                    shadowColor.toArgb()
                )
            }
            canvas.nativeCanvas.drawPath(path.asAndroidPath(), paint)
        }
    }
}

// ==================== СВЕТЛАЯ ТЕМА (из color-light) ====================
val LightTheme = SemanticColors(
    // brand
    brandDefault = ColorPrimitives.Brand500,
    brandHard = ColorPrimitives.Brand800,
    brandSoft = ColorPrimitives.Brand300,
    brandMuted = ColorPrimitives.Brand100,
    brandOnDefault = ColorPrimitives.Gray999,

    // neutral
    neutralDefault = ColorPrimitives.Gray900,
    neutralSoft = ColorPrimitives.Gray400,
    neutralMuted = ColorPrimitives.Gray200,
    neutralOnDefault = ColorPrimitives.Gray100,

    // error
    errorDefault = ColorPrimitives.Error500,
    errorHard = ColorPrimitives.Error800,
    errorSoft = ColorPrimitives.Error300,
    errorMuted = ColorPrimitives.Error100,
    errorOnDefault = ColorPrimitives.Gray900,

    // success
    successDefault = ColorPrimitives.Success500,
    successHard = ColorPrimitives.Success800,
    successSoft = ColorPrimitives.Success300,
    successMuted = ColorPrimitives.Success100,
    successOnDefault = ColorPrimitives.Gray900,

    // info
    infoDefault = ColorPrimitives.Info500,
    infoHard = ColorPrimitives.Info800,
    infoSoft = ColorPrimitives.Info300,
    infoMuted = ColorPrimitives.Info100,
    infoOnDefault = ColorPrimitives.Gray50,

    // warning
    warningDefault = ColorPrimitives.Warning500,
    warningHard = ColorPrimitives.Warning800,
    warningSoft = ColorPrimitives.Warning300,
    warningMuted = ColorPrimitives.Warning100,
    warningOnDefault = ColorPrimitives.Gray900,

    // extra
    extraDefault = ColorPrimitives.Extra500,
    extraHard = ColorPrimitives.Extra800,
    extraSoft = ColorPrimitives.Extra300,
    extraMuted = ColorPrimitives.Extra100,
    extraOnDefault = ColorPrimitives.Gray50,

    // outline
    outlineDefault = ColorPrimitives.Gray200,
    outlineSoft = ColorPrimitives.Gray100,
    outlineMuted = ColorPrimitives.Gray50,

    // text
    textDefault = ColorPrimitives.Gray900,
    textSoft = ColorPrimitives.Gray600,
    textMuted = ColorPrimitives.Gray400,
    textInverted = ColorPrimitives.Gray50,

    // background
    backgroundSurface01 = ColorPrimitives.Gray50,
    backgroundSurface02 = ColorPrimitives.Gray100,
    backgroundSurface03 = ColorPrimitives.Gray200,

    backgroundElevated01 = ColorPrimitives.Gray0,
    backgroundElevated02 = ColorPrimitives.Gray0,
    backgroundElevated03 = ColorPrimitives.Gray0,

    backgroundNone = ColorPrimitives.Gray0.copy(alpha = 0f),

    staticLight = ColorPrimitives.Gray0,
    staticDark = ColorPrimitives.Gray900,

    // state props
    statePropsDisableBg = ColorPrimitives.Gray100,
    statePropsDisableText = ColorPrimitives.Gray300,

    // alpha
    alphaBrandDefault = ColorPrimitives.Brand500.copy(alpha = 0.16f),
    alphaWhiteDefault = ColorPrimitives.Gray0.copy(alpha = 0.90f),
    alphaWhiteSoft = ColorPrimitives.Gray0.copy(alpha = 0.50f),
    alphaWhiteMuted = ColorPrimitives.Gray0.copy(alpha = 0.16f),
    alphaBlackDefault = ColorPrimitives.Gray999.copy(alpha = 0.90f),
    alphaBlackSoft = ColorPrimitives.Gray999.copy(alpha = 0.50f),
    alphaBlackMuted = ColorPrimitives.Gray999.copy(alpha = 0.16f),
)

// ==================== ТЁМНАЯ ТЕМА (из color-dark) ====================
val DarkTheme = SemanticColors(
    // brand
    brandDefault = ColorPrimitivesDark.Brand500,
    brandHard = ColorPrimitivesDark.Brand200,
    brandSoft = ColorPrimitivesDark.Brand800,
    brandMuted = ColorPrimitivesDark.Brand900,
    brandOnDefault = ColorPrimitives.Gray999,

    // neutral
    neutralDefault = ColorPrimitives.Gray500,
    neutralSoft = ColorPrimitives.Gray600,
    neutralMuted = ColorPrimitives.Gray800,
    neutralOnDefault = ColorPrimitives.Gray999,

    // error
    errorDefault = ColorPrimitivesDark.Error500,
    errorHard = ColorPrimitivesDark.Error200,
    errorSoft = ColorPrimitivesDark.Error800,
    errorMuted = ColorPrimitivesDark.Error900,
    errorOnDefault = ColorPrimitives.Gray900,

    // success
    successDefault = ColorPrimitivesDark.Success500,
    successHard = ColorPrimitivesDark.Success200,
    successSoft = ColorPrimitivesDark.Success800,
    successMuted = ColorPrimitivesDark.Success900,
    successOnDefault = ColorPrimitives.Gray900,

    // info
    infoDefault = ColorPrimitivesDark.Info500,
    infoHard = ColorPrimitivesDark.Info200,
    infoSoft = ColorPrimitivesDark.Info800,
    infoMuted = ColorPrimitivesDark.Info900,
    infoOnDefault = ColorPrimitives.Gray50,

    // warning
    warningDefault = ColorPrimitivesDark.Warning500,
    warningHard = ColorPrimitivesDark.Warning200,
    warningSoft = ColorPrimitivesDark.Warning800,
    warningMuted = ColorPrimitivesDark.Warning900,
    warningOnDefault = ColorPrimitives.Gray900,

    // extra
    extraDefault = ColorPrimitivesDark.Extra500,
    extraHard = ColorPrimitivesDark.Extra200,
    extraSoft = ColorPrimitivesDark.Extra800,
    extraMuted = ColorPrimitivesDark.Extra900,
    extraOnDefault = ColorPrimitives.Gray50,

    // outline
    outlineDefault = ColorPrimitives.Gray700,
    outlineSoft = ColorPrimitives.Gray800,
    outlineMuted = ColorPrimitives.Gray900,

    // text
    textDefault = ColorPrimitives.Gray50,
    textSoft = ColorPrimitives.Gray400,
    textMuted = ColorPrimitives.Gray700,
    textInverted = ColorPrimitives.Gray900,

    // background
    backgroundSurface01 = ColorPrimitives.Gray999,
    backgroundSurface02 = ColorPrimitives.Gray999,
    backgroundSurface03 = ColorPrimitives.Gray999,

    backgroundElevated01 = ColorPrimitives.Gray900,
    backgroundElevated02 = ColorPrimitives.Gray800,
    backgroundElevated03 = ColorPrimitives.Gray700,

    backgroundNone = ColorPrimitives.Gray999.copy(alpha = 0f),

    staticLight = ColorPrimitives.Gray0,
    staticDark = ColorPrimitives.Gray900,

    // state props
    statePropsDisableBg = ColorPrimitives.Gray900,
    statePropsDisableText = ColorPrimitives.Gray800,

    // alpha
    alphaBrandDefault = ColorPrimitivesDark.Brand500.copy(alpha = 0.16f),
    alphaWhiteDefault = ColorPrimitives.Gray0.copy(alpha = 0.90f),
    alphaWhiteSoft = ColorPrimitives.Gray0.copy(alpha = 0.50f),
    alphaWhiteMuted = ColorPrimitives.Gray0.copy(alpha = 0.16f),
    alphaBlackDefault = ColorPrimitives.Gray999.copy(alpha = 0.90f),
    alphaBlackSoft = ColorPrimitives.Gray999.copy(alpha = 0.50f),
    alphaBlackMuted = ColorPrimitives.Gray999.copy(alpha = 0.16f),
)

// ==================== MATERIAL3 COLOR SCHEME (из semantic токенов) ====================
// Согласует Material3-компоненты (NavigationBar/Item, TextField, AlertDialog, Card,
// RadioButton и default-цвет Text) с выбранной темой приложения.
// Главное: onSurface = textDefault, чтобы Text без явного color наследовал корректный цвет.
val LightColorScheme = lightColorScheme(
    primary = LightTheme.brandDefault,
    onPrimary = LightTheme.brandOnDefault,
    primaryContainer = LightTheme.brandMuted,
    onPrimaryContainer = LightTheme.brandHard,

    onSurface = LightTheme.textDefault,
    onSurfaceVariant = LightTheme.textSoft,
    surface = LightTheme.backgroundSurface02,
    background = LightTheme.backgroundSurface02,
    surfaceContainer = LightTheme.backgroundSurface01,
    surfaceContainerHigh = LightTheme.backgroundElevated01,

    secondaryContainer = LightTheme.brandMuted,
    onSecondaryContainer = LightTheme.brandOnDefault,

    outline = LightTheme.outlineDefault,
    outlineVariant = LightTheme.outlineSoft,

    error = LightTheme.errorDefault,
    onError = LightTheme.errorOnDefault,
)

// ==================== ТЁМНАЯ MATERIAL3 COLOR SCHEME ====================
val DarkColorScheme = darkColorScheme(
    primary = DarkTheme.brandDefault,
    onPrimary = DarkTheme.brandOnDefault,
    primaryContainer = DarkTheme.brandMuted,
    onPrimaryContainer = DarkTheme.brandHard,

    onSurface = DarkTheme.textDefault,
    onSurfaceVariant = DarkTheme.textSoft,
    surface = DarkTheme.backgroundSurface02,
    background = DarkTheme.backgroundSurface02,
    surfaceContainer = DarkTheme.backgroundSurface01,
    surfaceContainerHigh = DarkTheme.backgroundElevated01,

    secondaryContainer = DarkTheme.brandMuted,
    onSecondaryContainer = DarkTheme.brandOnDefault,

    outline = DarkTheme.outlineDefault,
    outlineVariant = DarkTheme.outlineSoft,

    error = DarkTheme.errorDefault,
    onError = DarkTheme.errorOnDefault,
)
