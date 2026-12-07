# Performance Audit — t3 (READ-ONLY static analysis)

Analyzed: Compose screens, ViewModels, data layer, utils, theme. No Gradle run,
no edits. Line refs are `file:line` in the workspace. Priorities:
Critical = jank for typical/large data; Major = structural risk that bites at
scale; Minor = measurable allocation/recomposition waste.

---

## 1. CRITICAL — Search screen renders the whole result set non-lazily, no paging

- `screens/SearchScreen.kt:139-187` (group cards at 153-186)
- `SCENARIO:` after a 300ms debounce, `viewModel.searchTransactions` returns all
  rows matching the FTS query. Each date group becomes ONE LazyColumn `item`
  (header + `Card`) whose `Column` runs `transactions.forEachIndexed { SwipeTransactionRow }`
  — every row of every result is composed, measured, and drawn at once.
- `SCALE:` per result set. FTS query builds `word*` prefix terms for every word
  (`TransactionRepositoryImpl.kt:70-73`), so a broad query (e.g. `продукты`, or
  `а*`) can match hundreds–thousands of rows across a history; a restored backup
  makes this routine.
- `PRIORITY:` Critical.
- `FIX-IDEA:` page the search (PagingSource over FTS) or flatten to one
  LazyColumn item per transaction with `key = id` and sticky headers, never a
  nested non-lazy Column.

## 2. MAJOR — History composes all transactions of a day inside one non-lazy item

- `screens/History.kt:307-326`
- `SCENARIO:` each LazyColumn item is a whole day: `Card { Column { group.transactions.forEach { SwipeTransactionRow(...) } } }`.
  Inner rows have no `key` and no lazy composition.
- `SCALE:` per day-group. Typical months load 30 groups × a few rows (fine); a
  loaded day (bulk CSV/JSON import, one active shopping day) pushes hundreds of
  rows through one item → measure/layout on main thread, swipe-state churn.
- `PRIORITY:` Major (escalates to Critical for import-heavy datasets).
- `FIX-IDEA:` give each transaction its own LazyColumn item (day header as
  separate keyed item) or a nested LazyColumn; use paging `LazyColumn` with
  `key = transaction.id`.

## 3. MAJOR — Dashboard derives ALL months/years lists on the main thread each emission

- `screens/Dashboard.kt:98-128`
- `SCENARIO:` `remember(monthSummaryList, catMap)`/`remember(yearSummaryList, catMap)`
  run during composition on the main thread and rebuild, for every month and
  every year in history, merged/sorted `CategoryExpense` lists — although only the
  single visible page is shown. `allMonthsData` re-emits on any transaction change
  (`FinanceViewModel.kt:53-60`), so every add/delete triggers this rebuild while
  the Dashboard is composed.
- `SCALE:` per DB emission, O(all months × categories) — 5+ years × 20 categories
  ≈ a few thousand allocations synchronously on the UI thread.
- `PRIORITY:` Major.
- `FIX-IDEA:` derive the visible page's data lazily in the pager page lambda /
  on page change, or precompute `MonthData` lists in the VM on `Dispatchers.Default`
  (aggregation already runs there).

## 4. MAJOR — Backup import/restore inserts transactions one by one (no batching)

- `viewmodels/BackupViewModel.kt:158-169` (RESTORE), `209-221` (IMPORT)
- `SCENARIO:` restore loops `repository.addTransaction(tx)` per row; import adds a
  `countByUnique` query per row → 2 serialized DB round-trips per transaction,
  plus per-insert FTS trigger. An existing batch API `insertAllOrIgnore`
  (`TransactionDao.kt:19-21`) is unused.
- `SCALE:` per import, thousands of rows; a 10 MB cached CSV/JSON backup can be
  tens of thousands of inserts.
- `PRIORITY:` Major (slow, blocking-looking one-off — UI stays responsive since
  on IO, but the operation can take minutes).
- `FIX-IDEA:` batch with `insertAllOrIgnore`/single transaction for RESTORE
  (count duplicates by comparing IDs returned) and batch `countByUnique` via a
  bulk query for IMPORT.

## 5. MINOR — History LazyColumn keys are index-based, not id-based

- `screens/History.kt:292` (`itemsIndexed(dayGroups, key = { _, group -> group.firstIndex })`)
- `SCENARIO:` any insert at the head (a new "today" transaction while History is
  showing the current month, `date DESC` list) shifts `firstIndex` of every day
  group → all keys change → the entire visible list recomposes and settles.
- `SCALE:` per added transaction; ~dozens of composed rows in the worst case.
- `PRIORITY:` Minor.
- `FIX-IDEA:` key groups by the earliest transaction id (or date+label) instead
  of an index.

## 6. MINOR — History day-grouping recomputed over the whole snapshot per page append

- `screens/History.kt:247-280`
- `SCENARIO:` `remember(pagedTransactions.itemCount, loadState.refresh)` iterates
  the entire `itemSnapshotList` and re-labels/regroups every loadable item on
  every page append; also copies per-group tx lists (`toList()`).
- `SCALE:` per paging append, O(loaded snapshot) ≈ 40–200.
- `PRIORITY:` Minor.
- `FIX-IDEA:` incremental grouping or memoize by (firstIndex, itemCount) without
  rebuilding existing groups.

## 7. MINOR — Per-transaction date formatting allocates during grouping

- `utils/DateUtils.kt:21-25,162-176`; hot callers `screens/SearchScreen.kt:198`
  (`groupBy { toHistoryDateLabel(it.date) }`), `screens/History.kt:255`
- `SCENARIO:` `toHistoryDateLabel` calls `LocalDate.now()` + (via
  `getMonthNameGenitive`) a fresh `LocalDate.of(...)` and `DateTimeFormatter.format`
  per element; genitive month could be a precomputed list (nominative already is,
  `DateUtils.kt:14-17`).
- `SCALE:` per grouped transaction — thousands of allocations for a large FTS hit.
- `PRIORITY:` Minor.
- `FIX-IDEA:` precompute the 12 genitive month names as a frozen list (matching
  `monthNames`) and cache `today`.

## 8. MINOR — `elevationShadow` rebuilds a shadow Modifier + 2 Color copies per row

- `ui/theme/Theme.kt:131-184` (esp. 136-144); callers in every list row:
  `CategoriesScreen.kt:93`, `GoalsScreen.kt:80`, `History.kt:308`,
  `SearchScreen.kt:164`, `GoalTransactionsScreen.kt:177`, `CategoryTransactionsScreen.kt:269`,
  `Dashboard.kt:282`
- `SCENARIO:` `Modifier.elevationShadow(level)` → `ShadowSystem.small()` is a
  `@Composable` that each invocation allocates `ShadowColor.copy(alpha=…)` twice
  and a new `Modifier.shadow` node, plus a real shadow render pass per Card in
  light theme.
- `SCALE:` per row recomposition; the same card is re-shaded every time the row's
  parent state changes.
- `PRIORITY:` Minor (dark theme disables shadows entirely, halving the impact).
- `FIX-IDEA:` remember the shadow modifier (per level/shape) or hoist to a theme
  object so it is constructed once per composition.

## 9. MINOR — Regex recompiled on every keystroke in amount fields and searches

- `screens/EditTransactionScreen.kt:145` (`it.matches(Regex("^[\\d\\s.,]*$"))`
  per onValueChange), also `screens/AddTransaction.kt:61,123`
  (`evaluateExpression`/`parseInputWithMath` build Regex per call) and
  `data/TransactionRepositoryImpl.kt:71-72` (two Regex per FTS fire).
- `SCENARIO:` EditTransaction validates every typed character with a fresh `Regex`
  (compile each time). The AddTransaction regexes run per save; the FTS sanitizer
  regexes run once per debounced query fire.
- `SCALE:` per keystroke (EditTransaction), per action elsewhere.
- `PRIORITY:` Minor.
- `FIX-IDEA:` hoist to private top-level `val` Regexes (or replace with
  `all { it.isDigit() || it in "., " }`).

## 10. MINOR — `cachedIn(viewModelScope)` keeps one cached paging stream per filter change

- `viewmodels/FinanceViewModel.kt:149-157`, trigger `screens/History.kt:89-95`
- `SCENARIO:` each `remember(selectedStartDate, selectedEndDate, selectedType)`
  creates a new `Pager.flow` that is `cachedIn(viewModelScope)`; the ViewModel is
  activity-scoped (`MainActivity.kt`), so every period/type switch while using the
  app retains a full paging session (cached pages) until the activity dies.
- `SCALE:` per filter change; bounded by session length, visible at many switches.
- `PRIORITY:` Minor.
- `FIX-IDEA:` share/cancel the cached flow on filter change (e.g. a
  `MutableStateFlow` key feed into a single paged query) or scope `cachedIn` to
  the back-stack entry lifecycle.

## 11. MINOR — Category auto-detect rescans all categories on every keystroke

- `screens/AddTransaction.kt:160-168`
- `SCENARIO:` `remember(inputText, …) { detectCategoryFromKeywords(inputText, …) }`
  re-runs on every character typed; each category re-splits keywords
  (`parseKeywords`) and lowercases them on the main thread.
- `SCALE:` per keystroke × number of categories × keywords; small app default but
  grows linearly with categories after imports.
- `PRIORITY:` Minor.
- `FIX-IDEA:` precompute a lowercase keyword→category index once per categories
  list and scan a single flattened index per keystroke.

## 12. MINOR — Expanded note "other" bucket composes all its transactions non-lazily

- `screens/CategoryTransactionsScreen.kt:278-302`
- `SCENARIO:` expanding an `AccordionItem` renders `bucket.transactions.forEach { SwipeTransactionRow }`
  inside a Column; the "Другое" bucket collects every ungrouped/untracked note
  (`utils/NoteBuckets.kt:41-48,56-61`) and can hold the majority of a busy
  month's rows.
- `SCALE:` on expand, per bucket; hundreds of rows in the worst month.
- `PRIORITY:` Minor (user-triggered, one shot).
- `FIX-IDEA:` cap with a lazy list inside the expanded content or a "show N more".

---

## Verified OK (no finding)

- Search debounce is correctly keyed: `LaunchedEffect(searchQuery) { delay(300) }`
  (`SearchScreen.kt:66-69`) — cancels in-flight work per keystroke; no debounce issue.
- `allMonthsData`/`allYearsData` aggregation runs on `Dispatchers.Default` with
  `distinctUntilChanged`, `stateIn(WhileSubscribed(5000))` (`FinanceViewModel.kt:53-112`).
- Currency/date formatters are top-level singletons, not rebuilt per row
  (`FormatUtils.kt:10-13`, `DateUtils.kt:11-12`).
- Export CSV/JSON and import parse run inside `withContext(Dispatchers.IO)`
  (`BackupViewModel.kt:69-71,86-88,100-115`); no file IO on the main thread found.
- Goals/Categories lists are keyed LazyColumns (`GoalsScreen.kt:76`,
  `CategoriesScreen.kt:86`); no `Column { data.map {} }` for unbounded lists there.
- No `GlobalScope`; `safeLaunch` rethrows `CancellationException`.
- DonutChart slices are `remember(data)` (`Dashboard.kt:221-225`) — recomputed on
  data change only, not per frame.