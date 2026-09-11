package com.example.financetrackercompose.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

enum class AppInputVariant { UNDERLINE, BOX }

private const val LabelAnimationMs = 150

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    variant: AppInputVariant = AppInputVariant.UNDERLINE,
    placeholder: String? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isClearable: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val colors = FinanceTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val showError = isError && enabled
    val labelFloating = focused || value.isNotEmpty()
    val hasLeadingIcon = leadingIcon != null
    val showClear = isClearable && !readOnly && enabled && value.isNotEmpty()
    val hasTrailingIcon = trailingIcon != null || showClear

    val textTopPadding by animateDpAsState(
        targetValue = if (labelFloating) 32.dp else 20.dp,
        animationSpec = tween(LabelAnimationMs),
        label = "textTopPadding"
    )
    val labelOffsetY by animateDpAsState(
        targetValue = if (labelFloating) 8.dp else 20.dp,
        animationSpec = tween(LabelAnimationMs),
        label = "labelOffsetY"
    )

    val labelColor = when {
        !enabled -> colors.statePropsDisableText
        showError -> colors.errorDefault
        focused -> colors.brandDefault
        else -> colors.textSoft
    }
    val valueColor = if (enabled) colors.textDefault else colors.statePropsDisableText
    val lineColor = when {
        !enabled -> colors.outlineMuted
        showError -> colors.errorDefault
        focused -> colors.brandDefault
        else -> colors.outlineDefault
    }
    val leadingPadding = if (hasLeadingIcon) 48.dp else 0.dp
    val trailingPadding = when {
        trailingIcon != null && showClear -> 72.dp
        trailingIcon != null -> 48.dp
        showClear -> 32.dp
        else -> 0.dp
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .then(
                    if (variant == AppInputVariant.BOX) {
                        Modifier.drawBehind {
                            drawRoundRect(
                                color = if (readOnly && !focused) colors.backgroundSurface03 else lineColor,
                                cornerRadius = CornerRadius(24.dp.toPx()),
                                style = if (readOnly && !focused) {
                                    Fill
                                } else {
                                    Stroke(width = 1.dp.toPx())
                                }
                            )
                        }
                    } else {
                        Modifier.drawBehind {
                            if (readOnly && !focused) return@drawBehind
                            drawLine(
                                color = lineColor,
                                start = Offset(0f, size.height - 1.dp.toPx()),
                                end = Offset(size.width, size.height - 1.dp.toPx()),
                                strokeWidth = if (focused) 2.dp.toPx() else 1.dp.toPx()
                            )
                        }
                    }
                )
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = leadingPadding,
                        top = textTopPadding,
                        end = trailingPadding,
                        bottom = 8.dp
                    ),
                textStyle = TextStyle(
                    color = valueColor,
                    fontSize = FinanceTypography.body2.fontSize,
                    lineHeight = 24.sp,
                    fontFamily = FinanceTypography.body2.fontFamily,
                    fontWeight = FinanceTypography.body2.fontWeight
                ),
                cursorBrush = SolidColor(colors.brandDefault),
                enabled = enabled,
                readOnly = readOnly,
                singleLine = singleLine,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interactionSource,
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxSize()) {
                        if (value.isEmpty() && !focused && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = FinanceTypography.body2.copy(color = labelColor),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = leadingPadding, top = textTopPadding)
                            )
                        }
                        innerTextField()
                    }
                }
            )
            Text(
                text = label,
                style = if (labelFloating) {
                    FinanceTypography.caption.copy(color = labelColor, lineHeight = 20.sp)
                } else {
                    FinanceTypography.label2.copy(color = labelColor)
                },
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(y = labelOffsetY)
                    .padding(horizontal = leadingPadding)
                    .semantics { contentDescription = label }
            )
            if (hasLeadingIcon) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp)
                ) {
                    leadingIcon?.invoke()
                }
            }
            if (showClear || trailingIcon != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showClear) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onValueChange("") }
                        ) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = stringResource(R.string.clear_input),
                                tint = colors.textSoft,
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.Center)
                            )
                        }
                    }
                    if (trailingIcon != null) {
                        trailingIcon.invoke()
                    }
                }
            }
        }
        if (supportingText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = supportingText,
                style = FinanceTypography.caption.copy(
                    color = if (showError) colors.errorDefault else colors.textSoft
                ),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun AppTextFieldPreviewEmpty() {
    FinanceTrackerTheme {
        AppTextField(value = "", onValueChange = {}, label = "Сумма")
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun AppTextFieldPreviewFilled() {
    FinanceTrackerTheme {
        AppTextField(value = "1250 продукты", onValueChange = {}, label = "Сумма и описание")
    }
}
