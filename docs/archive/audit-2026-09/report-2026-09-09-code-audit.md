# Код-аудит 2026-09-09 — «слепой» подход

Методология: проект исследован как неизвестный — документация не считается источником правды, код был прочитан вслепую. Документация (`AGENTS.md`, `docs/about.md`, `docs/history.md`, `docs/backlog.md`) — объект проверки, не ввод.

- **Объём:** 104 файла `app/src/main` + 16 unit-файлов (136 `@Test`) + 6 androidTest (37 `@Test`).
- **Процесс:** Phase 0 Discovery (карта из кода, `.superpowers/audit/discovery.md`) → 5 параллельных волн (T0 docs, T1 dead-code, T2 state/data, T3 perf, T4 a11y/UX) → консолидация.
- **Верификация:** статический анализ + `:app:compileDebugKotlin` (0 unused-import warnings). Базовые тесты не гонялись (аудит read-only); правок в код не вносилось.
- **Точка проверки:** HEAD `078ea0d`.

Итог по приоритетам (после дедупликации, без дублей backlog):

| Приоритет | T0 doc | T1 dead | T2 state | T3 perf | T4 a11y | Итог |
|---|---|---|---|---|---|---|
| Critical | — | — | 0 | 1 | 1 | **2** |
| Important/Major | 4 | 1 | 3 | 3 | 3 | **14** |
| Minor/Info | 10 | 9 | 8 | 8 | 6 | **41** |

---

## Critical

### CR-1 (T4) Swipe-actions недоступны для TalkBack/клавиатуры — 5 экранов
- **Файл:** `ui/components/SwipeButtonLayoutBase.kt:158-179` (drag-жест + offset); бласт-зона: `History.kt:316`, `SearchScreen.kt:172`, `GoalTransactionsScreen.kt:183`, `CategoryTransactionsScreen.kt:288`, `GoalsScreen.kt:86`.
- **Что:** единственный путь к Edit/Delete — `detectHorizontalDragGestures`. Нет `semantics { customActions }`, нет long-press/клавиатурной альтернативы. Раскрытые кнопки (104-150) имеют `contentDescription`, но TalkBack-фокусом недостижимы — невидимые оверлеи.
- **Влияние:** базовые CRUD-действия невозможны для незрячих пользователей на 5 экранах — это основной путь приложения.
- **Фикс-идея:** `semantics { customActions }` («Редактировать»/«Удалить») + `Role.Button` на жестовой поверхности, либо long-press-меню; визуальный свайп сохранить.
- **Проверка на устройстве:** TalkBack-проход.

### CR-2 (T3) SearchScreen рендерит весь результат не-лениво, без пагинации
- **Файлы:** `screens/SearchScreen.kt:139-187` (карточки групп 153-186).
- **Что:** каждая дата-группа — один LazyColumn-item с `Column { transactions.forEach { SwipeTransactionRow } }` — все строки результата компоузятся/мерятся сразу. FTS-запрос строит `word*`-префиксы для каждого слова (`TransactionRepositoryImpl.kt:70-73`), широкий запрос после импортированной истории даёт сотни–тысячи строк.
- **Фикс-идея:** PagingSource по FTS или плоский LazyColumn с `key = transaction.id` и sticky-заголовками.

---

## Important / Major

### IM-1 (T2) 10.1: LoadingBlock при пустом периоде — подтверждён в ДВУХ файлах
- **Файлы:** `screens/CategoryTransactionsScreen.kt:109-114`, `screens/GoalTransactionsScreen.kt:71-76`.
- **Что:** `snapshotFlow { transactions }.drop(1)` отбрасывает первую эмиссию Room; для пустого периода эмиссий больше нет (`emptyList == emptyList`) → `loaded` навсегда `false`, EmptyState недостижим.
- **Фикс:** убрать `.drop(1)` (первая эмиссия Room уже реальные данные). Backlog `10.1` открыт — обновить описание на оба файла.

### IM-2 (T2) Backup round-trip теряет время → ре-импорт дублирует транзакции
- **Файлы:** `utils/BackupManager.kt:56-60,145`, `utils/CSVHelper.kt:189-202,243-253`, `viewmodels/BackupViewModel.kt:209-221`.
- **Что:** JSON экспортирует `LocalDate` (00:00), CSV — `dd.MM.yyyy HH:mm`. IMPORT-режим шьёт `Transaction` с обрезанным `date`, а дедуп `countByUnique(date, amount, category, note)` (уникальный индекс `MIGRATION_8_9`) сравнивает по epoch → строки дневного времени не совпадают → дубликаты на том же устройстве. RESTORE не страдает (очищает первым).
- **Фикс:** сохранять полный timestamp (JSON — raw millis; CSV — до секунд) либо дедупить по date-normalized ключу.
- **Runtime-dependent:** любая транзакция не ровно в полночь.

### IM-3 (T2) CSV-импорт молча подменяет битые даты «текущим моментом»
- **Файл:** `utils/CSVHelper.kt:195-201`.
- **Что:** `parseDate` при исключении возвращает `System.currentTimeMillis()`; `parseAmount` — `0.0`. Операция отчитывается об успехе, без предупреждений. JSON-путь, наоборот, кидает исключение и валит весь импорт.
- **Фикс:** валидировать строки и падать loud (кол-во ошибок в отчёте), а не подставлять «сейчас».

### IM-4 (T3) История: целый день в одном не-ленивом item
- **Файл:** `screens/History.kt:307-326` (карточка = `Column { group.transactions.forEach { SwipeTransactionRow } }`, без ключей).
- **Что:** в загруженный день сотни строк проходят measure/layout на главном потоке. Эскалируется до Critical на импортированных данных.
- **Фикс:** каждой транзакции — свой keyed LazyColumn-item, день — отдельный header-item.

### IM-5 (T3) Dashboard пересобирает списки всех месяцев/лет в композиции
- **Файл:** `screens/Dashboard.kt:98-128` (`remember(monthSummaryList, catMap)`/`remember(yearSummaryList, catMap)`).
- **Что:** при каждой эмиссии `allMonthsData` (любое изменение операции) на главном потоке перестраиваются merged/sorted списки для ВСЕХ периодов, хотя виден один. Несколько тысяч аллокаций на UI-потоке.
- **Фикс:** лениво считать видимую страницу в pager-лямбде или агрегировать в VM на `Dispatchers.Default`.

### IM-6 (T3) Backup импорт/восстановление — построчные INSERT
- **Файлы:** `viewmodels/BackupViewModel.kt:158-169,209-221`; неиспользуемый батч `TransactionDao.kt:19-21` `insertAllOrIgnore`.
- **Что:** RESTORE — insert на строку, IMPORT — `countByUnique` + insert на строку (2 сериализованных round-trip). 10 МБ бекапа = минуты.
- **Фикс:** пакетная вставка в одной транзакции (RESTORE), bulk-дедуп (IMPORT).

### IM-7 (T1) Мёртвый вертикальный срез «произвольный период» (VM+repo+DAO)
- **Файлы:** `viewmodels/FinanceViewModel.kt:125,140,143` (`getCategoryTotalsForPeriod`/`getPeriodIncome`/`getPeriodExpense` — 0 вызовов) → `data/TransactionRepository.kt:18-19`, `TransactionRepositoryImpl.kt:89,93` → `TransactionDao.kt:94,106` (`getCategoryTotalsWithCountForPeriod` — без тестов и продушных вызовов; `getSumByTypeAndPeriod` жив только DAO-тестом `TransactionDaoTest.kt:107`).
- **Фикс:** удалить срез; `getPeriodSummary`/`getMonthTotals`/`getMonthCategoryTotals` сохранить.

### IM-8 (T4) Кастомные выбор-контролы не отдают checked/selected в семантику
- **Файлы:** `ui/components/Switch.kt:63`, `Checkbox.kt:68`, `RadioButton.kt:56` — `role` есть, а `toggleable`/`stateDescription` нет (эталон есть: `ui/components/AccordionItem.kt:54-64`).
- **Влияние:** TalkBack не озвучивает вкл/выкл ~6 контролов в Настройках/бэкапе.
- **Фикс:** `toggleable(role=…)` или `stateDescription = if (checked) "Вкл" else "Выкл"`.
- **Проверка на устройстве:** announcement text.

### IM-9 (T4) Chip: роль на родителе, действие на ребёнке, reset 16dp
- **Файл:** `ui/components/Chip.kt`:55,111 (role на `Row`), 69,131 (`clickable` на Text), 80-86/140-146 (reset-иконка `size(16.dp)` без мин. тач-таргета), selected только цветом/жирностью.
- **Влияние:** фокус на «кнопке» без действия, двойной тап может ничего не делать; reset-таргет < 44dp.
- **Фикс:** `toggleable`+`selected` на том же узле, где `clickable`; reset — `IconButton` ≥ 48dp.

### IM-10 (T4) SegmentedControl: активный таб не озвучивается
- **Файл:** `ui/components/SegmentedControl.kt:86` (только `role = Role.Tab`, без `selected`). Используется на Dashboard (День/Неделя/Месяц) и в фильтрах History.
- **Фикс:** `Modifier.selectable(selected = index == selectedIndex, role = Role.Tab)` либо `semantics { selected }`.

### IM-11 (T0) AGENTS.md описывает архитектуру, которой нет
- `BaseViewModel`+`Channel<UiEvent>` не существует; события — синглтон `EventHelper` (`utils/EventHelper.kt:10-16`), коллект в `ui/components/Snackbar.kt:36-46`, не в `FinanceTrackerApp.kt`.
- «No DataStore» ложно: `data/UserPreferencesRepository.kt:16-51` + `di/AppModule.kt:94-96`.
- «Одна VM на экран / один StateFlow<UiState>» ложно: 17 экранов на 6 VM, мульти-флоу (`FinanceViewModel.kt:53,83`), класса `UiState` нет. (Осознанное отклонение — backlog 2.1 wontfix, но доки не поправлены.)
- См. раздел «Документация» ниже.

---

## Minor (52 после дедупликации — полный список в исходных файлах волн)

### T2 — состояние и данные
- **m5 (T2)** `Dashboard.kt:139-145`: `autoScrolled` = `rememberSaveable` срабатывает раз за сессию — переключение Сегмента Месяцы/Годы и повторный вход открывают pager на странице 0 (`rememberPagerState(initialPage = 0)`), т.е. старейшем месяце. (Нюанс фикса `bd4e9ee`: ротация ок, но таб-переключение/повторный вход — регрессия.) Фикс-идея: сбрасывать `autoScrolled = false` при смене сегмента.
- **m6 (T2)** `SearchScreen.kt:66-72,119`: проскакивает перерисовка результатов ПРЕДЫДУЩЕГО запроса под новым (guard `searchQuery == debouncedQuery` становится true до эмиссии Room).
- **m7 (T2)** `utils/EventHelper.kt:14-16` + `Snackbar.kt:36-46`: `trySend` игнорируется, `collectLatest` рвёт в-flight `delay(2s)` — в очередях сообщения теряются/заменяются.
- **m8 (T2)** `ui/components/SwipeButtonLayoutBase.kt:157-179`: `pointerInput(Unit)` захватывает `swipeKey` в момент запуска; при reuse слота LazyColumn свайп может раскрыть/схлопнуть чужой ключ. Confidence: medium.
- **m9+m12 (T2)** дубликаты имён категорий: `ui/CategoryVisuals.kt:24-33`, `Dashboard.kt:84-94`, `CategoryTransactionsScreen.kt:85-87` — нет уникального индекса на `name`, `associate { name → … }` берёт последнего; lookup `find { name == }` — произвольный. Runtime-dependent на наличие дублей.
- **m10 (T2)** `data/GoalDao.kt:44`, `GoalsViewModel.kt:46-60`: прогресс цели считает только точное равенство `note == keyword`, а категории матчатся `contains` — прогресс тихо занижается. Runtime-dependent.
- **m4 (T2)** `utils/CSVHelper.kt:151`: экспорт CSV на Android < Q (`saveToDownloadsOld`) вообще не пишет GOALS. JSON не страдает.
- **m11 (T2)** = backlog 3.8 (wontfix) — дубль, новых действий нет.

### T3 — производительность
- **p5** `History.kt:292`: ключи день-групп — `group.firstIndex`; вставка сверху сдвигает ВСЕ ключи → рекомпоз всего видимого списка.
- **p6** `History.kt:247-280`: перегруппировка всего снапшота на каждую пагинацию (O(loaded itemCount) + `toList()`).
- **p7** `DateUtils.kt:21-25,162-176` через `SearchScreen.kt:198`, `History.kt:255`: `toHistoryDateLabel` создаёт `LocalDate.now()/of(...)` + форматтер на элемент. Фикс: предвычисленный список 12 генитивов + кэш «сегодня».
- **p8** `ui/theme/Theme.kt:131-184`: `elevationShadow` на каждый ряд карточки пересоздаёт `Modifier.shadow` + `ShadowColor.copy` (в светлой теме ещё и real shadow render). Фикс: remember/хойст модификатора.
- **p9** `EditTransactionScreen.kt:145` (Regex на каждую клавишу), `AddTransaction.kt:61,123`, `TransactionRepositoryImpl.kt:71-72`: regex пере-компилируются. Фикс: top-level `val`.
- **p10** `viewmodels/FinanceViewModel.kt:149-157`: `cachedIn(viewModelScope)` хранит paging-сессию на каждый фильтр до смерти activity.
- **p11** `AddTransaction.kt:160-168`: авто-определение категории пере-сканит все категории/ключевые слова на каждую клавишу. Фикс: предвычисленный lowercase-индекс.
- **p12** `CategoryTransactionsScreen.kt:278-302`: раскрытый бакет «Другое» — `forEach { SwipeTransactionRow }` в Column (потенциально сотни строк). Фикс: лениво/«показать ещё N».

### T4 — a11y/UX
- **MI-1** ProgressBar (`ProgressBar.kt:37-50`) и DonutChart (`DonutChart.kt:36-62`) без `progressSemantics`/описания (данные дублируются соседним текстом — восстановимо).
- **MI-2** Таргеты < 48dp: `UniversalCell.kt:130` (36dp delete), `Avatar.kt:38,85-87` (40dp), `EmptyState.kt:79` (`ButtonSize.S` = 40dp).
- **MI-3** `AddTransaction.kt:272-275`: поле суммы `KeyboardType.Text`/`singleLine=false` (несогласовано с `EditTransactionScreen.kt:151-153`).
- **MI-4** Хардкод-строки: `navigation/Screen.kt:13-19` (лайблы табов, рендер `NavigationBarWithFab.kt:42-43`), `DateUtils.kt:14-18,28-30,101-102,167-168` («Сегодня»/«Вчера» + названия месяцев), `FormatUtils.kt:6` («опер.»), данные: `FinanceDatabase.kt:21` («Доход»), `TransactionDao.kt:179` («Без категории»), `NoteBuckets.kt:21` («Другое»; на экране переопределяется `stringResource` — `CategoryTransactionsScreen.kt:128`). **Противоречит backlog 3.1 «0 хардкодов в production»** — см. раздел документов.
- **MI-5** `UniversalCell.kt:122-124,145-163` (`CellTag`): светлая тема ~4.3-4.8:1 (граница AA), тёмная `#8A3800` на near-black ≈ 2.3:1 — провал AA. Deferred (устройство).
- **MI-6** `Avatar.kt:40,47-73`: `brandDefault` на `Gray80` ≈ 3.8:1 — ниже AA для caption. Deferred.

### T1 — мёртвый код
- **d1** `FormatUtils.kt:118` `formatCount` + `:6` `DEFAULT_UNIT` — только тесты.
- **d2** `FormatUtils.kt:71,88` `formatNumber`/`formatPercent` — 0 production-вызовов (только тесты).
- **d3** `ui/components/Icon.kt:18` — самописная обёртка `Icon` не импортируется нигде; все `Icon(` → material3 (доказательство: `UniversalCell.kt:171` позиционный `null` не скомпилился бы против неё).
- **d4** `ui/components/Informer.kt:38` + `InformerType` — только собственные `@Preview`.
- **d5** 8 неиспользуемых строк: `settings_export_progress`, `settings_import_progress`, `settings_import_all_duplicates`, `error_unknown`, `expenses_label`, `transactions_count`, `category_total`, `goals_placeholder`. (`settings_import_all_duplicates` и `transactions_count` похожи на несостоявшуюся проводку — проверить BackupManager перед удалением.)
- **d6** `res/values/colors.xml:3-9` — 8 шаблонных цветов без ссылок (удалять после lint: `values-night`/merged-manifest).
- **d7** `res/xml/backup_rules.xml`, `data_extraction_rules.xml` — не подключены (allowBackup=false), шаблонные остатки.
- **d8** `java.util.logging` в проде (`RepositoryFlow.kt:7-8,17`, репо `:8,14`, `BackupManager.kt:20,24`, `CSVHelper.kt:18,28`, `BackupViewModel.kt:27,43`, `BackupScreen.kt:54-56`) — на Android молчит без кастомного handler. Кандидат, не runtime-проверен.

---

## Документация (T0) — расхождения с кодом

| ID | Что не так | Severity |
|---|---|---|
| F1 | AGENTS.md «BaseViewModel + Channel<UiEvent> в FinanceTrackerApp» — класса нет; дух — `EventHelper` + коллект в `Snackbar.kt:36-46` | Major |
| F2 | AGENTS.md «No DataStore» — ложно, приложение живёт на нём (тема+приватность) | Major |
| F3 | AGENTS.md «Одна VM на экран / один StateFlow<UiState>» — 17 экранов/6 VM, мульти-флоу, UiState не существует | Major |
| F7 | about.md навигация: «8 маршрутов/13 экранов», route `dashboard` (реально `overview`), `category_transactions/{categoryId}` (реально `{name}/{year}/{month}`), Settings←`BackupViewModel` (реально `SettingsViewModel`); Backup/About/Theme/GoalTransactions отсутствуют | Major |
| F8 | about.md шрифт NunitoSans — в проекте только `onest.ttf` (`ui/theme/Type.kt:10-12`) | Major |
| F4 | AGENTS.md «все через collectAsStateWithLifecycle» — 2 исключения: `MainActivity.kt:40`, `ThemeScreen.kt:45` | Minor |
| F5 | ui/components: AGENTS.md «29 файлов» — реально 35 | Minor |
| F6 | AGENTS.md тесты «90/9 наборов ~30 inst» — реально 136/16 и 37/6 | Minor |
| F9 | about.md «22 reusable components» — реально 35 | Minor |
| F10 | about.md «Deferred: rememberSaveable для форм» — реализовано (backlog 5.1 done) | Minor |
| F11 | about.md «Unit ~52» — реально 136 | Minor |
| F12 | backlog 9.3 «Search автофокус: idea» — реализован (`SearchScreen.kt:59-63,89`, `NavBarSearch.kt`) | Minor |
| F13 | backlog 10.2: описание фикса `listSaver<SnapshotStateList>` устарело — заменено per-card `expanded` Boolean (`CategoryTransactionsScreen.kt:266`) | Info |
| F14 | AGENTS.md пример `CurrencyExtensions.kt` — файла нет (illustrative) | Info |
| F15 | about.md «SemanticColors 70+» — реально 65 | Info |
| + | backlog 3.1 «0 хардкодов в production» — противоречие: навигационные лейблы `Screen.kt:13-19`, месяцы/«Сегодня» в DateUtils, «Доход»/«Без категории», «опер.» (см. T4-MI-4) | Minor |

**Подтверждено (верно):** 9 миграций 1→10 v-в-в соответствуют about.md; все миграции Room; FTS4 + unicode61 + триггеры в `MIGRATION_6_7`; Repository pattern; «no use cases»; Hilt/KSP; строки без кириллицы в screens-файлах; все закрытые backlog-пункты подтверждены кодом (1.1-1.5, 3.6, 5.1, 8.1-8.4, 9.20, 6.5); открытый 10.1 подтверждён.

**Отклонения, зафиксированные в backlog:** F2 суммируется с отмеченным отклонением 8.1 (DataStore согласован пользователем — надо внести в AGENTS.md). F3, F7, F8 — доки не отражают известные решения/реальность.

---

## Что требует устройства (deferred)

- CR-1 — TalkBack-проход по свайп-строкам.
- IM-8/9/10, MI-5/MI-6 — реальные announcements/контраст/focus.
- Font scale 2.0 — клиппинг в фикс.высотах (`UniversalCell`, DonutChart 180dp, Chip).
- IME-перекрытие с `adjustResize`+`imePadding` на малых экранах.
- d6/d7 — `./gradlew lint` перед удалением ресурсов (AAPT-merge, values-night).
- Оттенки категорий в тёмной теме — backlog 8.2.

## Как фиксить дальше

Формат: один фикс = одно действие по safe-fix; фиксы только по команде пользователя. Приоритеты:
1. 10.1 LoadingBlock (2 файла, убрать `.drop(1)`) — quick-fix.
2. IM-3 CSV-даты → не подставлять `now()`; IM-2 полные timestamps в бекапах/дедуп по нормализованной дате.
3. IM-7 удаление мёртвого среза; d1-d7 чистка мёртвого кода (после lint).
4. IM-4/IM-5/IM-6 — пересборка списков (пагинация/ленивость/батч-вставка).
5. CR-1/IM-8/9/10 — a11y-семантика.
6. Документация (раздел T0) — правки AGENTS.md/about.md/backlog.

## Исходные файлы волн
`.superpowers/audit/t0-docs.md`, `t1-deadcode.md`, `t2-state.md`, `t3-perf.md`, `t4-a11y.md`, `discovery.md` — рабочие материалы аудита, полные детали и evidence там.