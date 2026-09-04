package com.example.financetrackercompose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.ThemeMode
import com.example.financetrackercompose.viewmodels.ThemeViewModel

private val PreviewShape = RoundedCornerShape(12.dp)
private val BlockShape = RoundedCornerShape(4.dp)

private val LightBg = Color(0xFFF5F5F5)
private val LightHeader = Color(0xFFE0E0E0)
private val LightContent = Color(0xFFD0D0D0)
private val DarkBg = Color(0xFF1A1A1A)
private val DarkHeader = Color(0xFF2A2A2A)
private val DarkContent = Color(0xFF3A3A3A)
private val AccentColor = Color(0xFF8A3FFC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(
    themeViewModel: ThemeViewModel,
    navController: NavController
) {
    val currentMode by themeViewModel.themeMode.collectAsState()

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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeCard(
                label = stringResource(R.string.theme_system),
                selected = currentMode == ThemeMode.SYSTEM,
                onClick = { themeViewModel.setThemeMode(ThemeMode.SYSTEM) },
                isDark = null
            )
            ThemeCard(
                label = stringResource(R.string.theme_light),
                selected = currentMode == ThemeMode.LIGHT,
                onClick = { themeViewModel.setThemeMode(ThemeMode.LIGHT) },
                isDark = false
            )
            ThemeCard(
                label = stringResource(R.string.theme_dark),
                selected = currentMode == ThemeMode.DARK,
                onClick = { themeViewModel.setThemeMode(ThemeMode.DARK) },
                isDark = true
            )
        }
    }
}

@Composable
private fun ThemeCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    isDark: Boolean?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ThemePreviewCard(
            isDark = isDark,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            style = FinanceTypography.label1,
            color = FinanceTheme.colors.textDefault
        )

        RadioButton(
            selected = selected,
            onClick = onClick
        )
    }
}

@Composable
private fun ThemePreviewCard(
    isDark: Boolean?,
    modifier: Modifier = Modifier
) {
    if (isDark == null) {
        Box(
            modifier = modifier
                .clip(PreviewShape)
                .background(LightBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.5f)
                    .background(DarkBg)
            ) {
                PreviewMockup(
                    headerColor = DarkHeader,
                    contentColor = DarkContent,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.5f)
                    .align(Alignment.CenterEnd)
                    .background(LightBg)
            ) {
                PreviewMockup(
                    headerColor = LightHeader,
                    contentColor = LightContent,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    } else {
        val bg = if (isDark) DarkBg else LightBg
        val header = if (isDark) DarkHeader else LightHeader
        val content = if (isDark) DarkContent else LightContent

        Box(
            modifier = modifier
                .clip(PreviewShape)
                .background(bg)
        ) {
            PreviewMockup(
                headerColor = header,
                contentColor = content,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
private fun PreviewMockup(
    headerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(BlockShape)
                .background(headerColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(10.dp)
                .clip(BlockShape)
                .background(contentColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(10.dp)
                .clip(BlockShape)
                .background(contentColor)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(12.dp)
                .clip(BlockShape)
                .background(contentColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(12.dp)
                .clip(BlockShape)
                .background(contentColor)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(10.dp)
                .clip(BlockShape)
                .background(AccentColor)
        )
    }
}
