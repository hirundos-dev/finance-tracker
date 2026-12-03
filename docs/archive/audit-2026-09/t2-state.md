# T2 — State & Data Bug Audit

Static, read-only audit. Scope: wrong-holder state, dropped first emission, flow/collection,
ViewModel lifecycle, business-logic data paths, navigation state, data integrity, edge paths.
Each finding: `file:line`, SCENARIO (concrete path), IMPACT, SEVERITY (Critical|Major|Minor),
CONFIDENCE (confirmed|high|medium|hypothesis, "runtime-dependent" where it depends on DB content).

---

## Critical

_(none — nothing here corrupts data unconditionally or crashes deterministically on the happy path.)_

---

## Major

### M1. `snapshotFlow { transactions }.drop(1)` → screens stuck on LoadingBlock when the DB result is empty
- Files: `screens/CategoryTransactionsScreen.kt:109-114`, `screens/GoalTransactionsScreen.kt:71-76`
- Checklist: #2 FIRST-EMISSION DROPPED.
- SCENARIO: User opens a category that has **no** transactions in the chosen month (fresh category,
  old month, or after deleting the last row). `txFlow = viewModel.getTransactionsByCategoryAndDate(...)`
  is a Room `Flow`; `collectAsStateWithLifecycle(initialValue = emptyList())` starts at `emptyList()`.
  Room emits its query result — also `emptyList()`. `snapshotFlow { transactions }` reads the current
  state (`emptyList()`) as its first emission, which `.drop(1)` discards; because Kotlin `List.equals`
  is structural, the Room emission does not change the value, so snapshotFlow never fires again.
  `loaded` stays `false` → `if (!loaded) LoadingBlock(...)` renders forever; the intended
  `EmptyState` branch (`transactions.isEmpty()`) is unreachable.
- IMPACT: Infinite spinner instead of the "no transactions" empty state. Common path: any category/month
  combination with zero rows. Non-empty rows only work because the first emission changes the value.
- SEVERITY: Major. CONFIDENCE: confirmed.

### M2. Backup round-trip truncates timestamps → re-import (IMPORT/merge mode) duplicates transactions on the same device
- Files: `utils/BackupManager.kt:56-60,145`, `utils/CSVHelper.kt:189-202,243-253`, `viewmodels/BackupViewModel.kt:189-221`
- Checklist: #5 CSV/JSON roundtrip fidelity, #7 data integrity (dedupe).
- SCENARIO: User exports JSON (`dateFormatted` = `Instant...toLocalDate()`, i.e. midnight 00:00), then
  later uses IMPORT mode to merge that same file back on the same device. Import prefers
  `dateFormatted` (`parseDate` → `LocalDate...atStartOfDay`) and constructs a `Transaction` whose
  `date` is `00:00:00` local. `importAll` dedupes via `countByUnique(tx.date, tx.amount, tx.category, tx.note)`
  against the unique index `(date, amount, category, note)` (`Transaction.kt`, `MIGRATION_8_9`).
  Any transaction originally saved during the day (seconds/ms or non-midnight) has a different epoch
  → `countByUnique` returns 0 → the row is inserted again. CSV has the same problem through
  `dd.MM.yyyy HH:mm` (seconds+ms lost).
- IMPACT: Silent transaction duplication (balance, histories bent) when users merge their own backup.
  RESTORE mode avoids it only because it clears first.
- SEVERITY: Major. CONFIDENCE: confirmed (code path), runtime-dependent on any transaction not exactly at midnight.

### M3. CSV import silently replaces unparseable dates with "now"
- File: `utils/CSVHelper.kt:195-201`
- Checklist: #5 date parsing, #8 edge paths.
- SCENARIO: Import a CSV whose transaction row has a malformed/foreign-format date string (edited by hand
  in Excel, or from another locale). `parseDate` catches the exception and returns `System.currentTimeMillis()`.
  The row is imported with today's timestamp; `parseAmount` similarly turns a bad number into `0.0`
  (`CSVHelper.kt:208-214`). No warning is shown; `BackupViewModel.importFile` reports success counts.
- IMPACT: Corrupt financial data entered silently — transactions dated "today", zeroed amounts. The JSON
  path, by contrast, throws and fails the whole import (`BackupManager.parseDate` has no fallback).
- SEVERITY: Major. CONFIDENCE: confirmed.

---

## Minor

### m4. CSV export on Android < Q omits goals completely
- File: `utils/CSVHelper.kt:151` (`saveToDownloadsOld` calls `writeContent(writer, categories, transactions)` — goals dropped)
- Scenario: Backup CSV on a pre-Q device. `writeContent(goals = ...)` default empty ⇒ `GOALS_SECTION` never
  written, even when goals exist. JSON path (`saveToDownloadsOld` in `BackupManager.kt:193-204`) does not omit goals.
- Impact: Goals lost in CSV backups on old Android. Severity: Minor. Confidence: confirmed.

### m5. Dashboard "scroll to latest" happens only once per app session (stale saveable flag)
- File: `screens/Dashboard.kt:139-145`
- Checklist: #1 WRONG-HOLDER STATE, #6 navigation state.
- Scenario: `autoScrolled` is `rememberSaveable`. First time the screen appears, `LaunchedEffect(activeData)`
  scrolls the pager to the newest month/year and sets it `true`. It is never reset: switching the
  "Месяцы/Годы" segment (`key(selectedTab)` rebuilds `rememberPagerState(initialPage = 0)`) or leaving and
  returning to Overview recreates the pager at page 0, but `autoScrolled` is already `true`, so the newest
  period no longer opens. Rotation alone is fine (pager page is itself saved); the visible regression is
  tab switch / re-entry.
- Impact: Dashboard opens on the oldest month/year after the first visit instead of the latest. Severity: Minor. Confidence: confirmed.

### m6. Search can show stale results for the current query
- File: `screens/SearchScreen.kt:66-72,119`
- Checklist: #3 FLOW/COLLECTION, #5 edge paths.
- Scenario: query "кофе" → results settle. User types "молоко". `debouncedQuery` still "кофе" (`searchQuery != debouncedQuery`
  branch shows spinner). After 300 ms `debouncedQuery` becomes "молоко" and `remember(debouncedQuery)` swaps the flow,
  but until Room emits, `searchResults` still holds кофе's list and the guard `searchQuery == debouncedQuery` is now true
  → кофе results render under a "молоко" query. Brief stale flash.
- Impact: transient wrong results while typing. Severity: Minor. Confidence: high.

### m7. Snackbar events can be dropped/short-circuited
- File: `utils/EventHelper.kt:14-16`, `ui/components/Snackbar.kt:36-46`
- Checklist: #3 trySend ignored, event collection.
- Scenario: `_events.trySend(event)` return value ignored on a `Channel.BUFFERED` (capacity 64); `AppSnackbarHost`
  uses `collectLatest`, so an event arriving while a snackbar is showing cancels the in-flight `delay(2.seconds)`
  and replaces the message — earlier messages (e.g. "сохранено", then "удалено") are never shown.
- Impact: lost/overwritten toasts in bursts. Severity: Minor. Confidence: confirmed.

### m8. Swipe offset/key captured stale in `pointerInput(Unit)` under LazyColumn slot reuse
- File: `ui/components/SwipeButtonLayoutBase.kt:157-179` (drag closure captures `swipeKey`/`swipeState` at launch)
- Checklist: #4 state mutated from gesture, #1 wrong-holder state.
- Scenario: SwipeTransactionRow rows are keyed by `transaction.id`; LazyColumn reuses the slot composable for a later row.
  `pointerInput(Unit)` never restarts, so the drag handler's `swipeKey` belongs to the row that first populated the slot.
  After scrolling, swiping a row may `activate` (and later `deactivate`) a stale key → wrong row stays open or a
  previously-open row is never collapsed by `LaunchedEffect(swipeState?.activeKey)`. The `remember { Animatable(0f) }`
  offset is also slot-local and survives key changes.
- Impact: swipeable rows occasionally keep/loose open state inconsistently after scrolling. Severity: Minor. Confidence: medium.

### m9. Category-name-keyed visuals collide when expense and income categories share a name
- File: `ui/CategoryVisuals.kt:24-33`, `screens/Dashboard.kt:84-94`
- Checklist: #7 null-safety/data integrity (name collisions).
- Scenario: DB allows duplicate `name` (no unique index on categories, `CategoryDao.insert` plain `@Insert`), and
  `normalizeKeywords`/rename don't dedupe. `combined.associate { cat.name to ... }` keeps the last entry (income
  wins since it's appended after expense); Dashboard `catMap`/`categoryColorMap` behave the same → both lists'
  rows resolve to one color/icon.
- Impact: wrong icon/color for one of the two categories. Severity: Minor. Confidence: confirmed; runtime-dependent on duplicate names existing.

### m10. Goal progress only counts transactions whose note equals the keyword exactly
- File: `data/GoalDao.kt:44` (`LEFT JOIN transactions t ON LOWER(t.note) = g.keyword`), `viewmodels/GoalsViewModel.kt:46-60`
- Checklist: #7 goal vs transactions consistency.
- Scenario: goal keyword "отпуск"; transaction note "отпуск в испании". Categories match keywords by
  `contains` (`AddTransaction.detectCategoryFromKeywords`, `utils/NoteBuckets.kt:33-34`), but the goal join is exact
  equality of the whole note. The transaction is not counted → progress understates reality (silently).
  Notes matching only if the user keeps them identical to the keyword.
- Impact: goals report lower progress than the user expects. Severity: Minor. Confidence: confirmed; runtime-dependent on note wording.

### m11. New categories are always expense — income list is effectively fixed to "Доход"
- File: `screens/AddCategoryScreen.kt:141-152` (`addCategory(trimmed, TransactionType.EXPENSE, ...)`)
- Checklist: #5 business logic / capabilities gap.
- Scenario: UI has no type selector; every user-created category is EXPENSE. Income side stays only the seeded
  `"Доход"` (`FinanceDatabase.kt:158-166`). AddTransaction therefore detects only one income category.
- Impact: unable to organize incomes beyond the default; not a crash, but a functional gap worth flagging. Severity: Minor. Confidence: confirmed.

### m12. Duplicate category names are allowed and break lookups
- File: `data/CategoryDao.kt` (insert/update have no conflict strategy; no unique index on name), `screens/CategoryTransactionsScreen.kt:85-87` (`.find { it.name == decodedName }` picks the first)
- Checklist: #7 data integrity, #8 null-safety.
- Scenario: create category "Продукты" twice, or rename a category to an existing name. Lookups by name
  (`categoryMap`, `find { it.name == ... }`) resolve one of them arbitrarily; transaction category strings can't
  be disambiguated.
- Impact: ambiguous rename/delete target, inconsistent visuals (see m9). Severity: Minor. Confidence: confirmed.

---

## Verified non-issues (checked and cleared)

- `AddTransaction` expression parser: division by zero returns null (`AddTransaction.kt:96`); trailing operator
  (`"12+"`) hits `values[0]` OOB but is caught by the outer try/catch (`AddTransaction.kt:116`) → falls back to
  the plain-amount path. No crash.
- Category deletion: transactions are re-pointed to "Без категории" and FTS stays in sync via the AU trigger
  (`FinanceDatabase.kt:110-115`); constant matches SQL (`TransactionDao.kt:179`).
- Date grouping is consistent: Dashboard/DAO use `strftime(...,'localtime')`, EditTransaction preserves time-of-day
  (`EditTransactionScreen.kt:237-244`), startOfMonth is 0-based everywhere (`DashboardMonthAggregator.kt:36`,
  `FinanceViewModel.kt:120-122`).
- `countByUnique`/unique index match the backup dedupe tuple exactly (`TransactionDao.kt:143-144` vs index columns) — the
  problem in M2 is only that import rewrites the date first.
- `stateIn(WhileSubscribed(5000))` with a single Activity-scoped instance per VM (all passed into `NavGraph` from
  `MainActivity`) — no multi-instance double-collection of `onError`.

---

## Summary

- Critical: 0 · Major: 3 (M1, M2, M3) · Minor: 9 (m4–m12).
- Runtime-dependent highlights: M2 (dedupe depends on stored time-of-day), m9 (requires duplicate category names),
  m10 (requires note wording ⊅ keyword).
- Top fixes to prioritize: (1) replace `.drop(1)` loading gates with a Room-driven loaded flag or derive from
  `loadState`; (2) preserve full timestamps in backups (JSON: use raw millis; CSV: round to seconds) or dedupe on a
  date-normalized key; (3) fail loudly, not with `System.currentTimeMillis()`, on unparseable CSV dates.