package com.example.marle.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ==================== СЕМАНТИЧЕСКИЕ ЦВЕТА ====================
data class SemanticColors(
    // brand
    val brandDefault: Color,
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
    val errorSoft: Color,
    val errorMuted: Color,
    val errorOnDefault: Color,

    // support success
    val successDefault: Color,
    val successSoft: Color,
    val successMuted: Color,
    val successOnDefault: Color,

    // support info
    val infoDefault: Color,
    val infoSoft: Color,
    val infoMuted: Color,
    val infoOnDefault: Color,

    // support warning
    val warningDefault: Color,
    val warningSoft: Color,
    val warningMuted: Color,
    val warningOnDefault: Color,

    // support extra
    val extraDefault: Color,
    val extraSoft: Color,
    val extraMuted: Color,
    val extraOnDefault: Color,

    // special fightclub
    val specialFightclubDefault: Color,
    val specialFightclubSoft: Color,
    val specialFightclubMuted: Color,
    val specialFightclubOnDefault: Color,

    // special snatch
    val specialSnatchDefault: Color,
    val specialSnatchSoft: Color,
    val specialSnatchMuted: Color,
    val specialSnatchOnDefault: Color,

    // outline
    val outlineDefault: Color,
    val outlineSoft: Color,
    val outlineMuted: Color,

    // text
    val textDefault: Color,
    val textSoft: Color,
    val textMuted: Color,
    val textInverted: Color,

    // background
    val backgroundSurface01: Color,
    val backgroundSurface02: Color,
    val backgroundSurface03: Color,
    val backgroundSurface04: Color,
    val backgroundSurface05: Color,

    val backgroundElevated01: Color,
    val backgroundElevated02: Color,
    val backgroundElevated03: Color,
    val backgroundElevated04: Color,
    val backgroundElevated05: Color,

    // Тело нижней шторки (Figma bs.bottomSheet, platform iOS/android: #F7F7F7)
    val backgroundSheetBody: Color,
    // Плашка драг-хэндла и подложка кнопки закрытия (Figma fig.handle: #E9EBEC)
    val backgroundSheetHandle: Color,

    val backgroundNone: Color,

    // state props
    val statePropsDisableBg: Color,
    val statePropsDisableText: Color,

    // alpha
    val alphaBrandDefault: Color,
    val alphaBrandSoft: Color,
    val alphaBrandMuted: Color,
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
private val ShadowColor = ColorPrimitives.GrayBlack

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

// ==================== СВЕТЛАЯ ТЕМА (из color-semantic-light) ====================
val LightTheme = SemanticColors(
    // brand
    brandDefault = ColorPrimitives.Brand40,
    brandSoft = ColorPrimitives.Brand60,
    brandMuted = ColorPrimitives.Brand80,
    brandOnDefault = ColorPrimitives.GrayWhite,

    // neutral
    neutralDefault = ColorPrimitives.Gray20,
    neutralSoft = ColorPrimitives.Gray40,
    neutralMuted = ColorPrimitives.Gray80,
    neutralOnDefault = ColorPrimitives.GrayWhite,

    // error
    errorDefault = ColorPrimitives.Error40,
    errorSoft = ColorPrimitives.Error60,
    errorMuted = ColorPrimitives.Error80,
    errorOnDefault = ColorPrimitives.GrayWhite,

    // success
    successDefault = ColorPrimitives.Success40,
    successSoft = ColorPrimitives.Success60,
    successMuted = ColorPrimitives.Success80,
    successOnDefault = ColorPrimitives.GrayWhite,

    // info
    infoDefault = ColorPrimitives.Info40,
    infoSoft = ColorPrimitives.Info60,
    infoMuted = ColorPrimitives.Info80,
    infoOnDefault = ColorPrimitives.GrayWhite,

    // warning
    warningDefault = ColorPrimitives.Warning40,
    warningSoft = ColorPrimitives.Warning60,
    warningMuted = ColorPrimitives.Warning80,
    warningOnDefault = ColorPrimitives.GrayWhite,

    // extra
    extraDefault = ColorPrimitives.Extra40,
    extraSoft = ColorPrimitives.Extra60,
    extraMuted = ColorPrimitives.Extra80,
    extraOnDefault = ColorPrimitives.GrayWhite,

    // special fightclub
    specialFightclubDefault = ColorPrimitives.Fightclub40,
    specialFightclubSoft = ColorPrimitives.Fightclub60,
    specialFightclubMuted = ColorPrimitives.Fightclub80,
    specialFightclubOnDefault = ColorPrimitives.GrayWhite,

    // special snatch
    specialSnatchDefault = ColorPrimitives.Snatch40,
    specialSnatchSoft = ColorPrimitives.Snatch60,
    specialSnatchMuted = ColorPrimitives.Snatch80,
    specialSnatchOnDefault = ColorPrimitives.GrayWhite,

    // outline
    outlineDefault = ColorPrimitives.Gray70,
    outlineSoft = ColorPrimitives.Gray80,
    outlineMuted = ColorPrimitives.Gray90,

    // text
    textDefault = ColorPrimitives.Gray10,
    textSoft = ColorPrimitives.Gray40,
    textMuted = ColorPrimitives.Gray60,
    textInverted = ColorPrimitives.Gray98,

    // background
    backgroundSurface01 = ColorPrimitives.GrayWhite,
    backgroundSurface02 = ColorPrimitives.Gray98,
    backgroundSurface03 = ColorPrimitives.Gray90,
    backgroundSurface04 = ColorPrimitives.Gray80,
    backgroundSurface05 = ColorPrimitives.Gray70,

    backgroundElevated01 = ColorPrimitives.GrayWhite,
    backgroundElevated02 = ColorPrimitives.GrayWhite,
    backgroundElevated03 = ColorPrimitives.GrayWhite,
    backgroundElevated04 = ColorPrimitives.GrayWhite,
    backgroundElevated05 = ColorPrimitives.GrayWhite,

    backgroundSheetBody = ColorPrimitives.Gray95,
    backgroundSheetHandle = ColorPrimitives.Gray85,

    backgroundNone = Color(0x00FFFFFF),

    // state props
    statePropsDisableBg = ColorPrimitives.Gray90,
    statePropsDisableText = ColorPrimitives.Gray70,

    // alpha
    alphaBrandDefault = ColorPrimitives.AlphaBrand50,
    alphaBrandSoft = ColorPrimitives.AlphaBrand30,
    alphaBrandMuted = ColorPrimitives.AlphaBrand10,
    alphaWhiteDefault = ColorPrimitives.AlphaWhite50,
    alphaWhiteSoft = ColorPrimitives.AlphaWhite30,
    alphaWhiteMuted = ColorPrimitives.AlphaWhite10,
    alphaBlackDefault = ColorPrimitives.AlphaBlack50,
    alphaBlackSoft = ColorPrimitives.AlphaBlack30,
    alphaBlackMuted = ColorPrimitives.AlphaBlack10,
)

// ==================== ТЁМНАЯ ТЕМА (из color-semantic-dark) ====================
val DarkTheme = SemanticColors(
    // brand
    brandDefault = ColorPrimitives.Brand40,
    brandSoft = ColorPrimitives.Brand30,
    brandMuted = ColorPrimitives.Brand15,
    brandOnDefault = ColorPrimitives.Gray90,

    // neutral
    neutralDefault = ColorPrimitives.Gray90,
    neutralSoft = ColorPrimitives.Gray70,
    neutralMuted = ColorPrimitives.Gray15,
    neutralOnDefault = ColorPrimitives.Gray20,

    // error
    errorDefault = ColorPrimitives.Error30,
    errorSoft = ColorPrimitives.Error50,
    errorMuted = ColorPrimitives.Error15,
    errorOnDefault = ColorPrimitives.Gray90,

    // success
    successDefault = ColorPrimitives.Success30,
    successSoft = ColorPrimitives.Success50,
    successMuted = ColorPrimitives.Success15,
    successOnDefault = ColorPrimitives.Gray90,

    // info
    infoDefault = ColorPrimitives.Info30,
    infoSoft = ColorPrimitives.Info50,
    infoMuted = ColorPrimitives.Info15,
    infoOnDefault = ColorPrimitives.Gray90,

    // warning
    warningDefault = ColorPrimitives.Warning30,
    warningSoft = ColorPrimitives.Warning50,
    warningMuted = ColorPrimitives.Warning15,
    warningOnDefault = ColorPrimitives.Gray90,

    // extra
    extraDefault = ColorPrimitives.Extra30,
    extraSoft = ColorPrimitives.Extra50,
    extraMuted = ColorPrimitives.Extra15,
    extraOnDefault = ColorPrimitives.Gray90,

    // special fightclub
    specialFightclubDefault = ColorPrimitives.Fightclub30,
    specialFightclubSoft = ColorPrimitives.Fightclub40,
    specialFightclubMuted = ColorPrimitives.Fightclub15,
    specialFightclubOnDefault = ColorPrimitives.Gray90,

    // special snatch
    specialSnatchDefault = ColorPrimitives.Snatch40,
    specialSnatchSoft = ColorPrimitives.Snatch60,
    specialSnatchMuted = ColorPrimitives.Snatch80,
    specialSnatchOnDefault = ColorPrimitives.Gray90,

    // outline
    outlineDefault = ColorPrimitives.Gray30,
    outlineSoft = ColorPrimitives.Gray20,
    outlineMuted = ColorPrimitives.Gray10,

    // text
    textDefault = ColorPrimitives.Gray90,
    textSoft = ColorPrimitives.Gray80,
    textMuted = ColorPrimitives.Gray60,
    textInverted = ColorPrimitives.Gray20,

    // background
    backgroundSurface01 = ColorPrimitives.Gray10,
    backgroundSurface02 = ColorPrimitives.Gray15,
    backgroundSurface03 = ColorPrimitives.Gray20,
    backgroundSurface04 = ColorPrimitives.Gray30,
    backgroundSurface05 = ColorPrimitives.Gray40,

    backgroundElevated01 = ColorPrimitives.Gray10,
    backgroundElevated02 = ColorPrimitives.Gray15,
    backgroundElevated03 = ColorPrimitives.Gray20,
    backgroundElevated04 = ColorPrimitives.Gray30,
    backgroundElevated05 = ColorPrimitives.Gray40,

    backgroundSheetBody = ColorPrimitives.Gray10,
    backgroundSheetHandle = ColorPrimitives.Gray20,

    backgroundNone = Color(0x00FFFFFF),

    // state props
    statePropsDisableBg = ColorPrimitives.Gray15,
    statePropsDisableText = ColorPrimitives.Gray40,

    // alpha
    alphaBrandDefault = ColorPrimitives.AlphaBrand50,
    alphaBrandSoft = ColorPrimitives.AlphaBrand30,
    alphaBrandMuted = ColorPrimitives.AlphaBrand10,
    alphaWhiteDefault = ColorPrimitives.AlphaWhite50,
    alphaWhiteSoft = ColorPrimitives.AlphaWhite20,
    alphaWhiteMuted = ColorPrimitives.AlphaWhite10,
    alphaBlackDefault = ColorPrimitives.AlphaBlack50,
    alphaBlackSoft = ColorPrimitives.AlphaBlack30,
    alphaBlackMuted = ColorPrimitives.AlphaBlack10,
)

// ==================== MATERIAL3 COLOR SCHEME (из semantic токенов) ====================
// Согласует Material3-компоненты (NavigationBar/Item, TextField, AlertDialog, Card,
// RadioButton и default-цвет Text) с выбранной темой приложения.
// Главное: onSurface = textDefault, чтобы Text без явного color наследовал корректный цвет.
val LightColorScheme = lightColorScheme(
    primary = ColorPrimitives.Brand40,
    onPrimary = ColorPrimitives.GrayWhite,
    primaryContainer = ColorPrimitives.Brand90,
    onPrimaryContainer = ColorPrimitives.Brand10,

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
    primary = ColorPrimitives.Brand40,
    onPrimary = ColorPrimitives.Gray90,
    primaryContainer = ColorPrimitives.Brand90,
    onPrimaryContainer = ColorPrimitives.Brand10,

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