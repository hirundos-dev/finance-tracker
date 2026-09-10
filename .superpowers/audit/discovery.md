# Finance Tracker Compose — Discovery Map

Code-only map of `C:\Users\User\Desktop\FinanceTrackerCompose` (generated from code and
Gradle/manifest config only; documentation was not read — items that could not be confirmed
from code are tagged `doc-check needed`). Line references cite `file:line` in the current
workspace.

## 1. Build & Config

### Root Gradle
- `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` exist at repo root (plain Gradle project, single `:app` module).
- `gradle/libs.versions.toml` (90 lines) defines versions + libraries + plugins; key versions:
  - AGP `8.13.2`, Kotlin `2.0.20`, KSP `2.0.20-1.0.25`, Hilt `2.52`, Room `2.6.1`, coroutines `1.9.0`, Compose BOM `2024.11.00`, Navigation Compose `2.9.7`, lifecycle `2.8.7`, activity-compose `1.10.1`, core-ktx `1.15.0`, Paging `3.3.2`, hilt-navigation-compose `1.2.0`, material-icons-extended `1.7.8`, DataStore `1.1.7` (libs.versions.toml:1-24).
- Test libs: JUnit `4.13.2`, kotest-assertions-core `5.9.1`, Turbine `1.2.0`, Mockk `1.13.13`, coroutines-test, org.json `20231013`, room-testing `2.6.1`, espresso `3.6.1`, androidx-test-ext-junit `1.2.1`.

### app/build.gradle.kts (107 lines)
- Plugins: android-application, kotlin-android, kotlin-compose, ksp, hilt-android (app/build.gradle.kts:1-7).
- `namespace = "com.example.financetrackercompose"`; `compileSdk = 36`; `applicationId` same; `minSdk = 26`; `targetSdk = 36`; `versionCode = 1`; `versionName = "1.0"` (app/build.gradle.kts:10-18).
- Test runner: `androidx.test.runner.AndroidJUnitRunner` (app/build.gradle.kts:20).
- Release: `isMinifyEnabled = true` + proguard-android-optimize + `proguard-rules.pro` (app/build.gradle.kts:23-31).
- JVM target 11; `buildFeatures { compose = true }`; `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` (app/build.gradle.kts:33-52).
- Dependencies: compose BOM, material3, material-icons-extended, navigation-compose, lifecycle-viewmodel/runtime-compose, activity-compose, core-ktx, Room (runtime/ktx/compiler/paging), coroutines-android, Paging (runtime/compose), Hilt + hilt-compiler + hilt-navigation-compose, DataStore-preferences, testing stack (app/build.gradle.kts:54-106).
- Hilt codegen via KSP (not kapt) (app/build.gradle.kts:85).

### Room schemas
- `app/schemas/` exists with `10.json` (schema for DB version 10).

### AndroidManifest.xml (44 lines)
- Permissions: `READ_EXTERNAL_STORAGE` maxSdk 32, `WRITE_EXTERNAL_STORAGE` maxSdk 29; removed `READ_MEDIA_IMAGES/VIDEO/AUDIO` via `tools:node="remove"` (AndroidManifest.xml:5-18).
- `application` name `.FinanceTrackerApplication`, `allowBackup="false"`, theme `Theme.FinanceTrackerCompose`, `supportsRtl="true"`, `tools:targetApi="31"` (AndroidManifest.xml:20-28).
- Single activity `.MainActivity`, exported, `windowSoftInputMode="adjustResize"`, launcher MAIN/LAUNCHER (AndroidManifest.xml:30-40).

### Resources
- `res/values/strings.xml` (UI strings — Russian), `res/values/themes.xml`, `res/values/colors.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`, `res/font/onest.ttf` (in-app font), drawable/mipmap launcher + empty-state image + theme previews.

## 2. Package Map

Root package `com.example.financetrackercompose` — 4 files:
- `MainActivity.kt` (77) — `@AndroidEntryPoint`; reads `ThemeViewModel.themeMode` via `collectAsState`, sets status-bar icon color per dark theme, wraps `FinanceTrackerApp` in `FinanceTrackerTheme`; lifecycle observer maps `ON_STOP`/`ON_START` → `settingsViewModel.onAppBackgrounded()/onAppForegrounded()` (MainActivity.kt:43-65).
- `FinanceTrackerApplication.kt` (7) — `@HiltAndroidApp`.
- `FinanceTrackerApp.kt` (101) — `Scaffold` + `rememberNavController`, bottom `MainNavigationBar` shown only on main routes (Overview/History/Goals/Settings/AddTransaction), `AppSnackbarHost(eventHelper)`, `PrivacyHintDialog` shown once when privacy gets hidden (FinanceTrackerApp.kt:37-100).
- `ComponentPreview.kt` (127) — `@Preview` composables for `CustomNavigationBar`, `Avatar`, `FilterChip`.

### data/ (24 files)
| File | Content |
|---|---|
| `Transaction.kt` (33) | `@Entity(tableName="transactions")`, indices on date/type/category + unique `(date,amount,category,note)`; `TransactionType { INCOME, EXPENSE }` (Transaction.kt:8-33) |
| `Category.kt` (18) | `@Entity(tableName="categories")`: name, keywords, type, isDefault, iconName, colorIndex, id autoincrement |
| `Goal.kt` (17) | `@Entity(tableName="goals")`: name, keyword, targetAmount, iconName, colorIndex |
| `TransactionFts.kt` (11) | `@Fts4(contentEntity=Transaction::class, tokenizer="unicode61")`, table `transactions_fts`; columns category+note |
| `FinanceDatabase.kt` (169) | `@Database(version=10)`; DAOs transaction/category/goal; `DEFAULT_INCOME_CATEGORY = "Доход"`; migrations `MIGRATION_1_2`…`MIGRATION_9_10`; `seedDefaultCategory` `RoomDatabase.Callback` inserts the default income category |
| `Converters.kt` (22) | `TransactionType` ↔ String; fallback to `EXPENSE` on unknown name |
| `TransactionDao.kt` (181) | see Data Flow §3 |
| `CategoryDao.kt` (31) | insert/update/delete/`getByType` (Flow, ORDER BY name)/`getAll`/`getCategoryById`/`deleteAll`/`getAllOnce` |
| `GoalDao.kt` (48) | getAllGoals Flow, getGoalById, insertGoal (REPLACE), updateGoal (param query), deleteGoalById, getAllGoalsOnce, deleteAll, `getAllGoalsProgress` join `LOWER(t.note) = g.keyword` → `GoalProgress(id, progress)` (income subtracted) |
| `TransactionRepository.kt` (34) | interface; `val onError: SharedFlow<Unit>`; ~24 methods (flow + suspend) incl. paging and FTS search |
| `TransactionRepositoryImpl.kt` (203) | `@...` plain class; `_onError = MutableSharedFlow(extraBufferCapacity=64)`; read paths wrapped in `catchDbErrors` (RepositoryFlow.kt); writes log+rethrow; paging `Pager(PagingConfig(pageSize=30, prefetchDistance=10, enablePlaceholders=false))` (TransactionRepositoryImpl.kt:43-60) |
| `CategoryRepository.kt` (16) | interface (`getExpenseCategories`, `getIncomeCategories`, CRUD, `getAllOnce`, `clearAll`) |
| `CategoryRepositoryImpl.kt` (73) | same error pattern; `getExpenseCategories`/`getIncomeCategories` via `getByType` |
| `GoalRepository.kt` (16) | interface (CRUD + `getAllGoalsProgress`) |
| `GoalRepositoryImpl.kt` (79) | same error pattern; `updateGoal` maps entity → param query |
| `RepositoryFlow.kt` (20) | `internal fun <T> Flow<T>.catchDbErrors(logger, tag, default, onError)` — rethrows `CancellationException`, else logs warning + `tryEmit` + emits default |
| `CategoryIcons.kt` (101) | `IconOption(name,icon)`; `availableIcons` (45 entries from material-icons-extended); `availableIconsByName`; `availableColors` (22 palette colors); `getCategoryIcon(name)` keyword mapping (`продукты`→Restaurant etc., else `Circle`) |
| `CategoryExpense.kt` (12) | `data class CategoryExpense(name, amount, color: Long, iconName, count)` |
| `CategoryTotalWithCount.kt` (10) | `(category, totalAmount, count)` |
| `MonthCategoryDto.kt` (13) | `(year, month, type, category, totalAmount, count)` |
| `MonthTotalDto.kt` (11) | `(year, month, type, total)` |
| `PeriodSummaryDto.kt` (6) | `(income, expense)` |
| `UserPreferencesRepository.kt` (55) | DataStore prefs `theme_mode` (String), `privacy_hide_enabled` (Bool), `privacy_hint_never` (Bool); `themeMode` maps stored name → `ThemeMode` else `SYSTEM`; three flows + three setters |

### di/
- `AppModule.kt` (99) — `@Module @InstallIn(SingletonComponent::class)`; provides `FinanceDatabase` ("finance_database", `seedDefaultCategory` callback, all 9 migrations), the 3 DAOs, 3 repository impls (all `@Singleton`), `DataStore<Preferences>` via `PreferenceDataStoreFactory.create(preferencesDataStoreFile("user_settings"))` (AppModule.kt:40-98).

### navigation/
- `Screen.kt` (61) — `sealed class Screen(route, title, icon)`; static routes: Overview "overview"/"Обзор"/Home, History "history"/"История"/List, AddTransaction "add_transaction", Search "search"/"Поиск"/Search, Categories "categories"/"Категории"/Category, Goals "goals"/"Финансы"/AccountBalance, Settings "settings"/"Настройки"/Settings, AddCategory, AddGoal, Backup, About, Theme; parameterized: `EditGoal(id)` `edit_goal/{id}`, `EditTransaction(id)` `edit_transaction/{id}`, `EditCategory(id)` `edit_category/{id}`, `GoalTransactions(goalId)` `goal_transactions/{goalId}`, `CategoryTransactions(name,year,month)` `category_transactions/{name}/{year}/{month}` (each with `routePattern` in companion) (Screen.kt:12-61).
- `NavGraph.kt` (274) — `FinanceTrackerNavGraph(navController, viewModel, categoriesViewModel, goalsViewModel, backupViewModel, settingsViewModel)`; `NavHost` start `Screen.Overview`; `hiltViewModel()` only for `ThemeViewModel` inside `Theme` route; other routes receive activity-level ViewModels passed in; slide+fade transitions (tween 300) on push-style routes (AddTransaction, Backup, About, Theme, CategoryTransactions, EditTransaction, EditCategory, AddCategory, AddGoal, EditGoal, GoalTransactions); arg parsing for `name/year/month` (String/Int), `id`/`goalId` (Long) (NavGraph.kt:25-273).

### viewmodels/ (8 files)
- `FinanceViewModel.kt` (182) — `@HiltViewModel(TransactionRepository, CategoryRepository, @ApplicationContext, EventHelper)`; `events: Flow<UiEvent> = eventHelper.events`; init collects `repository.onError` → ERROR snackbar; `allMonthsData: StateFlow<List<MonthSummary>?>` = combine(monthTotals, monthCategoryTotals) → `buildMonthSummaries`, `distinctUntilChanged().flowOn(Default).stateIn(WhileSubscribed(5000))`; `allYearsData` derives from months; `MonthSummary`/`YearSummary` `@Stable` data classes; methods: getTransactionById, getTransactionsByCategory[AndDate], getCategoryTotalsForPeriod, getPeriodSummary, getAverageMonthlyAmount, getCategorySumByTypeAndPeriod, getPeriodIncome/Expense, searchTransactions, getTransactionsForPeriodPaged (`cachedIn(viewModelScope)`), add/update/deleteTransaction (each via `safeLaunch` + success/info snackbar) (FinanceViewModel.kt:34-181).
- `CategoriesViewModel.kt` (103) — `expenseCategories`/`incomeCategories: StateFlow<List<Category>?>`, `stateIn(WhileSubscribed(5000), null)`; init collects `categoryRepository.onError` → snackbar; `addCategory` normalizes keywords; `updateCategory` also calls `transactionRepository.updateTransactionCategory(oldName, newName)`; `deleteCategory` blocks when `isDefault` (WARNING snackbar), else `clearTransactionCategory(name)` then delete; `normalizeKeywords` (split ,;\n → trim/lower → distinct → join ", ") (CategoriesViewModel.kt:38-102).
- `GoalsViewModel.kt` (102) — `GoalWithProgress(goal, currentAmount)` `@Stable`; `goalsWithProgress: StateFlow<List<GoalWithProgress>?>` = combine(getAllGoals, getAllGoalsProgress) → map progress by id, `distinctUntilChanged().stateIn(WhileSubscribed(5000), null)`; `getTransactionsForGoal(keyword)`; add/updateGoal normalize keyword to lowercase trimmed; deleteGoal (GoalsViewModel.kt:22-101).
- `BackupViewModel.kt` (257) — `enum ImportMode { RESTORE, IMPORT }`; StateFlows `totalTransactions`, `isExportingCSV`, `isExportingJSON`, `isImporting`; `exportCSV`→`CSVHelper.exportToCSV` on IO; `exportJSON`→`BackupManager.exportToJSON` on IO; `importFile(uri, mode)` reads via contentResolver (max 10 MB guard), `detectAndParse` picks CSV (header `#FINANCETRACKER BACKUP` or `sep=;`) vs JSON; `restoreAll` = clearAll + insert each (duplicates counted where insert throws); `importAll` = skip existing category/goal names, skip txs via `countByUnique`; success snackbar differs by mode (BackupViewModel.kt:30-256).
- `SettingsViewModel.kt` (107) — `privacyHideEnabled`/`privacyHintNever` from prefs (WhileSubscribed(5000)); private `_privacyHidden` MutableStateFlow; registers GRAVITY sensor via `FaceDownToggleGate` when enabled; `onAppBackgrounded` unregister, `onAppForegrounded` re-register; `setPrivacyHideEnabled`, `setPrivacyHintNever` (SettingsViewModel.kt:22-106).
- `ThemeViewModel.kt` (30) — `themeMode: StateFlow<ThemeMode>` + `setThemeMode`.
- `DashboardMonthAggregator.kt` (49) — `buildMonthSummaries(totals, categoryTotals): List<MonthSummary>` — pure function, groups by (year,month), sorts chronologically.
- `SafeLaunch.kt` (26) — `inline fun CoroutineScope.safeLaunch(eventHelper, errorMessage, onFinally, block)` — rethrows CancellationException, snackbar on other exceptions, always runs `onFinally`.

### utils/ (5 files)
- `UiEvent.kt` (9) — `sealed interface UiEvent { ShowSnackbar(message, type) }`; `enum SnackbarType { SUCCESS, ERROR, INFO, WARNING }`.
- `EventHelper.kt` (17) — `@Singleton`, `Channel<UiEvent>(BUFFERED)`, `events: Flow<UiEvent> = receiveAsFlow()`, `sendEvent` via `trySend`.
- `DateUtils.kt` (182) — frozen Russian month names (nominative + genitive via `de MMMM`), `getMonthName/Genitive/Short`, `formatPeriodShort`, `startOf*/endOf*` month/today/year, `formatPeriodLabel` (Сегодня/Вчера/date), `startOfMonth/endOfMonth/startOfYear/endOfYear`, `toHistoryDateLabel`, `formatDateTime Stud` (DateUtils.kt:10-181).
- `FormatUtils.kt` (129) — `DEFAULT_UNIT = "опер."`; ru-RU `NumberFormat`; `formatMoney(showSign, currency="₽")`, `formatNumber`, `formatPercent`, `formatAmountEdit`, `parseAmountEdit` (strips `\s`+NBSP, comma→dot), `formatCount` (thousand grouping) (FormatUtils.kt:6-129).
- `CSVHelper.kt` (320) + `BackupManager.kt` (205) + `NoteBuckets.kt` (64) — see Data Flow §3.

### navigation into UDF shell
- `FinanceTrackerNavGraph` receives 5 VMs; every route is a stateless screen composable wired to those VMs (NavGraph.kt:56-272).
- State hoisting per screen captured in §3.

### ui/components/ (39 files)
Listed by file → composable/API (signature location):
- `AccordionItem.kt:35` `AccordionItem(...)` (used in CategoryTransactionsScreen.kt:278 for note buckets)
- `ActionCard.kt:36` `ActionCard(...)`
- `AppImage.kt:18/25` `enum AppImageSize(SMALL80/MEDIUM120/LARGE160)`; `AppImage(...)`
- `Avatar.kt:34` `Avatar(...)`
- `Bar.kt:18` `Bar(...)` — horizontal bar chart row
- `BarCloud.kt:16` `BarCloud(...)` — `FlowRow` of bars
- `BottomSheet.kt:15` `UniversalBottomSheet(...)` — `ModalBottomSheet`
- `Button.kt:26/35/38` `enum ButtonSize(S40/M48/L56)`, `enum ButtonVariant(PRIMARY/SECONDARY)`, `Button(...)` (has `isLoading`, shimmer)
- `ButtonBar.kt:14/20/23` `enum BarBackground(TRANSPARENT/SEMI_TRANSPARENT/OPAQUE)`, `enum BarOrientation(VERTICAL/HORIZONTAL)`, `ButtonBar(...)`
- `Checkbox.kt:36` `Checkbox(...)`
- `Chip.kt:37` `Chip(...)`
- `CustomNavigationBar.kt:21` custom `TopAppBar` wrapper + icon lambdas `BackIcon/CloseIcon/SearchIcon/AddIcon/DeleteIcon/EditIcon/MenuIcon/CategoryIcon` (83-118)
- `DonutChart.kt:23` `DonutChart(...)` — Canvas
- `EmptyState.kt:26` `EmptyState(...)`
- `ErrorBlock.kt:33` `ErrorBlock(...)`
- `FaceDownSensor.kt:7/11` `nextHidden(z, currentlyHidden)` (thresholds HIDE -8f / SHOW -6f); `class FaceDownToggleGate` (`onGravity`, `reset`)
- `GoalProgressCell.kt:28` `GoalProgressCell(...)`
- `Icon.kt:18` `Icon(...)`
- `Informer.kt:35/38` `enum InformerType(INFO/SUCCESS/WARNING/ERROR)`; `Informer(...)`
- `LoadingBlock.kt:31` `LoadingBlock(...)`
- `MaskedAmountText.kt:17` `MaskedAmountText(...)`
- `ModalCard.kt:29` `ModalCard(...)`
- `NavBarSearch.kt:24` `NavBarSearch(...)` — search field in top bar
- `NavigationBarWithFab.kt:27` `MainNavigationBar(navController, onAddClick)` — `NavigationBar` 96.dp, 4 nav items + centered "+" action at index 1, `popUpTo(startDestination){saveState=true} + launchSingleTop + restoreState` (NavigationBarWithFab.kt:24-80)
- `PrivacyHintDialog.kt:15` `PrivacyHintDialog(...)`
- `ProgressBar.kt:25` `ProgressBar(...)`
- `PullToRefresh.kt:19` `PullToRefresh(...)` — pull-to-refresh wrapper
- `RadioButton.kt:33` `RadioButton(...)`
- `SegmentedControl.kt:42` `SegmentedControl(...)`
- `ShimmerEffect.kt:17` `Modifier.shimmer()` — composed shimmer modifier
- `Snackbar.kt:28` `AppSnackbarHost(eventHelper, ...)` — collects `eventHelper.events`, animated slide-in/out, per-type color+icon, `liveRegion = Polite`
- `SwipeButtonLayoutBase.kt:44/57/65` `@Stable class SwipeState` (single-active-key, activate/deactivate), `rememberSwipeState()`, `SwipeButtonLayoutBase(swipeKey, swipeState, onEdit, onDelete?, ...)` — horizontal drag reveal of Edit/Delete circular buttons
- `SwipeTransactionRow.kt:21` `SwipeTransactionRow(...)` — wraps `SwipeButtonLayoutBase` for transaction rows
- `Switch.kt:40` `Switch(...)` — custom
- `UniversalCell.kt:29/145` `UniversalCell(icon?, iconBackground, title, subtitle?, value, valueColor, valueContent?, tagText?, tagColor, onClick?, onDelete?, ...)` + `CellTag(...)` (UniversalCell.kt:29-45, 145)
- `NoteBuckets.kt` is in `utils/`, not components.

### ui/
- `CategoryVisuals.kt` (34) — `@Stable data class CategoryVisuals(iconMap, colorMap)`; `@Composable rememberCategoryVisuals(expenseCategories, incomeCategories)` (used in History.kt:100, SearchScreen.kt:80).
- `ui/tokens/Spacing.kt` (21) — `object Spacing { xs=4, sm=8, ms=12, md=16, lg=24, xl=32 }`; `object Radius { sm=8, md=12, lg=16, btn=20, xl=24, full=999 }`.

### ui/theme/
- `ThemeMode.kt` (13) — `enum ThemeMode { SYSTEM, LIGHT, DARK }` + `isDark(followSystem)`.
- `Theme.kt` (433) — `data class SemanticColors(...)` — brand/neutral/error/success/info/warning/extra/special(fightclub,snatch) × Default/Soft/Muted/OnDefault, outline, text, background (surface01-05, elevated01-05, none), state props, alpha tokens (Theme.kt:16-111); `ElevationTokens(none..xxlarge)` + `LightElevations` (Theme.kt:114-124); `ShadowSystem` small/medium/large — shadows disabled in dark theme (luminance check) (Theme.kt:131-170); `Modifier.elevationShadow(level)` (Theme.kt:172-184); `LightTheme`/`DarkTheme` SemanticColors instances; `LightColorScheme`/`DarkColorScheme` mapped from semantic colors.
- `ThemeLogic.kt` (53) — `LocalTheme`/`LocalElevations` `staticCompositionLocalOf`; `FinanceTrackerTheme(darkTheme)` wraps MaterialTheme + `Surface(backgroundSurface02)`; `object FinanceTheme { colors, elevations }` accessor.
- `Primitives.kt` (5+) — `object ColorPrimitives { Brand10..90, GrayBlack, Gray10..98, GrayWhite, Success/Error/Info/Warning/Extra 10..90 ` (top-level only; full body read limited).
- `Type.kt` (15+) — `OnestFont` from R.font.onest; `object FinanceTypography { display, h1..h5, label1, label1_strong, ... }`.

### screens/ (17 files)
Route map and key flow controls: see Data Flow §3 and signatures below.

| Screen file | Entry composable |
|---|---|
| `Dashboard.kt` (343) | `fun Dashboard(viewModel, categoriesViewModel, settingsViewModel, navController)` (Dashboard.kt:68) |
| `History.kt` (524) | `fun History(viewModel, navController, categoriesViewModel, settingsViewModel)` (History.kt:63) |
| `AddTransaction.kt` (328) | `fun AddTransaction(financeViewModel, categoriesViewModel, onSaved)` (AddTransaction.kt:132); math: `evaluateExpression` (57), `parseInputWithMath` (122), `detectCategoryFromKeywords` (314) |
| `EditTransactionScreen.kt` (262) | `fun EditTransactionScreen(transactionId, viewModel, categoriesViewModel, navController)` (EditTransactionScreen.kt:47) |
| `SearchScreen.kt` (201) | `fun SearchScreen(navController, viewModel, categoriesViewModel, settingsViewModel)` (SearchScreen.kt:47) |
| `CategoriesScreen.kt` (132) | `fun CategoriesScreen(navController, viewModel)` (CategoriesScreen.kt:41) |
| `AddCategoryScreen.kt` (155) | `fun AddCategoryScreen(categoriesViewModel, navController)` (AddCategoryScreen.kt:35) |
| `EditCategoryScreen.kt` (233) | `fun EditCategoryScreen(categoryId, categoriesViewModel, navController)` (EditCategoryScreen.kt:39) |
| `GoalsScreen.kt` (118) | `fun GoalsScreen(goalsViewModel, navController)` (GoalsScreen.kt:40) |
| `AddGoalScreen.kt` (168) | `fun AddGoalScreen(goalsViewModel, navController)` (AddGoalScreen.kt:36) |
| `EditGoalScreen.kt` (198) | `fun EditGoalScreen(goalId, goalsViewModel, navController)` (EditGoalScreen.kt:38) |
| `GoalTransactionsScreen.kt` (200) | `fun GoalTransactionsScreen(goalId, goalsViewModel, financeViewModel, navController, settingsViewModel)` (GoalTransactionsScreen.kt:49) |
| `CategoryTransactionsScreen.kt` (306) | `fun CategoryTransactionsScreen(categoryName, year, month, viewModel, categoriesViewModel, navController, settingsViewModel)` (CategoryTransactionsScreen.kt:67) |
| `SettingsScreen.kt` (149) | `fun SettingsScreen(navController, settingsViewModel)` (SettingsScreen.kt:40) |
| `BackupScreen.kt` (242) | `fun BackupScreen(navController, backupViewModel)` (BackupScreen.kt:62) |
| `AboutScreen.kt` (81) | `fun AboutScreen(navController)` (AboutScreen.kt:32) |
| `ThemeScreen.kt` (124) | `fun ThemeScreen(themeViewModel, navController)` (ThemeScreen.kt:41) |

## 3. Data Flow

### 3.1 Transaction add path
1. `MainNavigationBar` "+" → `navController.navigate(Screen.AddTransaction, launchSingleTop)` (FinanceTrackerApp.kt:62-66; NavigationBarWithFab.kt:54-77).
2. `AddTransaction` collects `expenseCategories`/`incomeCategories` from `CategoriesViewModel` (`collectAsStateWithLifecycle`), computes income-category name set and auto-detects category from keywords via `detectCategoryFromKeywords` after 500ms debounce unless user picked one (AddTransaction.kt:152-169).
3. On save: `parseInputWithMath(inputText)` → `(calculatedAmount, comment)`; falls back to `"amount rest"` split; builds `Transaction(id=0, amount, category=effectiveCategory, type=INCOME⇔category∈incomeCategoryNames else EXPENSE, date=System.currentTimeMillis(), note=comment)` (AddTransaction.kt:189-238).
4. `financeViewModel.addTransaction(transaction)` → `viewModelScope.safeLaunch(eventHelper, R.string.transaction_save_error)` → `repository.addTransaction` → `transactionDao.insert` (FinanceViewModel.kt:162-167; TransactionRepositoryImpl.kt:133-140; TransactionDao.kt:11-12). Success → SUCCESS snackbar `transaction_saved`.
5. Room FTS triggers keep `transactions_fts` in sync (INSERT/DELETE/UPDATE triggers in MIGRATION_6_7) (FinanceDatabase.kt:100-115).
6. Reactive read: `TransactionDao` flows → repository `catchDbErrors` → `FinanceViewModel.allMonthsData`/`allYearsData` (stateIn WhileSubscribed) → `Dashboard` collects; `History` uses `getTransactionsForPeriodPaged` → `collectAsLazyPagingItems()` (History.kt:89-96).

### 3.2 Backup / CSV path
- Export CSV: `BackupScreen` `exportPermissionLauncher`/`requestExport` → `backupViewModel.exportCSV()` (BackupScreen.kt:79-99; BackupViewModel.kt:63-78) → `CSVHelper.exportToCSV(context, categories, transactions, goals)` loads `getAllOnce()` for all three repos, `"backup_<millis>.csv"`, Q+ via `MediaStore` `Downloads/FinanceTracker`, pre-Q via `Environment.getExternalStoragePublicDirectory(DOWNLOADS)`; content = BOM + `sep=;` + `#FINANCETRACKER BACKUP v1` + `#CATEGORIES`/`#TRANSACTIONS`/`#GOALS` sections with header rows `name;type;keywords;iconName;colorIndex`, `date;type;category;amount;note`, `name;keyword;targetAmount;iconName;colorIndex`; semicolon/quote escaping; date format `dd.MM.yyyy HH:mm`; amount ru `%.2f` (CSVHelper.kt:29-39, 155-179, 216-320).
- Export JSON: `exportJSON()` → `BackupManager.exportToJSON` (BackupViewModel.kt:80-95) → `formatVersion=2`, keys categories/transactions/goals; transaction date written as epoch `date` + `dateFormatted` ISO local date (BackupManager.kt:62-107).
- Import: `importFile(uri, mode)` → read ≤10 MB with `readNBytes`, sniffs BOM/header → `CSVHelper.importFromCSV` or `BackupManager.importFromJSON`; then `RESTORE` = `clearAll` on all 3 repos then insert all; `IMPORT` = skip existing category/goal names, skip txs matching `countByUnique`, insert rest; result snackbar shows counts (+duplicates for IMPORT) (BackupViewModel.kt:97-141, 143-247).
- JSON parse accepts v1..v2; per-item try/catch skips malformed rows; date prefers `dateFormatted`, else epoch (BackupManager.kt:109-170).

### 3.3 FTS search path
1. `SearchScreen` collects `privacy*`, debounces query, `viewModel.searchTransactions(debouncedQuery)` (SearchScreen.kt:57,71-72).
2. `FinanceViewModel.searchTransactions` → `TransactionRepositoryImpl.searchTransactions` (TransactionRepositoryImpl.kt:62-76): blank→`flowOf(emptyList())`; numeric→`searchByAmount(amount)` (exact amount match); else strips FTS specials `["'*^(){}!~\]`, splits on whitespace, joins with `*` prefix-query suffix → `searchTransactions(ftsQuery)` → `TransactionDao.searchTransactions` uses `transactions_fts MATCH` on `rowid IN (...)`, ordered by `date DESC` (TransactionDao.kt:72-83).
3. FTS table is FTS4 with `unicode61` tokenizer + sync triggers (Migration 6→7) (FinanceDatabase.kt:90-117; TransactionFts.kt:6-10).

### 3.4 Goal progress path
- `GoalsViewModel.goalsWithProgress` = combine(`getAllGoals`, `getAllGoalsProgress(INCOME, EXPENSE)`) → `GoalWithProgress` (GoalsViewModel.kt:46-60). Progress computed in SQL: `LEFT JOIN transactions t ON LOWER(t.note) = g.keyword`, sum EXPENSE − INCOME per goal (GoalDao.kt:39-47).

### 3.5 Privacy-mask path
- `SettingsScreen` toggle → `settingsViewModel.setPrivacyHideEnabled` → DataStore (SettingsViewModel.kt:96-100). Sensor: `FaceDownToggleGate` rising-edge + hysteresis toggles `_privacyHidden` (SettingsViewModel.kt:61-75; FaceDownSensor.kt:7-28). Consumers: Dashboard (masked flag at Dashboard.kt:81-82), History, SearchScreen, CategoryTransactionsScreen, GoalTransactionsScreen, SettingsScreen (each `privacyHideEnabled`+`privacyHidden` via `collectAsStateWithLifecycle`); `PrivacyHintDialog` shown once per session when first hidden (FinanceTrackerApp.kt:41-45, 88-100).

### 3.6 State hoisting / lifecycle collection pattern (per screen)
- Forms (AddCategory, AddGoal, AddTransaction, Edit*, SearchQuery, History filters): local UI state via `rememberSaveable { mutableStateOf(...) }`; expensive per-input state via `remember(inputs)`; category lists via `collectAsStateWithLifecycle` (examples: CategoryTransactionsScreen.kt:107-130, Dashboard.kt:74-114, History.kt:76-105, SearchScreen.kt:57-80, BackupScreen.kt:67-99, ThemeScreen uses plain `collectAsState` at ThemeScreen.kt:45).
- List rendering: `LazyColumn` in CategoriesScreen.kt:80, GoalsScreen.kt:71, GoalTransactionsScreen.kt:170, CategoryTransactionsScreen.kt:224, SearchScreen.kt:139 (with DateGroup `item`s), History.kt:284 (`itemsIndexed` over dayGroups, `pagedTransactions[i]` access), SettingsScreen.kt:53. Dashboard uses `HorizontalPager` + `rememberPagerState` (Dashboard.kt:134-136, 209-215).

## 4. Test Inventory

### Unit tests — `app/src/test` (16 files, 136 `@Test`)

| Test class | File | @Test count |
|---|---|---|
| `ExampleUnitTest` | `ExampleUnitTest.kt` | 1 |
| `UserPreferencesRepositoryTest` | data/UserPreferencesRepositoryTest.kt | 8 |
| `FaceDownDetectorTest` | ui/components/FaceDownDetectorTest.kt | 5 |
| `FaceDownToggleGateTest` | ui/components/FaceDownToggleGateTest.kt | 4 |
| `ThemeModeTest` | ui/theme/ThemeModeTest.kt | 3 |
| `BackupManagerImportTest` | utils/BackupManagerImportTest.kt | 8 |
| `CSVHelperImportTest` | utils/CSVHelperImportTest.kt | 8 |
| `DateUtilsTest` | utils/DateUtilsTest.kt | 14 |
| `FormatUtilsTest` | utils/FormatUtilsTest.kt | 24 |
| `NoteBucketsTest` | utils/NoteBucketsTest.kt | 17 |
| `BackupViewModelTest` | viewmodels/BackupViewModelTest.kt | 10 |
| `CategoriesViewModelTest` | viewmodels/CategoriesViewModelTest.kt | 8 |
| `DashboardMonthAggregatorTest` | viewmodels/DashboardMonthAggregatorTest.kt | 3 |
| `GoalsViewModelTest` | viewmodels/GoalsViewModelTest.kt | 14 |
| `SettingsViewModelTest` | viewmodels/SettingsViewModelTest.kt | 6 |
| `ThemeViewModelTest` | viewmodels/ThemeViewModelTest.kt | 3 |

Covered areas (by test names): DataStore flows/persistence; face-down hysteresis + gate edge/reset; theme mode mapping; CSV/JSON import (valid, empty, malformed, quoted fields, BOM, comma decimals, version guard); date helpers; format helpers; note-bucket aggregation; ViewModel behaviors (export flags, import RESTORE/IMPORT, dedupe, goal keyword normalization, category default-guard, sensor absence no-op).

### Instrumented tests — `app/src/androidTest` (6 files, 37 `@Test`)

| Test class | File | @Test count |
|---|---|---|
| `ExampleInstrumentedTest` | ExampleInstrumentedTest.kt | 1 |
| `CategoryDaoTest` | data/CategoryDaoTest.kt | 8 |
| `GoalDaoTest` | data/GoalDaoTest.kt | 10 |
| `MigrationTest` | data/MigrationTest.kt | 3 |
| `TransactionDaoTest` | data/TransactionDaoTest.kt | 15 |
| `TestDatabase` (helper, `create()`) | data/TestDatabase.kt | 0 |

Covered areas: DAO CRUD/ordering/dedup/rename/clear; `getAllGoalsProgress` math (incl. income subtraction, no-match); migrations 9→10 (goals table), 1→10 full chain, 8→9 dedup (unique index); FTS search by category/note; month totals grouping.

### Misc
- Three ViewModel tests + `BackupManagerImportTest` use MockK; DataStore tests use real in-memory prefs; MigrationTest uses room-testing `MigrationTestHelper`.

## 5. Cross-Cutting Patterns (reported, not judged)

- **Error handling**: repositories expose `onError: SharedFlow<Unit>`; flows → `catchDbErrors` (default value + warn log + emit); suspends → try/catch rethrow (writes) or default value (reads) (RepositoryFlow.kt:10-19).
- **Event channel**: single `EventHelper` Channel-based snackbar bus; ViewModels forward `events = eventHelper.events` though screens consume via `AppSnackbarHost(eventHelper)`.
- **`safeLaunch`**: every ViewModel mutation uses it; `onFinally` resets busy flags.
- **Lifecycle-aware sharing**: `stateIn(... WhileSubscribed(5000))` for all `StateFlow`s exposed by ViewModels.
- **UDF**: screens stateless; state from ViewModels via `collectAsStateWithLifecycle`, UI-only state via `rememberSaveable`/`remember`.
- **String resources**: all user-visible text referenced via `R.string.*`.
- **Types**: `@Stable` on UI data classes (`Transaction`, `Category`, `Goal`, `GoalProgress`, `GoalWithProgress`, DTOs, `IconOption`, `CategoryVisuals`).
- **Localization/number formats**: hardcoded Russian month/day labels and `ru`/`ru-RU` locale formatters in `DateUtils`/`FormatUtils`; currency `₽` (FormatUtils.kt:41).
- **Concurrency**: no `GlobalScope` found; `Dispatchers.Default` for aggregation flows (FinanceViewModel.kt:59,111), `Dispatchers.IO` for file import/export (BackupViewModel.kt:69,86,100).
- **Doc-vs-code signals** (`doc-check needed`): AGENTS.md/safe-fix mention `BaseViewModel` with a `Channel<UiEvent>`; code shows `EventHelper` singleton instead — no `BaseViewModel` exists in `app/src` (verified by search). Also `Theme.kt` includes special color families named `specialFightclub`/`specialSnatch` (colors only).
- **Not audited (out of scope)**: correctness/quality judgments, resource values content of `strings.xml`, `AboutScreen` text, previews beyond `ComponentPreview.kt`, and any non-Kotlin/non-config assets.

## Unmapped / not covered
- `app/src/main/res/values/strings.xml` key inventory (only existence confirmed; keys referenced from code cited above).
- `Primitives.kt` full palette values beyond existence of `ColorPrimitives` with `Gray*`/`Brand*`/`Success*`/`Error*`/`Info*`/`Warning*`/`Extra*` steps.
- `Type.kt` full type-scale members (only `OnestFont` + `FinanceTypography` confirmed).
- Root `gradle.properties`, `gradle-wrapper.properties`, `proguard-rules.pro`, `backup_rules.xml`, `data_extraction_rules.xml` contents.
- `Dashboard.kt` year view internals and `History.kt` day-group/date-range internals beyond cited lines.