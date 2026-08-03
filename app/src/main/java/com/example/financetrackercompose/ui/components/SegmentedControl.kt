@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.financetrackercompose.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    val segmentWidthPx = if (size.width > 0) size.width / options.size else 0
    val segmentHeightPx = size.height

    val indicatorOffset by animateDpAsState(
        targetValue = with(density) { (segmentWidthPx * selectedIndex).toDp() },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "indicatorOffset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.full))
            .background(FinanceTheme.colors.backgroundSurface03)
            .padding(Spacing.xs)
            .onSizeChanged { size = it }
    ) {
        if (segmentWidthPx > 0) {
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .size(
                        width = with(density) { segmentWidthPx.toDp() },
                        height = with(density) { segmentHeightPx.toDp() }
                    )
                    .clip(RoundedCornerShape(Radius.full))
                    .background(FinanceTheme.colors.neutralDefault)
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.Tab }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) }
                        .padding(vertical = Spacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = if (index == selectedIndex) FinanceTypography.label2_strong
                                else FinanceTypography.label2,
                        color = if (index == selectedIndex) FinanceTheme.colors.neutralOnDefault
                                else FinanceTheme.colors.textSoft
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun SegmentedControlPreview() {
    FinanceTrackerTheme {
        SegmentedControl(
            options = listOf("День", "Неделя", "Месяц"),
            selectedIndex = 0,
            onSelect = {}
        )
    }
}
