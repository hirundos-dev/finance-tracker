# Code Quality Improvements — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Split FinanceViewModel, add rememberSaveable to forms, test BackupViewModel, and fix Goal keyword matching.

**Architecture:** Extract export/import from FinanceViewModel into BackupViewModel. Replace `remember` with `rememberSaveable` for rotation-sensitive form state. Add unit tests for BackupViewModel. Change GoalDao SQL from LIKE substring to exact `=` match.

**Tech Stack:** Kotlin, Jetpack Compose, Room, Hilt, Coroutines, Flow, JUnit4, MockK, Turbine, Kotest assertions.

## Global Constraints

- minSdk 26, compileSdk 36, Kotlin 2.0.20, Compose BOM 2024.11
- Room 2.6.1, Hilt 2.52, KSP 2.0.20-1.0.25
- No new dependencies
- All strings in `res/values/strings.xml`, no hardcoding
- Follow existing MVVM/UDF patterns
- `./gradlew testDebugUnitTest` must pass before committing

---

## File Map

| File | Change |
|------|--------|
| `viewmodels/BackupViewModel.kt` | **Create** — export/import logic extracted from FinanceViewModel |
| `viewmodels/FinanceViewModel.kt` | **Modify** — remove export/import code (~170 lines) |
| `screens/SettingsScreen.kt` | **Modify** — add `backupViewModel` param, switch calls |
| `navigation/NavGraph.kt` | **Modify** — add `backupViewModel` param, inject at Settings route |
| `FinanceTrackerApp.kt` | **Modify** — create and pass `backupViewModel` |
| `screens/History.kt` | **Modify** — `remember` → `rememberSaveable` for 6 filter vars |
| `screens/AddTransaction.kt` | **Modify** — `remember` → `rememberSaveable` for form state |
| `screens/EditTransactionScreen.kt` | **Modify** — `remember` → `rememberSaveable` for form state |
| `data/GoalDao.kt` | **Modify** — `LIKE '%' \|\| g.keyword \|\| '%'` → `= g.keyword` |
| `test/.../viewmodels/BackupViewModelTest.kt` | **Create** — 8 unit tests |

---

### Task 1: Create BackupViewModel

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/viewmodels/BackupViewModel.kt`

**Interfaces:**
- Consumes: `TransactionRepository`, `CategoryRepository`, `Context` (same deps as FinanceViewModel for export/import)
- Produces: `exportCSV()`, `exportJSON()`, `importFile(Uri, ImportMode)`, `totalTransactions: StateFlow<Int>`, `isExportingCSV: StateFlow<Boolean>`, `isExportingJSON: StateFlow<Boolean>`, `isImporting: StateFlow<Boolean>`, `refreshTotalCount()`

- [ ] **Step 1: Create BackupViewModel with all export/import logic**

```kotlin
package com.example.financetrackercompose.viewmodels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.utils.BackupData
import com.example.financetrackercompose.utils.BackupManager
import com.example.financetrackercompose.utils.CSVHelper
import com.example.financetrackercompose.utils.SnackbarType
import com.example.financetrackercompose.utils.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class ImportMode { RESTORE, IMPORT }

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    @ApplicationContext private val context: Context
) : BaseViewModel() {

    private val _totalTransactions = MutableStateFlow(0)
    val totalTransactions: StateFlow<Int> = _totalTransactions.asStateFlow()

    private val _isExportingCSV = MutableStateFlow(false)
    val isExportingCSV: StateFlow<Boolean> = _isExportingCSV.asStateFlow()

    private val _isExportingJSON = MutableStateFlow(false)
    val isExportingJSON: StateFlow<Boolean> = _isExportingJSON.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    init {
        viewModelScope.launch {
            _totalTransactions.value = repository.getAllTransactionsOnce().size
        }
    }

    fun refreshTotalCount() {
        viewModelScope.launch {
            _totalTransactions.value = repository.getAllTransactionsOnce().size
        }
    }

    fun exportCSV() {
        viewModelScope.launch {
            _isExportingCSV.value = true
            try {
                val categories = categoryRepository.getAllOnce()
                val transactions = repository.getAllTransactionsOnce()
                val result = withContext(Dispatchers.IO) {
                    CSVHelper.exportToCSV(context, categories, transactions)
                }
                if (result != null) {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), SnackbarType.SUCCESS))
                } else {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), SnackbarType.ERROR))
                }
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), SnackbarType.ERROR))
            } finally {
                _isExportingCSV.value = false
            }
        }
    }

    fun exportJSON() {
        viewModelScope.launch {
            _isExportingJSON.value = true
            try {
                val categories = categoryRepository.getAllOnce()
                val transactions = repository.getAllTransactionsOnce()
                val result = withContext(Dispatchers.IO) {
                    BackupManager.exportToJSON(context, categories, transactions)
                }
                if (result != null) {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_complete, result), SnackbarType.SUCCESS))
                } else {
                    sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), SnackbarType.ERROR))
                }
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_export_error), SnackbarType.ERROR))
            } finally {
                _isExportingJSON.value = false
            }
        }
    }

    fun importFile(uri: Uri, mode: ImportMode) {
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val inputStream = context.contentResolver.openInputStream(uri)
                            ?: return@withContext ImportResult(error = "Cannot open file")
                        val backupData = detectAndParse(inputStream)
                        when (mode) {
                            ImportMode.RESTORE -> restoreAll(backupData)
                            ImportMode.IMPORT -> importAll(backupData)
                        }
                    } catch (e: Exception) {
                        ImportResult(error = "Import failed")
                    }
                }
                _totalTransactions.value = repository.getAllTransactionsOnce().size
                if (result.error != null) {
                    sendEvent(UiEvent.ShowSnackbar(result.error, SnackbarType.ERROR))
                } else {
                    val msg = when (mode) {
                        ImportMode.RESTORE -> context.getString(R.string.settings_import_restore_success, result.transactionsCount, result.categoriesCount)
                        ImportMode.IMPORT -> context.getString(R.string.settings_import_success, result.transactionsCount, result.categoriesCount, result.duplicates)
                    }
                    sendEvent(UiEvent.ShowSnackbar(msg, SnackbarType.SUCCESS))
                }
            } catch (e: Exception) {
                sendEvent(UiEvent.ShowSnackbar(context.getString(R.string.settings_import_error), SnackbarType.ERROR))
            } finally {
                _isImporting.value = false
            }
        }
    }

    private fun detectAndParse(inputStream: java.io.InputStream): BackupData {
        val maxSize = 10 * 1024 * 1024
        val bytes = inputStream.readNBytes(maxSize + 1)
        if (bytes.size > maxSize) throw IllegalArgumentException("File too large (max 10 MB)")
        val content = String(bytes)
        val bomStripped = content.removePrefix("\uFEFF").trimStart()

        return if (bomStripped.startsWith("#FINANCETRACKER BACKUP") || bomStripped.startsWith("sep=;")) {
            CSVHelper.importFromCSV(bytes.inputStream())
        } else {
            BackupManager.importFromJSON(bytes.inputStream())
        }
    }

    private suspend fun restoreAll(data: BackupData): ImportResult {
        repository.clearAll()
        categoryRepository.clearAll()

        var insertedCategories = 0
        for (cat in data.categories) {
            try {
                categoryRepository.addCategory(cat)
                insertedCategories++
            } catch (_: Exception) { }
        }

        var insertedTransactions = 0
        var duplicates = 0
        for (tx in data.transactions) {
            try {
                repository.addTransaction(tx)
                insertedTransactions++
            } catch (_: Exception) {
                duplicates++
            }
        }

        return ImportResult(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            duplicates = duplicates
        )
    }

    private suspend fun importAll(data: BackupData): ImportResult {
        var insertedCategories = 0
        var skippedCategories = 0
        val existingNames = categoryRepository.getAllOnce().map { it.name }.toSet()

        for (cat in data.categories) {
            if (cat.name in existingNames) {
                skippedCategories++
                continue
            }
            try {
                categoryRepository.addCategory(cat)
                insertedCategories++
            } catch (_: Exception) { }
        }

        var insertedTransactions = 0
        var duplicates = 0
        for (tx in data.transactions) {
            val exists = repository.countByUnique(tx.date, tx.amount, tx.category, tx.note)
            if (exists > 0) {
                duplicates++
                continue
            }
            try {
                repository.addTransaction(tx)
                insertedTransactions++
            } catch (_: Exception) { }
        }

        return ImportResult(
            categoriesCount = insertedCategories,
            transactionsCount = insertedTransactions,
            duplicates = duplicates,
            categorySkipped = skippedCategories
        )
    }

    data class ImportResult(
        val categoriesCount: Int = 0,
        val transactionsCount: Int = 0,
        val duplicates: Int = 0,
        val categorySkipped: Int = 0,
        val error: String? = null
    )
}
```

- [ ] **Step 2: Verify compilation**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 2: Remove export/import from FinanceViewModel + update consumers

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/viewmodels/FinanceViewModel.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/navigation/NavGraph.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/FinanceTrackerApp.kt`

- [ ] **Step 1: Remove export/import from FinanceViewModel**

Remove the following from `FinanceViewModel.kt`:
- `enum class ImportMode` (line 31) — moved to BackupViewModel
- `_isExportingCSV`, `isExportingCSV` (lines 94-95)
- `_isExportingJSON`, `isExportingJSON` (lines 97-98)
- `_isImporting`, `isImporting` (lines 100-101)
- `_totalTransactions`, `totalTransactions` (lines 91-92)
- `refreshTotalCount()` (lines 109-113)
- `init { ... totalTransactions }` block (lines 103-107)
- `exportCSV()` (lines 212-232)
- `exportJSON()` (lines 234-254)
- `importFile()` (lines 256-289)
- `detectAndParse()` (lines 291-303)
- `restoreAll()` (lines 305-333)
- `importAll()` (lines 335-371)
- `ImportResult` data class (lines 373-379)
- Unused imports: `android.content.Context`, `android.net.Uri`, `com.example.financetrackercompose.R`, `CSVHelper`, `BackupManager`, `BackupData`, `SnackbarType`, `Dispatchers`, `withContext`

**After removal, FinanceViewModel should contain only:**
- `allMonthsData` StateFlow
- CRUD functions (add/delete/updateTransaction)
- Query functions (getTransactionsForPeriodPaged, searchTransactions, getCategoryTotalsForPeriod, etc.)
- `getTransactionById`, `getAllTransactionsOnce`, `insertAllOrIgnore`, `getAllCategoriesOnce` (keep for other screens)

- [ ] **Step 2: Update SettingsScreen**

Change `SettingsScreen.kt` signature and all `viewModel.*` calls to `backupViewModel.*`:

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: FinanceViewModel,
    backupViewModel: BackupViewModel
) {
    val totalTransactions by backupViewModel.totalTransactions.collectAsStateWithLifecycle()
    val isExportingCSV by backupViewModel.isExportingCSV.collectAsStateWithLifecycle()
    val isExportingJSON by backupViewModel.isExportingJSON.collectAsStateWithLifecycle()
    val isImporting by backupViewModel.isImporting.collectAsStateWithLifecycle()
    // ... rest unchanged, but all viewModel.exportCSV/importFile calls become backupViewModel.*
}
```

Also update imports: remove `ImportMode` from FinanceViewModel import, add `import com.example.financetrackercompose.viewmodels.ImportMode` and `import com.example.financetrackercompose.viewmodels.BackupViewModel`.

Specific line changes in SettingsScreen:
- Line 27: `import com.example.financetrackercompose.viewmodels.FinanceViewModel` → keep, add `import com.example.financetrackercompose.viewmodels.BackupViewModel`
- Line 27: `import com.example.financetrackercompose.viewmodels.ImportMode` — same import path (now in BackupViewModel file)
- Line 36: `fun SettingsScreen(viewModel: FinanceViewModel)` → `fun SettingsScreen(viewModel: FinanceViewModel, backupViewModel: BackupViewModel)`
- Line 39: `viewModel.totalTransactions` → `backupViewModel.totalTransactions`
- Line 40: `viewModel.isExportingCSV` → `backupViewModel.isExportingCSV`
- Line 41: `viewModel.isExportingJSON` → `backupViewModel.isExportingJSON`
- Line 42: `viewModel.isImporting` → `backupViewModel.isImporting`
- Line 65: `viewModel.importFile(uri, ImportMode.RESTORE)` → `backupViewModel.importFile(uri, ImportMode.RESTORE)`
- Line 73: `viewModel.importFile(uri, ImportMode.IMPORT)` → `backupViewModel.importFile(uri, ImportMode.IMPORT)`
- Line 115: `viewModel.exportCSV()` → `backupViewModel.exportCSV()`
- Line 125: `viewModel.exportJSON()` → `backupViewModel.exportJSON()`

- [ ] **Step 3: Update NavGraph**

Add `backupViewModel` parameter to `FinanceTrackerNavGraph` and pass it to `SettingsScreen`:

```kotlin
@Composable
fun FinanceTrackerNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel
) {
```

At the Settings route (line 100-104):
```kotlin
composable(Screen.Settings.route) {
    SettingsScreen(
        viewModel = viewModel,
        backupViewModel = backupViewModel
    )
}
```

Add import: `import com.example.financetrackercompose.viewmodels.BackupViewModel`

- [ ] **Step 4: Update FinanceTrackerApp**

Add `backupViewModel` parameter and pass to NavGraph:

```kotlin
@Composable
fun FinanceTrackerApp(
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel
) {
```

Pass to NavGraph (line 84-89):
```kotlin
FinanceTrackerNavGraph(
    navController = navController,
    viewModel = viewModel,
    categoriesViewModel = categoriesViewModel,
    goalsViewModel = goalsViewModel,
    backupViewModel = backupViewModel
)
```

Add event collection for BackupViewModel (after goalsViewModel events block):
```kotlin
LaunchedEffect(lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        backupViewModel.events.collect { event ->
            if (event is UiEvent.ShowSnackbar) SnackbarManager.show(event.message, event.type)
        }
    }
}
```

Add import: `import com.example.financetrackercompose.viewmodels.BackupViewModel`

- [ ] **Step 5: Update MainActivity**

Read `MainActivity.kt` to check how ViewModels are provided. If they use `hiltViewModel()`, add `backupViewModel = hiltViewModel()` at the call site.

- [ ] **Step 6: Verify compilation**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "refactor: extract BackupViewModel from FinanceViewModel"
```

---

### Task 3: Goal keyword exact match

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/data/GoalDao.kt:36`

- [ ] **Step 1: Change LIKE to exact match**

In `GoalDao.kt`, line 36, change:
```sql
LEFT JOIN transactions t ON t.note LIKE '%' || g.keyword || '%'
```
to:
```sql
LEFT JOIN transactions t ON t.note = g.keyword
```

- [ ] **Step 2: Verify compilation**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/data/GoalDao.kt
git commit -m "fix: goal keyword exact match instead of substring"
```

---

### Task 4: rememberSaveable for forms

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/History.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/AddTransaction.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/EditTransactionScreen.kt`

- [ ] **Step 1: History.kt — replace remember with rememberSaveable**

Add import: `import androidx.compose.runtime.saveable.rememberSaveable`

Add TransactionType Saver at top of file (after imports, before `History` composable):
```kotlin
private val transactionTypeSaver = Saver<TransactionType?, String>(
    save = { it?.name },
    restore = { it?.let { TransactionType.valueOf(it) } }
)
```

Replace lines 52-57 in `History`:
```kotlin
// OLD:
var selectedType by remember { mutableStateOf<TransactionType?>(null) }
var selectedPeriodLabel by remember { mutableStateOf(getCurrentMonthLabel()) }
var selectedStartDate by remember { mutableStateOf(startOfCurrentMonth()) }
var selectedEndDate by remember { mutableStateOf(endOfCurrentMonth()) }
var showPeriodPicker by remember { mutableStateOf(false) }
var showTypePicker by remember { mutableStateOf(false) }

// NEW:
var selectedType by rememberSaveable(stateSaver = transactionTypeSaver) { mutableStateOf<TransactionType?>(null) }
var selectedPeriodLabel by rememberSaveable { mutableStateOf(getCurrentMonthLabel()) }
var selectedStartDate by rememberSaveable { mutableStateOf(startOfCurrentMonth()) }
var selectedEndDate by rememberSaveable { mutableStateOf(endOfCurrentMonth()) }
var showPeriodPicker by rememberSaveable { mutableStateOf(false) }
var showTypePicker by rememberSaveable { mutableStateOf(false) }
```

- [ ] **Step 2: AddTransaction.kt — replace remember with rememberSaveable**

Add import: `import androidx.compose.runtime.saveable.rememberSaveable`

Replace lines 134-136 in `AddTransaction`:
```kotlin
// OLD:
var inputText by remember { mutableStateOf("") }
var selectedCategory by remember { mutableStateOf("") }
var showError by remember { mutableStateOf(false) }

// NEW:
var inputText by rememberSaveable { mutableStateOf("") }
var selectedCategory by rememberSaveable { mutableStateOf("") }
var showError by rememberSaveable { mutableStateOf(false) }
```

- [ ] **Step 3: EditTransactionScreen.kt — replace remember with rememberSaveable for form fields**

Add import: `import androidx.compose.runtime.saveable.rememberSaveable`

Replace lines 63-68:
```kotlin
// OLD:
var amount by remember { mutableStateOf("") }
var note by remember { mutableStateOf("") }
var category by remember { mutableStateOf("") }
var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
var showDatePicker by remember { mutableStateOf(false) }
var loaded by remember { mutableStateOf(false) }

// NEW:
var amount by rememberSaveable { mutableStateOf("") }
var note by rememberSaveable { mutableStateOf("") }
var category by rememberSaveable { mutableStateOf("") }
var selectedDate by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
var showDatePicker by rememberSaveable { mutableStateOf(false) }
var loaded by rememberSaveable { mutableStateOf(false) }
```

Note: `transaction` (line 62) stays as `remember` — it's re-loaded from DB via `LaunchedEffect` and doesn't need to survive rotation.

- [ ] **Step 4: Verify compilation**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/History.kt
git add app/src/main/java/com/example/financetrackercompose/screens/AddTransaction.kt
git add app/src/main/java/com/example/financetrackercompose/screens/EditTransactionScreen.kt
git commit -m "fix: forms survive rotation via rememberSaveable"
```

---

### Task 5: BackupViewModel unit tests

**Files:**
- Create: `app/src/test/java/com/example/financetrackercompose/viewmodels/BackupViewModelTest.kt`

**Interfaces:**
- Consumes: Mocked `TransactionRepository`, `CategoryRepository`, `Context`
- Produces: 8 test cases covering export/import lifecycle, error handling, count refresh

- [ ] **Step 1: Create BackupViewModelTest**

```kotlin
package com.example.financetrackercompose.viewmodels

import android.content.Context
import android.content.ContentResolver
import android.net.Uri
import app.cash.turbine.test
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.TransactionType
import com.example.financetrackercompose.utils.BackupData
import com.example.financetrackercompose.utils.BackupManager
import com.example.financetrackercompose.utils.CSVHelper
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: TransactionRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var context: Context
    private lateinit var contentResolver: ContentResolver
    private lateinit var viewModel: BackupViewModel

    private val testTransaction = Transaction(
        id = 1, amount = 100.0, category = "Еда",
        type = TransactionType.EXPENSE, date = 1000L, note = "обед"
    )
    private val testCategory = Category(
        id = 1, name = "Еда", type = TransactionType.EXPENSE
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        categoryRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)
        contentResolver = mockk(relaxed = true)
        every { context.contentResolver } returns contentResolver
        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        coEvery { repository.getAllTransactionsOnce() } returns listOf(testTransaction)
        coEvery { categoryRepository.getAllOnce() } returns listOf(testCategory)
        viewModel = BackupViewModel(repository, categoryRepository, context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkObject(CSVHelper)
        unmockkObject(BackupManager)
    }

    @Test
    fun `exportCSV sets isExportingCSV true then false`() = runTest {
        mockkObject(CSVHelper)
        coEvery { CSVHelper.exportToCSV(any(), any(), any()) } returns "/path/file.csv"

        viewModel.isExportingCSV.test {
            awaitItem() shouldBe false
            viewModel.exportCSV()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `exportCSV sends success snackbar`() = runTest {
        mockkObject(CSVHelper)
        coEvery { CSVHelper.exportToCSV(any(), any(), any()) } returns "/path/file.csv"

        viewModel.events.test {
            viewModel.exportCSV()
            val event = awaitItem()
            event shouldBe com.example.financetrackercompose.utils.UiEvent.ShowSnackbar(
                "stub", com.example.financetrackercompose.utils.SnackbarType.SUCCESS
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `exportJSON sets isExportingJSON true then false`() = runTest {
        mockkObject(BackupManager)
        coEvery { BackupManager.exportToJSON(any(), any(), any()) } returns "/path/file.json"

        viewModel.isExportingJSON.test {
            awaitItem() shouldBe false
            viewModel.exportJSON()
            awaitItem() shouldBe true
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importFile RESTORE clears and inserts`() = runTest {
        val uri = mockk<Uri>()
        val inputStream = ByteArrayInputStream("#FINANCETRACKER BACKUP\n".toByteArray())
        every { contentResolver.openInputStream(uri) } returns inputStream

        coEvery { repository.clearAll() } returns Unit
        coEvery { categoryRepository.clearAll() } returns Unit
        coEvery { repository.addTransaction(any()) } returns Unit
        coEvery { categoryRepository.addCategory(any()) } returns Unit

        viewModel.importFile(uri, ImportMode.RESTORE)

        coVerify { repository.clearAll() }
        coVerify { categoryRepository.clearAll() }
    }

    @Test
    fun `importFile IMPORT deduplicates`() = runTest {
        val uri = mockk<Uri>()
        val inputStream = ByteArrayInputStream("#FINANCETRACKER BACKUP\n".toByteArray())
        every { contentResolver.openInputStream(uri) } returns inputStream

        coEvery { repository.countByUnique(any(), any(), any(), any()) } returns 1

        viewModel.importFile(uri, ImportMode.IMPORT)

        coVerify { repository.countByUnique(any(), any(), any(), any()) }
        coVerify(exactly = 0) { repository.addTransaction(any()) }
    }

    @Test
    fun `importFile updates totalTransactions`() = runTest {
        val uri = mockk<Uri>()
        val inputStream = ByteArrayInputStream("#FINANCETRACKER BACKUP\n".toByteArray())
        every { contentResolver.openInputStream(uri) } returns inputStream

        coEvery { repository.clearAll() } returns Unit
        coEvery { categoryRepository.clearAll() } returns Unit

        viewModel.totalTransactions.test {
            awaitItem() shouldBe 1
            viewModel.importFile(uri, ImportMode.RESTORE)
            // After import, refreshTotalCount is called internally
            skipItems(1)
            awaitItem() shouldBe 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importFile file too large sends error`() = runTest {
        val uri = mockk<Uri>()
        val largeBytes = ByteArray(11 * 1024 * 1024) // 11MB
        every { contentResolver.openInputStream(uri) } returns ByteArrayInputStream(largeBytes)

        viewModel.events.test {
            viewModel.importFile(uri, ImportMode.RESTORE)
            val event = awaitItem()
            event shouldBe com.example.financetrackercompose.utils.UiEvent.ShowSnackbar(
                "stub", com.example.financetrackercompose.utils.SnackbarType.ERROR
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importFile invalid format sends error`() = runTest {
        val uri = mockk<Uri>()
        val inputStream = ByteArrayInputStream("invalid data".toByteArray())
        every { contentResolver.openInputStream(uri) } returns inputStream

        viewModel.events.test {
            viewModel.importFile(uri, ImportMode.RESTORE)
            val event = awaitItem()
            event shouldBe com.example.financetrackercompose.utils.UiEvent.ShowSnackbar(
                "stub", com.example.financetrackercompose.utils.SnackbarType.ERROR
            )
            cancelAndIgnoreRemainingEvents()
        }
    }
}
```

- [ ] **Step 2: Run tests**

Run: `./gradlew :app:testDebugUnitTest --tests "*BackupViewModelTest"`
Expected: 8/8 PASS

- [ ] **Step 3: Commit**

```bash
git add app/src/test/java/com/example/financetrackercompose/viewmodels/BackupViewModelTest.kt
git commit -m "test: add BackupViewModel unit tests"
```

---

### Task 6: Final verification

- [ ] **Step 1: Run all unit tests**

Run: `./gradlew testDebugUnitTest`
Expected: All tests pass (existing + new BackupViewModelTest)

- [ ] **Step 2: Final commit if needed**

```bash
git add -A
git commit -m "chore: code quality improvements — backup split, rememberSaveable, goal exact match"
```
