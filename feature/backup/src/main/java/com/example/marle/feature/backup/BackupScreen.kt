package com.example.marle.feature.backup

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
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
import androidx.compose.ui.Alignment
import com.example.marle.feature.backup.R
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.AppHeaderH4
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.ModalCard
import com.example.marle.core.ui.components.ModalCardAction
import com.example.marle.core.ui.components.ModalHero
import com.example.marle.core.ui.components.Switch
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.ui.haptics.LocalHaptics
import com.example.marle.core.ui.haptics.Haptics
import com.example.marle.core.ui.R as CoreUiR

private val backupLogger = AndroidLogger.getLogger("BackupScreen")

private enum class PendingExport { CSV, JSON, XLSX }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    navController: NavController,
    backupViewModel: BackupViewModel
) {
    val context = LocalContext.current
    val totalTransactions by backupViewModel.totalTransactions.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { backupViewModel.refreshTotalCount() }

    val isExportingCSV by backupViewModel.isExportingCSV.collectAsStateWithLifecycle()
    val isExportingJSON by backupViewModel.isExportingJSON.collectAsStateWithLifecycle()
    val isExportingXLSX by backupViewModel.isExportingXLSX.collectAsStateWithLifecycle()
    val isImporting by backupViewModel.isImporting.collectAsStateWithLifecycle()
    val backupIncludeImages by backupViewModel.backupIncludeImages.collectAsStateWithLifecycle()

    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showModeDialog by remember { mutableStateOf(false) }

    var pendingExport by remember { mutableStateOf<PendingExport?>(null) }

    val permissionDeniedMessage = stringResource(R.string.settings_permission_denied)

    fun runExport(kind: PendingExport) {
        when (kind) {
            PendingExport.CSV -> backupViewModel.exportCSV()
            PendingExport.JSON -> backupViewModel.exportJSON()
            PendingExport.XLSX -> backupViewModel.exportXLSX()
        }
    }

    val exportPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingExport?.let { kind ->
            if (granted) {
                runExport(kind)
            } else {
                Toast.makeText(context, permissionDeniedMessage, Toast.LENGTH_SHORT).show()
            }
        }
        pendingExport = null
    }

    fun requestExport(kind: PendingExport) {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingExport = kind
            exportPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            runExport(kind)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            pendingImportUri = it
            showModeDialog = true
        }
    }

    if (showModeDialog && pendingImportUri != null) {
        // Обе кнопки здесь — реальные операции с данными (восстановление с
        // перезаписью и слияние), поэтому обе подтверждаются тактильно.
        val haptics = LocalHaptics.current
        ModalCard(
            visible = showModeDialog,
            onDismiss = { showModeDialog = false },
            title = stringResource(R.string.settings_import_restore_title),
            description = stringResource(R.string.settings_import_restore_msg),
            heroImage = {
                ModalHero(imageVector = Icons.Rounded.Backup)
            },
            primaryAction = ModalCardAction(
                text = stringResource(R.string.settings_import_restore),
                onClick = {
                    haptics.confirm()
                    showModeDialog = false
                    pendingImportUri?.let { uri ->
                        backupViewModel.importFile(uri, ImportMode.RESTORE)
                    }
                }
            ),
            secondaryAction = ModalCardAction(
                text = stringResource(R.string.settings_import_merge),
                onClick = {
                    haptics.confirm()
                    showModeDialog = false
                    pendingImportUri?.let { uri ->
                        backupViewModel.importFile(uri, ImportMode.IMPORT)
                    }
                }
            )
        )
    }

    BackupScreenContent(
        navController = navController,
        totalTransactions = totalTransactions,
        isExportingCSV = isExportingCSV,
        isExportingJSON = isExportingJSON,
        isExportingXLSX = isExportingXLSX,
        isImporting = isImporting,
        backupIncludeImages = backupIncludeImages,
        onBackupIncludeImagesChange = { backupViewModel.setBackupIncludeImages(it) },
        onExportCSV = { requestExport(PendingExport.CSV) },
        onExportJSON = { requestExport(PendingExport.JSON) },
        onExportXLSX = { requestExport(PendingExport.XLSX) },
        onImport = { importLauncher.launch("*/*") },
        showOpenDownloads = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q,
        onOpenDownloads = { openDownloadsFolder(context) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupScreenContent(
    navController: NavController,
    totalTransactions: Int,
    isExportingCSV: Boolean,
    isExportingJSON: Boolean,
    isExportingXLSX: Boolean,
    isImporting: Boolean,
    backupIncludeImages: Boolean,
    onBackupIncludeImagesChange: (Boolean) -> Unit,
    onExportCSV: () -> Unit,
    onExportJSON: () -> Unit,
    onExportXLSX: () -> Unit,
    onImport: () -> Unit,
    showOpenDownloads: Boolean,
    onOpenDownloads: () -> Unit
) {
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(CoreUiR.string.settings_backup),
                subtitle = stringResource(R.string.settings_data_management),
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val shape = RoundedCornerShape(Radius.md)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
                    .clip(shape),
                shape = shape,
                colors = CardDefaults.cardColors(
                    containerColor = FinanceTheme.colors.backgroundElevated01
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppHeaderH4(title = stringResource(R.string.settings_data_management))

                    HorizontalDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_backup_include_images),
                                style = FinanceTypography.label1
                            )
                            Text(
                                text = stringResource(R.string.settings_backup_include_images_hint),
                                style = FinanceTypography.caption,
                                color = FinanceTheme.colors.textSoft
                            )
                        }
                        Switch(
                            checked = backupIncludeImages,
                            onClick = { onBackupIncludeImagesChange(!backupIncludeImages) }
                        )
                    }

                    Button(
                        onClick = onExportCSV,
                        size = ButtonSize.M,
                        variant = ButtonVariant.PRIMARY,
                        isLoading = isExportingCSV,
                        enabled = !isExportingCSV && !isExportingJSON && !isExportingXLSX && !isImporting && totalTransactions > 0
                    ) { Text(stringResource(R.string.settings_export_csv)) }

                    Button(
                        onClick = onExportXLSX,
                        size = ButtonSize.M,
                        variant = ButtonVariant.PRIMARY,
                        isLoading = isExportingXLSX,
                        enabled = !isExportingCSV && !isExportingJSON && !isExportingXLSX && !isImporting && totalTransactions > 0
                    ) { Text(stringResource(R.string.settings_export_xlsx)) }

                    Button(
                        onClick = onExportJSON,
                        size = ButtonSize.M,
                        variant = ButtonVariant.PRIMARY,
                        containerColor = FinanceTheme.colors.extraDefault,
                        isLoading = isExportingJSON,
                        enabled = !isExportingCSV && !isExportingJSON && !isExportingXLSX && !isImporting && totalTransactions > 0
                    ) { Text(stringResource(R.string.settings_export_json)) }

                    Button(
                        onClick = onImport,
                        size = ButtonSize.M,
                        variant = ButtonVariant.PRIMARY,
                        containerColor = FinanceTheme.colors.infoDefault,
                        contentColor = FinanceTheme.colors.infoOnDefault,
                        isLoading = isImporting,
                        enabled = !isExportingCSV && !isExportingJSON && !isExportingXLSX && !isImporting
                    ) { Text(stringResource(R.string.settings_import)) }

                    Text(
                        text = stringResource(R.string.settings_total_transactions, totalTransactions),
                        style = FinanceTypography.caption,
                        color = FinanceTheme.colors.textSoft,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    if (showOpenDownloads) {
                        Button(
                            onClick = onOpenDownloads,
                            size = ButtonSize.M,
                            variant = ButtonVariant.PRIMARY,
                            containerColor = FinanceTheme.colors.extraDefault
                        ) { Text(stringResource(R.string.settings_open_downloads)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun BackupScreenPreview() {
    MarleTheme {
        BackupScreenContent(
            navController = rememberNavController(),
            totalTransactions = 128,
            isExportingCSV = false,
            isExportingJSON = false,
            isExportingXLSX = false,
            isImporting = false,
            backupIncludeImages = true,
            onBackupIncludeImagesChange = {},
            onExportCSV = {},
            onExportJSON = {},
            onExportXLSX = {},
            onImport = {},
            showOpenDownloads = true,
            onOpenDownloads = {}
        )
    }
}

private fun openDownloadsFolder(context: Context) {
    try {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.fromFile(downloadsDir), "resource/folder")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
    } catch (e: Exception) {
        backupLogger.warning("openDownloadsFolder failed: ${e.message}")
    }
}