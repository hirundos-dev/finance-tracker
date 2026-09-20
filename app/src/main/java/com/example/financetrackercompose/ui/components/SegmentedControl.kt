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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

data class Segment(
    val label: String? = null,
    val icon: ImageVector? = null,
    val enabled: Boolean = true
) {
    init {
        require(label != null || icon != null) { "Segment must have a label or an icon" }
    }
}

@Composable
fun SegmentedControl(
    segments: List<Segment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp
) {
    require(segments.size in 2..3) { "SegmentedControl supports 2..3 segments" }
    require(selectedIndex in segments.indices) { "selectedIndex out of bounds" }

    val selectedEnabled = segments[selectedIndex].enabled
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    val segmentWidthPx = if (size.width > 0 && selectedEnabled) size.width / segments.size else 0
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
                    .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                    .size(
                        width = with(density) { segmentWidthPx.toDp() },
                        height = with(density) { segmentHeightPx.toDp() }
                    )
                    .clip(RoundedCornerShape(Radius.full))
                    .background(FinanceTheme.colors.neutralDefault)
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            segments.forEachIndexed { index, segment ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .semantics {
                            role = Role.Tab
                            if (isSelected) selected = true
                            if (!segment.enabled) disabled()
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = segment.enabled
                        ) { onSelect(index) }
                        .padding(horizontal = Spacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        segment.icon?.let { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(iconSize),
                                tint = if (segment.enabled) FinanceTheme.colors.textDefault
                                       else FinanceTheme.colors.statePropsDisableText
                            )
                        }
                        if (segment.label != null) {
                            Text(
                                text = segment.label,
                                style = if (isSelected) FinanceTypography.label2_strong
                                        else FinanceTypography.label2,
                                color = if (!segment.enabled) FinanceTheme.colors.statePropsDisableText
                                        else if (isSelected) FinanceTheme.colors.neutralOnDefault
                                        else FinanceTheme.colors.textSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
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
            segments = listOf(
                Segment(label = "День"),
                Segment(label = "Неделя", icon = Icons.Default.Star),
                Segment(label = "Месяц", enabled = false)
            ),
            selectedIndex = 0,
            onSelect = {}
        )
    }
}