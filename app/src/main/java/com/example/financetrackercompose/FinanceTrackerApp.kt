package com.example.financetrackercompose

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.ui.components.AppSnackbarHost
import com.example.financetrackercompose.ui.components.MainNavigationBar
import com.example.financetrackercompose.ui.components.PrivacyHintDialog
import com.example.financetrackercompose.navigation.FinanceTrackerNavGraph
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.utils.EventHelper

import com.example.financetrackercompose.viewmodels.BackupViewModel
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.GoalsViewModel
import com.example.financetrackercompose.viewmodels.SettingsViewModel

@Composable
fun FinanceTrackerApp(
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel,
    settingsViewModel: SettingsViewModel,
    eventHelper: EventHelper,
    vibrateOnError: () -> Unit
) {
    val navController = rememberNavController()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val privacyHidden by settingsViewModel.privacyHidden.collectAsStateWithLifecycle()
    val privacyHintNever by settingsViewModel.privacyHintNever.collectAsStateWithLifecycle()
    var hintDismissedThisSession by remember { mutableStateOf(false) }
    var showPrivacyHint by remember { mutableStateOf(false) }
    LaunchedEffect(privacyHidden) {
        if (privacyHidden && !privacyHintNever && !hintDismissedThisSession) {
            showPrivacyHint = true
        }
    }

    val mainRoutes = setOf(
        Screen.Overview.route,
        Screen.History.route,
        Screen.Goals.route,
        Screen.Settings.route,
        Screen.AddTransaction.route
    )
    val isMainScreen = currentRoute in mainRoutes

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isMainScreen) {
                MainNavigationBar(
                    navController = navController,
                    onAddClick = {
                        navController.navigate(Screen.AddTransaction.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            FinanceTrackerNavGraph(
                navController = navController,
                viewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                goalsViewModel = goalsViewModel,
                backupViewModel = backupViewModel,
                settingsViewModel = settingsViewModel
            )

            AppSnackbarHost(
                eventHelper = eventHelper,
                modifier = Modifier,
                vibrateOnError = vibrateOnError
            )
        }
    }

    if (showPrivacyHint) {
        PrivacyHintDialog(
            onGotIt = {
                showPrivacyHint = false
                hintDismissedThisSession = true
            },
            onNeverAgain = {
                showPrivacyHint = false
                hintDismissedThisSession = true
                settingsViewModel.setPrivacyHintNever()
            }
        )
    }
}
