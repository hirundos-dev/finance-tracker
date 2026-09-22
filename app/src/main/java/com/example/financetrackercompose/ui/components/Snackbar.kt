package com.example.financetrackercompose.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import com.example.financetrackercompose.utils.EventHelper
import com.example.financetrackercompose.utils.SnackbarType
import com.example.financetrackercompose.utils.UiEvent
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@Composable
fun AppSnackbarHost(
    eventHelper: EventHelper,
    modifier: Modifier = Modifier,
    vibrateOnError: () -> Unit = {}
) {
    var currentMessage by remember { mutableStateOf<String?>(null) }
    var currentType by remember { mutableStateOf(SnackbarType.INFO) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(eventHelper) {
        eventHelper.events.collect { event ->
            if (event is UiEvent.ShowSnackbar) {
                if (event.type == SnackbarType.ERROR) vibrateOnError()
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
        SnackbarType.SUCCESS -> Icons.Default.CheckCircle
        SnackbarType.ERROR -> Icons.Default.Error
        SnackbarType.WARNING -> Icons.Default.Warning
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
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = FinanceTheme.colors.textInverted,
                        modifier = Modifier.size(24.dp)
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
    FinanceTrackerTheme {
        AppSnackbarHost(eventHelper = EventHelper())
    }
}
