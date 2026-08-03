package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.tokens.Spacing
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

@Composable
fun Bar(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(Spacing.sm),
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment,
        content = content
    )
}

@Preview
@Composable
private fun BarPreview() {
    FinanceTrackerTheme {
        Bar {
            Text("Item 1")
            Text("Item 2")
            Text("Item 3")
        }
    }
}
