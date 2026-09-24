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
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.components.AppIcon24
import com.example.financetrackercompose.ui.components.ActionCard
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.Switch
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.tokens.Spacing
import com.example.financetrackercompose.viewmodels.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    settingsViewModel: SettingsViewModel
) {
    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
    SettingsScreenContent(
        navController = navController,
        privacyHideEnabled = privacyHideEnabled,
        onPrivacyHideToggle = { settingsViewModel.setPrivacyHideEnabled(!privacyHideEnabled) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreenContent(
    navController: NavController,
    privacyHideEnabled: Boolean,
    onPrivacyHideToggle: () -> Unit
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
                        AppIcon24(
                            Icons.Default.Backup,
                            contentDescription = null,
                            tint = FinanceTheme.colors.brandDefault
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
                        AppIcon24(
                            Icons.Default.Category,
                            contentDescription = null,
                            tint = FinanceTheme.colors.infoDefault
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
                        AppIcon24(
                            Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = FinanceTheme.colors.successDefault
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
                        AppIcon24(
                            Icons.Default.Language,
                            contentDescription = null,
                            tint = FinanceTheme.colors.extraDefault
                        )
                    },
                    iconBackground = FinanceTheme.colors.extraMuted,
                    title = stringResource(R.string.settings_language),
                    subtitle = stringResource(R.string.settings_language_subtitle),
                    onClick = { navController.navigate(Screen.Language.route) }
                )
            }
            item {
                ActionCard(
                    icon = {
                        AppIcon24(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = FinanceTheme.colors.infoDefault
                        )
                    },
                    iconBackground = FinanceTheme.colors.infoMuted,
                    title = stringResource(R.string.settings_notifications),
                    subtitle = stringResource(R.string.settings_notifications_subtitle),
                    onClick = { navController.navigate(Screen.Reminders.route) }
                )
            }
            item {
                ActionCard(
                    icon = {
                        AppIcon24(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = FinanceTheme.colors.extraDefault
                        )
                    },
                    iconBackground = FinanceTheme.colors.extraMuted,
                    title = stringResource(R.string.settings_about),
                    subtitle = stringResource(R.string.settings_about_subtitle),
                    onClick = { navController.navigate(Screen.About.route) }
                )
            }
            item {
                ActionCard(
                    icon = {
                        AppIcon24(
                            Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = FinanceTheme.colors.infoDefault
                        )
                    },
                    iconBackground = FinanceTheme.colors.infoMuted,
                    title = stringResource(R.string.settings_privacy_hide),
                    subtitle = stringResource(R.string.settings_privacy_hide_subtitle),
                    showChevron = false,
                    trailing = {
                        Switch(
                            checked = privacyHideEnabled,
                            onClick = onPrivacyHideToggle
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun SettingsScreenPreview() {
    FinanceTrackerTheme {
        val navController = rememberNavController()
        SettingsScreenContent(
            navController = navController,
            privacyHideEnabled = true,
            onPrivacyHideToggle = {}
        )
    }
}
