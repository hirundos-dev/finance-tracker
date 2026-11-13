package com.example.marle.core.ui.components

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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppIcon24

private val SearchFieldShape = RoundedCornerShape(Radius.lg)

/**
 * Рамка поля поиска в координатах экрана.
 *
 * Тип живёт здесь, а не у экрана: рамку отдаёт компонент, потому что только он знает
 * про крестик очистки справа. Если измерять снаружи, через `modifier` вызывающей
 * стороны, крестик окажется за пределами измеренного прямоугольника, и тап по нему
 * будет считаться тапом мимо поля.
 */
data class SearchBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/**
 * Поле поиска по компоненту дизайн-системы `inputSearch` (Figma `6984:30527`):
 * 48 dp, заливка `neutral/muted`, радиус 16, отступы 16 по бокам, лупа 24 слева
 * с зазором 8, текст `h5` (16/24 SemiBold), крестик очистки справа.
 *
 * Отдельный компонент, а не вариант в AppTextField: у поля поиска своя высота
 * (48 вместо 56) и всегда есть лупа, а метки и многострочности нет вовсе.
 * Обводки и тени нет: поверхность читается за счёт заливки, фокус обозначен
 * цветом лупы и курсором.
 */
@Composable
fun AppSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    onSearch: (() -> Unit)? = null,
    onBoundsChanged: ((SearchBounds) -> Unit)? = null
) {
    val colors = FinanceTheme.colors
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hasValue = value.isNotEmpty()
    val focusRequester = remember { FocusRequester() }
    var restoreFocusAfterClear by remember { mutableStateOf(false) }

    // Крестик забирает фокус на себя, а вслед за очисткой текста исчезает вместе с
    // собой — фокусу не остаётся носителя, и клавиатура уходит. Возвращаем фокус
    // полю уже после пересборки, когда кнопки на экране больше нет.
    LaunchedEffect(value) {
        if (restoreFocusAfterClear) {
            restoreFocusAfterClear = false
            focusRequester.requestFocus()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(SearchFieldShape)
            .background(colors.neutralMuted)
            // Замер ДО горизонтального padding: рамка отдаётся наружу и должна
            // покрывать всю капсулу вместе с крестиком очистки.
            .onGloballyPositioned { coords ->
                onBoundsChanged?.let { report ->
                    val origin = coords.positionInRoot()
                    report(
                        SearchBounds(
                            left = origin.x,
                            top = origin.y,
                            right = origin.x + coords.size.width,
                            bottom = origin.y + coords.size.height
                        )
                    )
                }
            }
            // Справа отступ меньше: у IconButton свои 12 dp до иконки,
            // в сумме получается тот же 16 dp, что и в макете.
            .padding(start = Spacing.md, end = Spacing.xs),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon24(
                imageVector = Icons.Rounded.Search,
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
                        style = FinanceTypography.h5.copy(color = colors.textMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = placeholder },
                    singleLine = true,
                    textStyle = FinanceTypography.h5.copy(color = colors.textDefault),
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
                    onClick = {
                        onValueChange("")
                        restoreFocusAfterClear = true
                    },
                    modifier = Modifier.size(48.dp)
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
