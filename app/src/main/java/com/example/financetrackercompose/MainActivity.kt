package com.example.financetrackercompose

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.ui.components.AppStartSplash
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.ThemeMode
import com.example.financetrackercompose.utils.EventHelper
import com.example.financetrackercompose.utils.endOfCurrentMonth
import com.example.financetrackercompose.utils.startOfCurrentMonth
import com.example.financetrackercompose.utils.LauncherIconController
import com.example.financetrackercompose.utils.LauncherIconState
import com.example.financetrackercompose.viewmodels.BackupViewModel
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.GoalsViewModel
import com.example.financetrackercompose.viewmodels.SettingsViewModel
import com.example.financetrackercompose.viewmodels.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var eventHelper: EventHelper
    @Inject lateinit var transactionRepository: TransactionRepository

    private var desiredIconState: LauncherIconState = LauncherIconState.HAPPY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                val start = startOfCurrentMonth()
                val end = endOfCurrentMonth()
                transactionRepository.getPeriodSummary(start, end, TransactionType.INCOME, TransactionType.EXPENSE)
                    .distinctUntilChanged()
                    .collect { summary ->
                        desiredIconState = LauncherIconState.fromDelta(summary.income - summary.expense)
                    }
            }
        }

        val iconObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    LauncherIconController.apply(this@MainActivity, desiredIconState)
                }
                Lifecycle.Event.ON_STOP -> {
                    LauncherIconController.apply(this@MainActivity, desiredIconState)
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(iconObserver)

        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val themeMode by themeViewModel.themeMode.collectAsState()
            val darkTheme = themeMode.isDark(isSystemInDarkTheme())

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !darkTheme
            }

            FinanceTrackerTheme(darkTheme = darkTheme) {
                val viewModel: FinanceViewModel = hiltViewModel()
                val categoriesViewModel: CategoriesViewModel = hiltViewModel()
                val goalsViewModel: GoalsViewModel = hiltViewModel()
                val backupViewModel: BackupViewModel = hiltViewModel()
                val settingsViewModel: SettingsViewModel = hiltViewModel()
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> settingsViewModel.onAppBackgrounded()
                            Lifecycle.Event.ON_START -> settingsViewModel.onAppForegrounded()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    FinanceTrackerApp(
                        viewModel = viewModel,
                        categoriesViewModel = categoriesViewModel,
                        goalsViewModel = goalsViewModel,
                        backupViewModel = backupViewModel,
                        settingsViewModel = settingsViewModel,
                        eventHelper = eventHelper
                    )
                    AppStartSplash(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
