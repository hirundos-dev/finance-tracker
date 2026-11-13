package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.R

/** Форма поля из макета `inputText`: 56 dp, радиус 16, заливка `neutral/muted`. */
private val InputShape = RoundedCornerShape(Radius.lg)

/**
 * Текстовое поле по компоненту дизайн-системы `inputText` (Figma `6992:34725`).
 *
 * Одна строка с подсказкой внутри: 56 dp, заливка `neutral/muted`, радиус 16,
 * отступы 16 по бокам, текст `h5` (16/24 SemiBold). Плавающей метки нет — в макете
 * она не предусмотрена: пока поле пустое, видна подсказка, иначе только значение.
 * [label] остаётся доступным именем поля, [placeholder] — пример формата, который
 * показывается вместо него, когда он задан.
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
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
    val showError = isError && enabled
    val showClear = isClearable && !readOnly && enabled && value.isNotEmpty()
    val hasTrailing = trailingIcon != null || showClear
    val hint = placeholder?.takeIf { it.isNotBlank() } ?: label
    val hintColor = when {
        !enabled -> colors.statePropsDisableText
        showError -> colors.errorDefault
        else -> colors.textMuted
    }
    val textColor = if (enabled) colors.textDefault else colors.statePropsDisableText

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(InputShape)
                .background(if (enabled) colors.neutralMuted else colors.statePropsDisableBg)
                // Справа отступ меньше: у IconButton свои 12 dp до иконки,
                // в сумме получается тот же 16 dp, что и в макете.
                .padding(start = Spacing.md, end = if (hasTrailing) Spacing.xs else Spacing.md),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(modifier = Modifier.width(Spacing.sm))
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = hint,
                            style = FinanceTypography.h5.copy(color = hintColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        // Однострочное поле ровно 56 dp — как в макете; многострочное
                        // растёт по тексту, иначе длинная заметка не помещается.
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (singleLine) {
                                    Modifier.height(56.dp)
                                } else {
                                    Modifier.heightIn(min = 56.dp)
                                }
                            )
                            .semantics { contentDescription = label },
                        textStyle = FinanceTypography.h5.copy(color = textColor),
                        cursorBrush = SolidColor(colors.brandDefault),
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        interactionSource = interactionSource,
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                innerTextField()
                            }
                        }
                    )
                }
                if (hasTrailing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showClear) {
                            IconButton(onClick = { onValueChange("") }) {
                                AppIcon24(
                                    painter = painterResource(R.drawable.ic_close_small),
                                    contentDescription = stringResource(R.string.clear_input),
                                    tint = colors.textSoft
                                )
                            }
                        }
                        trailingIcon?.invoke()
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
                modifier = Modifier.padding(horizontal = Spacing.md)
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun AppTextFieldPreviewEmpty() {
    MarleTheme {
        AppTextField(value = "", onValueChange = {}, label = "Сумма")
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun AppTextFieldPreviewFilled() {
    MarleTheme {
        AppTextField(value = "1250 продукты", onValueChange = {}, label = "Сумма и описание")
    }
}
