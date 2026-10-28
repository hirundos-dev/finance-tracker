package com.example.marle.core.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.common.EventHelper
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.haptics.Haptics

@Composable
fun AppSnackbarHost(
    eventHelper: EventHelper,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    var currentMessage by remember { mutableStateOf<String?>(null) }
    var currentType by remember { mutableStateOf(SnackbarType.INFO) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(eventHelper) {
        eventHelper.events.collect { event ->
            if (event is UiEvent.ShowSnackbar) {
                if (event.type == SnackbarType.ERROR) haptics.error()
                currentMessage = event.message
                currentType = event.type
                isVisible = true
                delay(2.seconds)
                isVisible = false
            }
        }
    }

    val containerColor = when (currentType) {
        SnackbarType.SUCCESS -> FinanceTheme.colors.successDefault
        SnackbarType.ERROR -> FinanceTheme.colors.errorDefault
        SnackbarType.WARNING -> FinanceTheme.colors.warningDefault
        SnackbarType.INFO -> FinanceTheme.colors.infoDefault
    }

    val icon = when (currentType) {
        SnackbarType.SUCCESS -> Icons.Rounded.CheckCircle
        SnackbarType.ERROR -> Icons.Rounded.Error
        SnackbarType.WARNING -> Icons.Rounded.Warning
        SnackbarType.INFO -> null
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
            colors = CardDefaults.cardColors(
                containerColor = containerColor
            ),
            shape = RoundedCornerShape(Radius.md)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                icon?.let {
                    AppIcon24(
                        imageVector = it,
                        contentDescription = null,
                        tint = FinanceTheme.colors.textInverted
                    )
                }

                Text(
                    text = currentMessage ?: "",
                    color = FinanceTheme.colors.textInverted,
                    style = FinanceTypography.caption,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Preview
@Composable
private fun AppSnackbarHostPreview() {
    MarleTheme {
        AppSnackbarHost(eventHelper = EventHelper())
    }
}
