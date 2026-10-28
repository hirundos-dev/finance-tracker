package com.example.marle.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.tokens.Spacing
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.example.marle.core.designsystem.theme.MarleTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarCloud(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(Spacing.sm),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Spacing.sm),
    content: @Composable () -> Unit
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = { content() }
    )
}

@Preview
@Composable
private fun BarCloudPreview() {
    MarleTheme {
        BarCloud {
            Text("Tag 1")
            Text("Tag 2")
            Text("Tag 3")
            Text("Tag 4")
        }
    }
}
