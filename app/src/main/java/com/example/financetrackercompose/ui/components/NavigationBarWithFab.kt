package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private val bottomNavItems = listOf(Screen.Overview, Screen.History, Screen.Goals, Screen.Settings)

@Composable
fun MainNavigationBar(
    navController: NavController,
    onAddClick: () -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
        containerColor = FinanceTheme.colors.backgroundSurface01,
        tonalElevation = FinanceTheme.elevations.none
    ) {
        val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

        bottomNavItems.forEachIndexed { index, screen ->
            val title = navigationTitle(screen)
            NavigationBarItem(
                icon = { Icon(screen.icon ?: Icons.Default.Add, contentDescription = title) },
                label = { Text(title) },
                selected = currentRoute == screen.route,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
            if (index == 1) {
                NavigationBarItem(
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(Radius.md))
                                .background(FinanceTheme.colors.brandDefault),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = stringResource(R.string.add),
                                tint = FinanceTheme.colors.brandOnDefault,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    },
                    selected = false,
                    onClick = onAddClick,
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Color.Transparent
                    ),
                    label = null
                )
            }
        }
    }
}

@Composable
private fun navigationTitle(screen: Screen): String = when (screen) {
    Screen.Overview -> stringResource(R.string.tab_overview)
    Screen.History -> stringResource(R.string.tab_history)
    Screen.Goals -> stringResource(R.string.goals_title)
    Screen.Settings -> stringResource(R.string.nav_settings)
    else -> ""
}

@Preview
@Composable
private fun MainNavigationBarPreview() {
    FinanceTrackerTheme {
        val navController = rememberNavController()
        MainNavigationBar(
            navController = navController,
            onAddClick = {}
        )
    }
}
