package com.example.financetrackercompose.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.Segment
import com.example.financetrackercompose.ui.components.SegmentedControl
import com.example.financetrackercompose.ui.components.Switch
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import com.example.financetrackercompose.viewmodels.RemindersViewModel
import androidx.core.content.ContextCompat

private val IDLE_OPTIONS = listOf(3, 7, 14)
private val BACKUP_OPTIONS = listOf(14, 30, 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    remindersViewModel: RemindersViewModel,
    navController: NavController
) {
    val idleEnabled by remindersViewModel.idleEnabled.collectAsStateWithLifecycle()
    val idleThreshold by remindersViewModel.idleThresholdDays.collectAsStateWithLifecycle()
    val backupEnabled by remindersViewModel.backupEnabled.collectAsStateWithLifecycle()
    val backupThreshold by remindersViewModel.backupThresholdDays.collectAsStateWithLifecycle()

    RemindersScreenContent(
        navController = navController,
        idleEnabled = idleEnabled,
        idleThreshold = idleThreshold,
        backupEnabled = backupEnabled,
        backupThreshold = backupThreshold,
        onIdleToggle = { on -> remindersViewModel.setIdleEnabled(on) },
        onIdleThreshold = { remindersViewModel.setIdleThreshold(it) },
        onBackupToggle = { on -> remindersViewModel.setBackupEnabled(on) },
        onBackupThreshold = { remindersViewModel.setBackupThreshold(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemindersScreenContent(
    navController: NavController,
    idleEnabled: Boolean,
    idleThreshold: Int,
    backupEnabled: Boolean,
    backupThreshold: Int,
    onIdleToggle: (Boolean) -> Unit,
    onIdleThreshold: (Int) -> Unit,
    onBackupToggle: (Boolean) -> Unit,
    onBackupThreshold: (Int) -> Unit
) {
    val context = LocalContext.current
    var pendingToggle by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingToggle?.invoke(true)
        pendingToggle = null
    }

    fun requestOrEnable(desiredState: Boolean, onSet: (Boolean) -> Unit) {
        if (!desiredState) {
            onSet(false)
            return
        }
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            onSet(true)
        } else {
            pendingToggle = onSet
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.settings_notifications),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            ReminderSection(
                title = stringResource(R.string.reminders_section_idle),
                subtitle = stringResource(R.string.reminders_section_idle_subtitle),
                enabled = idleEnabled,
                options = IDLE_OPTIONS,
                selected = idleThreshold,
                onToggle = { desired -> requestOrEnable(desired, onIdleToggle) },
                onSelect = onIdleThreshold
            )
            ReminderSection(
                title = stringResource(R.string.reminders_section_backup),
                subtitle = stringResource(R.string.reminders_section_backup_subtitle),
                enabled = backupEnabled,
                options = BACKUP_OPTIONS,
                selected = backupThreshold,
                onToggle = { desired -> requestOrEnable(desired, onBackupToggle) },
                onSelect = onBackupThreshold
            )
        }
    }
}

@Composable
private fun ReminderSection(
    title: String,
    subtitle: String,
    enabled: Boolean,
    options: List<Int>,
    selected: Int,
    onToggle: (Boolean) -> Unit,
    onSelect: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(Radius.lg),
        color = FinanceTheme.colors.backgroundSurface01,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = FinanceTypography.label1,
                        color = FinanceTheme.colors.textDefault
                    )
                    Text(
                        text = subtitle,
                        style = FinanceTypography.caption,
                        color = FinanceTheme.colors.textSoft
                    )
                }
                Switch(checked = enabled, onClick = { onToggle(!enabled) })
            }
            SegmentedControl(
                segments = options.map { Segment(label = it.toString(), enabled = enabled) },
                selectedIndex = options.indexOf(selected).coerceAtLeast(0),
                onSelect = { onSelect(options[it]) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun RemindersScreenPreview() {
    FinanceTrackerTheme {
        val navController = rememberNavController()
        RemindersScreenContent(
            navController = navController,
            idleEnabled = true,
            idleThreshold = 7,
            backupEnabled = false,
            backupThreshold = 30,
            onIdleToggle = {},
            onIdleThreshold = {},
            onBackupToggle = {},
            onBackupThreshold = {}
        )
    }
}