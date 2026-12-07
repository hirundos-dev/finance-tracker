package com.example.marle.feature.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.feature.settings.R
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.RadioButton
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageScreen(
    languageViewModel: LanguageViewModel,
    navController: NavController
) {
    val currentMode by languageViewModel.languageMode.collectAsStateWithLifecycle()
    LanguageScreenContent(
        currentMode = currentMode,
        navController = navController,
        onSelectMode = languageViewModel::setLanguageMode
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageScreenContent(
    currentMode: LanguageMode,
    navController: NavController,
    onSelectMode: (LanguageMode) -> Unit
) {
    val context = LocalContext.current
    var previousMode by remember { mutableStateOf<LanguageMode?>(null) }
    LaunchedEffect(currentMode) {
        if (previousMode != null && previousMode != currentMode) {
            (context as? Activity)?.recreate()
        }
        previousMode = currentMode
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.settings_language),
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
            LanguageOption(
                title = stringResource(R.string.language_system),
                selected = currentMode == LanguageMode.SYSTEM,
                onClick = { onSelectMode(LanguageMode.SYSTEM) }
            )
            LanguageOption(
                title = stringResource(R.string.language_russian),
                selected = currentMode == LanguageMode.RU,
                onClick = { onSelectMode(LanguageMode.RU) }
            )
            LanguageOption(
                title = stringResource(R.string.language_english),
                selected = currentMode == LanguageMode.EN,
                onClick = { onSelectMode(LanguageMode.EN) }
            )
        }
    }
}

@Composable
private fun LanguageOption(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(Radius.md)
    Surface(
        shape = shape,
        color = if (selected) FinanceTheme.colors.brandMuted else FinanceTheme.colors.backgroundElevated01,
        modifier = Modifier
            .fillMaxWidth()
            .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
            // Один фокус-таргет с ролью RadioButton; вложенный RadioButton — визуально
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics(mergeDescendants = true) {}
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.weight(1f)
            )
            RadioButton(
                selected = selected,
                onClick = null
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun LanguageScreenPreview() {
    MarleTheme {
        val navController = rememberNavController()
        LanguageScreenContent(
            currentMode = LanguageMode.SYSTEM,
            navController = navController,
            onSelectMode = {}
        )
    }
}