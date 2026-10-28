package com.example.marle.feature.settings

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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.VisibilityOff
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
import com.example.marle.feature.settings.R
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.SettingsGroupCard
import com.example.marle.core.ui.components.SettingsRow
import com.example.marle.core.ui.components.Switch
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.R as CoreUiR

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
                title = stringResource(CoreUiR.string.nav_settings)
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_general)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_theme),
                        subtitle = stringResource(R.string.settings_theme_subtitle),
                        icon = Icons.Rounded.DarkMode,
                        onClick = { navController.navigate(Screen.Theme.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_language),
                        subtitle = stringResource(R.string.settings_language_subtitle),
                        icon = Icons.Rounded.Language,
                        onClick = { navController.navigate(Screen.Language.route) }
                    )
                    SettingsRow(
                        title = stringResource(CoreUiR.string.settings_currency),
                        subtitle = stringResource(R.string.settings_currency_subtitle),
                        icon = Icons.Rounded.CurrencyExchange,
                        onClick = { navController.navigate(Screen.Currency.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_privacy_hide),
                        subtitle = stringResource(R.string.settings_privacy_hide_subtitle),
                        icon = Icons.Rounded.VisibilityOff,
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
                        title = stringResource(CoreUiR.string.settings_backup),
                        subtitle = stringResource(R.string.settings_backup_subtitle),
                        icon = Icons.Rounded.Backup,
                        onClick = { navController.navigate(Screen.Backup.route) }
                    )
                    SettingsRow(
                        title = stringResource(CoreUiR.string.nav_categories),
                        subtitle = stringResource(R.string.settings_categories_subtitle),
                        icon = Icons.Rounded.Category,
                        onClick = { navController.navigate(Screen.Categories.route) }
                    )
                }
            }
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_misc)) {
                    SettingsRow(
                        title = stringResource(CoreUiR.string.settings_beta),
                        subtitle = stringResource(R.string.settings_beta_subtitle),
                        icon = Icons.Rounded.Science,
                        onClick = { navController.navigate(Screen.OverviewBeta.route) }
                    )
                    SettingsRow(
                        title = stringResource(CoreUiR.string.settings_notifications),
                        subtitle = stringResource(R.string.settings_notifications_subtitle),
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = { navController.navigate(Screen.Reminders.route) }
                    )
                    SettingsRow(
                        title = stringResource(CoreUiR.string.settings_about),
                        subtitle = stringResource(R.string.settings_about_subtitle),
                        icon = Icons.Rounded.Info,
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
    MarleTheme {
        val navController = rememberNavController()
        SettingsScreenContent(
            navController = navController,
            privacyHideEnabled = true,
            onPrivacyHideToggle = {}
        )
    }
}
