package com.example.marle

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionType
import com.example.marle.feature.reminders.ReminderScheduler
import com.example.marle.ui.components.AppStartSplash
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.common.ThemeMode
import com.example.marle.core.common.EventHelper
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.LocalCurrency
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.utils.endOfCurrentMonth
import com.example.marle.utils.startOfCurrentMonth
import com.example.marle.core.common.LauncherIconController
import com.example.marle.core.common.LauncherIconState
import com.example.marle.feature.backup.BackupViewModel
import com.example.marle.core.presentation.CashbackViewModel
import com.example.marle.core.presentation.CategoriesViewModel
import com.example.marle.core.presentation.FinanceViewModel
import com.example.marle.core.presentation.GoalsViewModel
import com.example.marle.core.presentation.MerchantViewModel
import com.example.marle.core.presentation.TasksViewModel
import com.example.marle.feature.settings.SettingsViewModel
import com.example.marle.feature.settings.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var eventHelper: EventHelper
    @Inject lateinit var transactionRepository: TransactionRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler

    private var desiredIconState: LauncherIconState? = null

    override fun attachBaseContext(newBase: Context) {
        val manager = (newBase.applicationContext as? MarleApplication)?.localeManager
        super.attachBaseContext(manager?.wrapLocale(newBase) ?: newBase)
    }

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
                        desiredIconState = LauncherIconState.fromSummary(summary.incomeMinor, summary.expenseMinor)
                    }
            }
        }

        val iconObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                desiredIconState?.let { LauncherIconController.apply(this@MainActivity, it) }
                // Напоминания пересчитываются на выходе из приложения: уведомление,
                // чьё условие пользователь только что закрыл действием (внёс операцию,
                // сделал бэкап), снимается сразу, а не на следующем суточном прогоне.
                reminderScheduler.scheduleImmediate()
            }
        }
        lifecycle.addObserver(iconObserver)

        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val themeMode by themeViewModel.themeMode.collectAsState()
            val darkTheme = themeMode.isDark(isSystemInDarkTheme())

            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.isAppearanceLightStatusBars = !darkTheme

            MarleTheme(darkTheme = darkTheme) {
                val viewModel: FinanceViewModel = hiltViewModel()
                val categoriesViewModel: CategoriesViewModel = hiltViewModel()
                val goalsViewModel: GoalsViewModel = hiltViewModel()
                val backupViewModel: BackupViewModel = hiltViewModel()
                val settingsViewModel: SettingsViewModel = hiltViewModel()
                val cashbackViewModel: CashbackViewModel = hiltViewModel()
                val merchantViewModel: MerchantViewModel = hiltViewModel()
                val tasksViewModel: TasksViewModel = hiltViewModel()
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
                val hapticFeedback = LocalHapticFeedback.current
                val haptics = remember(hapticFeedback) { Haptics(hapticFeedback) }
                val currency by settingsViewModel.currency.collectAsState()
                Box(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(
                        LocalHaptics provides haptics,
                        LocalCurrency provides currency
                    ) {
                        MarleApp(
                            viewModel = viewModel,
                            categoriesViewModel = categoriesViewModel,
                            goalsViewModel = goalsViewModel,
                            backupViewModel = backupViewModel,
                            settingsViewModel = settingsViewModel,
                            cashbackViewModel = cashbackViewModel,
                            merchantViewModel = merchantViewModel,
                            tasksViewModel = tasksViewModel,
                            eventHelper = eventHelper
                        )
                    }
                    AppStartSplash(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
