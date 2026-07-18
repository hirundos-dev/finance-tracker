# Change History

### 2026-07-18 — Task 6: TransactionDao instrumented tests

| | |
|---|---|
| 🔍 Root Cause | No instrumented tests for TransactionDao — Room queries, FTS search, aggregation functions are untested at the database layer. |
| 🔧 Fix | **New:** `TestDatabase.kt` (in-memory DB helper), `TransactionDaoTest.kt` (16 tests: CRUD, insertOrIgnore dedup, date ordering, getSumByTypeAndPeriod, getTransactionsByCategory, FTS search by category/note, countByUnique, updateCategoryName, clearCategoryName, deleteAll, getMonthTotals). |
| 📡 Blast Zone | None — test-only files, no production code modified. |
| ⚠️ Risks | FTS search tests depend on Room creating `transactions_fts` virtual table from `@Fts4` annotation (no migration needed for in-memory DB). If Room FTS4 in-memory support is incomplete on certain API levels, `searchTransactions` tests may fail — these would need to be skipped. |
| ✅ How to Verify | `./gradlew connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.financetrackercompose.data.TransactionDaoTest` |

### 2026-07-16 — GoalsScreen canonical layout + GoalProgressCell Card wrapper

| | |
|---|---|
| 🔍 Root Cause | 1) `GoalProgressCell` — прозрачный Row без фона. `SwipeButtonLayoutBase` оборачивает в Surface(backgroundSurface02) — серый. 2) GoalsScreen layout нарушал канонический паттерн: внешняя Column с `padding(horizontal=16dp)`, LazyColumn→Column без `weight(1f)` и scroll, один Card на все цели вместо per-item Card, ненужная вложенность. |
| 🔧 Fix | **GoalProgressCell:** Row обёрнут в Card(backgroundSurface01, elevations.xsmall) — как UniversalCell. **GoalsScreen:** переписан под паттерн CategoriesScreen: Column(fillMaxSize, paddingValues) → LazyColumn(weight(1f), contentPadding=16dp, spacedBy=8dp) → items(key) → Card(backgroundElevated01, elevationShadow, 24dp) → SwipeButtonLayoutBase → GoalProgressCell. Убран `.padding(horizontal=16dp)` внешней Column. swipeState — внутри else. |
| 📡 Blast Zone | `components/GoalProgressCell.kt` (Card wrapper), `screens/GoalsScreen.kt` (полная перезапись layout). |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | Открыть экран Финансы → ячейки белые как категории, скролл работает, Card не на всю высоту, ButtonBar прибита к низу. |

### 2026-07-16 — Financial Goals: Full feature implementation + bugfix batch

| | |
|---|---|
| 🔍 Root Cause | New feature — financial goals with keyword-based progress tracking from transactions. + Post-implementation bugs: 1) Dashboard percentage negative (expense amounts negated, division by raw `totalExpense`), 2) GoalsScreen swipe didn't work (`Column+verticalScroll` stole horizontal drag), 3) Goals screen Card didn't match Dashboard styling, 4) No edit goal, 5) No success state for completed goals. |
| 🔧 Fix | **New files:** `Goal.kt` (entity), `GoalDao.kt` (CRUD + progress query), `GoalRepository.kt` (interface), `GoalRepositoryImpl.kt` (implementation), `GoalsViewModel.kt` (StateFlow + business logic), `GoalProgressCell.kt` (UI component with progress bar), `AddGoalScreen.kt` (create goal form), `EditGoalScreen.kt` (edit form). **Modified:** `FinanceDatabase.kt` (version 9→10, migration), `AppModule.kt` (DI providers), `NavGraph.kt` (navigation routes), `Screen.kt` (AddGoal + EditGoal routes), `FinanceTrackerApp.kt` (goalsViewModel), `MainActivity.kt` (hiltViewModel), `GoalsScreen.kt` (real UI, LazyColumn, swipe delete+edit, Card styling fixed), `GoalProgressCell.kt` (success state: green checkmark + "Цель выполнена!"), `Dashboard.kt` (percentage uses `abs(cat.amount) / (income+expense)` matching pie chart), `GoalRepository.kt` (+getGoalById, +updateGoal), `GoalRepositoryImpl.kt` (implementations), `GoalsViewModel.kt` (+updateGoal, +getGoalById), `strings.xml` (13 +3 new Russian strings). |
| 📡 Blast Zone | `screens/Dashboard.kt` (percentage line only), `screens/GoalsScreen.kt` (Card padding, LazyColumn), `components/GoalProgressCell.kt` (success state), `data/GoalRepository.kt` (new methods), `data/GoalRepositoryImpl.kt` (new methods), `viewmodels/GoalsViewModel.kt` (new methods), `navigation/Screen.kt` (EditGoal route), `navigation/NavGraph.kt` (EditGoal composable). All existing behavior unchanged. |
| ⚠️ Risks | Dashboard percentage now matches pie chart proportion exactly (was wrong before). Goals swipe now uses LazyColumn instead of Column+verticalScroll — no regression expected. EditGoalScreen follows EditCategoryScreen pattern. |

### 2026-07-16 — Financial Goals: Goal entity + migration 9→10

| | |
|---|---|
| 🔍 Root Cause | New feature requirement — financial goals tracking. Need Room entity, DAO, and schema migration before building UI/ViewModel layers. |
| 🔧 Fix | **New:** `Goal.kt` entity (id, name, keyword, targetAmount, iconName, colorIndex), `GoalDao.kt` (CRUD + Flow). **Modified:** `FinanceDatabase.kt` — Goal::class in entities, version 9→10, MIGRATION_9_10 (CREATE TABLE goals), `goalDao()` abstract method. `AppModule.kt` — MIGRATION_9_10 in addMigrations, `provideGoalDao()` Hilt provider. |
| 📡 Blast Zone | `data/Goal.kt`, `data/GoalDao.kt`, `data/FinanceDatabase.kt`, `di/AppModule.kt` — isolated, no existing behavior changed |
| ⚠️ Risks | None identified — new table only, no existing schema altered |
| ✅ How to Verify | `./gradlew assembleDebug` — compiles. Existing DB upgrades via MIGRATION_9_10. New installs get goals table in onCreate |

### 2026-07-15 — Donut chart carousel: peek effect, rounded caps, gaps, entrance animation

| | |
|---|---|
| 🔍 Root Cause | **1) Pie segments без отступов** — `StrokeCap.Butt` давал плоские края встык. **2) Один чарт на экране** — без `contentPadding`/`pageSpacing` соседние месяцы не видны, нет карусельного перетаскивания. **3) Нет анимации** — чарт появлялся мгновенно при загрузке данных |
| 🔧 Fix | **HorizontalPager:** убран `contentPadding`/`pageSpacing`/Card/`graphicsLayer` — только плавный свайп месяц→месяц. **Canvas:** `StrokeCap.Round` → `StrokeCap.Butt` (ровные концы), `gapAngle = 4f` → `1f` (маленькие зазоры). **Entrance:** `Animatable(0f)` → `animateTo(1f, tween(800))`. **Unused импорты** удалены: `AnimatedVisibility`, `fadeIn`, `fadeOut`, `AppImage`, `Avatar`, `sp`, `graphicsLayer`, `StrokeCap`. `AnimatedVisibility` → `if`. |
| 📡 Blast Zone | `screens/Dashboard.kt` — только `HorizontalPager` и `AllCategoriesPieChart`; другие экраны не затронуты |
| ⚠️ Risks | `contentPadding` сокращает полезную ширину чарта — текст метки может не влезть на очень узких экранах. `gapAngle` пропорционален полному углу — на малом количестве сегментов зазоры заметнее. `Animatable` перезапускается при каждом изменении `categories` (не только новые данные, но и перекомпоновка списка) |
| ✅ How to Verify | Dashboard → свайп чарта → соседний месяц виден сбоку (peek). Отпустить → центрируется. Чарт: сегменты с закруглёнными концами и зазором 4°. Вход: при загрузке данных сегменты анимированно прорисовываются за 800ms |

### 2026-07-15 — Фаза 1+2: security quick-fix, CategoryTransactionsScreen lazy, clean-up

**Phase 1 — Security:**
- `AndroidManifest.xml`: `allowBackup=false`, READ_MEDIA_* permissions removed via `tools:node="remove"`, `requestLegacyExternalStorage` удалён
- `strings.xml`: убраны `%s` из всех snackbar-строк ошибок (не светим exception.message). Удалён unused `settings_export_error_detail`
- `FinanceViewModel.kt`: `readBytes()` → `readNBytes(10MB+1)` с лимитом; убраны `e.message` из snackbar и ImportResult.error
- `CategoriesViewModel.kt`: убран `e.message` из category_delete_error

**Phase 2 — Architecture fixes:**
- `CategoryTransactionsScreen.kt`: реверт на per-item Card через `items(key, contentType)` — lazy-загрузка восстановлена, `startPadding/endPadding=16dp` сохранены
- `SettingsScreen.kt`: убран `e.message` из catch-блоков экспорта (CSV+JSON); **allTransactions удалён из composable state** — экспорт/импорт целиком во ViewModel, счётчик транзакций через `StateFlow<Int>`, SnackbarManager заменён на `sendEvent`
- `FinanceViewModel.kt`: добавлены `totalTransactions`, `isExportingCSV`, `isExportingJSON`, `isImporting` — StateFlow; `exportCSV()`, `exportJSON()` без параметров; `importFile(uri, mode)` не-suspend, с internal event + refresh count
- `strings.xml`: `settings_import_error` — убран `%s`
- `CategoriesViewModel.kt`: `addCategory()` и `updateCategory()` обёрнуты в try/catch с snackbar
- Dead code: удалены `MonthYear.kt` и `CategoryTotal.kt` (unused)
- `proguard-rules.pro`: удалён over-keep `kotlinx.coroutines.**`
- `SwipeButtonLayoutBase.kt`: `SwipeState` теперь получает `MutableState` через конструктор (вместо `by mutableStateOf` внутри класса) — фикс `@Composable` ошибки с Kotlin 2.0 Compose plugin; добавлена `@Composable fun rememberSwipeState()`. Все 4 экрана (Categories, CategoryTransactions, History, Search) обновлены.
- `CategoriesScreen.kt`, `CategoryTransactionsScreen.kt`: `rememberSwipeState()` вынесен из `LazyColumn { }` в `else` блок (LazyListScope не @Composable контекст, а `rememberSwipeState` не `inline`).

### 2026-07-15 — Full project audit (4 reviewers) + backlog rewrite

Проведён всесторонний аудит проекта: **kotlin-reviewer**, **security-reviewer**, **architect**, **code-reviewer** — 62 .kt файла, ресурсы, билд.

**Ключевые находки:**
- **0 CRITICAL** — ничего не крашится
- **7 quick-fix** — безопасность + dead code (можно за час)
- **3 medium** — SettingsScreen UiEvent, CategoryTransactionsScreen lazy, CategoryViewModel try/catch
- **Всё остальное** — deferred до появления тестов/новых экранов
- **Dark theme** — удалён из backlog (решено делать в самом конце)
- **wontfix** — SQLCipher (оверхед для локального трекера)

Backlog переписан: 7 секций, ~30 пунктов, каждый с источником и оценкой.

### 2026-07-15 — Swipe button padding + CategoryTransactionsScreen layout unification

| | |
|---|---|
| 🔍 Root Cause | **1) Delete button прижат к краю** — `Spacer(endPadding)` в `SwipeButtonLayoutBase` стоял ПЕРЕД первой кнопкой, а не ПОСЛЕ последней. **2) CategoryTransactionsScreen отличался от History** — per-item Card (через `items(key)`) вместо одного Card на все транзакции с Column внутри (как History делает на группу дня) |
| 🔧 Fix | **1)** `Spacer(endPadding)` перенесён в конец Row (после Delete). Default `endPadding` → `16.dp` (совпадает с UniversalCell padding). **2)** `items(key, contentType)` → `item { Card { Column { forEach } } }`. `subtitle = formatDateTime(date)`, `startPadding/endPadding = 16.dp` на UniversalCell. Убран `Arrangement.spacedBy`, удалён неиспользуемый импорт `items` |
| 📡 Blast Zone | `SwipeButtonLayoutBase.kt` (endPadding позиция + дефолт), `CategoryTransactionsScreen.kt` (layout: per-item Card → один Card + Column) |
| ⚠️ Risks | CategoryTransactionsScreen теряет lazy-key для каждой транзакции — все транзакции в одном LazyColumn slot. Для типичного числа (< 100) разницы нет. Удалён неиспользуемый импорт `items` — компиляция чище |
| ✅ How to Verify | Свайпнуть любую карточку → Delete не вплотную к краю, 16dp отступ. Открыть CategoryTransactionsScreen → один Card на все транзакции, как History |

### 2026-07-15 — Coordinated swipe state (fix multiple open buttons)

| | |
|---|---|
| 🔍 Root Cause | `SwipeButtonLayoutBase` использует `remember { Animatable(0f) }` — каждый экземпляр хранит свой `offsetX` изолированно. Свайп одной карточки не закрывает другую. Можно «насвайпать» весь список — у нескольких карточек одновременно видны кнопки |
| 🔧 Fix | Добавлен `SwipeState` — shared класс с `activeKey: Any?`. `SwipeButtonLayoutBase` принимает `swipeKey` и `swipeState`. `LaunchedEffect(swipeState?.activeKey)` отслеживает открытую карточку: если активна другая — анимирует `offsetX → 0`. `onDragEnd` при открытии вызывает `swipeState.activate(key)`, при закрытии — `deactivate(key)`. Старое поведение сохраняется при `swipeState = null` |
| 📡 Blast Zone | `SwipeButtonLayoutBase.kt` (+SwipeState class, +параметры, +LaunchedEffect), `History.kt:255` (+swipeState) и `:283` (+params), `SearchScreen.kt:112` (+swipeState) и `:145` (+params), `CategoryTransactionsScreen.kt:124` и `:141`, `CategoriesScreen.kt:75` и `:93` |
| ⚠️ Risks | Минимальный: `SwipeState` и параметры имеют default-значения (`null`), все старые потребители (их нет) работают без координации. `LaunchedEffect` выполняется при каждом изменении `activeKey` — для десятка видимых карточек это ~O(N) coroutine restart, overhead пренебрежим |
| ✅ How to Verify | Открыть History → свайпнуть карточку A → кнопки видны → свайпнуть карточку B → кнопки A закрылись, B открыты → свайпнуть A обратно (не до порога) → обе закрыты |

### 2026-07-15 — Backup/Restore (CSV + JSON)

| | |
|---|---|
| 🔍 Root Cause | **1) CSV не открывался в Excel** — разделитель `,` конфликтовал с русской локалью (запятая — десятичный разделитель). **2) Экспортировались только транзакции** — категории, иконки, цвета терялись. **3) `insertAllOrIgnore` не работал** — у `Transaction` не было UNIQUE-ограничения, каждый импорт создавал дубликаты |
| 🔧 Fix | **CSV:** `,` → `;`, BOM + `sep=;` для Excel, секции `#CATEGORIES` + `#TRANSACTIONS`. **JSON:** новый `BackupManager` через `org.json` (без зависимостей). **Schema:** UNIQUE-индекс на `(date, amount, category, note)` + миграция 8→9 с dedup. **RESTORE:** очистка БД + вставка (атомарно). **IMPORT:** merge категорий по имени, dedup транзакций через countByUnique. UI: две кнопки экспорта (CSV/JSON), диалог выбора режима при импорте |
| 📡 Blast Zone | `Transaction.kt`, `FinanceDatabase.kt` (version 9, MIGRATION_8_9), `AppModule.kt`, `CategoryDao.kt`, `TransactionDao.kt`, `CategoryRepository(.kt,+Impl)`, `TransactionRepository(.kt,+Impl)`, `CSVHelper.kt` (rewrite), `BackupManager.kt` (new), `FinanceViewModel.kt`, `SettingsScreen.kt`, `strings.xml` |
| ⚠️ Risks | Миграция 8→9 с удалением дубликатов (если были реально разные транзакции с одинаковыми полями — редкий случай). Старый CSV-формат (`,`) больше не экспортируется, но импорт нового формата читает и старый (через `;`/detect). JSON использует `org.json` (built-in, stable) |
| ✅ How to Verify | Settings → Export CSV → открыть в Excel → корректные колонки. Export JSON → открыть → все данные. Import → выбрать файл → Dialog "Restore" / "Import" → без дубликатов |

### 2026-07-18 — Test: BackupManager JSON import tests + fixes

| | |
|---|---|
| 🔍 Root Cause | BackupManager.importFromJSON uses org.json.JSONObject — unavailable in JVM unit tests without explicit dependency. CSVHelperImportTest had unresolved reference to non-existent `trimInnerMostEmptyLinesAndSpaces`. |
| 🔧 Fix | **New file:** `BackupManagerImportTest.kt` — 8 tests (valid import, INCOME type, empty arrays, missing optional fields → defaults, unsupported format version, malformed JSON, multiple items, isDefault flag). **build.gradle.kts:** added `testImplementation("org.json:json:20231013")`. **CSVHelperImportTest.kt:** fixed `trimInnerMostEmptyLinesAndSpaces()` → `trimIndent()`. |
| 📡 Blast Zone | `app/src/test/.../BackupManagerImportTest.kt` (new), `app/build.gradle.kts` (+1 test dependency), `app/src/test/.../CSVHelperImportTest.kt` (1-line fix) |
| ⚠️ Risks | None — test-only changes, no production code modified |
| ✅ How to Verify | `./gradlew :app:testDebugUnitTest --tests "*BackupManagerImportTest"` — 8/8 pass |

## Current State
- **Stack:** Kotlin, Jetpack Compose, Room, Hilt, Coroutines, Flow
- **minSdk:** 26 — `java.time.*` available natively
- **Dashboard:** SQL aggregation (no in-memory filtering), HorizontalPager carousel (peek + scale + alpha) + Column
- **Month names:** genitive via `java.time.DateTimeFormatter` (`getMonthNameGenitive`)
- **Locale:** hardcoded Russian (`Locale.forLanguageTag("ru")`) in `DateUtils`/`FormatUtils`
- **Database:** Room, FTS4 for transactions
- **State collection:** `collectAsStateWithLifecycle()` — lifecycle-aware (13 calls)
- **Navigation:** all routes through `Screen` sealed class; `routePattern` for parameterized routes
- **Date formatting:** all `SimpleDateFormat`/`Date` usage eliminated — `java.time` only (`DateUtils`, `CSVHelper`, all screens)
- **Elevation tokens:** `FinanceTheme.elevations` applied in `NavigationBarWithFab`, `cellTable` instead of hardcoded `dp`
- **Dark theme:** `DarkTheme` defined but **not wired** (uses `LightTheme` only)
- **Default category:** "Доход" seeded in DB (isDefault=true), editable but not deletable
- **Category screens:** income + expense categories merged in one list
- **SwipeButtonLayoutBase:** `onDelete` nullable — delete button скрыт для default категорий

## Known Issues & Non-Obvious Patterns

| # | Issue | File(s) | Severity | Status |
|---|-------|---------|----------|--------|
| 1 | `allMonthsData: StateFlow<List<MonthSummary>?>` — null=loading, empty=no data | `FinanceViewModel.kt` | Info | documented |
| 2 | `allMonthsData` создаёт 3N активных Room-флоу (N = число месяцев) | `FinanceViewModel.kt` | Medium | deferred |
| 3 | LazyColumn без `contentType` — может влиять на анимацию | Множество файлов | Low | backlog |
| 4 | 75+ hardcoded строк в .kt (нарушение AGENTS.md — `strings.xml`) | Множество файлов | Medium | deferred |
| 5 | `test_avatar.png` — заглушка, заменить на нормальный аватар | `res/drawable/` | Low | backlog |

---

## Change Log

### 2026-07-13 — EditTransactionScreen v2: убрать FilterChip тип, bottomBar, дата только

| | |
|---|---|
| 🔍 Root Cause | **1) Два FilterChip Расходы/Доходы** — лишние, тип выводится из категории. **2) Дата с временем** — `formatDateTime` показывал часы:минуты, не нужно. **3) DatePicker** — клик работал только по заголовку поля, `Modifier.clickable` на OutlinedTextField перехватывался полем. **4) Кнопки** — Cancel/Save маленькие и в скролле, а не прибиты к низу |
| 🔧 Fix | **FilterChips удалены** — один `ChipFlow(allCategoryNames)` как AddTransaction, `type` убран из state, выводится на save из `incomeCategoryNames`. **type state удалён** — избыточен. **Amount** — `KeyboardType.Decimal` (циферная клавиатура), regex `^[\\d\\s.,]*$`, без placeholder. **Date** — `toHistoryDateLabel()` (только дата, «15 марта 2026»), `Box(clickable)` с `trailingIcon=DateRange`. **Кнопки** — `Scaffold.bottomBar`, `weight(1f).height(56.dp)`, прибиты к низу экрана |
| 📡 Blast Zone | `screens/EditTransactionScreen.kt` (весь файл) |
| ⚠️ Risks | `KeyboardType.Decimal` может не показывать запятую на некоторых клавиатурах (зависит от локали). DatePicker сохраняет время дня исходной транзакции через `Instant + LocalTime + LocalDate` |
| ✅ How to Verify | Открыть EditTransactionScreen → нет FilterChip, все категории в ChipFlow. Дата без времени. Клик по всему полю даты → DatePicker. Кнопки внизу на всю ширину. Сохранить → дата обновлена |

### 2026-07-13 — EditTransactionScreen: date picker, amount format, ChipFlow, remove delete

| | |
|---|---|
| 🔍 Root Cause | **Delete button:** лишняя — на экране редактирования не нужна, есть в свайпе. **Нет даты:** `updateTransaction` не копировал `date` — дата транзакции навсегда заморожена. **Странный формат суммы:** `t.amount.toString()` выводил «сырое» число (напр. «1234.5») вместо human-readable. **Визуальное отличие:** FilterChip-столбик вместо ChipFlow (как в AddTransaction) |
| 🔧 Fix | **Delete button:** удалён блок TextButton + scope.launch + viewModel.deleteTransaction (строки 138–145). **Date picker:** добавлен `selectedDate: Long`, кликабельный OutlinedTextField с `formatDateTime()`, `DatePickerDialog` (Material3), `date = selectedDate` в copy(). **Amount format:** `t.amount.toString()` → `formatAmountEdit(t.amount)` (русская локаль: «1 234,50»); `toDoubleOrNull()` → `parseAmountEdit(amount)` (стрип пробелов, comma→dot). **ChipFlow:** FilterChip-столбик заменён на `ChipFlow(categories, ...)` с заголовком `FinanceTypography.h4`. Добавлены `formatAmountEdit()` и `parseAmountEdit()` в FormatUtils.kt. Добавлен `transaction_date_label` в strings.xml |
| 📡 Blast Zone | `screens/EditTransactionScreen.kt` (весь файл), `utils/FormatUtils.kt` (+2 функции), `res/values/strings.xml` (+1 строка) |
| ⚠️ Risks | DatePickerDialog — `@ExperimentalMaterial3Api`. `parseAmountEdit` стрипет пробелы и заменяет `,` на `.` — корректно для русского/американского ввода |
| ✅ How to Verify | Открыть EditTransactionScreen → сумма в формате «1 234,50». Нажать на дату → DatePicker. Изменить дату → сохранить → дата обновлена. Категории через ChipFlow. Кнопки «Удалить» нет. |

### 2026-07-13 — Category transactions URL encoding + missing remember key

| | |
|---|---|
| 🔍 Root Cause | **Bug #1:** `Dashboard.kt` использовал `URLEncoder.encode(name, "UTF-8")` — кодирует пробелы как `+`. Jetpack Navigation декодирует через `Uri.decode`, который `+` НЕ превращает в пробел. Итог: в DAO-запросе `WHERE category = 'Рестораны+и+кафе'`, в БД `'Рестораны и кафе'` — 0 совпадений. **Bug #2:** `CategoryTransactionsScreen.kt` — `remember(year, month)` без `categoryName` в ключах — при повторной навигации на другую категорию composable не пересоздавался, возвращал старый Flow |
| 🔧 Fix | **Bug #1:** `URLEncoder.encode(cat.name, "UTF-8")` → `Uri.encode(cat.name)` (пробелы → `%20`, декодируются корректно). **Bug #2:** `remember(year, month)` → `remember(categoryName, year, month)` |
| 📡 Blast Zone | `screens/Dashboard.kt:264` (encode вызов), `screens/CategoryTransactionsScreen.kt:53` (remember key) |
| ⚠️ Risks | `Uri.encode` экранирует больше символов чем `URLEncoder` (напр. `/`, `#`). Для имён категорий (обычные буквы/цифры/пробелы) разницы нет, только `+` → `%20` |
| ✅ How to Verify | Открыть Dashboard → выбрать «Рестораны и кафе» → экран транзакций показывает операции. Перейти на другую категорию → её данные, не «Рестораны и кафе» |

### 2026-07-13 — Safe-fix batch: dead data, lazy items, build config

| | |
|---|---|
| 🔍 Root Cause | 6 independent issues: 1) `gradle.properties` — parallel отключён, jetifier включён (все libs AndroidX-native), нет caching. 2) 3 `READ_MEDIA_*` permissions в манифесте — лишние (app не использует медиа). 3) `allCategories: StateFlow` в CategoriesViewModel — дублирует данные из expense+income, ест память. 4) `categoryDao` в TransactionRepositoryImpl — никогда не используется. 5) CategoriesScreen + CategoryTransactionsScreen — все элементы в одном `item{}` LazyColumn, любой рекомпоз перекомпоновывает весь список. 6) `getAllCategories()` в репозитории — мёртвый код после удаления allCategories |
| 🔧 Fix | **gradle.properties:** parallel=true (раскомменчен), enableJetifier удалён, caching=true добавлен. **AndroidManifest.xml:** 3 READ_MEDIA_* permissions удалены. **CategoriesViewModel.kt:** `allCategories` StateFlow удалён — screens комбинируют expense+income на месте. **CategoryRepository(.kt,+Impl.kt):** `getAllCategories()` удалён. **Dashboard.kt:** `val allCategories = remember(expenseCategories, incomeCategories) { expenseCategories + incomeCategories }`. **EditCategoryScreen.kt:** `allCategories.value.find` → `(expenseCategories.value + incomeCategories.value).find`. **TransactionRepositoryImpl.kt + AppModule.kt:** `categoryDao` параметр удалён. **CategoriesScreen.kt + CategoryTransactionsScreen.kt:** `item{}` Card/Column/forEach → `items(list, key = { it.id })` с per-item Card — каждая категория/транзакция независимо перекомпоновывается |
| 📡 Blast Zone | `gradle.properties`, `AndroidManifest.xml`, `viewmodels/CategoriesViewModel.kt`, `data/CategoryRepository.kt`, `data/CategoryRepositoryImpl.kt`, `data/TransactionRepositoryImpl.kt`, `di/AppModule.kt`, `screens/Dashboard.kt`, `screens/EditCategoryScreen.kt`, `screens/CategoriesScreen.kt`, `screens/CategoryTransactionsScreen.kt` |
| ⚠️ Risks | **Per-item Cards:** CategoriesScreen/CategoryTransactionsScreen — каждый элемент теперь в отдельном Card (визуально: раздельные карточки вместо одной большой). **Gradle:** parallel + caching ускоряют сборку, не меняют поведение. **allCategories removal:** проверено — все потребители переведены на expense+income комбинацию |
| ✅ How to Verify | `./gradlew assembleDebug`. Открыть CategoriesScreen → каждый элемент в своей карточке, свайп/редактирование не перекомпоновывает весь список. Dashboard → все категории отображаются. EditCategoryScreen → сохранение категории работает. CategoryTransactionsScreen → lazy loading, каждая транзакция независима |

### 2026-07-12 — Paging flow `remember` fix (chip flash)

| | |
|---|---|
| 🔍 Root Cause | `getTransactionsForPeriodPaged()` в History вызывался без `remember` — каждый рекомпоз создавал новый Paging3 Flow, `collectAsLazyPagingItems()` рестартовал, экран мигал спиннером |
| 🔧 Fix | Добавлен `remember(selectedStartDate, selectedEndDate, selectedType)` — Flow стабилен между рекомпозами, пока не изменились параметры фильтрации |
| 📡 Blast Zone | `History.kt:58-65` — только вызов paging метода, логика списка не затронута |
| ⚠️ Risks | Если параметры фильтра реально меняются — Flow пересоздаётся (закономерно, данные должны обновиться). При открытии/закрытии BottomSheet мигания больше нет |
| ✅ How to Verify | Открыть BottomSheet периода/типа → список не мигает. Выбрать новый фильтр → данные обновляются (допустимо короткое переключение) |

### 2026-07-12 — Default "Доход" category + HorizontalDivider removal

| | |
|---|---|
| 🔍 Root Cause | "Доход" был хардкод-строкой, не существовал как Category в БД — нельзя было настроить иконку/цвет/ключевые слова. HorizontalDivider визуально загромождал списки |
| 🔧 Fix | **DB:** версия 7→8 + MIGRATION_7_8 + Callback.onCreate — INSERT "Доход" (isDefault=1, TrendingUp). **CategoriesScreen:** список из income + expense, delete скрыт для isDefault. **AddTransaction:** категории из БД, тип по incomeCategoryNames. **EditTransactionScreen:** убран хардкод-фолбэк. **5 экранов:** удалены HorizontalDivider |
| 📡 Blast Zone | `FinanceDatabase.kt` (version+callback+migration), `CategoriesScreen.kt` (income+expense, delete guard), `AddTransaction.kt` (dynamic categories, income set), `EditTransactionScreen.kt` (fallback), `History.kt`, `SearchScreen.kt`, `CategoryTransactionsScreen.kt`, `Dashboard.kt` (divider removal) |
| ⚠️ Risks | Миграция 7→8 выполняется один раз. Если у пользователя уже была кастомная income-категория "Доход" — INSERT OR IGNORE не перезапишет. `Callback.onCreate` только для новых БД |
| ✅ How to Verify | Открыть CategoriesScreen → "Доход" первым в списке, редактируется, удаление скрыто. AddTransaction → чип "Доход" появляется из БД. Переименовать "Доход" → "Поступления" → работает во всём приложении |

### 2026-07-12 — Fix: income category icons, colors, and route iconName

| | |
|---|---|
| 🔍 Root Cause | `categoryIconMap` in History.kt and SearchScreen.kt built only from `dbExpenseCategories` — income category icons fell back to `getCategoryIcon()` (legacy lookup, expense-only). Dashboard.kt income colors hardcoded to `incomeColorLong`. CategoryTransactionsScreen used `Icons.Default.Circle` as hardcoded cell icon and `getCategoryIcon()` for header, with no `iconName` in navigation route |
| 🔧 Fix | **History.kt + SearchScreen.kt:** `categoryIconMap` now combines both `dbExpenseCategories + dbIncomeCategories`. **Dashboard.kt:** income color taken from `cat?.let { categoryColorMap[ct.category] } ?: incomeColorLong`. **Screen.kt + NavGraph.kt:** added `iconName` to CategoryTransactions route (pattern + 5 args). **CategoryTransactionsScreen.kt:** accepts `iconName` param, resolves via `availableIconsByName` (header + cell icons). **Dashboard.kt:** passes `iconName = cat.iconName` in navigate call |
| 📡 Blast Zone | `History.kt:392-396`, `SearchScreen.kt:248-252`, `Dashboard.kt:277-283`, `Screen.kt:33-42`, `NavGraph.kt:74-96`, `CategoryTransactionsScreen.kt:40-61,152-160` |
| ⚠️ Risks | URL encoding: `iconName` is alphanumeric only (no encoding issues). `iconName` default `""` in data class — backward-compatible with old routes (falls back to `Icons.Default.Category`) |
| ✅ How to Verify | Open income category transactions → correct icon and color. History/Search income transactions → correct icon. Dashboard income category → configured color, not green |

### 2026-07-12 — Fix: Dashboard 전체 화면 스크롤

| | |
|---|---|
| 🔍 Root Cause | `Dashboard.kt` outer `Column` (ряд 130) без `verticalScroll` — список категорий обрезается |
| 🔧 Fix | Добавлен `.verticalScroll(rememberScrollState())` к внешнему `Column` — весь экран скролится, пир-чарт уезжает при скролле |
| 📡 Blast Zone | `Dashboard.kt:135` — один модификатор, остальная логика не тронута |
| ⚠️ Risks | `HorizontalPager` внутри scrollable Column — разные оси (Y vs X), nested scrolling не конфликтует |
| ✅ How to Verify | Открыть Dashboard с 10+ категориями → скролл работает |

### 2026-07-12 — New: AppImage + EmptyState components

| | |
|---|---|
| 🔍 Root Cause | All empty states were inline emoji+text per screen — no reuse, hardcoded emoji, inconsistent sizing (48sp vs 64sp), not localizable |
| 🔧 Fix | **`AppImage.kt`** — `Painter` wrapper with `AppImageSize` enum (80/120/160dp). **`EmptyState.kt`** — composable with optional `painter`, `title`, `description`, `buttonText`, `onButtonClick`. Both components have `@Preview` variants wrapped in `FinanceTrackerTheme`. No screen replacements yet |
| 📡 Blast Zone | New files only: `components/AppImage.kt`, `components/EmptyState.kt`. Zero existing code changed |
| ⚠️ Risks | None — no existing behavior changed. Preview uses `R.drawable.empty_state` (user-provided PNG) |
| ✅ How to Verify | Open Android Studio → Preview tab on either file → 3 EmptyState variants + 3 AppImage sizes render correctly |

### 2026-07-12 — Replace all empty states with EmptyState component

| | |
|---|---|
| 🔍 Root Cause | 8 inline emoji-based empty states across 5 screens — no reuse, hardcoded emoji, not localizable |
| 🔧 Fix | Replaced all 8 empty states with `EmptyState` component. `EmptyState.fillMaxSize()` removed — caller provides `modifier`. Screen summary: **Dashboard.kt** (2 states), **History.kt** (error + no-period), **CategoriesScreen.kt**, **CategoryTransactionsScreen.kt**, **SearchScreen.kt** (idle + no-results). All use `painterResource(R.drawable.empty_state)` |
| 📡 Blast Zone | `Dashboard.kt`, `History.kt`, `CategoriesScreen.kt`, `CategoryTransactionsScreen.kt`, `SearchScreen.kt` — only empty state blocks replaced, all other logic untouched |
| ⚠️ Risks | History error state lost the error detail message (`error.error.message`) — now shows only title + retry button. Loading spinner states (Dashboard null, History Paging loading) intentionally kept as-is |
| ✅ How to Verify | Trigger each empty state → sees `EmptyState` with image + text, not emoji |

### 2026-07-12 — Optimization Rounds 1–3 + elevation tokens fix

**Safe-fix compliance:** Phase 4 entries below retroactively added per AGENTS.md.

---

#### Round 1A — Icon deprecation fixes (AutoMirrored)

| | |
|---|---|
| 🔍 Root Cause | `Icons.Default.List` и `Icons.Default.TrendingUp` удалены в Compose 1.7 — сборка падает |
| 🔧 Fix | Заменены на `AutoMirrored.Filled.List` и `AutoMirrored.Filled.TrendingUp` |
| 📡 Blast Zone | `NavigationBarWithFab.kt`, `CategoryIcons.kt`, `Screen.kt` — только импорты иконок, логика не затронута |
| ⚠️ Risks | Нет — AutoMirrored идентичен визуально, те же tint-параметры |
| ✅ How to Verify | `./gradlew assembleDebug` |

#### Round 1B — SettingsScreen экспорт (ошибка в resource ID)

| | |
|---|---|
| 🔍 Root Cause | Copy-paste: catch-блок экспорта использует `R.string.settings_import_error` вместо `settings_export_error` |
| 🔧 Fix | Заменён на `R.string.settings_export_error_detail` (уже был в strings.xml) |
| 📡 Blast Zone | `SettingsScreen.kt:290-292` — только одна строка, import/export логика не пересекается |
| ⚠️ Risks | Нет |
| ✅ How to Verify | Экспорт CSV с ошибкой → сообщение "Ошибка экспорта", не "Ошибка импорта" |

#### Round 1C — EditTransactionScreen hardcoded "Доход"

| | |
|---|---|
| 🔍 Root Cause | При смене type=INCOME категория выставлялась в строку `"Доход"`, а не в реальную категорию из БД |
| 🔧 Fix | `category = incomeCategories.firstOrNull()?.name ?: "Доход"` |
| 📡 Blast Zone | `EditTransactionScreen.kt:100` — только инициализация category при INCOME |
| ⚠️ Risks | Если `incomeCategories` пуст (нет income-категорий в БД) — fallback `"Доход"` |
| ✅ How to Verify | Создать транзакцию с типом "Доход" → категория = первая income-категория, не "Доход" |

#### Round 1D — Dead code cleanup

| | |
|---|---|
| 🔍 Root Cause | Мёртвые методы DAO/Repo (`getTransactionsByType`, `getMonthPairs`, `getAvailableYears`, `getCategoryTotalsByType*`), неиспользуемый `file_paths.xml`, отсутствующий `@OptIn` |
| 🔧 Fix | Удалены мёртвые методы и файл; добавлен `@OptIn(ExperimentalCoroutinesApi::class)` в `FinanceViewModel.kt`; удалён FileProvider из манифеста |
| 📡 Blast Zone | `TransactionDao.kt`, `TransactionRepository.kt`, `TransactionRepositoryImpl.kt`, `FinanceViewModel.kt`, `AndroidManifest.xml`, `res/xml/file_paths.xml` — все изменения только в неиспользуемом коде |
| ⚠️ Risks | Нет — все удалённые методы проверены на наличие callers через grep |
| ✅ How to Verify | `./gradlew assembleDebug` |

#### Round 2A — `collectAsState()` → `collectAsStateWithLifecycle()`

| | |
|---|---|
| 🔍 Root Cause | `collectAsState()` продолжает коллектить флоу в бэкграунде — лишние ресурсы |
| 🔧 Fix | 13 вызовов в 7 экранах заменены на lifecycle-aware версию |
| 📡 Blast Zone | Все экраны (`Dashboard.kt`, `HistoryScreen.kt`, `SearchScreen.kt`, `CategoriesScreen.kt`, `CategoryTransactionsScreen.kt`, `EditTransactionScreen.kt`, `SettingsScreen.kt`) |
| ⚠️ Risks | Нет — API идентичен, lifecycle-safe |
| ✅ How to Verify | Свернуть приложение → открыть → UI не лагает, данные те же |

#### Round 2B — Route strings → Screen sealed class

| | |
|---|---|
| 🔍 Root Cause | `navController.navigate("сырая_строка")` — нет compile-time safety, легко развалить при переименовании |
| 🔧 Fix | Добавлен `data class Screen.CategoryTransactions` + `routePattern` для NavGraph; все 9 navigate() заменены на `Screen.X.route` |
| 📡 Blast Zone | `navigation/Screen.kt`, `navigation/NavGraph.kt`, 5 файлов с navigate-вызовами |
| ⚠️ Risks | Route name encoding (`Uri.encode(name)`) — должен совпадать с decoded pattern в NavGraph |
| ✅ How to Verify | Перейти на каждый экран → корректный route |

#### Round 2C — `LocalElevations` удаление (reverted)

| | |
|---|---|
| 🔍 Root Cause | Случайно удалены `LocalElevations`, `FinanceTheme.elevations`, `elevations` — решили что они unused, но они нужны |
| 🔧 Fix | Восстановлены в полном объёме |
| 📡 Blast Zone | `ThemeLogic.kt` — только restored, сигнатуры не менялись |
| ⚠️ Risks | Нет после restore |
| ✅ How to Verify | `FinanceTheme.elevations` доступен в композалах |

#### Round 3A — `SimpleDateFormat` → `java.time` (3 файла)

| | |
|---|---|
| 🔍 Root Cause | Смесь `SimpleDateFormat`/`java.util.Date` и `java.time` — fragile timezone round-trip, разный формат дат |
| 🔧 Fix | `CategoryTransactionsScreen` → `formatDateTime()`; `CSVHelper` → `DateTimeFormatter`; `DateUtils` — добавлен `formatDateTime(millis)` |
| 📡 Blast Zone | `CategoryTransactionsScreen.kt`, `CSVHelper.kt`, `DateUtils.kt` |
| ⚠️ Risks | Форматные строки: `SimpleDateFormat("dd.MM.yy HH:mm")` vs `DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")` — формат **изменён** (другой разделитель, год 4 цифры). CSV меняет разделитель с `,` на `;` |
| ✅ How to Verify | Визуально проверить даты в CategoryTransactionsScreen; открыть CSV — даты в ISO-8601 |

#### Round 3B — ComponentPreview emoji

| | |
|---|---|
| 🔍 Root Cause | Нарушение AGENTS.md ("No emojis") |
| 🔧 Fix | `💰`/`💸` удалены из FilterChip |
| 📡 Blast Zone | `ComponentPreview.kt` — только Preview, production code не затронут |
| ⚠️ Risks | Нет |
| ✅ How to Verify | Preview не содержит emoji |

#### Elevation tokens — restore + apply

| | |
|---|---|
| 🔍 Root Cause | `FinanceTheme.elevations` был определён, но не применялся — везде hardcoded dp. Затем случайно удалён вместе с `LocalElevations` |
| 🔧 Fix | Восстановлены токены в `ThemeLogic.kt`; применены: `NavigationBarWithFab` → `elevations.none` (tonalElevation + FAB), `cellTable` → `elevations.xsmall` |
| 📡 Blast Zone | `ThemeLogic.kt`, `NavigationBarWithFab.kt`, `cellTable.kt` |
| ⚠️ Risks | Визуальное изменение, если hardcoded dp отличались от токенов. Проверено: `xsmall = 2.dp` — идентично прошлому |
| ✅ How to Verify | Визуально: NavigationBar без подложки, карточки с тенью 2dp |

### 2026-07-11 — Month name declension fix
- **Что:** `DateUtils.kt` — Calendar заменён на `java.time.*` для форматирования
- **Зачем:** месяц после числа в родительном падеже (Января, Февраля...)
- **Файлы:** `utils/DateUtils.kt`
- **Новое:** `getMonthNameGenitive(month)` через `DateTimeFormatter.ofPattern("d MMMM")`, `toLocalDate(millis)`
- **Детали:** `toHistoryDateLabel()` и `formatPeriodLabel()` теперь выводят "5 января" вместо "5 Январь". Сравнение дат через `LocalDate` — корректный переход через год
- **Known remaining:** Calendar всё ещё используется в time-math функциях (`startOfMonth`, `endOfMonth`) → см. #6

### 2026-07-11 — SQL aggregation (fix Dashboard stutter)
- **Что:** in-memory агрегация заменена на SQL-запросы в Room
- **Зачем:** устранение лагов и статтера при большом количестве транзакций
- **Файлы:** `TransactionDao.kt`, `TransactionRepository.kt`, `TransactionRepositoryImpl.kt`, `FinanceViewModel.kt`, `Dashboard.kt`, `History.kt`, `MonthYear.kt` (new), `CategoryTotalWithCount.kt` (new)
- **Новое:** DAO-методы `getMonthPairs()`, `getSumByTypeAndPeriod()`, `getCategoryTotalsWithCountForPeriod()`
- **Ключевое:** `monthPairs: StateFlow<List<MonthYear>?>` (nullable, `initialValue=null`), `allMonthsData` nullable — первый фрейм показывает `CircularProgressIndicator` вместо пустого списка
- **LazyColumn→Column** в Dashboard (~20 items max, nested scroll fix)
- **Known remaining:** `allTransactions` жив (только CSV export) → см. #1; 3N Room-флоу → см. #4

### 2026-07-11 — UI bugfixes + strings cleanup
- **Что:** исправлены баги UI и хардкодные строки
- **Файлы:** `BottomSheet.kt`, `NavigationBarWithFab.kt`, `CustomNavigationBar.kt`, `SettingsScreen.kt`, `strings.xml`
- **Изменения:**
  - BottomSheet: `content` — `ColumnScope.() -> Unit`
  - NavigationBarWithFab: `contentWindowInsets = systemBars.only(Bottom)` (статус-бар не закрашивается)
  - SettingsScreen: Snackbar → `context.getString(R.string...)`
  - `strings.xml`: добавлены `expenses_label`, `transactions_count`, `settings_import_error`
- **FormatUtils:** `Locale("ru")` → `Locale.forLanguageTag("ru")`, `String.format(Locale.US, ...)`

### 2026-07-14 — Safe-fix batch (parallel build, dead data, LazyColumn items)
- **Зачем:** устранение deprecation-предупреждений, мёртвого кода, багов LazyColumn
- **Файлы:** `gradle.properties`, `AndroidManifest.xml`, `TransactionRepositoryImpl.kt`, `TransactionDao.kt`, `CategoriesScreen.kt`, `CategoryTransactionsScreen.kt`
- **Изменения:**
  - `gradle.properties`: `org.gradle.parallel=true`, `android.nonTransitiveRClass=true`, `android.suppressUnsupportedCompileSdk=36`
  - `AndroidManifest.xml`: удалены `READ_MEDIA_IMAGES`/`READ_MEDIA_VIDEO` (не используются)
  - `TransactionRepositoryImpl.kt`: удалены `allCategories` StateFlow + `categoryDao`
  - `TransactionDao.kt`: удалён `getAllCategories()` (мёртвый DAO-метод)
  - `CategoriesScreen.kt`/`CategoryTransactionsScreen.kt`: `item{}` → `items()` в LazyColumn

### 2026-07-14 — URL encoding fix (Dashboard category nav)
- **Зачем:** категории с пробелами/кириллицей вызывали 404 при навигации
- **Файлы:** `Dashboard.kt`
- **Изменение:** `URLEncoder.encode(name, "UTF-8")` → `Uri.encode(name)`

### 2026-07-14 — EditTransactionScreen rework
- **Зачем:** редизайн экрана редактирования транзакции (удалён delete, unified categories, date picker, pinned buttons)
- **Файлы:** `EditTransactionScreen.kt`, `strings.xml`
- **Изменения:**
  - Удалена кнопка DeleteTransaction
  - Заменены FilterChip + ChipFlow на единый ChipFlow (тип выводится из категории при сохранении)
  - DatePicker: только дата (без времени), формат `toHistoryDateLabel`
  - Amount: ввод через `formatAmountEdit`/`parseAmountEdit` (русская локаль)
  - Кнопки перенесены в `Scaffold.bottomBar` (full-width, закреплены)
  - `strings.xml`: добавлены `select_date` + `transaction_delete_error`

### 2026-07-14 — Button component system + migration round 1 (Button + ButtonBar + ShimmerEffect)
- **Зачем:** единая система кнопок для всего приложения (унификация стиля, размеров, состояний)
- **Новые файлы:**
  - `components/button.kt` — `Button` composable (S/M/L, PRIMARY/SECONDARY, shimmer skeleton, loading spinner, icon slot)
  - `components/ButtonBar.kt` — `ButtonBar` (Column/Row с primary/secondary + BarBackground + BarOrientation)
  - `utils/ShimmerEffect.kt` — `Modifier.shimmer()` (анимированный градиент)
- **Миграция (8 файлов, round 1):**
  - `EditTransactionScreen.kt` — Row(OutlinedButton+Button) → ButtonBar(SEMI_TRANSPARENT) + DatePickerDialog → UniversalBottomSheet/ButtonBar(HORIZONTAL)
  - `EditCategoryScreen.kt` — Row(TextButton+Button) → ButtonBar + Button(M)→L + удалён `.padding(16.dp)` родителя
  - `CategoriesScreen.kt` — standalone Button → ButtonBar wrapper
  - `AddTransaction.kt` — Material3 Button → Button(L, PRIMARY) + перенос в `Scaffold.bottomBar` с `imePadding()`
  - `AddCategoryScreen.kt` — Material3 Button → Button(L, PRIMARY)
  - `SettingsScreen.kt` — 3× Material3 Button → Button(M, PRIMARY/Primary+overrideColor)
  - `History.kt` — Material3 Button + TextButton Row → ButtonBar(HORIZONTAL)
  - `EmptyState.kt` — Material3 Button → Button(S, PRIMARY)
- **Дополнительно:**
  - `FormatUtils.kt:111` — `parseAmountEdit` regex чистит NBSP (`\u00A0`), исправлен баг "save button silently fails"
  - `Button` default `modifier` = `Modifier.fillMaxWidth()` (History.kt переопределяет `wrapContentWidth`)
  - `ButtonBar.HORIZONTAL` — `Row` с `Box(Modifier.weight(1f))`, `Arrangement.spacedBy(8.dp)`
- **Ключевое:** убраны `ButtonDefaults`, `Modifier.fillMaxWidth().height(56.dp)`, `OutlinedButton`, `TextButton` (кроме History type picker). Все кнопки проходят через единый компонент.
- **SettingsScreen** — не тронут (перенесён в будущее)
- **`Button` API:** `onClick, modifier, size (S/M/L), variant (PRIMARY/SECONDARY), enabled, isLoading, showSkeleton, containerColor, contentColor, icon?, content`

### 2026-07-14 — Launcher icon + EditCategoryScreen fix
- **Лаунчер-иконка:** PNG-лого (108×108) на фон `#BDF741`. Удалён старый вектор Android-листа, удалены неиспользуемые растровые fallback (minSdk=26 — только adaptive-icon).
- **EditCategoryScreen:** ButtonBar перенесён из scrollable Column → `Scaffold.bottomBar` с `BarBackground.SEMI_TRANSPARENT`. Возвращён `.padding(16.dp)` на content Column (потерян при предыдущей миграции). Макет повторяет EditTransactionScreen.
- **Файлы:** `res/drawable/ic_launcher_foreground.png` (new), `res/drawable/ic_launcher_foreground.xml` (deleted), `res/drawable/ic_launcher_background.xml` (color → `#BDF741`), `mipmap-anydpi/*.xml` (восстановлены, monochrome удалён), 10 `mipmap-*/ic_launcher*.webp` (deleted), `screens/EditCategoryScreen.kt` (layout fix)

### 2026-07-14 — Component audit fixes: LocalTextStyle, theme tokens, hardcoded strings
- **Зачем:** устранение всех выявленных при аудите несоответствий (LocalTextStyle enforcement, theme tokens вместо raw colors, hardcoded строки, SettingsScreen TopAppBar)
- **Новые/изменённые файлы:**
  - `components/button.kt` — `size.typography` теперь принудительно применяется через `CompositionLocalProvider(LocalTextStyle provides size.typography)` — callers не должны задавать fontSize/fontWeight
  - `components/Chip.kt` — 14.sp + FontWeight.Bold/Normal → `caption_strong`/`caption` typography
  - `components/NavBarSearch.kt` — default placeholder `String` → `""` (caller передаёт стринговый ресурс)
  - `components/NavigationBarWithFab.kt` — `Color.White` → `FinanceTheme.colors.brandOnDefault` для FAB contentColor
  - `components/cellTable.kt` — `Color(0xFFFF9800)` → `FinanceTheme.colors.warningDefault` для tagColor
  - `screens/AddTransaction.kt` — удалён emoji `💰`, удалены `fontSize=16.sp` + `fontWeight=FontWeight.Bold` на save button
  - `screens/CategoriesScreen.kt` — удалены `fontSize=16.sp` + `fontWeight=FontWeight.Medium` на add button
  - `screens/SettingsScreen.kt` — `TopAppBar` → `CustomNavigationBar`, удалён `fontWeight=FontWeight.Bold` на двух h4
  - `screens/CategoryTransactionsScreen.kt` — `"Итого:"` → `stringResource(R.string.category_total)`
  - `res/values/strings.xml` — добавлен `category_total`
  - Удалён `import androidx.compose.ui.text.font.FontWeight` из SettingsScreen (unused после правок)

### 2026-07-14 — FAB в Scaffold.floatingActionButton + launchSingleTop для всех navigate
- **Зачем:** FAB был вставлен в `forEachIndexed` между NavigationBarItem — на разных экранах раскладка ломалась. + Быстрое нажатие на кнопку добавления открывало 10 экранов.
- **Фикс:**
  - `AnimatedFab` перенесён в `Box(Modifier.fillMaxWidth())` внутри `bottomBar` — `NavigationBar` (BottomCenter) + `AnimatedFab` (TopCenter) — Alfa-Bank стиль.
  - Удалена анимация (scale, interactionSource, pressed state) — не нужна. `floatingActionButton` убран из Scaffold.
  - `launchSingleTop = true` добавлен во все 9 `navigate()` вызовов, где его не было (AddTransaction, AddCategory, Search, Categories, Settings, EditTransaction ×3, EditCategory, CategoryTransactions).
- **Файлы:** `components/NavigationBarWithFab.kt`, `FinanceTrackerApp.kt`, `screens/Dashboard.kt`, `screens/History.kt`, `screens/SearchScreen.kt`, `screens/CategoriesScreen.kt`, `screens/CategoryTransactionsScreen.kt`

### 2026-07-14 — 4 таба + архитектурный рефакторинг NavigationBar
- **Зачем:** перейти от 2 табов к 4 (Обзор, История, Финансы, Настройки). Главные экраны с NavigationBar, дочерние — на весь экран без NavigationBar. SettingsScreen — таб вместо дочернего экрана.
- **Изменения:**
  - `NavigationBarWithFab.kt` — убран `Scaffold`. `MainNavigationBar` теперь только bottomBar (Box + NavigationBar + FAB), без обёртки контента. Добавлен параметр `showFab`. `bottomNavItems` = 4 экрана.
  - `FinanceTrackerApp.kt` — новый layout: `Scaffold` с условным `bottomBar = MainNavigationBar` (только для главных экранов). `contentWindowInsets = (0,0,0,0)` — дочерние экраны сами управляют insets. `isMainScreen`/`showFab` по текущему роуту.
  - `Screen.kt` — добавлен `Goals` ("Финансы", `Icons.Default.AccountBalance`)
  - `NavGraph.kt` — добавлен `composable(Screen.Goals.route) { GoalsScreen() }`
  - `screens/GoalsScreen.kt` — новый placeholder с заголовком "Финансы" и текстом "Цели и долги — скоро"
  - `screens/SettingsScreen.kt` — убран `Scaffold` + `CustomNavigationBar` + `BackIcon` (Settings теперь таб, назад не требуется). Заголовок inline-текстом. Удалён `NavController` параметр.
  - `strings.xml` — добавлены `goals_title`, `goals_placeholder`
- **Файлы:** `components/NavigationBarWithFab.kt`, `FinanceTrackerApp.kt`, `navigation/Screen.kt`, `navigation/NavGraph.kt`, `screens/GoalsScreen.kt` (new), `screens/SettingsScreen.kt`, `res/values/strings.xml`

### 2026-07-14 — NavigationBar center button + top-bar unification
- **Зачем:** FAB заменён на центральную brand-кнопку в NavigationBar, унификация top-bar на всех 4 табах, fix contentWindowInsets
- **Изменения:**
  - `NavigationBarWithFab.kt` — удалён Box+FAB+`AnimatedFab`+`showFab`, добавлен 5-й `NavigationBarItem` (center button, brand-colored, `selected=false`, `indicatorColor=Transparent`, `label=null`)
  - `FinanceTrackerApp.kt` — удалены `fabRoutes`+`showFab`
  - `screens/GoalsScreen.kt` — обёрнут в `Scaffold` + `CustomNavigationBar(title="Финансы")` + `contentWindowInsets`
  - `screens/SettingsScreen.kt` — обёрнут в `Scaffold` + `CustomNavigationBar(title="Настройки")` + `contentWindowInsets`; удалён inline h2-заголовок
  - `screens/Dashboard.kt` — добавлен `contentWindowInsets`
  - `screens/History.kt` — добавлен `contentWindowInsets`
- **Risks:** 5 items в NavigationBar на узких экранах; Settings заголовок h5 вместо h2 (сознательно)

### 2026-07-14 — LazyColumn contentType (backlog #2.1)
- **Зачем:** оптимизация анимаций в LazyColumn — Compose знает, что все элементы однотипны
- **Изменения:**
  - `CategoryTransactionsScreen.kt:129` — `items(transactions, key, contentType = { "transaction" })`
  - `CategoriesScreen.kt:80` — `items(allCategories, key, contentType = { "category" })`
- **Risks:** нет — `contentType` не влияет на отображение, только на animation-оптимизации

### 2026-07-14 — Security/code review batch: CancellationException, NPE, repeatOnLifecycle
- **Зачем:** устранение CRITICAL и HIGH issues, найденных kotlin-reviewer
- **Изменения:**
  - C1 **CancellationException**: `TransactionRepositoryImpl.kt` — 8 `.catch{}` блоков, `CategoryRepositoryImpl.kt` — 2 `.catch{}` блока; добавлен `if (e is CancellationException) throw e` в начало каждого
  - C2 **NPE на InputStream**: `SettingsScreen.kt:63-66` — `openInputStream()!!` → `openInputStream() ?: run { showError; return@launch }`
  - H1 **repeatOnLifecycle**: `FinanceTrackerApp.kt:41-55` — два `LaunchedEffect` обёрнуты в `lifecycleOwner.lifecycle.repeatOnLifecycle(STARTED)`; остановка сбора событий в бэкграунде
- **Risks:**
  - C1 — минимальный, меняется только прокидывание исключения
  - C2 — минимальный, ранний return при null URI
  - H1 — события Snackbar не показываются, пока lifecycle < STARTED (корректно)

### 2026-07-14 — MEDIUM fix batch: NavBar on Add, NPE guards, DB singleton, logging
- **Зачем:** устранение MEDIUM issues из код-ревью + NavBar для AddTransaction
- **Изменения:**
  - **M0** — `FinanceTrackerApp.kt`: `Screen.AddTransaction.route` добавлен в `mainRoutes` — NavigationBar отображается на экране добавления операции
  - **M1** — `NavigationBarWithFab.kt:40`: `screen.icon!!` → `screen.icon ?: Icons.Default.Add` (safe fallback)
  - **M2** — `EditTransactionScreen.kt:103-111`: `transaction!!.copy(...)` → `transaction?.let { t -> t.copy(...) }` (guard)
  - **M4** — `FinanceDatabase.kt`: удалён ручной singleton (`@Volatile INSTANCE`, `getDatabase()`). Миграции и callback — non-private в companion. `AppModule.kt`: `Room.databaseBuilder()` напрямую
  - **M6** — `CSVHelper.kt` (3 вызова), `SettingsScreen.kt` (2 вызова): `e.printStackTrace()` → `logger.log(Level.SEVERE/WARNING, ...)`
- **Risks:**
  - M0 — двойной bottomBar на AddTransaction (ButtonBar + NavBar), визуально нормально
  - M1 — `Icons.Default.Add` как fallback, не будет показан (у всех табов есть иконки)
  - M2 — `?.let` безопасен, кнопка не видна без `loaded`
  - M4 — миграции вынесены в companion без `private`, AppModule ссылается через `FinanceDatabase.Companion.*`
  - M6 — только замена вывода ошибки, логика не меняется

### 2026-07-14 — Quick-fix batch: FQN, import, avatar, remember key
- **Зачем:** чистка кода, backlog #6.1
- **Изменения:**
  - `CategoryTransactionsScreen.kt:92` — FQN `androidx.compose.foundation.shape.RoundedCornerShape` → `RoundedCornerShape` (импорт уже был)
  - `SearchScreen.kt:28` — удалён unused import `availableIcons`
  - `res/drawable/test_avatar.png` — удалён (9KB, backlog #6.1)
  - `Dashboard.kt:127` — удалена ссылка на `R.drawable.test_avatar` в Avatar (imageRes nullable)
  - `ComponentPreview.kt:83` — удалена ссылка на `R.drawable.test_avatar` в Avatar
  - `Dashboard.kt:125-136` — удалён `leftAvatar = { Avatar(...) }` (аватар отключён)
  - `History.kt:233` — `remember(pagedTransactions.itemCount)` → `remember(pagedTransactions.itemSnapshotList)` (точный пересчёт dayGroups)
- **Risks:** Avatar показывает букву "U" вместо изображения (стандартный fallback)
