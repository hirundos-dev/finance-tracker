package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.categoryPickerColors
import com.example.marle.core.ui.R
import com.example.marle.core.ui.availableIcons
import com.example.marle.core.ui.iconLabelRes

/**
 * Пикер иконки — один на все сущности: категории трат и доходов, цели, кешбэк,
 * будущие события. Список общий ([availableIcons]), поэтому выбранное имя
 * переносимо между сущностями.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconPicker(
    selectedIconName: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    PickerLabel(stringResource(R.string.category_icon_label))
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        availableIcons.forEach { option ->
            val isSelected = option.name == selectedIconName
            val label = stringResource(iconLabelRes(option.name))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) FinanceTheme.colors.brandDefault
                        else FinanceTheme.colors.backgroundSurface03
                    )
                    .then(
                        if (isSelected) Modifier.border(2.dp, FinanceTheme.colors.staticLight, CircleShape)
                        else Modifier
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option.name) }
                    )
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center
            ) {
                AppIcon24(
                    option.icon,
                    contentDescription = null,
                    tint = if (isSelected) FinanceTheme.colors.staticLight else FinanceTheme.colors.textDefault
                )
            }
        }
    }
}

/**
 * Пикер цвета по индексу в [colors]. По умолчанию — палитра категорий Figma
 * `additional` (см. `categoryPickerColors`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPicker(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Color>? = null,
) {
    val options = colors ?: categoryPickerColors()
    PickerLabel(stringResource(R.string.category_color_label))
    val labelBase = stringResource(R.string.category_color_label)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, color ->
            val isSelected = index == selectedIndex
            val label = "$labelBase ${index + 1}"
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        if (isSelected) Modifier.border(2.dp, FinanceTheme.colors.staticLight, CircleShape)
                        else Modifier
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(index) }
                    )
                    .semantics { contentDescription = label }
            )
        }
    }
}

@Composable
private fun PickerLabel(text: String) {
    Text(text, style = FinanceTypography.label1, color = FinanceTheme.colors.textSoft)
    Spacer(modifier = Modifier.height(4.dp))
}
