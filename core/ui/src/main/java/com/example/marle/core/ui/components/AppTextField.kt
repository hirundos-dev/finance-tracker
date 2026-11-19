package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
 * Текстовое поле по компоненту дизайн-системы `inputText` (Figma `6793:53848`).
 *
 * Плашка 56 dp с заливкой `neutral/muted`, радиус 16, отступы 16 по бокам и 8 сверху
 * и снизу. Внутри два состояния:
 * - пустое — одна строка-подсказка `h5` (16/24 SemiBold) `textMuted`;
 * - заполненное — над значением появляется метка 12/16 Regular `textSoft`,
 *   значение — `h5` `textDefault`; вместе это 40 dp (16 + 24), ровно как в макете.
 *
 * Состояния из компонента: `disabled` — заливка `statePropsDisableBg`, метка
 * `textSoft`, значение `statePropsDisableText`; `error` — заливка
 * `backgroundElevated01` и рамка 2 dp `errorDefault`; `active` — рамка 2 dp
 * `brandDefault`; описание под полем — 12/16 Regular с зазором 8.
 *
 * [label] служит и видимой меткой заполненного поля, и `contentDescription`,
 * поэтому отдельного имени поля не требуется. [placeholder] — пример формата:
 * если он задан, пустое поле показывает его вместо метки.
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
    val isFocused by interactionSource.collectIsFocusedAsState()
    val showError = isError && enabled
    val showClear = isClearable && !readOnly && enabled && value.isNotEmpty()
    val hasTrailing = trailingIcon != null || showClear
    val hint = placeholder?.takeIf { it.isNotBlank() } ?: label
    val filled = value.isNotEmpty()
    val hintColor = if (enabled) colors.textMuted else colors.statePropsDisableText
    val textColor = if (enabled) colors.textDefault else colors.statePropsDisableText
    val backgroundColor = when {
        showError -> colors.backgroundElevated01
        !enabled -> colors.statePropsDisableBg
        else -> colors.neutralMuted
    }
    val borderColor = when {
        showError -> colors.errorDefault
        // Рамка фокуса есть только в активном варианте компонента; read-only
        // фокусу не подлежит по смыслу, поэтому её не показывает.
        enabled && !readOnly && isFocused -> colors.brandDefault
        else -> Color.Transparent
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(InputShape)
                .background(backgroundColor)
                .then(
                    if (borderColor != Color.Transparent) {
                        Modifier.border(2.dp, borderColor, InputShape)
                    } else {
                        Modifier
                    }
                )
                // Справа отступ меньше: у IconButton свои 12 dp до иконки,
                // в сумме получается тот же 16 dp, что и в макете.
                .padding(
                    start = Spacing.md,
                    end = if (hasTrailing) Spacing.xs else Spacing.md,
                    top = Spacing.sm,
                    bottom = Spacing.sm
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (filled) {
                        Text(
                            text = label,
                            style = FinanceTypography.caption,
                            color = colors.textSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (!filled) {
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
                            // Высоту задаёт содержимое: одна строка — 24 dp, многострочное
                            // поле растёт по тексту, а плашку держит heightIn(min = 56).
                            // Минимум 24 dp нужен пустому полю, иначе у него не остаётся
                            // области нажатия, кроме подсказки-оверлея.
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 24.dp)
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
                                // Без fillMaxSize(): иначе decorationBox наследует
                                // неограниченную высоту родителя, и область нажатия
                                // поля растягивается на весь экран.
                                Box(contentAlignment = Alignment.CenterStart) {
                                    innerTextField()
                                }
                            }
                        )
                    }
                }
                if (hasTrailing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showClear) {
                            IconButton(onClick = { onValueChange("") }) {
                                AppIcon24(
                                    painter = painterResource(R.drawable.ic_close_small),
                                    contentDescription = stringResource(R.string.clear_input),
                                    tint = colors.textDefault
                                )
                            }
                        }
                        trailingIcon?.invoke()
                    }
                }
            }
        }
        if (supportingText != null) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = supportingText,
                style = FinanceTypography.caption.copy(
                    color = if (showError) colors.errorDefault else colors.textSoft
                )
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
