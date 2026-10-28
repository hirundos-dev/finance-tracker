package com.example.marle.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.R
import com.example.marle.ui.components.BackIcon
import com.example.marle.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.RadioButton
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.common.ThemeMode
import com.example.marle.viewmodels.ThemeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(
    themeViewModel: ThemeViewModel,
    navController: NavController
) {
    val currentMode by themeViewModel.themeMode.collectAsState()
    ThemeScreenContent(
        currentMode = currentMode,
        navController = navController,
        onSelectMode = themeViewModel::setThemeMode
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeScreenContent(
    currentMode: ThemeMode,
    navController: NavController,
    onSelectMode: (ThemeMode) -> Unit
) {
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.settings_theme),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeCard(
                label = stringResource(R.string.theme_system),
                selected = currentMode == ThemeMode.SYSTEM,
                onClick = { onSelectMode(ThemeMode.SYSTEM) },
                previewRes = R.drawable.ic_theme_system_preview,
                modifier = Modifier.weight(1f)
            )
            ThemeCard(
                label = stringResource(R.string.theme_light),
                selected = currentMode == ThemeMode.LIGHT,
                onClick = { onSelectMode(ThemeMode.LIGHT) },
                previewRes = R.drawable.ic_theme_light_preview,
                modifier = Modifier.weight(1f)
            )
            ThemeCard(
                label = stringResource(R.string.theme_dark),
                selected = currentMode == ThemeMode.DARK,
                onClick = { onSelectMode(ThemeMode.DARK) },
                previewRes = R.drawable.ic_theme_dark_preview,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun ThemeScreenPreview() {
    MarleTheme {
        val navController = rememberNavController()
        ThemeScreenContent(
            currentMode = ThemeMode.SYSTEM,
            navController = navController,
            onSelectMode = {}
        )
    }
}

@Composable
private fun ThemeCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    previewRes: Int,
    modifier: Modifier = Modifier
) {
    Column(
        // Один фокус-таргет: роль RadioButton + selected на карточке,
        // вложенный RadioButton не дублирует узел (onClick = null)
        modifier = modifier
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(previewRes),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.5f),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            style = FinanceTypography.label1,
            color = FinanceTheme.colors.textDefault
        )

        RadioButton(
            selected = selected,
            onClick = null
        )
    }
}
