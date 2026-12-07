package com.example.marle.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.haptics.LocalHaptics
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.R as CoreUiR

@Stable
class SwipeState(private val _activeKey: MutableState<Any?>) {
    val activeKey: Any? get() = _activeKey.value

    fun activate(key: Any?) {
        _activeKey.value = key
    }

    fun deactivate(key: Any?) {
        if (_activeKey.value == key) _activeKey.value = null
    }
}

@Composable
fun rememberSwipeState(): SwipeState {
    val activeKey = remember { mutableStateOf<Any?>(null) }
    return remember { SwipeState(activeKey) }
}

private val SwipeAnimationSpec: AnimationSpec<Float> = tween(durationMillis = 200)

@Composable
fun SwipeButtonLayoutBase(
    swipeKey: Any? = null,
    swipeState: SwipeState? = null,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)? = null,
    buttonSize: Dp = 48.dp,
    buttonSpacing: Dp = Spacing.sm,
    startPadding: Dp = Spacing.md,
    endPadding: Dp = Spacing.md,
    containerColor: Color = FinanceTheme.colors.backgroundSurface02,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHaptics.current

    val editLabel = stringResource(R.string.change)
    val deleteLabel = stringResource(CoreUiR.string.delete)

    val buttonCount = if (onDelete != null) 2 else 1
    val totalButtonsWidth = buttonSize * buttonCount + (if (buttonCount > 1) buttonSpacing else 0.dp) + endPadding + startPadding
    val totalButtonsWidthPx = with(density) { totalButtonsWidth.toPx() }
    val thresholdPx = with(density) { (buttonSize / 2).toPx() }

    val offsetX = remember { Animatable(0f) }

    val currentKey by rememberUpdatedState(swipeKey)
    LaunchedEffect(swipeState?.activeKey) {
        val active = swipeState?.activeKey
        if (active != null && active != currentKey && offsetX.value != 0f) {
            offsetX.animateTo(0f, SwipeAnimationSpec)
        }
    }

    Box(modifier = Modifier.fillMaxWidth().clipToBounds()) {
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(totalButtonsWidth)
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(
                onClick = {
                    scope.launch { offsetX.animateTo(0f, SwipeAnimationSpec) }
                    haptics.select()
                    onEdit()
                },
                modifier = Modifier.size(buttonSize)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(FinanceTheme.colors.neutralMuted),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon24(
                        Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.change),
                        tint = FinanceTheme.colors.neutralDefault
                    )
                }
            }

            if (onDelete != null) {
                Spacer(modifier = Modifier.width(buttonSpacing))

                IconButton(
                    onClick = {
                        scope.launch { offsetX.animateTo(0f, SwipeAnimationSpec) }
                        haptics.confirm()
                        onDelete()
                    },
                    modifier = Modifier.size(buttonSize)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(FinanceTheme.colors.neutralMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon24(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(CoreUiR.string.delete),
                            tint = FinanceTheme.colors.errorDefault
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(endPadding))
        }

        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .semantics {
                    role = Role.Button
                    customActions = buildList {
                        add(CustomAccessibilityAction(editLabel) { onEdit(); true })
                        if (onDelete != null) {
                            add(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
                        }
                    }
                }
                .pointerInput(swipeKey, totalButtonsWidthPx, thresholdPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val target = if (offsetX.value < -thresholdPx * 0.5f) {
                                    swipeState?.activate(swipeKey)
                                    -totalButtonsWidthPx
                                } else {
                                    swipeState?.deactivate(swipeKey)
                                    0f
                                }
                                offsetX.animateTo(target, SwipeAnimationSpec)
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val newValue = (offsetX.value + dragAmount)
                                    .coerceIn(-totalButtonsWidthPx, 0f)
                                offsetX.snapTo(newValue)
                            }
                        }
                    )
                },
            color = containerColor,
            shape = RoundedCornerShape(Radius.lg)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Preview
@Composable
private fun SwipeButtonLayoutPreview() {
    MarleTheme {
        SwipeButtonLayoutBase(
            onEdit = {},
            onDelete = {}
        ) {
            UniversalCell(
                title = "Свайп влево",
                value = "1 000 ₽"
            )
        }
    }
}
