package com.example.marle.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.R
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.RadioButton
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.common.Currency
import com.example.marle.feature.settings.SettingsViewModel
import com.example.marle.core.ui.R as CoreUiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyScreen(
    settingsViewModel: SettingsViewModel,
    navController: NavController
) {
    val current by settingsViewModel.currency.collectAsStateWithLifecycle()
    CurrencyScreenContent(
        current = current,
        navController = navController,
        onSelect = settingsViewModel::setCurrency
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyScreenContent(
    current: Currency,
    navController: NavController,
    onSelect: (Currency) -> Unit
) {
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(CoreUiR.string.settings_currency),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues)
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Currency.entries.forEach { currency ->
                CurrencyOption(
                    symbol = currency.symbol,
                    title = stringResource(currency.labelRes()),
                    selected = currency == current,
                    onClick = { onSelect(currency) }
                )
            }
        }
    }
}

@StringRes
private fun Currency.labelRes(): Int = when (this) {
    Currency.RUB -> R.string.currency_rub
    Currency.USD -> R.string.currency_usd
    Currency.EUR -> R.string.currency_eur
    Currency.KZT -> R.string.currency_kzt
    Currency.BYN -> R.string.currency_byn
    Currency.GBP -> R.string.currency_gbp
    Currency.JPY -> R.string.currency_jpy
}

@Composable
private fun CurrencyOption(
    symbol: String,
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = if (selected) FinanceTheme.colors.brandMuted else FinanceTheme.colors.backgroundSurface01,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = symbol,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.padding(end = Spacing.sm)
            )
            Text(
                text = title,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.weight(1f)
            )
            RadioButton(
                selected = selected,
                onClick = onClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CurrencyScreenPreview() {
    MarleTheme {
        val navController = rememberNavController()
        CurrencyScreenContent(
            current = Currency.RUB,
            navController = navController,
            onSelect = {}
        )
    }
}