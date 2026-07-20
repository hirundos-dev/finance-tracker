package com.example.financetrackercompose

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.financetrackercompose.components.AppSnackbarHost
import com.example.financetrackercompose.components.MainNavigationBar
import com.example.financetrackercompose.navigation.FinanceTrackerNavGraph
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.utils.SnackbarManager
import com.example.financetrackercompose.utils.UiEvent
import com.example.financetrackercompose.viewmodels.BackupViewModel
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.GoalsViewModel

@Composable
fun FinanceTrackerApp(
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel
) {
    val navController = rememberNavController()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val mainRoutes = setOf(
        Screen.Overview.route,
        Screen.History.route,
        Screen.Goals.route,
        Screen.Settings.route,
        Screen.AddTransaction.route
    )
    val isMainScreen = currentRoute in mainRoutes

    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                if (event is UiEvent.ShowSnackbar) SnackbarManager.show(event.message, event.type)
            }
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            categoriesViewModel.events.collect { event ->
                if (event is UiEvent.ShowSnackbar) SnackbarManager.show(event.message, event.type)
            }
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            goalsViewModel.events.collect { event ->
                if (event is UiEvent.ShowSnackbar) SnackbarManager.show(event.message, event.type)
            }
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            backupViewModel.events.collect { event ->
                if (event is UiEvent.ShowSnackbar) SnackbarManager.show(event.message, event.type)
            }
        }
    }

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
                backupViewModel = backupViewModel
            )

            AppSnackbarHost(modifier = Modifier)
        }
    }
}
