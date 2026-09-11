package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.utils.DateMask

@Composable
fun AppDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    variant: AppInputVariant = AppInputVariant.UNDERLINE,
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
        variant = variant,
        isError = isError,
        supportingText = supportingText,
        enabled = enabled,
        readOnly = readOnly,
        isClearable = isClearable,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = {
            if (enabled && !readOnly) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCalendarClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.DateRange,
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
    FinanceTrackerTheme {
        AppDateField(
            value = "15.05.2026",
            onValueChange = {},
            label = "Дата транзакции",
            onCalendarClick = {}
        )
    }
}
