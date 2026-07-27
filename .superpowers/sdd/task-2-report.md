Task 2: Wire BackupViewModel through the app — extract backup logic from FinanceViewModel

Status: DONE
Commits: none (user handles commits)
Tests: BUILD SUCCESSFUL. 56/63 unit tests pass. 7 pre-existing CSVHelperImportTest failures (unrelated — CSV parsing logic, not ViewModel wiring).
Concerns: none

## What was done

### 1. FinanceViewModel.kt
Removed all backup-related code that now lives in BackupViewModel (created in Task 1):
- `enum class ImportMode` — now only in BackupViewModel.kt
- 4 StateFlows: `_totalTransactions`/`totalTransactions`, `_isExportingCSV`/`isExportingCSV`, `_isExportingJSON`/`isExportingJSON`, `_isImporting`/`isImporting`
- `init { totalTransactions }` block and `refreshTotalCount()`
- 3 helper functions: `getAllTransactionsOnce()`, `insertAllOrIgnore()`, `getAllCategoriesOnce()`
- 6 methods: `exportCSV()`, `exportJSON()`, `importFile()`, `detectAndParse()`, `restoreAll()`, `importAll()`
- `data class ImportResult`
- 7 unused imports: `android.net.Uri`, `BackupData`, `CSVHelper`, `BackupManager`, `Dispatchers`, `withContext`

FinanceViewModel now contains only: data flows (allMonthsData), MonthSummary, CRUD actions, and query helpers.

### 2. SettingsScreen.kt
- Parameter changed: `viewModel: FinanceViewModel` → `backupViewModel: BackupViewModel`
- All 7 references updated: `viewModel.totalTransactions` → `backupViewModel.totalTransactions`, `viewModel.isExportingCSV` → `backupViewModel.isExportingCSV`, etc.
- Import changed: `FinanceViewModel` → `BackupViewModel`

### 3. NavGraph.kt
- Added `backupViewModel: BackupViewModel` parameter to `FinanceTrackerNavGraph`
- Passed `backupViewModel` to `SettingsScreen(backupViewModel = backupViewModel)`

### 4. FinanceTrackerApp.kt
- Added `backupViewModel: BackupViewModel` parameter
- Added `LaunchedEffect` event collection block (same pattern as goalsViewModel)
- Passed `backupViewModel` to `FinanceTrackerNavGraph`

### 5. MainActivity.kt
- Added `val backupViewModel: BackupViewModel = hiltViewModel()`
- Passed to `FinanceTrackerApp(backupViewModel = backupViewModel)`

## Blast zone check
- `FinanceViewModel.kt` — backup logic removed, all remaining code untouched
- `SettingsScreen.kt` — only parameter name/type changed, all logic untouched
- `NavGraph.kt` — one parameter added, one composable call updated
- `FinanceTrackerApp.kt` — one parameter + event collector added
- `MainActivity.kt` — one ViewModel created + passed
- No schema changes, no DI module changes (Hilt auto-provides @HiltViewModel)
- All other screens (Dashboard, History, Categories, etc.) unaffected

## How to verify
1. `./gradlew assembleDebug` — compiles without errors
2. Open app → Settings → Export CSV/JSON works via BackupViewModel
3. Open app → Settings → Import file with dialog works via BackupViewModel
4. Snackbar events from BackupViewModel appear correctly
