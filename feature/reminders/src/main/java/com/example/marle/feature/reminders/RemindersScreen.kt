package com.example.marle.feature.reminders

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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.marle.feature.reminders.R
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.Switch
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import androidx.core.content.ContextCompat

/**
 * Какое напоминание пользователь включает прямо сейчас — запоминается до ответа
 * на запрос разрешения. Хранить здесь лямбду (`remember`) нельзя: после поворота
 * экрана во время системного диалога она терялась, и согласие пользователя
 * пропадало — тумблер оставался выключенным без объяснений.
 */
private enum class PendingReminderToggle { NONE, IDLE, BACKUP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    remindersViewModel: RemindersViewModel,
    navController: NavController
) {
    val idleEnabled by remindersViewModel.idleEnabled.collectAsStateWithLifecycle()
    val backupEnabled by remindersViewModel.backupEnabled.collectAsStateWithLifecycle()

    RemindersScreenContent(
        navController = navController,
        idleEnabled = idleEnabled,
        backupEnabled = backupEnabled,
        onIdleToggle = { on -> remindersViewModel.setIdleEnabled(on) },
        onBackupToggle = { on -> remindersViewModel.setBackupEnabled(on) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemindersScreenContent(
    navController: NavController,
    idleEnabled: Boolean,
    backupEnabled: Boolean,
    onIdleToggle: (Boolean) -> Unit,
    onBackupToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var pendingToggle by rememberSaveable { mutableStateOf(PendingReminderToggle.NONE) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingToggle
        pendingToggle = PendingReminderToggle.NONE
        if (granted) {
            when (target) {
                PendingReminderToggle.IDLE -> onIdleToggle(true)
                PendingReminderToggle.BACKUP -> onBackupToggle(true)
                PendingReminderToggle.NONE -> Unit
            }
        }
    }

    fun requestOrEnable(
        desiredState: Boolean,
        target: PendingReminderToggle,
        onSet: (Boolean) -> Unit
    ) {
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
            pendingToggle = target
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            // Заголовок вынесен в контент крупным, как в макете 7121:37724.
            CustomNavigationBar(
                title = null,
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
                .padding(
                    start = Spacing.md,
                    end = Spacing.md,
                    bottom = Spacing.lg
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = stringResource(R.string.reminders_title),
                    style = FinanceTypography.h1,
                    color = FinanceTheme.colors.textDefault
                )
                Text(
                    text = stringResource(R.string.reminders_subtitle),
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textSoft
                )
            }

            Surface(
                shape = RoundedCornerShape(Radius.btn),
                color = FinanceTheme.colors.backgroundSurface01,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = Spacing.xs, horizontal = Spacing.md)
                ) {
                    ReminderRow(
                        title = stringResource(R.string.reminders_row_idle),
                        checked = idleEnabled,
                        onToggle = {
                            requestOrEnable(it, PendingReminderToggle.IDLE, onIdleToggle)
                        }
                    )
                    ReminderRow(
                        title = stringResource(R.string.reminders_row_backup),
                        checked = backupEnabled,
                        onToggle = {
                            requestOrEnable(it, PendingReminderToggle.BACKUP, onBackupToggle)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderRow(
    title: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(vertical = Spacing.ms),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = FinanceTypography.label1,
            color = FinanceTheme.colors.textDefault,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onClick = { onToggle(!checked) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun RemindersScreenPreview() {
    MarleTheme {
        val navController = rememberNavController()
        RemindersScreenContent(
            navController = navController,
            idleEnabled = true,
            backupEnabled = false,
            onIdleToggle = {},
            onBackupToggle = {}
        )
    }
}
