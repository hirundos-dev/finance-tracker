# Audit T1 — Dead Code / Cleanliness Findings

Read-only audit of `app/src/main`, `app/src/test`, `app/src/androidTest`. No code changed, no Gradle run.
Scope: unused declarations, dead data paths, unreferenced resources, candidates.

Summary: **1 Important, 9 Minor** findings. 0 Critical.

---

## 1. IMPORTANT — Dead vertical slice: arbitrary-date-period category/sum queries

A whole "category totals / income / expense for an arbitrary date range" feature was removed, but the ViewModel API, repository layer, and two Room DAO queries survive unreachable.

Evidence
- `app/src/main/java/.../viewmodels/FinanceViewModel.kt:125` `getCategoryTotalsForPeriod(...)` — zero call sites repo-wide (grep `getCategoryTotalsForPeriod`).
- `app/src/main/java/.../viewmodels/FinanceViewModel.kt:140,143` `getPeriodIncome`, `getPeriodExpense` — zero call sites grep `.getPeriodIncome(` / `.getPeriodExpense(`.
- Their only downstream: `data/TransactionRepository.kt:18` + `data/TransactionRepositoryImpl.kt:89` (`getCategoryTotalsWithCountForPeriod`) and `data/TransactionRepository.kt:19` + `data/TransactionRepositoryImpl.kt:93` (`getSumByTypeAndPeriod`), with DAO queries at `data/TransactionDao.kt:94,106`.
- `src/androidTest/.../TransactionDaoTest.kt:107` keeps `getSumByTypeAndPeriod` "alive" via a DAO test; `getCategoryTotalsWithCountForPeriod` has NO test and NO production caller.
- Live path is the different `getMonthCategoryTotals` (`FinanceViewModel.kt:55`) and `getMonthTotals` (`FinanceViewModel.kt:54`); the live category breakdown uses `DashboardMonthAggregator` + `CategoryTotalWithCount` DTO built in-memory.

TYPE: dead-branch (removed-feature leftovers: 4 ViewModel funcs + 2 repository methods + 2 DAO @Query).
SEVERITY: **Important** — unused SQL keeps pointless query plan surface; the dead DAO method has no test coverage so it looks maintained when it isn't.

Suggested action: delete ViewModel wrappers + repo interface/impl methods + 2 DAO queries (and the orphaned DAO test for `getSumByTypeAndPeriod` if the query goes). Keep `getPeriodSummary`/`getMonthTotals`/`getMonthCategoryTotals`.

---

## 2. MINOR — `formatCount` + `DEFAULT_UNIT` dead (test-reference only)

- `utils/FormatUtils.kt:118` `formatCount(...)` — callers: only `FormatUtilsTest.kt` (3 tests, lines 114–125). No production call site.
- `utils/FormatUtils.kt:6` `const val DEFAULT_UNIT = "опер."` — referenced only as the default arg of dead `formatCount`.

TYPE: unused-declaration. SEVERITY: Minor. Note: used by unit tests, so delete only together with its tests.

---

## 3. MINOR — `formatNumber` / `formatPercent` have zero production callers

- `utils/FormatUtils.kt:71` `formatNumber`, `:88` `formatPercent` — no call sites in `app/src/main`; only self-KDoc examples (lines 68–69, 85–86) and `FormatUtilsTest.kt` (7 tests) reference them. Dashboard renders percentages via a different local path (e.g. `item.percentage`).

TYPE: unused-declaration. SEVERITY: Minor. Same handicap as #2 — covered by tests (FormatUtilsTest.kt:44–75); remove tests together.

---

## 4. MINOR — Custom `Icon` composable never used

- `ui/components/Icon.kt:18` defines a wrapper `Icon(imageVector, modifier, size, tint, contentDescription)` that shadows `material3.Icon`.
- No file imports `com.example.financetrackercompose.ui.components.Icon` (grep = 0 matches). All 30+ `Icon(` call sites across `ui/components` + `screens` resolve to `androidx.compose.material3.Icon` via named imports (11 files) or `material3.*` star imports (e.g. `CustomNavigationBar.kt`, `UniversalCell.kt`, `Snackbar.kt`).
- Proof it cannot be in use: `UniversalCell.kt:171` calls `Icon(Icons.Default.Delete, null)` — positional `null` would not type-check against the wrapper's `modifier: Modifier` 2nd param.
- Even the file's own `@Preview` (Icon.kt:37) uses the material3 import, not the wrapper.

TYPE: unused-declaration (dead wrapper API + a whole dedicated file). SEVERITY: Minor.

---

## 5. MINOR — `Informer` + `InformerType` used only in their own previews

- `ui/components/Informer.kt:38` `fun Informer(...)` and the `InformerType` enum — grep `Informer\(` finds only Informer.kt itself: the 4 call sites (lines 89, 97, 105, 113) are all inside `@Preview` functions.
- Zero production call sites; nothing else types a value as `InformerType`.

TYPE: unused-declaration (component + enum + previews). SEVERITY: Minor. Note: fully self-contained file — safe to delete the file (with its previews).

---

## 6. MINOR — 8 unused string resources

Keys defined in `res/values/strings.xml`, zero `R.string.` references anywhere in code:

| Line | Key |
|---|---|
| 100 | `settings_export_progress` |
| 102 | `settings_import_progress` |
| 118 | `settings_import_all_duplicates` |
| 126 | `error_unknown` |
| 132 | `expenses_label` |
| 136 | `transactions_count` |
| 152 | `category_total` |
| 162 | `goals_placeholder` |

Excluded as live: `app_name` (AndroidManifest.xml:24,33) and the `transactions_count_percent` **plurals** (Dashboard.kt:323). Evidence: grep of each key found only the strings.xml definition; `R.string.\w+` extraction covers 137 of 147 keys.

TYPE: unused-resource. SEVERITY: Minor.
Side observation: `settings_import_all_duplicates` and `transactions_count` read like wiring that never happened (import flow reports counts via `settings_import_*` success strings instead); worth checking `BackupManager` before deleting — they may be missing-feature markers, not just clutter.

---

## 7. MINOR — 8 unused colors (Android template leftovers)

`res/values/colors.xml:3-9` — `purple_200`, `purple_500`, `purple_700`, `teal_200`, `teal_700`, `black`, `white`. Zero references: grep for `@color/` and `R.color.` in all .kt/.xml = no matches outside colors.xml itself. The Compose theme uses Kotlin `Color` primitives; the XML style (`themes.xml:3`) references no colors.

TYPE: unused-resource. SEVERITY: Minor. Safe to delete entire file — first verify no `values-night` variant or `@color/` usage in aapt-merged manifests (checked `app/src/main` only).

---

## 8. MINOR — 2 unreferenced template XML files

- `app/src/main/res/xml/backup_rules.xml`
- `app/src/main/res/xml/data_extraction_rules.xml`

AndroidManifest.xml declares `android:allowBackup="false"` and NEITHER `android:fullBackupContent` NOR `android:dataExtractionRules`; no `R.xml.*` or `res/xml` references in code. These are default project-template leftovers.

TYPE: unused-resource. SEVERITY: Minor. Note: if backup rules were ever intended, they are dead until wired to manifest attributes.

---

## 9. MINOR — `java.util.logging.Logger` on Android (candidate, lower confidence)

`java.util.logging` (JUL) is used for all production logging, which on Android is not routed to Logcat by default — these are effectively silent by default:

- `data/RepositoryFlow.kt:7-8,17` (`catchDbErrors` root-cause logger), `data/GoalRepositoryImpl.kt:8,14`, `data/TransactionRepositoryImpl.kt:12,17`, `data/CategoryRepositoryImpl.kt:8,14`
- `utils/BackupManager.kt:20,24`, `utils/CSVHelper.kt:18,28`
- `viewmodels/BackupViewModel.kt:27,43`, `screens/BackupScreen.kt:54-56`

TYPE: dev-artifact / ceremonial (candidate — not verified at runtime). SEVERITY: Minor.
Confidence caveat: JUL **can** forward to Logcat if a custom handler is installed (not found in this repo); otherwise DB-error diagnostics silently vanish on device. Suggest `android.util.Log` or a proper logger — but this is a design decision, not a pure deletion.

---

## Verified LIVE (checklist items ruled out — do NOT delete)

These were strong candidates and came back used:

- DateUtils: `getMonthNameGenitive`, `getShortMonthName` — used internally by DateUtils.format* (lines 37,41,43,104-119,172); `formatPeriodShort` — used by History.kt.
- FormatUtils: `formatAmountEdit`, `parseAmountEdit` — used by 3 screens; `formatMoney` everywhere.
- `aggregateNoteBuckets` (NoteBuckets.kt) — CategoryTransactionsScreen.kt:131.
- `catchDbErrors` + RepositoryFlow — used by all 3 repositories.
- `Theme.FinanceTrackerCompose` — AndroidManifest.xml:27,35. `app_name` — manifest:24,33.
- Drawables: `empty_state.png` (7 call sites), `ic_theme_*_preview` (ThemeScreen.kt:69,76,83), `ic_launcher_background`/`ic_launcher_foreground` (mipmap anydpi). Font `onest.ttf` — Type.kt:11.
- Components: Button/ButtonSize/ButtonVariant, Bar/BarBackground/BarOrientation, BackIcon, EmptyState, AppImage/AppImageSize — all referenced by real screens.
- getPeriodSummary (History.kt:103), getMonthTotals/getMonthCategoryTotals (FinanceViewModel.kt:54-55), getAverageMonthlyAmount/getCategorySumByTypeAndPeriod (CategoryTransactionsScreen.kt:137,153).

## Remaining risks / not covered

- AAPT-manifest merge / resource shrinker could still reference deleted colors or XML rules from `values-night`, `app/build`, or library manifests — only `app/src/main` was searched. Verify via `./gradlew lint` before deleting resources.
- No bytecode-level check (no Gradle run per task); deadness established by static reference analysis only.
- Kotlin resolution precedence (import vs. same-package) for the custom `Icon` was reasoned + proven by the non-compiling `null` positional call, but a full build is the final word.