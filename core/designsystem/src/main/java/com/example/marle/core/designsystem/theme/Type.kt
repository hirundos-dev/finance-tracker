package com.example.marle.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.marle.core.designsystem.R

// Onest — вариативный шрифт (ось wght), поэтому один ресурс на все веса.
val OnestFont = FontFamily(
    Font(R.font.onest)
)

// Стили из набора Figma [Mobile]: 15 текстовых + 8 числовых.
// Справочник: docs/design-system/foundations/typography.md
object FinanceTypography {
    val display = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    )

    val h1 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp
    )

    val h2 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    )

    val h3 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    )

    val h4 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    )

    val h5 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    )

    val h6 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    val label1 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    )

    val label1_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    )

    val label2 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 16.sp
    )

    val label2_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    val body1 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    )

    val body2 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    val caption = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )

    val caption_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )

    // Числовые стили: отрицательный tracking обязателен, иначе цифры разъезжаются.
    val numberXXXL_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.3).sp
    )

    val numberXXL_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-1.12).sp
    )

    val numberXL_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.9).sp
    )

    val numberL = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.8).sp
    )

    val numberL_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.7).sp
    )

    val numberM = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.6).sp
    )

    val numberM_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.6).sp
    )

    val numberS_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.4).sp
    )
}
