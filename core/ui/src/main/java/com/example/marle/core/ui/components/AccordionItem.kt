package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.ui.components.AppIcon24

@Composable
fun AccordionItem(
    title: String,
    value: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    expandDesc: String,
    collapseDesc: String,
    modifier: Modifier = Modifier,
    masked: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val maskedPlaceholder = stringResource(R.string.privacy_amount_placeholder)
    val expandedState = stringResource(R.string.accessibility_expanded)
    val collapsedState = stringResource(R.string.accessibility_collapsed)
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.lg))
                .toggleable(
                    value = expanded,
                    role = Role.Button,
                    onValueChange = { onToggle() }
                )
                .semantics {
                    contentDescription = buildString {
                        append(title).append(", ")
                        append(if (masked) maskedPlaceholder else value).append(", ")
                        append(if (expanded) collapseDesc else expandDesc)
                    }
                    // stateDescription описывает только состояние, действие — в contentDescription
                    stateDescription = if (expanded) expandedState else collapsedState
                }
                .padding(vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = title,
                        style = FinanceTypography.h4,
                        color = FinanceTheme.colors.textDefault,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    MaskedAmountText(
                        text = value,
                        masked = masked,
                        style = FinanceTypography.h3,
                        color = FinanceTheme.colors.textDefault
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                AppIcon24(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textSoft
                )
            }
        }
        if (expanded) {
            content()
        }
    }
}

@Preview
@Composable
private fun AccordionItemPreview() {
    MarleTheme {
        AccordionItem(
            title = "Продукты",
            value = "12 500 ₽",
            expanded = true,
            onToggle = {},
            expandDesc = "Показать детали",
            collapseDesc = "Скрыть детали"
        ) {
            Text(
                text = "Список покупок",
                style = FinanceTypography.body2,
                color = FinanceTheme.colors.textSoft,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}
