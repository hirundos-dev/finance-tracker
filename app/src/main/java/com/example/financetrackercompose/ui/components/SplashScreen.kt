package com.example.financetrackercompose.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import kotlinx.coroutines.delay

private const val SplashMinShowMillis = 600L

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(R.string.loading)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FinanceTheme.colors.backgroundSurface02)
            .semantics {
                contentDescription = loadingLabel
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.Center
    ) {
        LoaderDots()
    }
}

@Composable
fun AppStartSplash(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val monthSummaryList by viewModel.allMonthsData.collectAsStateWithLifecycle()
    val dataReady = monthSummaryList != null

    var minShown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SplashMinShowMillis)
        minShown = true
    }
    val visible = !(dataReady && minShown)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(300)),
        modifier = modifier
    ) {
        SplashScreen()
    }
}

@Preview
@Composable
private fun SplashScreenPreview() {
    FinanceTrackerTheme {
        SplashScreen()
    }
}