package com.example.marle.core.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Spacing

/**
 * Контейнер чипов по компоненту Figma `chipsBar` (6814:37321): зазор 4, без
 * собственных отступов и фона.
 *
 * - `scrollable = true` (`is Scrollable=true`) — одна строка с горизонтальным скроллом;
 * - `scrollable = false` (`is Scrollable=false`) — перенос строк с тем же зазором 4.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipsBar(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(Spacing.xs),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Spacing.xs),
    content: @Composable () -> Unit
) {
    if (scrollable) {
        Row(
            modifier = modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    } else {
        FlowRow(
            modifier = modifier,
            horizontalArrangement = horizontalArrangement,
            verticalArrangement = verticalArrangement,
            content = { content() }
        )
    }
}

@Preview
@Composable
private fun ChipsBarPreview() {
    MarleTheme {
        ChipsBar(scrollable = false) {
            Text("Фильтр 1")
            Text("Фильтр 2")
            Text("Фильтр 3")
        }
    }
}
