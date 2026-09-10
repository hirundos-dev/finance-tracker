# Documentation Conformance Audit — t0-docs

Methodology: `AGENTS.md`, `docs/history.md`, `docs/backlog.md`, `docs/about.md` cross-examined against
actual code (static analysis only, no Gradle, no edits) at commit `078ea0d` (working tree = HEAD).
Code map used: `.superpowers/audit/discovery.md` (all claims re-verified against source; file:line refs below cite live code).

---

## Findings

### F1 — `BaseViewModel` with `Channel<UiEvent>` does not exist
- CODE: no `BaseViewModel` anywhere in `app/src` (glob `**/*BaseViewModel*` → 0 hits; `class BaseViewModel` → 0 matches). The event channel lives in a singleton `@Singleton class EventHelper` (`utils/EventHelper.kt:10-16`, `private val _events = Channel<UiEvent>(Channel.BUFFERED)`). ViewModels do not expose a channel; events are consumed by `AppSnackbarHost` via `eventHelper.events.collectLatest` inside `ui/components/Snackbar.kt:36-46`, not "in FinanceTrackerApp.kt via LaunchedEffect + collect" — `FinanceTrackerApp.kt` only instantiates `AppSnackbarHost(eventHelper = ...)` (FinanceTrackerApp.kt:81-84) and has a `LaunchedEffect` only for the privacy hint (FinanceTrackerApp.kt:41).
- DOC AGENTS.md:59: "UI events are sent through `sealed interface UiEvent` (backed by `Channel<UiEvent>` in `BaseViewModel`), collected in `FinanceTrackerApp.kt` via `LaunchedEffect + collect`." Same claim in docs/about.md:31 ("backed by Channel in BaseViewModel").
- SEVERITY: **Major** — AGENTS.md architecture section describes a class and an event path that do not exist (drifted to `EventHelper` singleton; already known, confirmed exactly).

### F2 — "No … DataStore" is false; the app uses DataStore
- CODE: `data/UserPreferencesRepository.kt:16-51` uses `DataStore<Preferences>` for `theme_mode`, `privacy_hide_enabled`, `privacy_hint_never`; `di/AppModule.kt:94-96` provides it (`PreferenceDataStoreFactory.create`, file `user_settings`).
- DOC AGENTS.md:65: "**No network layer** — fully offline app. No Retrofit, OkHttp, or DataStore."
- SEVERITY: **Major** — AGENTS.md actively forbids a dependency that is core to the app (theme + privacy settings). (about.md:41 correctly lists DataStore, which is an internal AGENTS.md↔about.md inconsistency too.)

### F3 — "One ViewModel per screen" and "single StateFlow<UiState>" do not match the code
- CODE: 17 screens (`screens/` = 17 files) served by 6 ViewModels; e.g. `FinanceViewModel` is wired to Dashboard, History, Search, AddTransaction, EditTransaction, CategoryTransactions, GoalTransactions (NavGraph.kt:56-272); `CategoriesViewModel` to 3 screens. `FinanceViewModel` exposes two StateFlows (`allMonthsData` FinanceViewModel.kt:53, `allYearsData` FinanceViewModel.kt:83), `BackupViewModel` exposes 4 (totals + 3 busy flags). No `UiState` data class exists in `viewmodels/` (grep `UiState` → 0 hits). The app knowingly deviates (backlog 2.1 = wontfix), but AGENTS.md and about.md were never corrected.
- DOC AGENTS.md:47 & 57-58: "viewmodels/ — ViewModels (одна на экран)"; "ViewModel exposes a single `StateFlow<UiState>` per screen, collected via `collectAsStateWithLifecycle()`." about.md:22,30 same.
- SEVERITY: **Major** — developers following AGENTS.md as an architecture contract get the wrong model (multi-flow per-VM, shared VMs).

### F4 — `collectAsStateWithLifecycle()` is not universal
- CODE: two collection sites still use plain `collectAsState()`: `MainActivity.kt:40` (`themeViewModel.themeMode.collectAsState()`), `screens/ThemeScreen.kt:45`.
- DOC AGENTS.md:58: "...collected via `collectAsStateWithLifecycle()`" (presented as blanket rule).
- SEVERITY: **Minor** — small exceptions, worth a "mostly" qualifier or a fix.

### F5 — ui/components file count: 29 vs actual 35
- CODE: `ui/components/` contains exactly 35 files (no subdirectories).
- DOC AGENTS.md:49: "`ui/components/` — переиспользуемые компоненты (29 файлов)". (about.md:217 says "22 reusable components" — also wrong, see F9.)
- SEVERITY: **Minor** — stale number, cosmetic.

### F6 — AGENTS.md test counts are stale (90 tests / 9 suites; ~30 instrumented)
- CODE: `app/src/test` = 16 files, 136 `@Test`; `app/src/androidTest` = 6 files, 37 `@Test`. Current suites include UserPreferencesRepositoryTest, FaceDownDetectorTest, FaceDownToggleGateTest, ThemeModeTest, NoteBucketsTest, BackupViewModelTest, SettingsViewModelTest, ThemeViewModelTest beyond the listed ones.
- DOC AGENTS.md:97-98: "Unit tests: FormatUtils, DateUtils, CSVHelper, BackupManager, CategoriesViewModel, GoalsViewModel, DashboardMonthAggregator (90 тестов, 9 наборов)" + "Instrumented tests: TransactionDao, CategoryDao, GoalDao (~30 tests)."
- SEVERITY: **Minor** — stale numbers; test counts grow each session.

### F7 — docs/about.md navigation section is badly outdated (routes, counts, VM wiring)
- CODE: `navigation/Screen.kt` defines 17 route objects (12 static + 5 parameterized: EditGoal, EditTransaction, EditCategory, GoalTransactions, CategoryTransactions). Overview route = `"overview"` (Screen.kt:13). `CategoryTransactions` route = `category_transactions/{name}/{year}/{month}` (Screen.kt:56-58). `SettingsScreen` receives `settingsViewModel` (NavGraph.kt:112-115); `BackupScreen` receives `backupViewModel` (NavGraph.kt:125-128). There are 17 screens incl. BackupScreen, AboutScreen, ThemeScreen, GoalTransactionsScreen.
- DOC about.md:52-68: "8 routes in sealed class Screen, 13 screens total"; table rows claim DashboardScreen route `dashboard` (none exists), `category_transactions/{categoryId}` (wrong args), `SettingsScreen | BackupViewModel` (wrong VM); Backup/About/Theme/GoalTransactions screens missing entirely.
- SEVERITY: **Major** — about.md is billed as "полный справочник проекта" (AGENTS.md:54); route table + screen inventory mislead navigation work.

### F8 — docs/about.md font claim (NunitoSans) is false
- CODE: `ui/theme/Type.kt:10-12` uses `OnestFont = FontFamily(Font(R.font.onest))`; `res/font/` contains only `onest.ttf`. Type scale uses `display`, `h1..h5`, `label1/label1_strong`, `caption` — not a NunitoSans "Title/Body/Subtitle/Caption" family.
- DOC about.md:145: "Font: NunitoSans (regular, semibold, bold)".
- SEVERITY: **Major** — design-system reference states a font that isn't in the project at all.

### F9 — docs/about.md UI components inventory (22 in tree; "Filter chips" list)
- CODE: `ui/components/` contains 35 files. `Chip.kt` does still define `ChipItem` (Chip.kt:92), `ChipFlow` (Chip.kt:152), `ChipBar` (Chip.kt:176) — that part is fine — but inventory is missing AccordionItem, DonutChart, FaceDownSensor, MaskedAmountText, PrivacyHintDialog, ShimmerEffect, SwipeTransactionRow, etc.
- DOC about.md:217: "ui/components  # 22 reusable components".
- SEVERITY: **Minor** — stale count / incomplete catalog.

### F10 — docs/about.md "Known Issues: Deferred — rememberSaveable for form state (rotation)"
- CODE: form state across screens uses `rememberSaveable` (Forms: AddCategory/AddGoal/AddTransaction/Edit*/SearchQuery/History filters; discovery §3.6; Dashboard.kt:96,139; CategoryTransactionsScreen.kt:266). Backlog 5.1 marks it done.
- DOC about.md:206: "| Deferred | rememberSaveable for form state (rotation) |".
- SEVERITY: **Minor** — describes a closed issue as open; rotation state is actually preserved.

### F11 — docs/about.md test counts (~52 unit / ~30 instrumented)
- CODE: 136 unit `@Test` (16 files), 37 instrumented (6 files).
- DOC about.md:186-188: "Unit ~52", "Instrumented ~30".
- SEVERITY: **Minor** — stale numbers.

### F12 — Backlog 9.3 (Search autofocus) still marked "idea", feature is implemented
- CODE: `screens/SearchScreen.kt:59-63,89` (`FocusRequester` + `LaunchedEffect` + `requestFocus`, `focusRequester` passed to `NavBarSearch`); `ui/components/NavBarSearch.kt` has `focusRequester` param and IME `Done`. Implemented 2026-09-08 (history.md).
- DOC backlog.md:367-371: "### 9.3 Search: автофокус + клавиатура … **Status:** idea (потенциально quick-fix)".
- SEVERITY: **Minor** — backlog hygiene; think item is stale relative to shipped feature.

### F13 — Backlog 10.2 fix description no longer matches code (superseded)
- CODE: `CategoryTransactionsScreen.kt:266` uses a single `var expanded by rememberSaveable { mutableStateOf(false) }` per card (v7 per-card design). No `listSaver<SnapshotStateList…>` remains.
- DOC backlog.md:511-517: "**Fix:** `listSaver<SnapshotStateList<String>, String>` (`save { it.toList() }`, `restore { it.toMutableStateList() }`) в `CategoryTransactionsScreen.kt`".
- SEVERITY: **Info** — item is genuinely resolved (no crash); the described fix is an intermediate iteration replaced by the per-card `expanded` Boolean.

### F14 — Extension-file example `CurrencyExtensions.kt` does not exist
- CODE: no `*Extensions.kt` files in the project. (The convention is followed: `Modifier.shimmer()` extension lives in its own `ui/components/ShimmerEffect.kt:17`.)
- DOC AGENTS.md:74: "Extensions go in dedicated files (e.g. `CurrencyExtensions.kt`)."
- SEVERITY: **Info** — "e.g." is illustrative; filename is fictional.

### F15 — "SemanticColors — 70+ tokens" count is 65
- CODE: `ui/theme/Theme.kt` — 65 `val …: Color` members in the `SemanticColors` data class (`Select-String "val .*: Color"` → 65).
- DOC about.md:139: "SemanticColors — 70+ semantic color tokens".
- SEVERITY: **Info** — borderline count; harmless rounding.

---

## Verified claims (conformed)

- AGENTS.md package/directory layout (`data/`, `di/`, `navigation/`, `viewmodels/`, `screens/`, `ui/tokens/`, `ui/theme/`, `utils/`, `res/`, `docs/`) — all exist with described roles; `ui/tokens/Spacing.kt` holds Spacing + Radius tokens.
- AGENTS.md Repository pattern — `TransactionRepository/Impl`, `CategoryRepository/Impl`, `GoalRepository/Impl` all present (data/).
- AGENTS.md Room as single source of truth; DAOs return `Flow<List<Entity>>` or `suspend` (verified transaction/category/goal DAOs).
- AGENTS.md "Business logic lives in ViewModels directly (no use cases layer)" — no `usecases` package exists.
- AGENTS.md FTS4 via `TransactionFts` with `unicode61` + sync triggers in MIGRATION_6_7 (FinanceDatabase.kt:90-117).
- AGENTS.md "Migrations: bump version + provide Migration object (with test)" — DB version 10, 9 migrations 1→10; MigrationTest exists (3 tests).
- AGENTS.md Hilt conventions (@HiltViewModel, @Inject, @Module @InstallIn, KSP not kapt) — confirmed (app/build.gradle.kts:85 KSP).
- AGENTS.md Banned: `GlobalScope` absent (grep → 0); UI state not stored in DB.
- AGENTS.md "All user-visible strings in strings.xml, no hardcoding" — no Cyrillic literals in any screen file; all render via `stringResource(R.string.*)`.
- AGENTS.md "Date/time via java.time.* or wrappers in DateUtils" — DateUtils.kt uses `java.time` (`LocalDate`, `DateTimeFormatter`, `Instant`).
- AGENTS.md "sealed interface for events" — `sealed interface UiEvent` exists (`utils/UiEvent.kt:3-5`), with `SnackbarType {SUCCESS, ERROR, INFO, WARNING}`.
- AGENTS.md build commands (`./gradlew assembleDebug`, `./gradlew testDebugUnitTest`) — valid Gradle tasks for the project.
- AGENTS.md DataStore-free claim is the only false negative inside the data-layer section; "No Retrofit/OkHttp, fully offline" — confirmed (no network deps in libs.versions.toml).
- docs/history.md 2026-09-09 entries: AccordionItem + per-bucket LeaderboardCards with `LazyColumn` + `spacedBy(12.dp)` + `key = other/label` (CategoryTransactionsScreen.kt:224-246,255); single `expanded` rememberSaveable (line 266); `swipeState` hoisted to screen level (line 129); `SwipeTransactionRow` `showIcon/horizontalPadding` (SwipeTransactionRow.kt:32-33); Dashboard `autoScrolled` rememberSaveable (Dashboard.kt:139).
- docs/history.md 2026-09-08 entries: backlogs — face-down privacy (`MaskedAmountText`, `FaceDownToggleGate` in SettingsViewModel, `PrivacyHintDialog` in FinanceTrackerApp), DonutChart extraction (ui/components), NoteBuckets aggregator (utils), theme cards in three columns (ThemeScreen.kt:58-86).
- docs/backlog.md done items verified in code: 1.1 `allowBackup="false"` (AndroidManifest.xml:22); 1.2 no `e.message` in snackbars (only logged, BackupViewModel.kt:112); 1.3 `readNBytes(maxSize + 1)` with 10 MB guard (BackupViewModel.kt:130-132); 1.4 READ_MEDIA_* removed via `tools:node="remove"`; 1.5 no `requestLegacyExternalStorage`; 3.2 MonthYear.kt/CategoryTotal.kt deleted; 3.6 proguard has no `-keep class kotlinx.coroutines.**`; 5.1 `rememberSaveable` across forms; 6.5 `inspectorInfo` in ShimmerEffect.kt:18; 8.1 DataStore theme storage; 8.2 `availableColorLongs` gone; 8.3 shadows return `Modifier` in dark theme (ShadowSystem + `isDarkTheme()`); 8.4 `MaterialTheme` wrapper (ThemeLogic.kt:26) and `isAppearanceLightStatusBars = !darkTheme` (MainActivity.kt:45).
- docs/backlog.md open item 10.1 (infinite LoadingBlock on empty period via `snapshotFlow{transactions}.drop(1)`) — bug still present in code exactly as described (CategoryTransactionsScreen.kt:107-114). Accurate.
- docs/backlog.md 9.20 closed — `DonutCard` gone (grep → 0 hits), Dashboard guards `income>0 || expense>0` before rendering DonutChart.
- docs/about.md Database section — version 10, 9 migrations v1→v10, all migration descriptions match FinanceDatabase.kt (categories→indexes→keywords→empty→icon/color→FTS4→seed→dedup unique index→goals).
- docs/about.md Critical conventions — "No Radius.xs" (Spacing.kt Radius: sm/md/lg/btn/xl/full); `textSoft`/`textMuted` exist (Theme.kt:78-79); `ChipItem`/`ChipFlow`/`ChipBar` exist (Chip.kt:92,152,176); bottom nav = Overview/History/Goals/Settings + "+" FAB (FinanceTrackerApp.kt:47-53).
- docs/about.md Stack table — Kotlin 2.0.20, Compose BOM 2024.11, Room 2.6.1, Hilt 2.52, AGP 8.13.2, compileSdk/targetSdk 36, minSdk 26 — all match libs.versions.toml + app/build.gradle.kts.