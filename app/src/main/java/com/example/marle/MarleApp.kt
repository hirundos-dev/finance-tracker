package com.example.marle

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marle.core.ui.components.AppSnackbarHost
import com.example.marle.core.ui.components.clearFocusOnOutsideTap
import com.example.marle.core.ui.components.FloatingAddButton
import com.example.marle.core.ui.components.PrivacyHintDialog
import com.example.marle.navigation.MarleNavGraph
import com.example.marle.core.ui.navigation.Screen
import com.example.marle.core.common.EventHelper
import com.example.marle.core.ui.haptics.LocalHaptics

import com.example.marle.feature.backup.BackupViewModel
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.presentation.MerchantViewModel
import com.example.marle.core.presentation.TasksViewModel
import com.example.marle.feature.settings.SettingsViewModel
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.common.FaceDownToggleGate

@Composable
fun MarleApp(
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel,
    settingsViewModel: SettingsViewModel,
    cashbackViewModel: CashbackViewModel,
    merchantViewModel: MerchantViewModel,
    tasksViewModel: TasksViewModel,
    eventHelper: EventHelper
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

    // Тактильный отклик на переворот экраном вниз. Раньше это делал сам
    // SettingsViewModel через Vibrator — из ViewModel и мимо системной настройки
    // вибрации. FaceDownToggleGate срабатывает только на переходе «вниз»
    // (обратного переворота он не касается), поэтому ловим ровно privacyHidden == true,
    // а не любое его изменение: сброс флага при выключении настройки не должен тикать.
    val haptics = LocalHaptics.current
    LaunchedEffect(privacyHidden) {
        if (privacyHidden) haptics.confirm()
    }

    // Таббара больше нет (backlog 5.5): нижняя панель — одна плавающая кнопка
    // добавления, и только на главном экране. В «Настройки» вход с аватара
    // в шапке Обзора.
    val isMainScreen = currentRoute == Screen.Overview.route

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isMainScreen) {
                FloatingAddButton(
                    onClick = {
                        navController.navigate(Screen.AddTransaction.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).clearFocusOnOutsideTap()) {
            MarleNavGraph(
                navController = navController,
                viewModel = viewModel,
                categoriesViewModel = categoriesViewModel,
                goalsViewModel = goalsViewModel,
                backupViewModel = backupViewModel,
                settingsViewModel = settingsViewModel,
                cashbackViewModel = cashbackViewModel,
                merchantViewModel = merchantViewModel,
                tasksViewModel = tasksViewModel
            )

            AppSnackbarHost(
                eventHelper = eventHelper,
                modifier = Modifier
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
