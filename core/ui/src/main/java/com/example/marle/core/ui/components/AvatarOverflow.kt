package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography

/**
 * Кружок переполнения «+N»: сколько элементов не поместилось в ряд.
 * Общий для стопки банков и стопки категорий — вид и логика одни и те же.
 */
@Composable
fun AvatarOverflow(
    count: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = FinanceTypography.caption
) {
    if (count <= 0) return
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(FinanceTheme.colors.backgroundSurface03),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+$count",
            style = textStyle,
            color = FinanceTheme.colors.textSoft
        )
    }
}
