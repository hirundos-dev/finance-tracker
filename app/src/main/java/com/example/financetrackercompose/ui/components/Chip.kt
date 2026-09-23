package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    showResetIcon: Boolean = true
) {
    val resetAction = onReset?.takeIf { selected && showResetIcon }
    val isUnselected = !selected

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.full))
            .background(
                color = if (selected) FinanceTheme.colors.neutralDefault else FinanceTheme.colors.backgroundSurface03
            )
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onValueChange = { onClick() }
            )
            .padding(horizontal = Spacing.ms)
            .height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = text,
            style = FinanceTypography.caption,
            color = if (selected) FinanceTheme.colors.neutralOnDefault else FinanceTheme.colors.textDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (resetAction != null) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = { resetAction() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AppIcon16(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.reset),
                    tint = FinanceTheme.colors.neutralOnDefault.copy(alpha = 0.7f)
                )
            }
        } else if (isUnselected) {
            AppIcon16(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = FinanceTheme.colors.textSoft
            )
        }
    }
}

@Composable
fun <T> ChipFlow(
    items: List<T>,
    selectedItem: T?,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    textMapper: (T) -> String = { it.toString() },
    allowReset: Boolean = false,
    onReset: (() -> Unit)? = null
) {
    BarCloud(modifier = modifier.fillMaxWidth()) {
        items.forEach { item ->
            val isSelected = selectedItem == item
            Chip(
                text = textMapper(item),
                selected = isSelected,
                onClick = { onItemClick(item) },
                showResetIcon = allowReset && isSelected,
                onReset = onReset
            )
        }
    }
}

@Preview
@Composable
private fun ChipPreview_Selected() {
    FinanceTrackerTheme {
        Chip(text = "РџСЂРѕРґСѓРєС‚С‹", selected = true, onClick = {})
    }
}

@Preview
@Composable
private fun ChipPreview_Unselected() {
    FinanceTrackerTheme {
        Chip(text = "РўСЂР°РЅСЃРїРѕСЂС‚", selected = false, onClick = {})
    }
}

@Preview
@Composable
private fun ChipFlowPreview() {
    FinanceTrackerTheme {
        ChipFlow(
            items = listOf("РџСЂРѕРґСѓРєС‚С‹", "РўСЂР°РЅСЃРїРѕСЂС‚", "Р Р°Р·РІР»РµС‡РµРЅРёСЏ", "Р—РґРѕСЂРѕРІСЊРµ"),
            selectedItem = "РџСЂРѕРґСѓРєС‚С‹",
            onItemClick = {}
        )
    }
}