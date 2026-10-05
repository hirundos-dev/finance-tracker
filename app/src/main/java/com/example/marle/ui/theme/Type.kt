package com.example.marle.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.marle.R

val OnestFont = FontFamily(
    Font(R.font.onest)
)

// Просто объект со своими стилями
object FinanceTypography {
    val display = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 42.sp
    )

    val h1 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 38.sp
    )

    val h2 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 34.sp
    )

    val h3 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    )

    // Заголовок панели: 24/32 Semibold по спецификации Figma fig.panelHeader.
    // h2 (26/34) не подходит — используется в History и EmptyState, где нужен свой размер.
    val panelTitle = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    )

    val h4 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 26.sp
    )

    val h5 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    )

    val label1 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 26.sp
    )

    val label1_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 26.sp
    )

    val label2 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    )

    val label2_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    )

    val body1 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 26.sp
    )

    val body2 = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    )

    val caption = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )

    val caption_strong = TextStyle(
        fontFamily = OnestFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )

}