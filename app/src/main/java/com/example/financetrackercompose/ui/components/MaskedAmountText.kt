package com.example.financetrackercompose.ui.components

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
import com.example.financetrackercompose.R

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
        Text(
            text = text,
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