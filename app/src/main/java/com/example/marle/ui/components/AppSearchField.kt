package com.example.marle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.R
import com.example.marle.ui.theme.ElevationLevel
import com.example.marle.ui.theme.FinanceTheme
import com.example.marle.ui.theme.FinanceTypography
import com.example.marle.ui.theme.MarleTheme
import com.example.marle.ui.theme.elevationShadow
import com.example.marle.ui.tokens.Radius
import com.example.marle.ui.tokens.Spacing

private val SearchFieldShape = RoundedCornerShape(Radius.btn)

/**
 * Поле поиска: залитая поверхность без обводки, лупа слева, крестик очистки справа.
 *
 * Отдельный компонент, а не новый вариант в AppTextField: у AppTextField плавающая
 * метка, и в сложенном виде она не помещается в 48dp — метка уходит на 8dp вверх,
 * текст начинается на 32dp при lineHeight 24sp, то есть нужно 56dp. Здесь метки
 * нет вовсе, только плейсхолдер.
 *
 * Обводки нет намеренно: карточка читается за счёт заливки и тени. Фокус обозначен
 * цветом лупы и курсором.
 */
@Composable
fun AppSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    onSearch: (() -> Unit)? = null
) {
    val colors = FinanceTheme.colors
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hasValue = value.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .elevationShadow(ElevationLevel.SMALL, SearchFieldShape)
            .clip(SearchFieldShape)
            .background(colors.backgroundElevated01)
            .padding(horizontal = Spacing.sm),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon24(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (focused) colors.brandDefault else colors.textSoft
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (!hasValue && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = FinanceTypography.body2.copy(color = colors.textSoft),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = placeholder },
                    singleLine = true,
                    textStyle = FinanceTypography.body2.copy(color = colors.textDefault),
                    cursorBrush = SolidColor(colors.brandDefault),
                    interactionSource = interactionSource,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSearch?.invoke()
                            focusManager.clearFocus()
                        }
                    )
                )
            }
            if (hasValue) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(40.dp)
                ) {
                    AppIcon24(
                        painter = painterResource(R.drawable.ic_close_small),
                        contentDescription = stringResource(R.string.clear_input),
                        tint = colors.textSoft
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun AppSearchFieldPreviewEmpty() {
    MarleTheme {
        AppSearchField(
            value = "",
            onValueChange = {},
            placeholder = "Поиск по категориям, заметкам…"
        )
    }
}

@Preview
@Composable
private fun AppSearchFieldPreviewFilled() {
    MarleTheme {
        AppSearchField(
            value = "кофе",
            onValueChange = {},
            placeholder = "Поиск по категориям, заметкам…"
        )
    }
}
