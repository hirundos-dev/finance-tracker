package com.example.financetrackercompose.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.SettingsGroupCard
import com.example.financetrackercompose.ui.components.SettingsRow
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
                SettingsGroupCard(title = stringResource(R.string.settings_group_general)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_theme),
                        subtitle = stringResource(R.string.settings_theme_subtitle),
                        icon = Icons.Default.DarkMode,
                        onClick = { navController.navigate(Screen.Theme.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_language),
                        subtitle = stringResource(R.string.settings_language_subtitle),
                        icon = Icons.Default.Language,
                        onClick = { navController.navigate(Screen.Language.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_privacy_hide),
                        subtitle = stringResource(R.string.settings_privacy_hide_subtitle),
                        icon = Icons.Default.VisibilityOff,
                        onClick = {},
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
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_data)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_backup),
                        subtitle = stringResource(R.string.settings_backup_subtitle),
                        icon = Icons.Default.Backup,
                        onClick = { navController.navigate(Screen.Backup.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.nav_categories),
                        subtitle = stringResource(R.string.settings_categories_subtitle),
                        icon = Icons.Default.Category,
                        onClick = { navController.navigate(Screen.Categories.route) }
                    )
                }
            }
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_misc)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_notifications),
                        subtitle = stringResource(R.string.settings_notifications_subtitle),
                        icon = Icons.Default.NotificationsActive,
                        onClick = { navController.navigate(Screen.Reminders.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_about),
                        subtitle = stringResource(R.string.settings_about_subtitle),
                        icon = Icons.Default.Info,
                        onClick = { navController.navigate(Screen.About.route) }
                    )
                }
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
