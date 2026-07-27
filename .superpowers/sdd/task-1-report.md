Status: DONE
Commits: none
Tests: N/A (no test coverage for new ViewModel yet)
Concerns: None identified.

Details:
- Created `BackupViewModel.kt` with all required components: `ImportMode` enum, `@HiltViewModel` class extending `BaseViewModel()`, constructor with 3 injected deps, 4 StateFlows, 3 public functions (`refreshTotalCount`, `exportCSV`, `exportJSON`, `importFile`), 3 private helpers (`detectAndParse`, `restoreAll`, `importAll`), and `ImportResult` data class.
- Added `java.util.logging.Logger` in catch blocks for CSV/JSON export and import failures (matches project pattern).
- Logic is an exact copy from `FinanceViewModel.kt` lines 91-379 with no behavioral changes.
