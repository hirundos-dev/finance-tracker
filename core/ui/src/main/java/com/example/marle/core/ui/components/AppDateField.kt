package com.example.marle.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.common.DateMask
import com.example.marle.core.ui.components.AppIcon24

@Composable
fun AppDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isClearable: Boolean = false,
    onCalendarClick: () -> Unit
) {
    AppTextField(
        value = value,
        onValueChange = { input ->
            onValueChange(DateMask.format(input.filter { it.isDigit() }))
        },
        label = label,
        modifier = modifier,
        isError = isError,
        supportingText = supportingText,
        enabled = enabled,
        readOnly = readOnly,
        isClearable = isClearable,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = {
            // Календарь остаётся доступным и в read-only поле: выбор даты
            // происходит только через пикер (экран цели, макет `7294:53869`).
            if (enabled) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCalendarClick),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon24(
                        Icons.Rounded.DateRange,
                        contentDescription = stringResource(R.string.transaction_date_picker),
                        tint = FinanceTheme.colors.textSoft
                    )
                }
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun AppDateFieldPreview() {
    MarleTheme {
        AppDateField(
            value = "15.05.2026",
            onValueChange = {},
            label = "Дата транзакции",
            onCalendarClick = {}
        )
    }
}
