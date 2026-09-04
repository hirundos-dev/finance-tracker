package com.example.financetrackercompose

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.ThemeMode
import com.example.financetrackercompose.utils.EventHelper
import com.example.financetrackercompose.viewmodels.BackupViewModel
import com.example.financetrackercompose.viewmodels.CategoriesViewModel
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import com.example.financetrackercompose.viewmodels.GoalsViewModel
import com.example.financetrackercompose.viewmodels.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var eventHelper: EventHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.isAppearanceLightStatusBars = true
        }

        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val themeMode by themeViewModel.themeMode.collectAsState()
            FinanceTrackerTheme(darkTheme = themeMode.isDark(isSystemInDarkTheme())) {
                val viewModel: FinanceViewModel = hiltViewModel()
                val categoriesViewModel: CategoriesViewModel = hiltViewModel()
                val goalsViewModel: GoalsViewModel = hiltViewModel()
                val backupViewModel: BackupViewModel = hiltViewModel()
                FinanceTrackerApp(
                    viewModel = viewModel,
                    categoriesViewModel = categoriesViewModel,
                    goalsViewModel = goalsViewModel,
                    backupViewModel = backupViewModel,
                    eventHelper = eventHelper
                )
            }
        }
    }
}
