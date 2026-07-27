# Task 5 — BackupViewModel Unit Tests

## Status: DONE | Commits: none

## What was created
`app/src/test/java/com/example/financetrackercompose/viewmodels/BackupViewModelTest.kt`

8 unit tests following the existing CategoriesViewModelTest pattern (JUnit4, MockK, Turbine, Kotest assertions, UnconfinedTestDispatcher).

## Tests

| # | Test | Verifies |
|---|------|----------|
| 1 | `exportCSV sets isExportingCSV true then false` | Loading state lifecycle via StateFlow Turbine |
| 2 | `exportCSV sends success snackbar` | UiEvent.ShowSnackbar with SUCCESS type |
| 3 | `exportJSON sets isExportingJSON true then false` | Loading state lifecycle via StateFlow Turbine |
| 4 | `importFile RESTORE clears and inserts` | `repository.clearAll()`, `categoryRepository.clearAll()`, both `add*` called |
| 5 | `importFile IMPORT deduplicates` | `countByUnique` returns 1 → `addTransaction` NOT called, `addCategory` NOT called |
| 6 | `importFile updates totalTransactions` | `totalTransactions` StateFlow emits 1 after import |
| 7 | `importFile file too large sends error` | 11MB byte array → error snackbar |
| 8 | `importFile invalid format sends error` | "invalid data" → `BackupManager.importFromJSON` throws → error snackbar |

## Mocking strategy
- `mockkObject(CSVHelper)` / `mockkObject(BackupManager)` for static `object` methods
- `every { CSVHelper.exportToCSV(...) }` / `every { BackupManager.exportToJSON(...) }` for exports
- `every { CSVHelper.importFromCSV(...) }` returns controlled `BackupData` for import tests
- `context.contentResolver.openInputStream(uri)` → `ByteArrayInputStream` with format-specific content
- `context.getString(any())` / `getString(any(), any())` / `getString(any(), any(), any())` → "stub"
- `coEvery { repository.countByUnique(...) }` for dedup verification

## Risks
- `withContext(Dispatchers.IO)` in export/import functions uses real IO dispatcher in unit tests; mocks should resolve fast enough for Turbine's `awaitItem()` but could be flaky under load
- 11MB `ByteArray` allocation in test 7 — functional but slow on CI

## Not run
No `JAVA_HOME` available; tests could not be executed. They should be verified with `./gradlew testDebugUnitTest`.
