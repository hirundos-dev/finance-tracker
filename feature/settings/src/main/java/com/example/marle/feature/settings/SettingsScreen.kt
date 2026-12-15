package com.example.marle.feature.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.core.common.Currency
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.ThemeMode
import com.example.marle.feature.settings.R
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.ui.components.AppHeaderH1
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.SettingsGroupCard
import com.example.marle.core.ui.components.SettingsRow
import com.example.marle.core.ui.components.Switch
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.example.marle.core.ui.R as CoreUiR

private val BackupDateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    settingsViewModel: SettingsViewModel,
    cashbackCategoriesCount: Int = 0
) {
    val privacyHideEnabled by settingsViewModel.privacyHideEnabled.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val languageMode by settingsViewModel.languageMode.collectAsStateWithLifecycle()
    val currency by settingsViewModel.currency.collectAsStateWithLifecycle()
    val lastBackupAtEpochDay by settingsViewModel.lastBackupAtEpochDay.collectAsStateWithLifecycle()
    val categoriesCount by settingsViewModel.categoriesCount.collectAsStateWithLifecycle()
    val merchantsCount by settingsViewModel.merchantsCount.collectAsStateWithLifecycle()

    SettingsScreenContent(
        navController = navController,
        privacyHideEnabled = privacyHideEnabled,
        themeMode = themeMode,
        languageMode = languageMode,
        currency = currency,
        lastBackupAtEpochDay = lastBackupAtEpochDay,
        categoriesCount = categoriesCount,
        cashbackCategoriesCount = cashbackCategoriesCount,
        merchantsCount = merchantsCount,
        appVersion = settingsViewModel.appVersion,
        onPrivacyHideToggle = { settingsViewModel.setPrivacyHideEnabled(!privacyHideEnabled) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreenContent(
    navController: NavController,
    privacyHideEnabled: Boolean,
    themeMode: ThemeMode,
    languageMode: LanguageMode,
    currency: Currency,
    lastBackupAtEpochDay: Long,
    categoriesCount: Int,
    cashbackCategoriesCount: Int,
    merchantsCount: Int,
    appVersion: String,
    onPrivacyHideToggle: () -> Unit
) {
    val backupSubtitle = if (lastBackupAtEpochDay >= 0) {
        stringResource(
            R.string.settings_backup_last_change,
            LocalDate.ofEpochDay(lastBackupAtEpochDay).format(BackupDateFormat)
        )
    } else {
        stringResource(R.string.settings_backup_never)
    }
    val aboutSubtitle = stringResource(
        R.string.settings_about_version,
        appVersion.ifBlank { "—" }
    )

    // Макет 7121:37531: при скролле крупный заголовок уезжает, а его текст
    // проявляется в навбаре. Считаем по позиции первого элемента списка —
    // так порог не зависит от системного масштаба шрифта.
    val listState = rememberLazyListState()
    val isTitleCollapsed by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val title = info.visibleItemsInfo.firstOrNull { it.index == 0 }
            info.totalItemsCount > 0 && (title == null || title.offset + title.size <= 0)
        }
    }
    val titleAlpha by animateFloatAsState(
        targetValue = if (isTitleCollapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "settingsTitleAlpha"
    )

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = if (titleAlpha > 0f) stringResource(R.string.settings_screen_title) else null,
                titleAlpha = titleAlpha,
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(
                start = Spacing.md,
                end = Spacing.md,
                bottom = Spacing.lg
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl)
        ) {
            item {
                AppHeaderH1(title = stringResource(R.string.settings_screen_title))
            }
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_general)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_row_theme),
                        subtitle = stringResource(themeMode.labelRes()),
                        icon = Icons.Rounded.Contrast,
                        onClick = { navController.navigate(Screen.Theme.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_language),
                        subtitle = stringResource(languageMode.labelRes()),
                        icon = Icons.Rounded.Language,
                        onClick = { navController.navigate(Screen.Language.route) }
                    )
                    SettingsRow(
                        title = stringResource(CoreUiR.string.settings_currency),
                        subtitle = stringResource(currency.labelRes()),
                        icon = Icons.Rounded.CurrencyExchange,
                        onClick = { navController.navigate(Screen.Currency.route) }
                    )
                }
            }
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_data)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_row_car),
                        icon = Icons.Rounded.DirectionsCar,
                        onClick = { navController.navigate(Screen.Car.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_row_backup),
                        subtitle = backupSubtitle,
                        icon = Icons.Rounded.Archive,
                        onClick = { navController.navigate(Screen.Backup.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_row_categories),
                        subtitle = pluralStringResource(
                            R.plurals.settings_categories_count,
                            categoriesCount,
                            categoriesCount
                        ),
                        icon = Icons.Rounded.Category,
                        onClick = { navController.navigate(Screen.Categories.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_row_cashback_categories),
                        subtitle = pluralStringResource(
                            R.plurals.settings_cashback_categories_count,
                            cashbackCategoriesCount,
                            cashbackCategoriesCount
                        ),
                        icon = Icons.Rounded.CardGiftcard,
                        onClick = { navController.navigate(Screen.CashbackCategories.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_row_merchants),
                        subtitle = pluralStringResource(
                            R.plurals.settings_merchants_count,
                            merchantsCount,
                            merchantsCount
                        ),
                        icon = Icons.Rounded.Storefront,
                        onClick = { navController.navigate(Screen.Merchants.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_row_privacy),
                        subtitle = stringResource(R.string.settings_row_privacy_subtitle),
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
                SettingsGroupCard(title = stringResource(R.string.settings_group_misc)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_row_beta),
                        subtitle = stringResource(R.string.settings_row_beta_subtitle),
                        icon = Icons.Rounded.RocketLaunch,
                        onClick = { navController.navigate(Screen.OverviewBeta.route) }
                    )
                    SettingsRow(
                        title = stringResource(CoreUiR.string.settings_about),
                        subtitle = aboutSubtitle,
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
            themeMode = ThemeMode.SYSTEM,
            languageMode = LanguageMode.RU,
            currency = Currency.RUB,
            lastBackupAtEpochDay = LocalDate.of(2026, 11, 8).toEpochDay(),
            categoriesCount = 15,
            cashbackCategoriesCount = 11,
            merchantsCount = 8,
            appVersion = "1.0",
            onPrivacyHideToggle = {}
        )
    }
}
