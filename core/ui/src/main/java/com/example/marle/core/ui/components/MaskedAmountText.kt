package com.example.marle.core.ui.components

import android.os.Build
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography

@Composable
fun MaskedAmountText(
    text: String,
    masked: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 8.dp
) {
    if (masked) {
        val description = stringResource(R.string.privacy_sum_hidden)
        // Modifier.blur поддерживается только с Android 12 (API 31): ниже — no-op,
        // и «замаскированная» сумма была бы видна как есть. На API < 31 длина рендерится
        // посимвольной заменой на «•» — ширина сохраняется, читаемость исчезает.
        val displayText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            text
        } else {
            text.map { '\u2022' }.joinToString("")
        }
        Text(
            text = displayText,
            style = style,
            color = color,
            modifier = modifier
                .blur(blurRadius)
                .semantics { contentDescription = description }
        )
    } else {
        Text(
            text = text,
            style = style,
            color = color,
            modifier = modifier
        )
    }
}

@Preview
@Composable
private fun MaskedAmountTextPreview() {
    MarleTheme {
        MaskedAmountText(
            text = "12 500,00 ₽",
            masked = true,
            style = FinanceTypography.h3,
            color = FinanceTheme.colors.textDefault
        )
    }
}