package com.example.marle.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.R
import com.example.marle.ui.components.BackIcon
import com.example.marle.ui.components.CustomNavigationBar
import com.example.marle.ui.theme.FinanceTheme
import com.example.marle.ui.theme.FinanceTypography
import com.example.marle.ui.theme.MarleTheme

// ponytail: плейсхолдер — структуру нового экрана обзора наполним позже (макет виджета в Figma)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewBetaScreen(
    navController: NavController
) {
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.settings_beta),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.overview_beta_placeholder),
                style = FinanceTypography.body1,
                color = FinanceTheme.colors.textSoft
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun OverviewBetaScreenPreview() {
    MarleTheme {
        val navController = rememberNavController()
        OverviewBetaScreen(navController = navController)
    }
}
