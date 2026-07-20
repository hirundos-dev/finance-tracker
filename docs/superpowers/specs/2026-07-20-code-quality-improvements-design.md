# Code Quality Improvements — Design Spec

Date: 2026-07-20
Scope: 4 isolated improvements (BackupViewModel split, rememberSaveable, tests, goal exact match)

## 1. Split FinanceViewModel → BackupViewModel

### Problem
FinanceViewModel is a god object (380 lines) handling transactions CRUD, dashboard data, export/import, search, and paging. Export/import logic (~170 lines) is self-contained and has no dependency on transaction flows.

### Solution
Extract export/import into `BackupViewModel`.

**New file:** `viewmodels/BackupViewModel.kt`

```kotlin
@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    @ApplicationContext private val context: Context
) : BaseViewModel()
```

**What moves to BackupViewModel:**
- `exportCSV()`, `exportJSON()` — export functions
- `importFile(uri, mode)` — import orchestrator
- `detectAndParse(inputStream)` — format detection + parsing
- `restoreAll(data)` — full restore logic
- `importAll(data)` — merge import logic
- `_isExportingCSV`, `_isExportingJSON`, `_isImporting` — loading states
- `totalTransactions`, `refreshTotalCount()` — count state
- `ImportResult` data class
- `ImportMode` enum (moved from FinanceViewModel)

**What stays in FinanceViewModel:**
- `allMonthsData` — Dashboard data
- `addTransaction/deleteTransaction/updateTransaction` — CRUD
- `getTransactionsForPeriodPaged` — History paging
- `searchTransactions` — Search
- `getCategoryTotalsForPeriod`, `getPeriodIncome/Expense` — period summaries
- `getTransactionById`, `getTransactionsByCategory/AndDate` — lookups

**FinanceViewModel after split:** ~170 lines (down from 380).

### SettingsScreen changes
`SettingsScreen.kt` receives both ViewModels:
```kotlin
fun SettingsScreen(
    financeViewModel: FinanceViewModel,
    backupViewModel: BackupViewModel,
    navController: NavController
)
```
All export/import calls switch from `financeViewModel.*` to `backupViewModel.*`.

### Files touched
| File | Change |
|------|--------|
| `viewmodels/BackupViewModel.kt` | New file |
| `viewmodels/FinanceViewModel.kt` | Remove export/import code (~170 lines) |
| `screens/SettingsScreen.kt` | Add `backupViewModel` param, switch calls |
| `navigation/NavGraph.kt` | Inject `BackupViewModel` at Settings route |

### No changes needed
- `di/AppModule.kt` — Hilt auto-provides via `@HiltViewModel`
- Repository interfaces — unchanged

---

## 2. Forms + rotation → rememberSaveable

### Problem
History screen filters (selectedType, selectedStartDate, selectedEndDate, etc.) use `remember { mutableStateOf() }`. On rotation, all filter state is lost and resets to defaults.

### Solution
Replace `remember` with `rememberSaveable` for form state variables that should survive rotation.

**File:** `screens/History.kt`

Variables to change:
| Variable | Type | Default |
|----------|------|---------|
| `selectedType` | `TransactionType?` | `null` |
| `selectedPeriodLabel` | `String` | `getCurrentMonthLabel()` |
| `selectedStartDate` | `Long` | `startOfCurrentMonth()` |
| `selectedEndDate` | `Long` | `endOfCurrentMonth()` |
| `showPeriodPicker` | `Boolean` | `false` |
| `showTypePicker` | `Boolean` | `false` |

All types (`TransactionType?`, `String`, `Long`, `Boolean`) are supported by `rememberSaveable` out of the box (enums need `Saver` or `enumValues()` backing).

**Not changed:**
- `SearchScreen.kt` — search query reset on rotation is acceptable UX
- `AddTransaction.kt` / `EditTransactionScreen.kt` — verify if they have rotation-sensitive state; if yes, apply same fix

### Enum Saver
`TransactionType?` needs a custom `Saver`:
```kotlin
val transactionTypeSaver = Saver<TransactionType?, String>(
    save = { it?.name },
    restore = { it?.let { TransactionType.valueOf(it) } }
)
```
Or use `rememberSaveable(stateSaver = transactionTypeSaver) { mutableStateOf(null) }`.

---

## 3. Tests for BackupViewModel

### Problem
FinanceViewModel (380 lines) has zero test coverage. After splitting export/import into BackupViewModel, we test the new ViewModel in isolation.

### Solution
New test file: `test/.../viewmodels/BackupViewModelTest.kt`

**Test cases:**

| # | Test | What it verifies |
|---|------|-----------------|
| 1 | `exportCSV sets isExportingCSV true then false` | Loading state lifecycle |
| 2 | `exportCSV sends success snackbar on result` | Snackbar event emission |
| 3 | `exportJSON sets isExportingJSON true then false` | Loading state lifecycle |
| 4 | `importFile RESTORE clears and inserts` | Restore mode calls clearAll + insertAll |
| 5 | `importFile IMPORT deduplicates` | Import mode checks countByUnique |
| 6 | `importFile updates totalTransactions` | Count refresh after import |
| 7 | `importFile file too large sends error` | Error handling |
| 8 | `importFile invalid format sends error` | Error handling |

**Mocking strategy:**
- `TransactionRepository` — MockK mock
- `CategoryRepository` — MockK mock
- `Context` — MockK mock (contentResolver, getString)
- `CSVHelper` / `BackupManager` — mock static calls via MockK `mockkObject`

**Pattern:** Follows existing `CategoriesViewModelTest.kt` (JUnit4 + Kotest + Turbine + MockK).

---

## 4. Goal keyword → exact match

### Problem
`GoalDao.getAllGoalsProgress()` uses `LIKE '%keyword%'` for matching. This matches substrings: keyword `"кофе"` matches `"кофейня"`, `"капучино с кофе"`, etc. Users expect exact note match.

### Solution
Change `LIKE` to `=` operator.

**File:** `data/GoalDao.kt:36`

**Current:**
```sql
LEFT JOIN transactions t ON t.note LIKE '%' || g.keyword || '%'
```

**New:**
```sql
LEFT JOIN transactions t ON t.note = g.keyword
```

**Behavior change:** keyword `"кофе"` now only matches transactions where `note = 'кофе'` exactly. No longer matches partial substrings.

**No migration needed** — SQL query change only, data unchanged.

**Risk:** Users with keywords matching substrings of notes will see progress decrease. This is the intended behavior per user confirmation.

---

## Execution Order

| # | Task | Depends on | Risk |
|---|------|-----------|------|
| 1 | BackupViewModel split | — | Low |
| 2 | rememberSaveable forms | — | Low |
| 3 | BackupViewModel tests | #1 | Low |
| 4 | Goal keyword exact match | — | Low |

Tasks 1, 2, 4 are independent and can be done in parallel. Task 3 depends on task 1.
