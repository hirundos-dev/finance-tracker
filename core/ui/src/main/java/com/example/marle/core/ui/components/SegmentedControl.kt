@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.marle.core.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.haptics.LocalHaptics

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
    modifier: Modifier = Modifier
) {
    require(segments.size in 2..3) { "SegmentedControl supports 2..3 segments" }
    require(selectedIndex in segments.indices) { "selectedIndex out of bounds" }

    val haptics = LocalHaptics.current

    val selectedEnabled = segments[selectedIndex].enabled
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val textMeasurer = rememberTextMeasurer()

    // Ширина сегмента — по контенту, а не равными долями: в макете 160/160/117.
    val segmentWeights = remember(segments, layoutDirection, density, textMeasurer) {
        segments.map { segment ->
            val labelWidth = segment.label?.let { label ->
                textMeasurer.measure(
                    text = AnnotatedString(label),
                    style = FinanceTypography.h6,
                    layoutDirection = layoutDirection
                ).size.width
            } ?: 0
            val iconWidth = if (segment.icon != null) with(density) { 16.dp.toPx() } else 0f
            val gap = if (segment.icon != null && segment.label != null) {
                with(density) { 14.dp.toPx() }
            } else {
                0f
            }
            val horizontalPadding = with(density) { 24.dp.toPx() }
            (labelWidth + iconWidth + gap + horizontalPadding).coerceAtLeast(1f)
        }
    }
    val totalWeight = segmentWeights.sum().coerceAtLeast(1f)

    val selectedWidthPx = if (size.width > 0 && selectedEnabled) {
        size.width * (segmentWeights[selectedIndex] / totalWeight)
    } else {
        0f
    }
    val selectedStartPx = if (size.width > 0 && selectedEnabled) {
        size.width * (segmentWeights.take(selectedIndex).sum() / totalWeight)
    } else {
        0f
    }
    val segmentHeightPx = size.height

    val indicatorOffset by animateDpAsState(
        targetValue = with(density) { selectedStartPx.toDp() },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "indicatorOffset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg))
            .background(FinanceTheme.colors.backgroundSurface03)
            .padding(Spacing.xs)
            .onSizeChanged { size = it }
    ) {
        if (selectedWidthPx > 0) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                    .size(
                        width = with(density) { selectedWidthPx.toDp() },
                        height = with(density) { segmentHeightPx.toDp() }
                    )
                    .clip(RoundedCornerShape(Radius.md))
                    .background(FinanceTheme.colors.neutralDefault)
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            segments.forEachIndexed { index, segment ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(segmentWeights[index])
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
                        ) { haptics.select(); onSelect(index) }
                        .padding(horizontal = Spacing.ms),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        segment.icon?.let { icon ->
                            AppIcon16(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (segment.enabled) FinanceTheme.colors.textDefault
                                       else FinanceTheme.colors.statePropsDisableText
                            )
                        }
                        if (segment.label != null) {
                            Text(
                                text = segment.label,
                                style = FinanceTypography.h6,
                                color = if (!segment.enabled) FinanceTheme.colors.statePropsDisableText
                                        else if (isSelected) FinanceTheme.colors.neutralOnDefault
                                        else FinanceTheme.colors.textDefault,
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
    MarleTheme {
        SegmentedControl(
            segments = listOf(
                Segment(label = "День"),
                Segment(label = "Неделя", icon = Icons.Rounded.Star),
                Segment(label = "Месяц", enabled = false)
            ),
            selectedIndex = 0,
            onSelect = {}
        )
    }
}