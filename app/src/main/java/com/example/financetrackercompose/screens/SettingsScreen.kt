package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.components.ActionCard
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.tokens.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController
) {
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.nav_settings)
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            item {
                ActionCard(
                    icon = {
                        Icon(
                            Icons.Default.Backup,
                            contentDescription = null,
                            tint = FinanceTheme.colors.brandDefault,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    iconBackground = FinanceTheme.colors.brandMuted,
                    title = stringResource(R.string.settings_backup),
                    subtitle = stringResource(R.string.settings_backup_subtitle),
                    onClick = { navController.navigate(Screen.Backup.route) }
                )
            }
            item {
                ActionCard(
                    icon = {
                        Icon(
                            Icons.Default.Category,
                            contentDescription = null,
                            tint = FinanceTheme.colors.infoDefault,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    iconBackground = FinanceTheme.colors.infoMuted,
                    title = stringResource(R.string.nav_categories),
                    subtitle = stringResource(R.string.settings_categories_subtitle),
                    onClick = { navController.navigate(Screen.Categories.route) }
                )
            }
            item {
                ActionCard(
                    icon = {
                        Icon(
                            Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = FinanceTheme.colors.successDefault,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    iconBackground = FinanceTheme.colors.successMuted,
                    title = stringResource(R.string.settings_theme),
                    subtitle = stringResource(R.string.settings_theme_subtitle),
                    onClick = { navController.navigate(Screen.Theme.route) }
                )
            }
            item {
                ActionCard(
                    icon = {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = FinanceTheme.colors.extraDefault,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    iconBackground = FinanceTheme.colors.extraMuted,
                    title = stringResource(R.string.settings_about),
                    subtitle = stringResource(R.string.settings_about_subtitle),
                    onClick = { navController.navigate(Screen.About.route) }
                )
            }
        }
    }
}
