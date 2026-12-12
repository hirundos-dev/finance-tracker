# Backlog — архив закрытых пунктов

> Перенесено из `docs/backlog.md` при чистке (2026-12-03): пункты со статусом `done` / `closed`.

## 1. Security & Data Protection

### 1.1 Backup rules — allowBackup=true, пустые экслады
**Status:** done
**Источник:** security-review

**Проблема:** `allowBackup=true` + пустые `data_extraction_rules.xml`/`backup_rules.xml` — любой с ADB вытягивает всю БД.

**Fix:**
```xml
<application android:allowBackup="false" ...>
```
Или закрыть exclude-ами:
```xml
<exclude domain="database" path="."/>
```

---
### 1.2 exception.message в Snackbar
**Status:** done
**Источник:** security-review

**Проблема:** `FinanceViewModel.kt:143-170` и `CategoriesViewModel.kt:79-81` — `context.getString(R.string.xxx, e.message)` — пользователь видит Exception message (пути, SQL, имена классов).

**Fix:** убрать `e.message` из Snackbar-сообщений, логировать отдельно.

---
### 1.3 Нет лимита на размер импортируемого файла
**Status:** done
**Источник:** security-review

**Проблема:** `FinanceViewModel.kt:217-219` — `inputStream.readBytes()` читает весь файл в память без лимита.

**Fix:** `readNBytes(10 * 1024 * 1024 + 1)`, при превышении — ошибка.

---
### 1.4 READ_MEDIA_* permissions в merged manifest
**Status:** done
**Источник:** security-review

**Проблема:** зависимости тянут `READ_MEDIA_IMAGES/VIDEO/AUDIO` — приложение не использует медиа.

**Fix:** добавить `tools:node="remove"` в AndroidManifest.xml.

---
### 1.5 requestLegacyExternalStorage=true
**Status:** done (уже удалён из манифеста)
**Источник:** security-review

**Проблема:** флаг для Android 10, ignored на 11+. Но сигнализирует о несоответствии scoped storage.

**Fix:** удалить, перевести export на MediaStore/SAF.

---
## 2. Architecture

### 2.2 SettingsScreen bypasses ViewModel UiEvent
**Status:** done (2026-07-15)
**Источник:** architect-review

**Проблема:** `SettingsScreen.kt` дёргал `SnackbarManager.show()` напрямую, а не через `viewModel.sendEvent(UiEvent.ShowSnackbar)`. Два параллельных event-потока.

**Fix:** export/import логика перенесена в ViewModel с UiEvent; `allTransactions` удалён из composable state; SnackbarManager выпилен из SettingsScreen.

---
### 2.4 CategoryTransactionsScreen — lazy-загрузка сломана
**Status:** done (2026-07-30)
**Источник:** kotlin-review

**Проблема:** все транзакции в одном `item {}` — каждый рекомпоз перерисовывает весь список.

**Fix:** `items(transactions, key = { it.id })` с per-item Card.

---
### 2.5 История dayGroups — нестабильный ключ remember
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Fix:** `remember(pagedTransactions.itemCount, pagedTransactions.loadState.refresh)`. Прекращает O(n) dayGrouping на каждый paging emission.

---
### 2.6 `OverviewBetaScreen` маскирует суммы по одному флагу, остальные экраны — по двум
**Status:** done (2026-10-29 — маска приведена к общему правилу; 2026-11-04 — проверено на устройстве)
**Источник:** вынос экранов в `:feature:overview` (2026-10-28)

**Было:** на остальных экранах сумма скрывается при `privacyHideEnabled && privacyHidden` (настройка включена **и** сработал face-down-сенсор), а `OverviewBetaScreen` маскировал по одному `privacyHideEnabled` — всегда при включённой настройке, без переворота экрана.

**Решение пользователя (2026-10-29):** маскировать только после face-down, как на остальных экранах.

**Стало:** `NavGraph` для `OverviewBetaScreen` собирает оба флага через `collectAsStateWithLifecycle()` и передаёт `masked = privacyHideEnabled && privacyHidden`; сигнатура `OverviewBetaScreen(masked: Boolean)` не менялась. Проверка: `:app:assembleDebug` + `testDebugUnitTest` (481/0) + `:app:assembleDebugAndroidTest` + `checkModuleBoundaries` — зелёное. Поведение в бета-обзоре меняется: маска теперь снимается после переворота экрана обратно, а до первого переворота суммы видны при включённой настройке.

**Проверено на устройстве (2026-11-04, эмулятор AVD `marle_test`, android-36):** настройка ON, переворота не было — суммы видны на обоих обзорах (Overview: `100 ₽`, `-100 ₽`; Beta: `-100 ₽`, `0 ₽`, `100 ₽`), то есть баг «маска по одному флагу» устранён. Переворот face-down (`adb emu sensor set acceleration 0:0:-9.8`) — суммы замаскированы на Overview и Beta; face-up (`0:9.8:0`) — маска **остаётся**; следующий face-down — снова показывает. На API 31+ `MaskedAmountText` использует blur, поэтому текст в семантике не меняется, а маска видна по `content-desc="Amount hidden"` — проверять нужно по нему, не по тексту. Подсказка при первой маске за процесс появляется, «Понятно» скрывает её только до конца процесса, «Больше не показывать» пишет `privacyHintNever`. Наблюдавшийся во время проверки ANR SystemUI — среда эмулятора, в crash-буфере приложения пусто.

---
## 3. Code Quality & Dead Code

### 3.2 Dead code — MonthYear.kt, CategoryTotal.kt
**Status:** done
**Источник:** code-review, kotlin-review

**Файлы:** удалены.

---
### 3.3 Dead code — unused import в History.kt
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Файл:** `History.kt` — `import availableIcons` удалён.

---
### 3.6 ProGuard rules — over-keep
**Status:** done
**Источник:** code-review, security-review

**Fix:** `-keep class kotlinx.coroutines.**` удалён.

---
### 3.7 SearchScreen — лишние пустые строки
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Файл:** `SearchScreen.kt:62-63`.

**Fix:** форматирование.

---
### 3.9 Косметический pull-to-refresh на пяти экранах
**Status:** done — ложный таймер убран, жест сохранён как заглушка (2026-09-28)
**Источник:** найдено при разборе индикатора «Истории»

**Было:** пять экранов рисовали индикатор дергания, не перезагружая данные: `onRefresh = { scope.launch { isRefreshing = true; delay(600); isRefreshing = false } }`. Спиннер жил ровно 600 мс и не имел отношения к данным.

**Поправка 2026-09-28:** список из шести точек был ошибкой — шестым был `SearchScreen.kt:162`, удалённый вместе с экраном (см. 3.10). Осталось ровно пять экранов, как и в заголовке пункта.

**Стало:** `isRefreshing = false` + `onRefresh = {}` с однострочным пояснением, что источника перезагрузки нет. Обвязка `PullToRefresh` и сам компонент `ui/components/PullToRefresh.kt` сохранены — по решению пользователя «убрать ложь, но код оставить на случай, когда появится целесообразность обновления данных». Заодно удалены осиротевшие `isRefreshing`/`scope` и 13 импортов. «История» не тронута: у неё настоящий `pagedTransactions.refresh()`, индикатор выведен из `loadState` (2026-09-27).

**Реального источника перезагрузки нет и быть не может:** все пять читают `Flow` из Room — он живой сам, транзакция с другого экрана приходит без всякого refresh.

**Проверено, что жест физически срабатывает:** контент всех пяти экранов скроллится прямым потомком `PullToRefresh` (`LazyColumn` либо `Column(verticalScroll)`), то есть `PullToRefreshBox` тянется корректно и обёртка не пустая формальность.

**Открытый продуктовый риск (осознанно принят пользователем):** жест без обратной связи читается как сломанный — пользователь тянет, индикатора нет. Возражение высказано, решение принято в пользу сохранения жеста. Если придут жалобы — лечится удалением одной строки-обёртки `PullToRefresh(...)` на каждом экране; рабочий образец с настоящим индикатором остаётся на «Истории». **Не проверено на устройстве** — смену поведения жеста без ручной проверки подтвердить нечем.

---
### 3.10 SearchScreen осиротел после редизайна «Истории»
**Status:** done — удалён как мёртвый код (2026-09-28)
**Источник:** редизайн «Истории» по макету «Слайд 54.svg»

**Факт:** инлайн-поиск переехал на сам «История», иконка лупы в шапке убрана по макету. `Screen.Search` встречался ровно в двух местах — объявление маршрута в `navigation/NavGraph.kt:96` и больше нигде; ни один экран не делал `navigate(Screen.Search)`.

**Решение пользователя (2026-09-28):** отдельный экран поиска не нужен, инлайн-поля под чипсами достаточно. Вариант (б) из прежней постановки («вернуть точку входа для поиска по всем периодам») отклонён продуктово: глобальный поиск по всем транзакциям сейчас не восстанавливаем. Механика «сброс чипа при начале поиска» вынесена в идею 9.21.

**Что удалено (каскадом от несуществующей точки входа):**
- `navigation/Screen.kt` — объект `Search` + импорт `Icons.Default.Search`.
- `navigation/NavGraph.kt` — destination `composable(Screen.Search.route)`.
- `screens/SearchScreen.kt` (244 строки), `ui/components/NavBarSearch.kt` (90 строк) — файлы удалены.
- `FinanceViewModel.searchTransactions` — единственный вызывающий был `SearchScreen`.
- `TransactionRepository.searchTransactions` + реализация в `TransactionRepositoryImpl` — следующий слой, осиротевший вслед за VM.
- `TransactionDao.searchTransactions` (непагинированный FTS-запрос) — осиротел третьим. Живой путь поиска — `getTransactionsSearchFtsPaged`.
- Строки `empty_search_prompt`, `empty_search_hint`, `search_results_count` (ru + en, паритет сохранён: 166 = 166) — использовались только удаляемыми файлами.

**Отдельно (не в этой правке):** `TransactionRepository.searchByAmount` / `TransactionDao.searchByAmount` были мёртвыми **до** решения по `SearchScreen` — их удаление вынесено в 3.11, чтобы каскад оставался аудируемым («удалено ровно то, что осиротело»).

**Покрытие тестами не потеряно:** FTS-таблица `transactions_fts` индексирует **и категорию, и примечание**, а существовавшие тесты `searchTransactions_finds_by_category` / `_finds_by_note` проверяли старый непагинированный запрос — то есть покрытие живого пути было неполным. Тесты переписаны на боевой путь: `searchFtsPaged_finds_by_category` и `searchFtsPaged_finds_by_note` на `getTransactionsSearchFtsPaged`. Ни один ранее проверяемый сценарий не исчез, а поиск по категории в инлайн-поле теперь покрыт впервые.

**Исторические пункты, ссылающиеся на удалённые файлы:** 3.7 (`SearchScreen.kt:62-63`), 6.4 (`LazyColumn keys`), 9.3 (`NavBarSearch.kt`), 11.2 (`SearchScreen.kt:139-187`), 11.13 (`SearchScreen.kt:66-72,119`), 9.4 (перечень экранов с маской сумм) — оставлены как запись о состоянии на момент аудита, все они `done`, новых действий не требуют. Спека `docs/superpowers/specs/2026-09-25-search-field-design.md` — аннулирована, см. 9.2.

---
### 3.11 `searchByAmount` — мёртвый код, существовавший до 3.10
**Status:** done — удалён (2026-09-28)
**Источник:** найдено при каскадной чистке поиска 2026-09-28 (не следствие 3.10)

**Факт:** `TransactionRepository.searchByAmount` объявлен, переопределён в `TransactionRepositoryImpl` и уходит в `TransactionDao.searchByAmount` — но ни одного вызывающего в `main` не было ни до удаления `SearchScreen`, ни после. Ни одного теста на этот метод тоже не было.

**Причина, почему провисело:** это предшественник секции 7.5 (`getTransactionsSearchAmountPaged` — «поиск по точной сумме внутри периода и типа»), добавленной при переводе инлайн-поиска «Истории» на Paging. Старый непагинированный запрос остался в DAO без номера секции и без вызывающих.

**Решение:** удалены все три слоя — `TransactionRepository.searchByAmount`, реализация в `TransactionRepositoryImpl`, запрос `TransactionDao.searchByAmount` (8 строк). Функциональность не потеряна: числовой ввод в инлайн-поиске разбирается в `TransactionRepositoryImpl.getTransactionsSearchPaged:88-99` и уходит в `getTransactionsSearchAmountPaged`. Решение пользователя — удалить.

---
## 4. Duplication & Reuse

### 4.1 Chip / ChipItem — 90% дубликатов
**Status:** done (2026-09-18)
**Источник:** architect-review

**Почему:** продуктовое решение 2026-07-16. `Chip` (standalone) и `ChipItem` (внутренний для ChipContainer) действительно похожи, но один публичный API, другой — private реализация. Унификация усложнит код без пользы.

**Реализовано:** аудит (Task 1, 2026-09-18): private-дубликаты `ChipItem`/`ChipBar` схлопнуты в единый публичный `Chip` (+`ChipFlow`); дрейф tint крестика устранён константой `brandOnDefault`; слот сброса — анимированный (expand/shrink), без скрытой тап-зоны и зарезервированного слота.

---
## 5. UX & State

### 5.1 Формы сбрасываются при rotation
**Status:** done (2026-07-30)
**Источник:** architect-review

**Где:** History (фильтры), AddTransaction, EditTransaction, SearchScreen, SettingsScreen, AddCategory, EditCategory, AddGoal, EditGoal.

**Fix:** `remember` → `rememberSaveable`. Все form-поля на всех экранах используют `rememberSaveable`.

---
### 5.2 ViewModel методы без try/catch
**Status:** done
**Источник:** architect-review

**Где:** `CategoriesViewModel.addCategory()`, `updateCategory()` — не ловят исключения. При ошибке в БД — молчаливый crash.

**Fix:** обернуть в try/catch, показать Snackbar.

---
### 5.4 Двойной нижний бар на экране добавления операции
**Status:** done (закрыто 2026-10-06)
**Источник:** найдено при переносе входов из таббара в шапку Обзора (коммит `d306e69`)

**Проблема:** `MarleApp.mainRoutes` содержит `AddTransaction.route`, поэтому на экране добавления рисуется `MainNavigationBar` из `MarleApp` поверх собственного `bottomBar` этого экрана — `ButtonBar` с кнопкой сохранения (`AddTransaction.kt:212`). `MarleApp` задаёт контенту `padding(padding)` от своего `Scaffold`, так что таббар оказывается в самом низу, а `ButtonBar` — прямо над ним: два бара подряд. Тот же маршрут в своём `CustomNavigationBar` рисует `BackIcon()` (`AddTransaction.kt:205`), что противоречит логике таба — табы «назад» не имеют.

**ПОДТВЕРЖДЕНО НА УСТРОЙСТВЕ 2026-09-28.** Проверено дампом дерева доступности на `emulator-5554` после тапа по «+»: кнопка `Save` стоит в `bounds` `[578,2462][703,2530]`, а под ней татбар — `desc='Finance'` в `[272,2628][332,2688]` и `desc='Settings'` в `[780,2628][840,2688]`. Два бара подряд, нижний — татбар. Проверка шла на английской локали, к структуре отношения не имеет. Заодно подтвердилось второе: `desc='Back'` в `[48,216][120,288]` на этом экране действительно есть, хотя маршрут числится табом.

**Что делать:** убрать `AddTransaction.route` из `mainRoutes` — таббар на экране добавления исчезнет, останется один `ButtonBar`. Заодно решить судьбу `BackIcon()` в шапке: когда таббара нет, экран перестаёт быть «табом» и стрелка становится логичной, тем более что `leftAction` уже вызывает `onSaved()`.

**Открытый вопрос:** `onAddClick` навигирует на `AddTransaction` только с `launchSingleTop`, без `popUpTo`, значит back stack растёт на каждом добавлении. Прежде чем убирать маршрут из `mainRoutes`, проверить, что после сохранения пользователь возвращается на Обзор, а не копит экраны добавления в стеке.

**Почему не сделано в `d306e69`:** правка таббара не должна была тащить за собой изменение поведения экрана добавления — это отдельная задача с собственным риском по стеку.

**Сделано (2026-10-06):** `MarleApp.kt` — `AddTransaction.route` убран из `mainRoutes` (остались `Overview` и `Settings`), таббар на экране добавления больше не рисуется, остаётся один `ButtonBar`. Открытый вопрос по стеку снят самой правкой: пока на `AddTransaction` виден только его `bottomBar`, кнопки «+» на экране нет, поэтому повторно навигировать на `AddTransaction` поверх самого себя нельзя — рост стека, о котором предупреждал пункт, был следствием именно видимого таббара. `BackIcon()` в шапке решено **оставить**: экран больше не «таб», стрелка логична, а `leftAction` уже вызывает `onSaved()` (`popBackStack`). См. `docs/history.md` за 2026-10-06.

**Проверка:** `:app:compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — 348/0; на устройстве (`emulator-5554`) после тапа «+» в дампе дерева доступности один бар (`Save`), таббара нет; после `Save` — возврат на Обзор.

---
## 6. Performance

### 6.3 SettingsScreen collectAsState → lifecycle-aware
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Fix:** 4× `collectAsState()` → `collectAsStateWithLifecycle()`.

---
### 6.4 SearchScreen LazyColumn keys
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Fix:** добавлены `key = "header_$date"` / `key = "card_$date"` на item-блоки в groupedResults.

---
### 6.5 ShimmerEffect — deprecated `composed` API
**Status:** done (2026-07-30)
**Источник:** kotlin-review

**Fix:** добавлен `inspectorInfo = { name = "shimmer" }` параметр. `composed` без `inspectorInfo` — deprecated с Compose 1.7.

---
## 7. Testing

### 7.1 Нет тестов
**Status:** done (2026-07-30)
**Источник:** все ревью

**Текущее покрытие:** 16 unit-файлов (136 тестов): FormatUtils, DateUtils, CSVHelper, BackupManager, CategoriesViewModel, GoalsViewModel, DashboardMonthAggregator, UserPreferencesRepository, BackupViewModel, SettingsViewModel, ThemeViewModel, NoteBuckets, ThemeMode, FaceDown* и др. +6 instrumented-файлов (37 тестов: TransactionDao, CategoryDao, GoalDao, MigrationTest, TestDatabase, ExampleInstrumentedTest).

**Ещё нужно:** Compose-тесты (createComposeRule) — deferred, без даты.

---
### 7.2 Флейки BackupViewModelTest — гонка Turbine/coVerify с Dispatchers.IO
**Status:** done (2026-09-20, фикс `edaca43`)
**Root Cause (финальный):** `isImporting` — `StateFlow<Boolean>(initial=false)`. В тестах после `viewModel.importFile(...)` (запускает корутину с IO) делался Turbine-`awaitItem()`/`coVerify` **сразу**, а при `--rerun-tasks` первый `awaitItem()` на StateFlow ко времени проверки отдавал либо ещё не установленное `true`, либо (при подписке перед вызовом) текущее `false` — отсюда `expected 1 but was 0` / `expected true but was false`.
**Фикс:** детерминированная синхронизация через `isImporting`: в тестах ждать сначала initial `false`, затем `true`→`false` (завершение импорта), и только после этого проверять результат/`coVerify`. Хелпер `awaitImportCompletion()` (импорт-кейсы) и инлайн-паттерн в `importFile updates totalTransactions`. Прогоны `--tests BackupViewModelTest --rerun-tasks` 3× подряд и полный suite 2× — 0 failure (было: недетерминированные фейлы).
**Источник:** `app/src/test/.../BackupViewModelTest.kt`

**Симптом:** при `--rerun-tasks` или в части прогонов падают `importFile updates totalTransactions` (expected 1 but was 0) и `importFile RESTORE clears and inserts` (coVerify не успевает). Повторные прогоны (`--tests BackupViewModelTest` 3× подряд, полный suite повторно) — 184/0.

**Root Cause:** `BackupViewModel.importFile` выполняет парсинг/запись в `withContext(Dispatchers.IO)` (реальный поток), а тесты после `viewModel.importFile(...)` (который лишь запускает корутину) сразу делают `coVerify {...}` / `totalTransactions.test { awaitItem() }`. При форсированном перезапуске корутина IO не успевает завершиться к моменту проверки. Мок-тесты на `UnconfinedTestDispatcher` (setMain) не детерминируют IO-поток.

**Гипотеза фикса:** (а) сузить `withContext(Dispatchers.IO)` до минимума или заменить на тестовый диспетчер; (б) в тестах ждать завершения импорта через Turbine на `isImporting` (false) перед проверками; (в) mockk relaxed+`coEvery` уже стоят. Не фиксить в рамках lint-задач (вне scope), полный suite повторно даёт 184/0.

**Уточнение 2026-09-20:** флейк воспроизводится на чистом HEAD (без моих правок) — доказано `git stash` + полный suite → тот же failure `importFile updates totalTransactions` (expected 1, was 0). В изоляции (`--tests BackupViewModelTest --rerun-tasks`) и сразу после полной пересборки — SUCCESS. Усугубляется при загруженной машине (as-is прогон всего suite, инкрементальный кэш) и не воспроизводится детерминированно, что подтверждает гонку IO-потока.

---
## 8. Тема (2026-09-04)

### 8.1 Выбор темы — добавлена зависимость DataStore Preferences
**Status:** done
**Источник:** план темы (`docs/superpowers/specs/2026-09-03-theme-selector.md`)

**Отклонение от «no new libraries without discussion»:** добавлены `androidx.datastore:datastore-preferences:1.1.7` (implementation) и `datastore-preferences-core` (testImplementation, для in-memory unit-тестов). Обоснование — SharedPreferences нереактивен; Room нарушает «UI state not in DB» и требует миграции. Согласовано пользователем.

**Хранилище:** `data/UserPreferencesRepository.kt`, ключ `theme_mode`, enum-значение как name-строка (устойчиво к переупорядочиванию), default SYSTEM.

**Тесты:** `UserPreferencesRepositoryTest`, `ThemeViewModelTest`, `ThemeModeTest` (новые, ~10 тестов).

---
### 8.2 Цвета категорий без тёмного набора (P1)
**Status:** done (2026-09-18, проверено пользователем — возражений нет)
**Источник:** план темы

**Проблема:** `availableColors` (CategoryIcons.kt, 22 Tailwind-500) одинаковы для обеих тем; на тёмном фоне блекнут.

**Предложение:** второй набор тонов для тёмной темы или перенос в `CategoryVisuals` с учётом темы. Нужна оценка контраста на реальном рендере.

**Решено:** пользователь просмотрел приложение (обе темы), возражений нет — закрыто без изменения кода. Остаётся как трещка к пересмотру набора при редизайне тем.

**Сделано:** удалён мёртвый код `availableColorLongs` (CategoryIcons.kt:91) — не использовался.

---
### 8.3 Тень/elevation — вероятные дефекты (P2)
**Status:** done (2026-09-15)
**Источник:** план темы

**Сделано (2026-09-04):** в тёмной теме тень карточек полностью отключена (`ShadowSystem.*` возвращают `Modifier` при тёмной теме; светлая — прежняя тёмная тень). Details — `docs/history.md` (2026-09-04).

**Сделано (2026-09-15):** (1) `ShadowSystem.small` использует `LightElevations.large`(8.dp) → исправлено на `small`(2.dp) — подтверждённая опечатка копипасты (small/medium/large изначально 2/4/8, а small дублировал large; исправление только уменьшает высоту тени на `elevationShadow(SMALL)`-вызовы: SearchScreen, History, CategoryTransactions). (2) Light `backgroundElevated01..05` = 5 одинаковых `GrayWhite` — остаётся (осознанно: токены-примитивы для будущей настройки, визуально совпадают с surface, дефектом не являются).

**Проверка:** `compileDebugKotlin` SUCCESS, `testDebugUnitTest` SUCCESS. Визуальное подтверждение тени — при следующем запуске на устройстве/эмуляторе.

---
### 8.4 Material3-компоненты не знали о теме (тёмный текст/иконки)
**Status:** done (2026-09-04)
**Источник:** пользовательский баг-репорт

**Проблема:** `FinanceTrackerTheme` не провайдил `MaterialTheme`/`LocalContentColor`. material3-компоненты (`NavigationBar`/`Item`, `OutlinedTextField`, `AlertDialog`, material3-`RadioButton`, `Card`) и 12 standalone `Text` в screens/ без `color` использовали дефолтную светлую `ColorScheme` Material → тёмный текст/иконки в тёмной теме (таббар внизу, заголовок «Категории», лейблы форм, диалог, статус-бар).

**Fix:** в `Theme.kt` добавлены `LightColorScheme`/`DarkColorScheme` (маппинг токенов→Material3 `ColorScheme`), `FinanceTrackerTheme` оборачивает контент в `MaterialTheme`. Статус-бар адаптирован (`isAppearanceLightStatusBars = !darkTheme`). 12 standalone `Text` чинятся автоматически через `onSurface = textDefault`. Подробности — в `docs/history.md` (2026-09-04).

---
## 9. Идеи (2026-09-04)

### 9.3 Search: автофокус + клавиатура
**Status:** done (2026-09-08)
**Источник:** идея → реализовано (подтверждено аудитом 2026-09-09)

**Реализовано:** `FocusRequester` + `LaunchedEffect` + `requestFocus`, `focusRequester` в `NavBarSearch.kt` + IME `Done` (`SearchScreen.kt:59-63,89`).

**Заметка 2026-09-28:** реализация жила в файлах, удалённых по 3.10, поэтому автофокус и IME `Done` сегодня есть только у `AppSearchField` на «Истории». Пункт остаётся done; если автофокус понадобится на новом search-поле — заводить заново.

---
### 9.4 Скрытие баланса поворотом экрана
**Status:** done (2026-09-08)

**Реализовано:** переключатель в Настройках (по умолчанию выкл). Переворот face-down переключает режим скрытия сумм **на всех экранах с суммами** (Обзор, История, операции по категории, Поиск, операции по целям): состояние `privacyHidden` и сенсор живут в `SettingsViewModel` (переживает навигацию), маска — `MaskedAmountText` (blur; h1 — 12dp, остальное — 8dp) + параметр `masked` в `SwipeTransactionRow`, дельта на экране категории — «↑/↓ •••». Подсказка — на корне `FinanceTrackerApp`, при первой активации с любого экрана. Сенсор паузится в фоне (ON_STOP/ON_START), `gate.reset()` при выключении/фоне. Маска не переживает смерть процесса — осознанно (как в банковских приложениях).

**Открыто пользователем:** вибро-отклик на переворот — единственная точка внедрения: тоггл маски в `SettingsViewModel` (`gate.onGravity(z)` → `_privacyHidden.value = !_privacyHidden.value`), нужен permission `VIBRATE`.

**Открыто по производительности:** `blur` на API < 31 — software fallback; при жабе на длинных списках — фолбэк «•••» в `MaskedAmountText` вместо blur.

**Открыто (2026-11-04, найдено при проверке 2.6):** поведение и текст подсказки расходятся. Фактически переворот работает как **переключатель на каждый face-down** (`FaceDownToggleGate` реагирует только на фронт): face-up суммы не открывает, открывает только следующий face-down. А подсказка обещает «Переверни телефон ещё раз — суммы снова появятся», то есть подразумевает «лицом вверх → показать». Нужно решение владельца: (а) переписать текст подсказки под toggle-семантику, (б) изменить поведение на «face-up показывает, face-down скрывает» (правка `FaceDownToggleGate`/`SettingsViewModel`, влияет на все экраны), либо (в) оставить как есть. Без решения не менялось.

---
### 9.5 Виброотклик
**Status:** done (2026-09-22), реализация заменена 2026-10-02 → 11.42

**Реализовано (2026-09-22, снято 2026-10-05):** короткий одиночный тик (~20 мс) в двух точках: ERROR-snackbar (`AppSnackbarHost`, параметр `vibrateOnError`) и face-down-переворот при включённой маскировке (`SettingsViewModel.onSensorChanged` при срабатывании gate). Единый класс `VibrationController` (Hilt-синглтон): `VibrationEffect.createOneShot`, вибратор через `VibratorManager.defaultVibrator` (API 31+) / `VIBRATOR_SERVICE` (26–30), `runCatching`-no-op при отсутствии вибратора/permission. Permission `VIBRATE` (normal). SUCCESS/WARNING/INFO не вибрируют. Переключатель/настройка амплитуды — осознанно не добавлены (не раздражать).
**Действует сейчас:** подробное описание — в 11.42 (закрытом). Коротко: `utils/Haptics.kt` на Compose `HapticFeedback` вместо `Vibrator`, потому что `Vibrator.vibrate(effect)` обходит системную настройку вибрации, а `performHapticFeedback` её уважает. `VibrationController`, цепочка `vibrateOnError` и permission `VIBRATE` удалены; тот же отклик теперь на чипах, тумблерах, чекбоксах, радио, сегментах, действиях модалок и на face-down-перевороте.

---
### 9.8 Экран загрузки
**Status:** done

**Реализовано (2026-09-12):** Compose-splash с анимированным лоадером «4 точки» из `loading.svg` (волна слева направо, период 1432 мс, stagger 20%, цвета из токенов темы). Показывается на старте в `MainActivity` поверх `FinanceTrackerApp`, скрывается при готовности `allMonthsData` (мин. 600 мс, fade). Системный splash API 31+ — чистый цвет без иконки (`values-v31/themes.xml`). Файлы: `LoaderDots.kt`, `SplashScreen.kt`. Детали — history.md.

---
### 9.9 Иконка приложения по финансовому состоянию (как Duolingo)
**Status:** done

**Реализовано:** три `activity-alias` на `MainActivity` с adaptive-icon (PNG-сцены 1024² как background), `PackageManager.setComponentEnabledSetting` по дельте текущего месяца (`income − expense`): `delta < 0 → sad`, `0..15000 → norm`, `>15000 → happy`. Manifest-дефолт = happy, runtime переключает при запуске и при изменении данных. Файлы: `LauncherIconState.kt`, `LauncherIconController.kt`, `LauncherIconStateTest.kt` (7 тестов). Зелёная иконка удалена. Проверено: 161 тест, 0 failures.

**Регрессия и фикс (2026-09-11):** `fix: c39d30e` сломал запуск — контроллер дизаблил сам `MainActivity` при NORM/SAD (`"Activity class MainActivity does not exist"`). Возвращена классическая схема: `MainActivity` без launcher-фильтра (`exported="true"`), лаунчер отдаёт ровно одному `activity-alias` (happy/norm/sad), `HAPPY` указывает на `LauncherAliasHappy`; `MainActivity` больше не дизейблится. Иконки: PNG → VectorDrawable из SVG пользователя (foreground), фоновые цвета в `colors.xml`. Детали — history.md.

---
### 9.15 Языки (i18n)
**Status:** done (2026-09-22)

**Идея:** переключение языка приложения без артефактов.

**Реализовано:** экран «Язык» в Настройках (Системный/Русский/English), LANGUAGE через DataStore (`language_mode`), `AppLocaleManager` (attachBaseContext + `Locale.setDefault`), `values-en/strings.xml` — полный перевод, DateUtils локализован (ru-генитив сохранён), формат дат `dd.MM.yyyy` не менялся.

---
### 9.19 Лидерборд категории — визуальная проверка на устройстве
**Status:** done (2026-09-18 — проверено пользователем на устройстве, возражений нет)
**Источник:** whole-branch review лидерборда v3 (2026-09-08)

**Проблема:** лидерборд (номер места + название + сумма) в `CategoryTransactionsScreen` реализован и закоммичен, но визуально не проверен (нет эмулятора в среде). Чипы-легенда v2 удалены, их визуальная проверка больше не актуальна.

**Проверить:** выравнивание ранга при 2-значных номерах (фикс. 24.dp), ellipsis длинных названий, «Другое» без номера (тот же отступ), общее содержание TalkBack-семантики строк. Дополнительно (v4, 2026-09-08): группировка по ключевым словам категории и полному тексту заметно меняет состав групп — проверить читаемость меток при совпадении по ключу/тексту и «Другое» при пустых примечаниях. Дополнительно (v5, аккордеон, 2026-09-09): макет строки (иконка+название+сумма+шеврон), анимация раскрытия `animateContentSize()` и поворот шеврона, SwipeTransactionRow внутри раскрытой группы, состояние после ротации, TalkBack («Развернуть»/«Свернуть»). **v6 (аккордеоны как единственный список, 2026-09-09):** общий список под лидербордом УДАЛЁН — проверить, что аккордеоны покрывают все операции месяца (топ-5 + «Другое»), раскрытие мгновенное (без анимации), несколько групп раскрываются одновременно; при включённой защите приватности суммы заголовков и операции маскируются (blur/•••), карточка остаётся на экране; категория с одной группой примечаний показывает один аккордеон. **v7 (LazyColumn вместо verticalScroll, 2026-09-09):** при раскрытии группы свайп-кнопки Edit/Delete должны располагаться рядом со строкой (не распухать и не уезжать вниз), скролл длинного контента — рабочий; фикс закоммичен (`89e0648`), после устройства подтвердить.

**Результат:** пользователь просмотрел лидерборд/аккордеоны на устройстве 2026-09-18 — пункты v4–v7 приняты (выравнивание рангов, ellipsis, «Другое» без номера, раскрытие/маскировка, swipe-кнопки и скролл), возражений нет. Закрыто.

---
### 9.20 Пончик/лидерборд — `share` = NaN при нулевом знаменателе
**Status:** closed — риск устранён удалением `DonutCard`
**Источник:** whole-branch review пончика v2 (2026-09-08)

**Проблема:** в `DonutCard` `share = abs(amount) / totalAbs`; при нулевой суммарной |сумме| группы давал NaN в слайсах кольца.

**Итог:** `DonutCard` удалён в v3 (лидерборд не делит на знаменатель). На Дашборде аналогичного риска нет: `DonutChart` рисуется только при `income > 0 || expense > 0`, знаменатель `(income + expense)` строго положителен (`Dashboard.kt:218-224`), слайсы фильтруются `amount != 0.0`.

---
### 9.21 Поиск: сброс чипа периода при начале ввода
**Status:** done (2026-10-05) — реализована трактовка «поиск без границ», а не «сброс чипа»
**Источник:** решение пользователя при закрытии 3.10; шторм и реализация — 2026-10-05

**Продуктовая идея:** чип периода уже заранее выбран (по умолчанию текущий месяц), поэтому поиск ощущается как «поиск внутри текущего месяца». Хочется, чтобы это не приходилось объяснять: **начал печатать — чип сбрасывается на текущий месяц**. Пользователь не может случайно искать внутри случайно оставленного года.

**Открытые вопросы и как они закрыты (шторм 2026-10-05):**
- *Что делает сброс — молча меняет период или только визуально?* → Ни то, ни другое. Период **не меняется**: при непустом запросе и дефолтных фильтрах выдача идёт по всей истории, а чип становится неактивным и подписан «Период» — он честно показывает, что период выдачу не ограничивает. Молчаливая смена контекста снимает вопрос «куда делись результаты», потому что контекст не меняется, а подпись говорит прямо.
- *Только период или вместе с типом?* → Только период. Признак дефолта включает и тип: выбрал «Расходы» — поиск идёт внутри фильтра.
- *Отменяемость?* → Полная и бесплатная: очистка поля возвращает чип в выбранное состояние с текущим месяцем. Отдельного кода для отката не потребовалось, состояние выводится из запроса.
- *Возврат к дефолту или снятие ограничения?* → **Снятие ограничения** («поиск без границ»). Границы — `Long.MIN_VALUE`/`Long.MAX_VALUE`, проходят через существующий `date BETWEEN` в DAO; новых запросов и миграций схемы не понадобилось. Выбор в пользу «без границ» ещё и снимает исходную причину удаления экрана поиска по 3.10.
- *Edge case «искал в прошлом месяце»?* → Закрыт проверкой режима периода в `isFiltersDefault`: если пользователь сам открыл пикер и применил диапазон (даже совпавший с текущим месяцем), это явный выбор, а не дефолт — поиск остаётся внутри него.

**Итог:** `screens/History.kt` (`resolveSearchScope`, `isSearchGlobal`, `isFiltersDefault`), `ui/components/AppSearchField.kt` (`SearchBounds`, `onBoundsChanged`), `period_all` в ru/en, 14 новых unit-тестов. Подробности и матрица проверки на устройстве — `docs/history.md`.

---
### 9.23 Виджет кешбэка на Обзоре: карточка с иконками категорий вместо облака чипсов
**Status:** done — 2026-10-21 (коммиты `5151e2d`, `fbcd91e`, `bf8d373`, `a53e657`); проверено на устройстве 2026-10-23
**Источник:** шторм 2026-10-21 (проблема: 11 групп → 5 строк чипсов на обзорном экране)

**Проблема:** секция «Кешбэк» в `OverviewBetaScreen.kt:307-311` рисует чипсы через `BarCloud` (`FlowRow`). Чипс = название категории + стопка 3 аватаров банков (20dp, overlap 8) + паддинги 12/8 → ширина 130–190dp, в ряд влезает 2. При 11 категориях — 5 строк; изначально задумывалось 2–3 (план `2026-10-18-cashback.md:542`). В чипсе **нет процента** — самого важного для кешбэка. Макет: Figma `Frame 206` (`71:16981`) — переработанный виджет.

**Согласованный дизайн (Figma `Frame 206`, файл «Untitled», страница «Page 1»):**
- Белая **карточка**, радиус 20, паддинги 16, тень 0/8 blur 32 alpha 5% — **через существующий компонент карточки**, не своей реализацией.
- Заголовок `Категории кешбека` (21px, Semibold ≈ `h3`) + **строка-сводка** 14px серая: `N вариантов · M банка · X-Y %`. Данные выводятся из `groups`: `groups.size`, число уникальных банков, min/max `percent`. **Формат диапазона — по `sasha`** (в макете «1-5 %» — не эталон).
- Ряд **иконок категорий** 40dp с нахлёстом (в макете 40dp, шаг 32 → overlap 8). Это **не банки** — у каждой категории своя иконка и свой цвет.
- Переполнение — **серый круг `+N`**: фон `backgroundSurface03`, текст `+N` стилем `caption`. **Уже реализовано** в `BankAvatarStack` (`BankAvatar.kt:66-80`); логика — `avatarOverflowCount(size, maxAvatars)`. Вынести в отдельный маленький компонент, чтобы переиспользовать (не дублировать 10 строк).
- **Текстовая строка категорий** 12px через запятую — **2 строки, обрезка в многоточие**.
- Высота карточки фиксированная (176dp в макете) — **горизонтальный скролл не нужен, всё видно**.

**Палитра категорий (из Figma, frame `palettes` `71:649`):** 17 палитр × 25 ступеней (0…1000 шагом 25). Палитры: `Ruby, Carmine, Vermilion, Copper, Saffron, Lichen, Moss, Fern, Viridian, Jade, Lagoon, Glacier, Cobalt, Iris, Violet, Orchid, Cerise`. **Берём 4 ступени на палитру** = 68 цветов: светлая тема — фон 25 / иконка 150; тёмная — фон 900 / иконка 750. (В макете порядок ступеней был перепутан — проверено по всем 17 палитрам; контраст пары 25/150 и 900/750 **согласовано не проверять** — правка ступени тривиальна.)

**Решения по реализации:**
- Палитра — **отдельный файл `CategoryPalette.kt` рядом с Carbon** (`ui/theme/ColorsPrimitives.kt`), Carbon не трогаем: это независимая система, живёт параллельно.
- **Без кодогена** — 68 значений мало для машинерии (кодоген был бы оправдан для всех 425).
- Цвет категории — **по кругу**, `colorIndex mod 17` (категорий может быть больше 17).
- Иконки — из существующего `availableIcons` (`CategoryIcons.kt`, 45 штук), новый механизм не заводить.
- Кружок категории — новый `CategoryAvatar` по образцу `BankAvatar` + `Avatar` (у `Avatar` есть только `imageRes`+`text`, иконку он не умеет). **Material-компонент (`FilledIconButton`) не нужен** — это не кнопка, нажимается вся карточка.
- Перевод иконок проекта на `Icons.Rounded` — **вне этой задачи**, см. 9.24.

**Решено 2026-10-21 (снятие блокеров):**
- **Палитра — из `palettes`**, порядок как в Figma (первая `Ruby` → «Продукты» красные; принято). Имена палитр остаются английскими.
- **Иконка категории** — маппинг `presetKey → ImageVector` в Kotlin (11 преднастроек; своим категориям — фолбэк `Category`). **Без миграции БД.** Почему: у `CashbackCategory` нет ни `iconName`, ни `colorIndex` (`data/CashbackCategory.kt:17`), а виджету нужна иконка. Выбор иконки пользователем — отдельная задача, см. 9.25.
- **Цвет** — по кругу `id mod 17`, БД не нужен (как и решено).
- **Сколько кружков:** по ширине ряда, не хардкод (296dp / шаг 32 → 9). `visible = if (total <= 9) total else 8`, `+N = total - 8`; при ≤ 9 `+N` не рисуется.
- **Кружок `+N` — 40×40** (в макете 48 — принято как ошибка макета).

**Затронет:** `OverviewBetaScreen.kt` (секция кешбэка), `ui/theme/CategoryPalette.kt` (новый), `ui/components/CategoryAvatar.kt` (новый), `ui/components/AvatarOverflow.kt` (вынос `+N` из `BankAvatarStack`), `ui/components/BankAvatar.kt` (использовать вынесенный `+N`), `ui/CategoryVisuals.kt` или новый файл (маппинг `presetKey → иконка`), возможно `CashbackCalc.kt` (сводка). `BarCloud` **не менять** — общий компонент (палитра цветов, история, категории).

**Проверено на устройстве (2026-10-23, Pixel_9_Pro, 1280×2856, density 3.0):** 1, 3 и 21 категория, светлая и тёмная темы. Записи кешбэка подставлялись прямо в БД эмулятора (`adb exec-out run-as … cat` → sqlite3 → `run-as cp`), проверка — попиксельный разбор скриншота (палитровые фоны кружков) плюс `uiautomator`-дамп (тексты и бейдж):
- 1 категория: `1 category · 1 bank · 1%`, один кружок, бейджа нет;
- 3: `3 categories · 3 banks · 1% – 3%`, три кружка, бейджа нет;
- 21: `21 categories · 4 banks · 1% – 5%`, 8 кружков + `+13`, список в две строки;
- все 8 цветов совпали с правилом из БД: Copper, Lagoon, Orchid, Lichen, Vermilion, Saffron, Violet, Jade (сверка `iconName`/`colorIndex` → `id mod 17`); пары «фон/иконка» — ступени 200/25 (светлая) и 900/750 (тёмная) подтверждены пикселями;
- высота карточки от числа категорий **не растёт**, но при одной строке текста была 160dp вместо 176dp из спеки — расхождение исправлено 2026-10-23 (`heightIn(min = 176.dp)`), после правки 175–176dp и при одной, и при двух строках.

**Замечено, не исправлено:** порядок списка считается по русскому имени из БД, а подписи локализуются, поэтому в английской локали порядок выглядит неалфавитным (`Животные и зоотовары`, `Travel`, `Спорт и фитнес`, `Sport goods`…). Лечится сортировкой по готовой подписи, но `cashbackCategoryLabel` — `@Composable`, сортировку пришлось бы переносить в композицию. Отдельная мелочь, в 9.23 не чинилась.

---
### 9.25 Категории кешбэка: выбор иконки и цвета пользователем
**Status:** done — 2026-10-21 (коммит `feat: своя иконка и цвет у категории кешбэка`), запись в `docs/history.md`
**Источник:** следствие реализации 9.23 (обнаружено 2026-10-21)

**Проблема:** у `CashbackCategory` (`data/CashbackCategory.kt:17`) есть только `id, name, presetKey, isCustom` — ни `iconName`, ни `colorIndex`, в отличие от категорий трат. В 9.23 иконка выводится маппингом `presetKey → иконка` в Kotlin, своим категориям достаётся фолбэк `Category`, а цвет навязан по кругу `id mod 17`. Пользователь не может выбрать ни то, ни другое.

**Что сделано:** колонки `iconName` + `colorIndex` в `cashback_categories`, **миграция 14→15** (преднастройкам проставляет иконки по `presetKey`, цвет оставляет `-1` = прежний круг по `id`); в `AddCashbackScreen` — пикеры иконки (45 из `availableIcons`) и цвета, диалог правки для преднастроек; источник истины — БД, маппинг `presetKey` оставлен фолбэком для неразмеченных строк.

**Отклонения от постановки (важно):** постановка говорила «пикер из `CategoryIcons.kt` + по образцу `AddCategoryScreen`» — но у категорий трат палитра `availableColors` (22 сплошных цвета, без тёмной темы), а у кешбэка `categoryPalette` (17 пар «фон/иконка» на тему). Взята последняя, иначе кружок на экране «Кешбэк» разошёлся бы с виджетом на Обзоре. Также: `AddCashbackScreen` уже существовал и пикер цвета в нём был — но только для банков; имена строк `IconOption` не трогались.

**Найдено при реализации:** `cashbackSeedSql()` обслуживает и старые миграции, и свежую установку; на свежей БД колонки `NOT NULL` без DEFAULT, поэтому `INSERT` без них молча терял все строки (`OR IGNORE` глушил нарушение). Исправлено параметром `withVisuals`; страж — тест «свежая установка = обновление». Маппинг `electronics` указывал на имя `Smartphone`, которого нет в `availableIcons` (фолбэк скрывал) — заменено на `Phone`.

**Остаток:** смена иконки/цвета вживую через UI не прогонялась (эмулятор не давал выбрать банк по координатам; контракт закрыт тестами DAO); RTL не проверялся.

**Связано:** 9.23 (виджет), 9.24 (перевод иконок на `Icons.Rounded` — делать до 9.25, иначе пикер придётся переделывать).

---
### 9.24 Перевод иконок проекта на `Icons.Rounded`
**Status:** done — 2026-10-21 (коммит `refactor: иконки проекта переведены на Icons.Rounded`), запись в `docs/history.md`
**Источник:** решение пользователя 2026-10-21

**Что сделано:** весь проект переведён сразу, одним заходом — пользователь выбрал «все 33 файла» вместо пошагового плана ниже. Фактический масштаб оказался **91 использование в 33 файлах** (не 133/25: `Dashboard` визуально пустой, но на деле — экраны, компоненты и `navigation`). Строки `IconOption("…")` в БД не переименовывались (контракт `iconName`), переведён только `ImageVector`. Аудит имён по sources-jar подтвердил: все используемые имена есть в `rounded` (2131) или `automirrored/rounded` (145). Ушло в `AutoMirrored`: `ReceiptLong`, `TrendingUp`, `List`, `ArrowBack`, `KeyboardArrowRight` — тот же набор, что был в `AutoMirrored.Filled` (9 = 9), зеркалирование для RTL не потеряно. Проверено на устройстве: пикер иконок рисует глифы, крашей нет.

**Остаток:** RTL-локаль вживую не прогонялась; `Outlined.ErrorOutline` (был `Outlined`, не filled) не переводился — если нужен единый стиль, отдельная мелочь.

---
### 10.1 Экран категории — вечный LoadingBlock при пустом периоде
**Status:** done (2026-09-11)
**Источник:** диагностика «долгая загрузка» экрана категории (2026-09-08); подтверждён слепым аудитом 2026-09-09 (обнаружен второй файл)

**Проблема:** `CategoryTransactionsScreen.kt:109-114` и `GoalTransactionsScreen.kt:71-76` — `loaded` ставится только на второй эмиссии `snapshotFlow { transactions }.drop(1)`. Если Room вернёт `emptyList()` (пустой период), состояние не изменится (`emptyList == emptyList`), `snapshotFlow` не переэмитит → вместо EmptyState вечный спиннер.

**Решение (варианты):** ставить `loaded` по факту прихода первого значения `txFlow` (не через `drop(1)`), либо маркер-флаг «поток завершил первый эмит». Затронет только логику загрузки, не рендер.

---
### 10.2 Лидерборд — краш `SnapshotStateList cannot be saved` на устройстве
**Status:** done (2026-09-09)
**Источник:** пользовательский краш-репорт на устройстве

**Проблема:** `rememberSaveable { mutableStateListOf<String>() }` в `LeaderboardCard` падал при отрисовке (`IllegalArgumentException: SnapshotStateList cannot be saved … requireCanBeSaved`). `SnapshotStateList` не Bundle-тип; допущение о сериализуемости AutoSaver'ом из плана аккордеона оказалось неверным. Компиляция и unit-тесты не ловили — только устройство.

**Fix:** `listSaver<SnapshotStateList<String>, String>` (`save { it.toList() }`, `restore { it.toMutableStateList() }`) в `CategoryTransactionsScreen.kt`. Восстановление при ротации — по сохранённому плоскому списку. Итог: 136 тестов / 0 падений.

**Замечание (аудит 2026-09-09):** описание фикса устарело — этот `listSaver` был промежуточной итерацией; в v7 пер-кардного дизайна используется один `var expanded by rememberSaveable { mutableStateOf(false) }` на карточку (`CategoryTransactionsScreen.kt:266`). Пункт остаётся done.

---
## 11. Слепой аудит (2026-09-09)

### 11.1 CR — Swipe-actions недоступны TalkBack/клавиатуре (5 экранов)
**Status:** done (2026-09-14)
**Файл:** `ui/components/SwipeButtonLayoutBase.kt:158-179`; `History:316`, `Search:172`, `GoalTransactions:183`, `CategoryTransactions:288`, `Goals:86` (T4-CR-1)
**Fix:** `semantics { customActions }` + `Role.Button` на row или long-press-меню; визуальный свайп оставить. Проверить на устройстве.
**Реализовано:** фикс в `SwipeButtonLayoutBase.kt` (единственный prod-файл): на content-Surface `role = Role.Button` + `customActions` («Изменить»/«Удалить»), фоновая панель IconButton — `clearAndSetSemantics` (убраны «призрачные» узлы). Drag для сенсора сохранён. Новый `SwipeButtonLayoutAccessibilityTest` (3 теста) — PASS на эмуляторе Pixel_9_Pro. Детали — history.md (2026-09-14).

---
### 11.2 CR — SearchScreen рендерит весь результат не-лениво
**Status:** done (2026-09-15)
**Файл:** `screens/SearchScreen.kt:139-187`; строит `word*`-префиксы на слово (`TransactionRepositoryImpl.kt:70-73`)
**Fix:** PagingSource по FTS или плоский LazyColumn `key = id` + sticky-заголовки.
**Реализовано:** день = header-item (`Text` с фоном `backgroundSurface02`), транзакция = отдельный `items(transactions, key = it.id)` вместо `item(key="card_$date")` + `forEachIndexed { SwipeTransactionRow }`. Свайп-строка на 1 транзакцию — `SwipeTransactionRow` рендерится лениво по одной. Детали — history.md (2026-09-15).

---
### 11.3 IM — Backup round-trip теряет время → IMPORT дублирует
**Status:** done (2026-09-14)
**Файлы:** `BackupManager.kt:56-60,145`, `CSVHelper.kt:189-202,243-253`, `BackupViewModel.kt:209-221`
**Fix:** полный timestamp (JSON raw millis, CSV до секунд) либо дедуп по date-normalized ключу. Runtime-dependent на время суток транзакций.
**Реализовано:** CSV — `formatDate`/`parseDate` на формат `dd.MM.yyyy HH:mm:ss` (секунды сохранны), legacy-парсинг `dd.MM.yyyy HH:mm` оставлен для старых файлов. JSON — импорт предпочитает raw millis (`obj.getLong("date")`), `dateFormatted` — только fallback для старых версий. Новый тест `import CSV with seconds precision keeps full timestamp`.

---
### 11.4 IM — CSV-импорт молча подменяет битые даты «сейчас» / суммы на 0
**Status:** done (2026-09-14)
**Файл:** `CSVHelper.kt:195-201` (`parseDate`→`currentTimeMillis`), `:208-214` (`parseAmount`→0.0)
**Fix:** валидировать + падать loud с отчётом об ошибках.
**Реализовано:** `parseDate`/`parseAmount` теперь кидают (`DateTimeParseException`/`NumberFormatException`), битая строка записывается в `BackupData.errors`, пакет продолжает импорт. `BackupViewModel.importFile` показывает WARNING-снакбар «Пропущено строк с ошибками формата: %1$d» (новая строка `settings_import_skipped`). Тесты: `import CSV with invalid date records error and skips row`, `import CSV with invalid amount records error and skips row`.

---
### 11.5 IM — История: день в одном не-ленивом item
**Status:** done (2026-09-15)
**Файл:** `screens/History.kt:307-326` — `Column { group.transactions.forEach { SwipeTransactionRow } }`
**Fix:** транзакция = свой keyed item, день = header-item.
**Реализовано:** день (заголовок + префетч pagedTransactions) — `item(key = "day_${group.transactions.first().id}")`, каждая транзакция — `items(group.transactions, key = it.id)` в своей Card. Ленивая загрузка по строкам, устойчивые ключи при вставке сверху. Детали — history.md (2026-09-15).

---
### 11.6 IM — Dashboard пересобирает все месяцы/годы в композиции
**Status:** done (2026-09-14)
**Файл:** `screens/Dashboard.kt:98-128` → `viewmodels/DashboardDecorator.kt` + `FinanceViewModel.kt:63-77,131-138`
**Fix:** агрегация в VM (Dispatchers.Default).
**Реализовано:** декорирование перенесено из композиции в чистые функции `buildMonthData`/`buildYearData` (новый `viewmodels/DashboardDecorator.kt`, `MonthData` переехал из `Dashboard.kt` в `viewmodels`). Финансовые категории берутся из `categoryRepository` (новая `allCategoriesFlow` = expense + income). Новые флоу `allMonthsDisplayData`/`allYearsDisplayData` (`combine` + `distinctUntilChanged` + `flowOn(Default)`). Dashboard потребляет готовые данные; `CategoriesViewModel` из сигнатуры убран, `NavGraph.kt` обновлён. Орфан-категории (имя есть в транзакциях, но не в таблице) помечаются сентинелом `CategoryExpense.UNRESOLVED_COLOR` (Long.MIN_VALUE) — тему нельзя вставлять в VM (error/success различаются в light/dark), цвет резолвится в UI по знаку суммы (расход → `errorDefault`, доход → `successDefault`). Палитра — тема-независимая `availableColors` → `availableColorLongs` в `CategoryIcons.kt`; невалидный `colorIndex` → серый `0xFF9E9E9E`. Новые `DashboardDecoratorTest` (7 тестов). Итого 162 unit-теста, FAIL 0.

---
### 11.7 IM — Backup импорт/восстановление построчными insert
**Status:** done (2026-09-14)
**Файлы:** `BackupViewModel.kt:158-169,209-221`; `insertAllOrIgnore` (`TransactionDao.kt:19-21`) не используется
**Fix:** пакетная вставка (RESTORE) + bulk-дедуп (IMPORT).
**Реализовано:** RESTORE и IMPORT теперь вставляют транзакции одним батчем через `repository.insertAllOrIgnore` (возвращает rowId или -1); `inserted = count(!= -1)`, `duplicates = size - inserted`. Расширен `ImportResult.skippedRows` (из `BackupData.errors`). Тесты `BackupViewModelTest` обновлены: батч через `insertAllOrIgnore`, дедуп по вернувшимся -1.

---
### 11.8 IM — Мёртвый вертикальный срез «произвольный период»
**Status:** done (2026-09-11)
**Файлы:** `FinanceViewModel.kt:125,140,143` → `TransactionRepository[Impl].kt:18-19,89,93` → `TransactionDao.kt:94,106` (0 prod-вызовов; `getSumByTypeAndPeriod` жив только DAO-тестом `TransactionDaoTest.kt:107`)
**Fix:** удалить срез вместе с orphans-тестом.

---
### 11.9 IM — Кастомные Switch/Checkbox/RadioButton не отдают checked/selected
**Status:** done (2026-09-14)
**Файлы:** `ui/components/Switch.kt:63`, `Checkbox.kt:68`, `RadioButton.kt:56` (эталон: `AccordionItem.kt:54-64`)
**Fix:** `toggleable(role)` или `stateDescription`. Проверить на устройстве.
**Реализовано:** `clickable` + `semantics{role}` → Switch/Checkbox: `Modifier.toggleable(value, enabled, role, onValueChange={onClick()})` (отдаёт `ToggleableState` On/Off + `disabled()`); RadioButton: `Modifier.selectable(selected, enabled, role, onClick)` (отдаёт `Selected`). Ripple по-прежнему отсутствует (компоненты «плоские»). Новый `ToggleSemanticsAccessibilityTest` (4 теста) — PASS на Pixel_9_Pro.

---
### 11.10 IM — Chip: role на Row, clickable на Text, reset 16dp, нет selected
**Status:** done (2026-09-14)
**Файл:** `ui/components/Chip.kt` (55,69,80-86,111,131,140-146)
**Fix:** `toggleable`+`selected` на узле с действием; reset → IconButton ≥ 48dp.
**Реализовано:** Row → `toggleable(value=selected, role=Role.Checkbox, interactionSource, indication=null)` (отдаёт `ToggleableState` + `disabled()`; отдельный `clickable` на Text удалён — кликабельна вся строка). Reset-иконка: Box `size(48.dp)` → тач-таргет ≥ 48dp (минимум `minimumInteractiveComponentSize` не сработал в 1.7 — узел оставался 16dp, поэтому явный размер). Сохранено: press-scale анимация, guard «selected+reset → row не онбордит», два варианта (Chip/ChipItem). New tests: `chip_exposes_checkboxRole_and_checkedState`, `chip_reset_target_is_at_least_48dp` — PASS на Pixel_9_Pro (6/6 в классе).

---
### 11.11 IM — SegmentedControl без selected-семантики
**Status:** done
**Файл:** `ui/components/SegmentedControl.kt` (semantics: `role = Tab`, `selected = isSelected`, `disabled()`)
**Fix:** Закрыто 2026-09-11 вместе с приведением компонента к спеке (`feat: SegmentedControl spec-aligned`).

---
### 11.12 Minor — Dashboard `autoScrolled` срабатывает раз за сессию
**Status:** done (2026-09-14, verified без изменений кода)
**Файл:** `Dashboard.kt:139-145`
**Что:** после первого показа переключение сегмента/повторный вход открывают pager на старейшем месяце (page 0). Ротация ок.
**Fix:** сброс `autoScrolled = false` при смене сегмента (`key(selectedTab)`).
**Реализовано:** предложенный фикс уже есть в дереве (`key(selectedTab)` + `rememberSaveable` + `LaunchedEffect(activeData)` scroll — коммит `bd4e9ee`). Проверено на Pixel_9_Pro: первый вход → «Сентябрь» (новейший), сегмент «Годы»→«Месяцы» → снова «Сентябрь», уход в «Историю» и возврат → «Сентябрь» сохранён. Правок не потребовалось.

---
### 11.13 Minor — Поиск: проскакивают результаты предыдущего запроса
**Status:** done (2026-09-14)
**Файл:** `SearchScreen.kt:66-72,119`
**Fix:** guard показывать ввод целиком (сбрасывать `searchResults` при смене `searchQuery`).
**Реализовано:** `collectAsStateWithLifecycle` при смене потока держит старое значение до первой эмиссии нового — старые результаты на кадр проскакивали. Добавлен гейт `resultsQuery` (квери, для которой пришли результаты) + `currentResults = if (searchResults != null && resultsQuery == debouncedQuery) searchResults else null` — при смене запроса список показывается только когда он принадлежит текущему `debouncedQuery`.

---
### 11.14 Minor — Snackbar-события теряются (trySend игнорируется + collectLatest)
**Status:** done (2026-09-14)
**Файлы:** `EventHelper.kt:14-16`, `Snackbar.kt:36-46`
**Fix:** считать `trySend` (очередь сообщений) или `conflict`-стратегия.
**Реализовано:** `Snackbar.kt` — `collectLatest` → `collect`: очередь событий показывается последовательно, каждое сообщение держит полные 2 с (раньше новое событие отменяло текущий показ — сообщение теряло время на экране). `trySend` не трогали: `Channel.BUFFERED`(64) — потеря только при >64 необработанных событий.

---
### 11.15 Minor — swipeKey в `pointerInput(Unit)` устаревает при reuse слота
**Status:** done (2026-09-14)
**Файл:** `SwipeButtonLayoutBase.kt:157-179`
**Fix:** `pointerInput(swipeKey)` или актуальное значение из состояния в жесте.
**Реализовано:** `.pointerInput(Unit)` → `.pointerInput(swipeKey, totalButtonsWidthPx, thresholdPx)` — жест пересоздаётся при смене ключа строки/ширины панели в reused-слоте LazyColumn (столые `swipeKey`/`threshold` больше не применяются к новой строке).

---
### 11.16 Minor — Дубликаты имён категорий: визуалы и lookup конфликтуют
**Status:** done (2026-09-14)
**Файлы:** `CategoryDao`, `CategoryVisuals.kt:24-33`, `Dashboard.kt:84-94`, `CategoryTransactionsScreen.kt:85-87`
**Fix:** unique-индекс `name` + разрешение конфликта при rename/insert.
**Реализовано:** Room v10→11: `@Entity(indexes=[Index("name", unique)])` + `MIGRATION_10_11` (дедуп по `MIN(id)` перед созданием индекса — существующие дубли сжимаются без потери транзакций, т.к. они ссылаются на имя, а не на id). `CategoriesViewModel.addCategory/updateCategory`: предпроверка по `getAllOnce()` + WARNING-снакбар «Категория с таким названием уже есть...» до записи; БД-констрейнт остаётся backstop. См. 11.16.1 для инфра-заметки о тестах миграций.
**Тесты:** новый `migration_10_to_11_deduplicates_names_and_adds_unique_index` — PASS.

#### 11.16.1 Infra — MigrationTest не может найти исторические schema (1.json/8.json/9.json)
**Status:** done (2026-09-15)
**Причина:** `MigrationTestHelper.createDatabase(version)` в этой версии Room читает экспортируемый schema-JSON стартовой версии из assets. В репо лежит только `10.json` (позже добавлен `11.json`); 1/8/9 никогда не экспортировались. Потому `migration_8_to_9`, `migration_1_to_10_full_chain`, `migration_9_to_10` падали до правок 11.16 и падают сейчас (FileNotFoundException). Фикс 11.16 подключил `schemas/` в androidTest assets (sourceSet в `app/build.gradle.kts`) — это оживило `migration_10_to_11`.
**Fix (предложение):** сгенерировать/уточнить недостающие 1.json/8.json/9.json либо отказаться от валидации стартовых версий. Отдельная задача, не в scope 11.16.
**Реализовано:** стартовая БД создаётся напрямую (`createRawDatabase(version, schema)` в `MigrationTest.kt` — `context.deleteDatabase` + `FrameworkSQLiteOpenHelperFactory` с `SupportSQLiteOpenHelper.Callback`, схема через `execSQL`), без schema-JSON стартовых версий; JSON 1/8/9 не существует и больше не нужен. Валидация финальной схемы против 10/11.json сохраняется целиком (`runMigrationsAndValidate` + штатный `RoomOpenHelper.onValidateSchema`). Заодно исправлен `MIGRATION_6_7`: `tokenize=\`unicode61\`` → `tokenize=unicode61` (бэктики дали бы опцию `tokenize=\`unicode61\`` ≠ схемной `tokenize=unicode61` в сравнении `FtsTableInfo.options`). В v8-seed добавлен FTS4 со старыми триггерами `_ai/_ad/_au` — реальный v8 имел FTS, без него валидация против 10.json упала бы на отсутствии `transactions_fts`. Подтверждено по исходникам room-runtime 2.6.1: имена индексов с префиксом `index_` при сравнении игнорируются (`TableInfo.Index.equals`, `DEFAULT_PREFIX`), поэтому рассинхрон `index_transactions_unique` (8→9) vs `index_transactions_date_amount_category_note` (схема) не дефект — `MIGRATION_8_9` не трогалась. Проверено: `compileDebugKotlin`/`compileDebugAndroidTestKotlin` SUCCESS, `testDebugUnitTest` SUCCESS. Прогон instrumented-тестов на эмуляторе не выполнялся (эмулятор недоступен) — компиляция androidTest да. Детали — history.md (2026-09-15).

---
### 11.18 Minor — CSV-экспорт на Android < Q не пишет GOALS
**Status:** done (2026-09-14)
**Файл:** `CSVHelper.kt:151` (`saveToDownloadsOld`)
**Fix:** передать goals в `writeContent`.

---
### 11.19 Minor — Мёртвые хелперы: formatCount/formatNumber/formatPercent/DEFAULT_UNIT
**Status:** done (2026-09-11)
**Файл:** `FormatUtils.kt:6,71,88,118`

---
### 11.20 Minor — Мёртвый компонент Icon (самописная обёртка)
**Status:** done (2026-09-14)
**Файл:** `ui/components/Icon.kt` — 0 импортов; все `Icon(` → material3.
**Реализовано:** файл удалён; единственный caller (`SegmentedControl.kt:124-132`, тот же пакет — работал без импорта) переведён на `material3.Icon` + `Modifier.size(iconSize)`.

---
### 11.21 Minor — Мёртвый компонент Informer + InformerType
**Status:** done (2026-09-14)
**Файл:** `ui/components/Informer.kt` — только свои `@Preview`.
**Реализовано:** файл удалён (0 импортов из прод/тестов, только собственные @Preview).

---
### 11.22 Minor — 8 неиспользуемых строк
**Status:** done (2026-09-11)
**Файл:** `strings.xml` — `settings_export_progress`, `settings_import_progress`, `settings_import_all_duplicates`, `error_unknown`, `expenses_label`, `transactions_count`, `category_total`, `goals_placeholder`.

---
### 11.23 Minor — 8 шаблонных цветов + 2 xml (backup rules) без ссылок
**Status:** done (2026-09-15)
**Файлы:** `res/values/colors.xml:3-9`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`
**Реализовано:** из `colors.xml` удалены 7 мёртвых шаблонных цветов (`purple_200/500/700`, `teal_200/700`, `black`, `white`) — по всему `app/src` только определения, 0 ссылок; остались launcher-цвета (`launcher_*_bg`) и `splash_background` (используются mipmap-anydpi/themes-v31). Удалены `res/xml/backup_rules.xml` и `res/xml/data_extraction_rules.xml` + папка `res/xml/`: `allowBackup="false"`, атрибутов `fullBackupContent`/`dataExtractionRules` в манифесте нет, ссылок нигде нет. Проверено: `compileDebugKotlin` + `processDebugResources` SUCCESS. Требование про `lint` снято — ресурсы реально мёртвые (grep по `app/src`), правка не влияет на рендер.

---
### 11.24 Minor — `java.util.logging` молчит на Android
**Status:** done (2026-09-14)
**Файлы:** `RepositoryFlow.kt:7-8,17`, репо-impl, `BackupManager.kt:20`, `CSVHelper.kt:18`, `BackupViewModel.kt:27`, `BackupScreen.kt:54`
**Fix:** адаптер `utils/AndroidLogger.kt` на `android.util.Log` (runCatching для JVM-тестов).

---
### 11.25 Minor — Перформанс-находки (History keys/перегруппировка, DateUtils, elevationShadow, regex, cachedIn, авто-детект, «Другое» не-лениво)
**Status:** done (2026-09-15)
**Файлы:** `History.kt:292,247-280`; `DateUtils.kt:162-176`; `Theme.kt:131-184`; `EditTransactionScreen.kt:145`, `AddTransaction.kt:61,123`, `TransactionRepositoryImpl.kt:71-72`; `FinanceViewModel.kt:149-157`; `AddTransaction.kt:160-168`; `CategoryTransactionsScreen.kt:278-302` (детали — отчёт T3, пункты p5-p12)

---
### 11.26 Minor — A11y-мелочи (progress/donut семантика, тач-таргеты 36-40dp, KeyboardType.Text в сумме)
**Status:** done (2026-09-15); MI-3 закрыт осознанно — KeyboardType.Text оставлен (math-выражения, согласовано с пользователем)
**Файлы:** `ProgressBar.kt:37-50`, `DonutChart.kt:36-62`, `UniversalCell.kt:130`, `Avatar.kt:38,85-87`, `EmptyState.kt:79`, `AddTransaction.kt:272-275`

---
### 11.27 Minor — Контраст: warning-тег в тёмной ≈2.3:1, avatar ≈3.8:1
**Status:** done (2026-09-15)
**Файлы:** `UniversalCell.kt:145-166` (CellTag), `Avatar.kt:34-42`, новый `ui/theme/ColorContrast.kt`
**Реализовано:** добавлена чистая утилита WCAG-контраста (`contrastRatio`, `compositeOver`, `ensureTextContrast` — бинарный поиск по lerp к белому/чёрному до ≥4.5:1). `CellTag`: текст = `ensureTextContrast(color, compositeOver(color@15%, surface))` (без рендер-изменений: фон остаётся полупрозрачным, меняется только цвет текста). `Avatar`: `effectiveTextColor = ensureTextContrast(textColor, backgroundColor)` для текста и иконки. Проверено расчётами: Warning30 на тёмном тинте Gray10 ≈2.5:1 → ≥4.5; Brand40 на Gray15 (тёмный) ≈3.3:1 → ≥4.5; Brand40 на Gray80 (светлый) ≈3.75:1 → ≥4.5. Тесты: `ColorContrastTest` (10 тестов, JVM). Прогон `testDebugUnitTest` SUCCESS (180 тестов).

---
### 11.28 Документация — 15 расхождений AGENTS.md/about.md/backlog с кодом
**Status:** done (2026-09-10)
**Суть:** AGENTS.md: BaseViewModel/DataStore/one-VM-per-screen/29 компонентов/цифры тестов — противоречат коду; about.md: навигация (8 роутов/`dashboard`/`{categoryId}`), шрифт NunitoSans, 22 компонента, тесты ~52, «Deferred: forms rotation» — устарело; backlog 9.3 (см. секцию 9), 3.1 (см. выше), 10.2 (см. выше) — обновлены
**Fix:** правки документов (F1–F15 в отчёте) внесены: AGENTS.md — EventHelper/6 VM на 17 экранов/DataStore/35 компонентов/136+37 тестов/`elevationShadow`; about.md — 17 роутов (`overview`, `{name}/{year}/{month}`), Onest, 35 компонентов, 136+37 тестов, 65 SemanticColors, Spacing `ms`, Radius `btn`, F10/F11. Применено 2026-09-10 вместе с `docs/figma-mcp.md`. Отклонение DataStore зафиксировано в AGENTS.md (согласовано с 8.1).

---
### 11.29 Minor — Визуальная верификация figma-компонентов 11.x на устройстве/эмуляторе
**Status:** done (2026-09-18 — проверено пользователем на устройстве, возражений нет)
**Суть:** 6 компонентов (Checkbox, RadioButton, Switch, Tag, ModalCard, PanelHeader+BottomSheet) и раскатка `AppTextField` на экраны категорий/целей проверены только по коду и тестам (184/0). Pixel-эквивалент Figma-спек (особенно: Tag ColorScheme в обеих темах, PanelHeader DRAG/DOWN_POINT — принятые допущения: пил brandDefault / ExpandMore chevron, close-скринии в период-пикере History) не подтверждён на устройстве.
**Результат:** пользователь просмотрел на устройстве 2026-09-18 — допущения (пил brandDefault / ExpandMore chevron, close-скринии), обе темы и экраны раскатки приняты, возражений нет. Совместно с охватом аудита компонентов (11.31) закрыто.
**Файлы:** `ui/components/{Checkbox,RadioButton,Switch,Tag,ModalCard,PanelHeader}.kt`, `ui/components/BottomSheet.kt`, `screens/{AddCategory,EditCategory,AddGoal,EditGoal,History}.kt`

---
### 11.30 Deferred — material3 `header`-слот у ModalBottomSheet при обновлении BOM
**Status:** done (2026-09-21) — апгрейд BOM 2026.09.00 выполнен (material3 1.4.0), параметра `header` по-прежнему нет → суть перенесена в 11.36.
**Суть:** `PanelHeader` в `UniversalBottomSheet` рендерится первым дочерним элементом content-столбца, а скрин-`header` — под ним. При появлении штатного `header`-слота стоит перенести PanelHeader+скрин-header туда (отвязка от прокрутки, штатный drag-контракт).
**Файлы:** `ui/components/BottomSheet.kt:41-68`

---
### 11.31 Аудит использования компонентов дизайн-системы + adoption неиспользуемых
**Status:** done (2026-09-18)
**Суть/Реализовано:** аудит использования компонентов дизайн-системы + adoption неиспользуемых (план `docs/superpowers/plans/2026-09-17-component-unification.md`, 13 задач): единый `Chip` с анимированным крестиком сброса; `UniversalBottomSheet` с параметром `title` (единая `dismissSheet`, тип-пикер приведён к DRAG-пилю, date-пикер без клиппинга); note-поле в редактировании — многострочное; загрузка через `LoadingBlock` (Search, пагинация History); save в `ButtonBar` bottomBar на AddGoal/AddCategory; pull-to-refresh на 7 список-экранах; `ProgressBar` в `GoalProgressCell` (successSoft); `ErrorBlock` на ошибке загрузки History; 2 `AlertDialog` → `ModalCard` (delete категории, импорт); кастомный `RadioButton` в ThemeScreen; Dashboard маскирует суммы через `MaskedAmountText` (blur, без визуальных изменений); галерея на `Chip`, навигационные иконки через `SearchIcon`/`CategoryIcon`.
**Верификация:** compileDebugKotlin SUCCESS, testDebugUnitTest 184/0 по каждой задаче; коммиты e90255d..522dbd9.
**Файлы:** 13 задач (см. план).

---
### 11.32 a11y-регрессия — тач-таргет сброса чипа < 48dp (androidTest падает)
**Status:** done (2026-09-18)
**Суть:** pre-existing с 2026-09-15 (коммит ac64301, сжатие reset-контейнера 48→24dp): androidTest `ToggleSemanticsAccessibilityTest.chip_reset_target_is_at_least_48dp` (узел сброса чипа < 48dp) падает и на HEAD плана аудита (запущен проверкой Task 1; в гейте не участвует — unit-only). Единый `Chip` Task 1 сохранил контейнер 24×24 + иконку 14dp.
**Реализовано:** `Chip.kt` — контейнер крестика сброса `Box.size(24.dp)` → `Box.size(48.dp)` (commit `f1ce496`). Слот рисуется только внутри `AnimatedVisibility(showReset)` — рост чипа при скрытом крестике не возвращается (отличие от 11.15, где бокс резервировался всегда); иконка 14dp по центру. Тест не менялся — контракт (≥48×48) восстановлен под него.
**Верификация:** `compileDebugKotlin` / `testDebugUnitTest` **184/0** / `compileDebugAndroidTestKotlin` SUCCESS. Инструментальный прогон `chip_reset_target_is_at_least_48dp` — на эмуляторе/устройстве (недоступны здесь); вывод о 48×48-узле из структуры узлов (бокс 48dp + clickable-мержинг), паттерн проходил в 11.10.

---
### 11.33 Minor — lint-механика Compose: AutoboxingStateCreation, ObsoleteSdkInt, RedundantLabel, ScopedStorage, QueryPermissionsNeeded, DataExtractionRules
**Status:** done (2026-09-20)
**Файлы:** `MainActivity.kt:79`; `screens/{AddCategoryScreen,AddGoalScreen,CategoryTransactionsScreen,EditCategoryScreen,EditGoalScreen,EditTransactionScreen,History}.kt`; `screens/BackupScreen.kt:239`; `AndroidManifest.xml` (label, WRITE_EXTERNAL_STORAGE, permission $queries, data_extraction_rules + full_backup_content, backup_rules/data_extraction_rules xml как ещё существовали); `res/xml/{backup_rules,data_extraction_rules}.xml` (пересозданы как ресурсы).
**Реализовано:** (1) **AutoboxingStateCreation ×8** — `mutableStateOf(Int/Long/Double)` → `mutableIntStateOf`×4, `mutableLongStateOf`×2, `mutableDoubleStateOf`×1 в 7 файлах (History:76-77 обе даты, History:140, EditTransactionScreen:66, AddCategoryScreen:45, AddGoalScreen:47, EditCategoryScreen:50, EditGoalScreen:48). (2) **ObsoleteSdkInt** (MainActivity:79) — `if (SDK_INT >= M)` бессмыслен при minSdk 26 → guard убран, прямой вызов `WindowCompat`. (3) **RedundantLabel** (manifest:34) + **RedundantLabel** activity-alias — `android:label="@string/app_name"` удалён у activity и 4 activity-alias (наследуется от application, lint RedundantLabel настой на удалении). (4) **ScopedStorage** (manifest:8) — `WRITE_EXTERNAL_STORAGE` оставлен для legacy-экспорта на API 26–29 (см. 11.34) + `tools:ignore="ScopedStorage"` на строке пермишена. (5) **QueryPermissionsNeeded** (BackupScreen:239) — `resolveActivity` guard удалён: `ActivityNotFoundException` ловится существующим try/catch, больше не требуется `<queries>`. (6) **DataExtractionRules** (manifest:22) — добавлены `android:fullBackupContent` + оба xml-ресурса `backup_rules`/`data_extraction_rules` (ранее удалены как мёртвые, теперь нужны, т.к. allowBackup="false" требует backup-правил при minSdk 26 < 31).**
**Верификация:** `compileDebugKotlin --rerun-tasks` SUCCESS (23 cp правки); `lintDebug` — все 6 категорий исчезли из отчёта (остались только deferred-категории депенденси 11.30: GradleDependency/NewerVersionAvailable/OldTargetApi/AGP — 4 правила, отдельный заход); `testDebugUnitTest` изолированно SUCCESS (известный флейк 7.2 при полном suite).

---
### 11.33 Minor — lint Compose-механика: ModifierParameter / UseOfNonLambdaOffsetOverload / ModifierFactoryExtensionFunction
**Status:** done (2026-09-20)
**Файлы:** `ui/components/{AccordionItem,ActionCard,AppImage,Button,CustomNavigationBar,EmptyState,LoaderDots,NavBarSearch,PanelHeader,UniversalCell,AppTextField,SegmentedControl,Switch}.kt`, `ui/theme/Theme.kt`
**Реализовано:** 16 lint-warning закрыты: (1) 3× `Modifier.offset(dp)` → лямбда-`offset { IntOffset(...) }` (member `Dp.roundToPx()`, убраны ошибочные импорты); (2) 10× `modifier` переставлен первым optional-параметром; `Button` оставлен на `@Suppress("ModifierParameter")` — дефолт `Modifier.fillMaxWidth()` намеренный контракт (27 call-sites), смена дефолта вне scope; (3) `ShadowSystem.small/medium/large` → top-level extension'ы `Modifier.smallShadow/mediumShadow/largeShadow`, `elevationShadow` делегирует через receiver. Проверено: `compileDebugKotlin --rerun-tasks` SUCCESS; `lintDebug` — 0 нарушений трёх категорий; изолированный `testDebugUnitTest` SUCCESS (полный suite — известный флейк 7.2). Детали — history.md (2026-09-20).

---
### 11.35 Minor — остаточные compile-deprecations после апгрейда (hiltViewModel, LocalLifecycleOwner, Locale, createComposeRule v2 и пр.)
**Status:** done (2026-09-21)
**Суть:** после dependency-апгрейда (11.30) в `compileDebugKotlin` остались deprecation-warnings (не lint, компиляция): `hiltViewModel` → `androidx.hilt.lifecycle.viewmodel.compose` (MainActivity.kt:75,83-88, NavGraph.kt:147); `LocalLifecycleOwner` → lifecycle-runtime-compose (MainActivity.kt:88); `Icons.AutoMirrored.Filled.ReceiptLong` (CategoryIcons.kt:62); `Locale(p0,p1)` Java-deprecated (CSVHelper.kt:206, FormatUtils.kt:6; замена `Locale.forLanguageTag`/`Locale.Builder` — аккуратно с поведением); Redundant-касты/`Unnecessary safe call` (History.kt:48, AppTextField.kt:202, DashboardDecorator.kt:8). В androidTest: `createComposeRule()` deprecated → `androidx.compose.ui.test.junit4.v2.createComposeRule` (2 файла, мин. v2 API — StandardTestDispatcher, проверять синхронизацию тестов). Отдельные изменения, каждое со своей min-проверкой.
**Файлы:** `MainActivity.kt`, `navigation/NavGraph.kt`, `data/CategoryIcons.kt`, `utils/{CSVHelper,FormatUtils}.kt`, `screens/History.kt`, `ui/components/AppTextField.kt`, `viewmodels/DashboardDecorator.kt`, `androidTest/.../{SwipeButtonLayoutAccessibilityTest,ToggleSemanticsAccessibilityTest}.kt`
**Реализовано:** (1) `hiltViewModel` → `androidx.hilt.lifecycle.viewmodel.compose` (MainActivity.kt ×6, NavGraph.kt:15); (2) `LocalLifecycleOwner` → `androidx.lifecycle.compose.LocalLifecycleOwner` (MainActivity.kt:88); (3) `Icons.Default.ReceiptLong` → `Icons.AutoMirrored.Filled.ReceiptLong` (CategoryIcons.kt:62); (4) `Locale("ru")`/`Locale("ru","RU")` → `Locale.forLanguageTag("ru")`/`Locale.forLanguageTag("ru-RU")` (CSVHelper.kt:206, FormatUtils.kt:6 — поведение идентично, форматирование и парсинг не меняются); (5) `restore = { it?.let {...} }` → `restore = { TransactionType.valueOf(it) }` (History.kt:48, параметр `String`, safe-call избыточен); `leadingIcon?.invoke()` → `leadingIcon.invoke()` (AppTextField.kt:202, ветка `if (hasLeadingIcon)`); `0xFF9E9E9E.toLong()` → `0xFF9E9E9E` (DashboardDecorator.kt:8); (6) `createComposeRule()` → `androidx.compose.ui.test.junit4.v2.createComposeRule` (SwipeButtonLayoutAccessibilityTest.kt:13, ToggleSemanticsAccessibilityTest.kt:9).
**Верификация:** `compileDebugKotlin` + `compileDebugAndroidTestKotlin --rerun-tasks` SUCCESS; целевые deprecation-warnings 11.35 исчезли (остались только 2 pre-existing в `MigrationTest.kt` — вынесены в 11.37, к утверждённому scope не относятся); `testDebugUnitTest` — 184/0 PASS; `lintDebug` — **No issues found** (0/0). Инструментально на эмуляторе Pixel_9_Pro (2026-09-21): `SwipeButtonLayoutAccessibilityTest` 3/3 PASS, `ToggleSemanticsAccessibilityTest` 6/6 PASS — v2 `createComposeRule` (StandardTestDispatcher) синхронизацию не сломал; каждый тест отдельным запуском `connectedDebugAndroidTest -P...class=...` (два класса в одном аргументе — «Selection failed»).

---
### 11.37 Minor — pre-existing deprecations в MigrationTest (Room auto-migrations)
**Status:** done (2026-09-21)
**Суть:** найдены при пере-компиляции `compileDebugAndroidTestKotlin --rerun-tasks` (2026-09-21, не связаны с 11.30/11.35 — файла не трогали): (1) `MigrationTestHelper` ctor deprecated — «Cannot be used to run migration tests involving auto migrations» (MigrationTest.kt:19); (2) Java type mismatch: inferred `String?`, expected `String` (MigrationTest.kt:21). Вероятно связаны с обновлением Room до версии с auto-migration (едва ли имеет значение, но проверить с `pendingMigrations`/`SchemaToBundle`?, или уточнить сигнатуру). Отдельный заход с проверкой instrumented-тестов на эмуляторе.
**Файлы:** `androidTest/.../data/MigrationTest.kt:19,21`
**Реализовано:** (1) `MigrationTestHelper(Instrumentation, String assetsFolder, Factory)` deprecated-ctor заменён на современный `MigrationTestHelper(Instrumentation, FinanceDatabase::class.java)` — String + type-mismatch ушли; (2) вскрыт сопутствующий dependency-баг: Room 2.8.5 `room-migration` требует kotlinx-serialization-json **1.8.1** (bundle-схемы), а граф прибивал 1.7.3 (savedstate) → AbstractMethodError во всех 4 миграц-тестах; добавлен явный `kotlinx-serialization-json:1.8.1` + поднят в toml. Проверено на эмуляторе: 3/4 миграций PASS; упал `migration_8_to_9` — SQL logic error (см. 11.38).
**Верификация:** 2026-09-21 на Pixel_9_Pro: `MigrationTest` = migration_9_to_10 PASS, migration_1_to_10_full_chain PASS, migration_10_to_11 PASS, migration_8_to_9 FAIL (SQLiteException SQL logic error — переносится в 11.38). `compileDebugAndroidTestKotlin` без deprecation-warnings.

---
### 11.38 Bug — migration_8_to_9 FAIL: SQL logic error при DELETE в MIGRATION_8_9
**Status:** done (2026-09-21)
**Root Cause:** `MIGRATION_6_7` создавал FTS4-триггеры устаревшего формата `transactions_fts_ai/_ad/_au`, где удаление индексной записи выполнялось через специальную команду `'delete'` FTS4 (`INSERT INTO transactions_fts(...) VALUES ('delete', old.rowid, ...)`). Для FTS4 с внешней `content=`-таблицей на современных системных SQLite (эмулятор, 3.42+) команда `'delete'` требует, чтобы контент-строка ещё существовала (читает токены из неё), а при AFTER DELETE строки уже нет → SQL logic error. В цепочке 1→10 DELETE в MIGRATION_8_9 не удалял строки (нет дубликатов), поэтому триггеры не срабатывали и тест был зелёным — баг был скрыт.
**Fix:** `MIGRATION_6_7` переведён на Room-паттерны `room_fts_content_sync_*` (BEFORE UPDATE/DELETE → `DELETE FROM fts WHERE docid=old.rowid`, AFTER UPDATE/INSERT → `INSERT INTO fts(docid, ...)`), как в актуальных схемах 10/11.json и фикстурах v9/v10 теста. Фикстура v8 в `MigrationTest.kt` синхронизирована с новым форматом. Это устраняет баг и на будущее: любой апгрейд v6→... с дубликатами транзакций больше не упадёт.
**Реализовано:** `FinanceDatabase.kt` (MIGRATION_6_7 триггеры), `MigrationTest.kt` (v8-fix)
**Верификация:** эмулятор Pixel_9_Pro: `MigrationTest` = **4/4 PASS**; `testDebugUnitTest` PASS (184); чужие авынтесты (см. 11.37) не затронуты.
**Ограничение:** фикстуры v8/v9/v10 в тесте — «исторические снимки» без schema-JSON (документировано), см. 11.16.1; формат триггеров выровнен с фактическим Room-паттерном.

---
### 11.39 Компоненты/экраны без @Preview (технический долг покрытия)
**Status:** done (2026-09-22)
**Суть:** аудит покрытия `@Preview`: 12/39 компонентов и 0/17 экранов имели превью — UI нельзя было смотреть в Android Studio до сборки. Правило в AGENTS.md сформулировано неявно и допускало пробелы.
**Реализовано:** (1) `@Preview` добавлены 11 компонентам (`AccordionItem`, `BottomSheet`, `DonutChart`, `MaskedAmountText`, `ModalCard`, `NavigationBarWithFab`, `PrivacyHintDialog`, `PullToRefresh`, `ShimmerEffect`, `Snackbar`, `SwipeTransactionRow`); `FaceDownSensor` не composable — превью не требуется (итог 38/39). (2) Все 17 screen-composable переведены на паттерн «публичная обёртка (collect VM) → private `*Content` со статусом/колбеками/фабриками» + `@Preview` на content с sample-данными без ViewModels. History переименован в `HistoryScreen` (NavGraph:65 обновлён). (3) AGENTS.md: правило усилено — «Every screen and reusable component must have a @Preview (on a stateless *Content/stateless function with sample data)».
**Верификация:** `:app:compileDebugKotlin` BUILD SUCCESSFUL; `testDebugUnitTest` 184/0 BUILD SUCCESSFUL.
**Файлы:** `ui/components/*.kt` (11), `screens/*.kt` (17), `navigation/NavGraph.kt` (1 вызов), `AGENTS.md`, `docs/history.md`.

---
### 11.40 Fix — EventHelper.sendEvent: тихая потеря события при переполнении буфера
**Status:** done (2026-09-22)
**Root Cause:** `EventHelper.sendEvent` игнорировал результат `Channel.trySend` (`Channel.BUFFERED`, ёмкость 64) — при заполненном буфере snackbar-событие терялось без лога и без сигнала; тестов на EventHelper не было.
**Fix:** `sendEvent` возвращает `Boolean = trySend(event).isSuccess` (source-compatible, 25 call-sites без изменений); добавлен `EventHelperTest` (3 теста: true на успех, FIFO-доставка буферизованных до первого коллектора, false на переполнение).
**Реализовано:** `utils/EventHelper.kt` (1 строка), `test/utils/EventHelperTest.kt` (новый).
**Верификация:** `testDebugUnitTest` — 187/0 PASS (184 + 3 новых); `compileDebugKotlin` BUILD SUCCESSFUL.
**Риски:** возврат Boolean пока только наблюдаемость, retry/backpressure/SharedFlow (смена контракта) — отдельная задача при необходимости.

---
### 11.41 Поверхности в светлой теме неразличимы (контраст 2%) — пересмотр решения 8.3
**Status:** closed (закрыто 2026-10-06 — продуктовое решение владельца: «закрыть и забыть»)
**Решение:** равные тона `backgroundElevated01..05` в светлой теме остаются как есть — границы поверхностей (карточка/фон, чипы, весь слой Material3) сознательно не разводятся, прежнее решение 8.3 в силе. Тёмный рамп не замеряется. `ColorContrastTest.kt` по-прежнему покрывает только контраст текста; assert на контраст поверхностей не добавляется.
**Источник:** переоткрытие 8.3 по замеру пикселей на живом скриншоте (`ModalCard` в privacy-hint, светлая тема, Pixel_9_Pro, 1280×2856, density 3):
**Суть:** пользователь жаловался на «убогие» модальные окна. Замер показал, что структурная часть жалобы — не в компоновке:
- фон экрана = `#FAFAFA` (`backgroundSurface02`), карточка = `#FFFFFF` (`backgroundElevated01`) → **разница 5/255 (2%)**;
- чипы: `#F4F4F4` (`backgroundSurface03`) на `#FAFAFA` → **разница 6/255 (2,4%)**;
- `surfaceContainer` (Theme.kt:399) = `backgroundSurface01` = `#FFFFFF`, поэтому **весь слой Material3** — карточки, диалоги, поля ввода, снекбары — лежит на тех же 2%.

**Почему это открытый вопрос, а не просто баг:** пункт 8.3 был закрыт 2026-09-15 с явным решением «Light `backgroundElevated01..05` = 5 одинаковых `GrayWhite` — остаётся (осознанно: токены-примитивы для будущей настройки, визуально совпадают с surface, дефектом не являются)». Замер показывает, что «визуально совпадают» — это и есть проблема: границы не читаются. Это решение пользователя, поэтому переоткрываю, а не правлю молча.

**Что нужно решить:** (1) действительно ли равные тона оставить — тогда нельзя считать жалобу на вид закрытой пунктом 4; (2) либо развести `backgroundElevated01` / `backgroundSurface03` от `backgroundSurface02` (и пересчитать `surfaceContainer`), тогда ModalCard, чипы и Material3-слой получат границы. Тёмный рамп (`Gray10/15/20`, Theme.kt:355-357) **не измерен** — при выборе варианта его тоже надо замерить, иначе светлая тема починится, а тёмная окажется хуже.

**Защита от регрессии:** `ColorContrastTest.kt` покрывает только контраст **текста** (4.5:1); контраста поверхностей он не проверяет, поэтому текущие 2% ничем не зафиксированы. Стоит добавить assert на контраст поверхности к фону.

---
### 11.42 Тактильная обратная связь: незакрытые хвосты
**Status:** closed (закрыто 2026-10-05)
**Сделано (2026-10-02):** `utils/Haptics.kt` — `select()` / `confirm()` / `error()` на Compose `HapticFeedback` + `LocalHaptics`; `select()` в `Chip`, `ChipSelect`, `Switch`, `Checkbox`, `RadioButton`, `SegmentedControl`; `error()` в `AppSnackbarHost`. Цепочка `vibrateOnError` (MainActivity → MarleApp → AppSnackbarHost) удалена как ненужная прокладка.
**Закрыто (2026-10-05), все три хвоста:**
1. ~~**`SettingsViewModel.kt:70`** бьёт через `VibrationController`~~ — ViewModel больше не вибрирует (`SettingsViewModel.kt:67-71`: только комментарий, вызов убран), `VibrationController.kt` удалён вместе с тестом. **Сделано не так, как планировалось здесь же в бэклоге:** вместо расширения `EventHelper`/`UiEvent` («событие `Haptic`» в `Channel<UiEvent>`) оказалось достаточно реакции прямо в `MarleApp.kt:53-56` — он и так уже наблюдает `privacyHidden`, поэтому `LaunchedEffect(privacyHidden) { if (privacyHidden) haptics.confirm() }`. Событийная шина не потребовалась; предложенный здесь ранее способ был лишним шагом. Там же ловится только переход в `true`: сброс флага при выключении настройки тикать не должен.
2. ~~**`confirm()` нигде не подключён**~~ — подключён в `BackupScreen.kt:143,153`, `EditCategoryScreen.kt:276`, `PrivacyHintDialog.kt:37,44`.
3. ~~**`heroImage` не заполнен**~~ — заполнен в `BackupScreen.kt:137` и `EditCategoryScreen.kt:265`, для этого добавлен компонент `ModalHero.kt`.
**Следствия:** из `AndroidManifest.xml` снято разрешение `VIBRATE` — после удаления `VibrationController` оно осиротело, а `performHapticFeedback` его не требует. Удалены тесты «не вибрирует» из `SettingsViewModelTest`: свойство «ViewModel не трогает вибромотор» теперь гарантировано типами (`Haptics` требует `HapticFeedback`, доступный только в композиции), но явной фиксации в тестах больше нет.
**Риски (остаются):** тактильное ощущение на эмуляторе не проверяется в принципе — подтвердить может только человек на реальном устройстве.
**Расширено (2026-10-21):** покрытие выросло с «элементы выбора + три модалки» до действий: сохранение операции (`AddTransaction.kt`, `EditTransactionScreen.kt`) — `confirm()`, ошибка валидации — `error()`; свайп-«изменить» — `select()`, свайп-«удалить» — `confirm()` (`SwipeButtonLayoutBase.kt`); смена вкладки (`FloatingTabBar.kt`) — `select()` и только при реальной смене вкладки; пять модалок `AddCashbackScreen.kt` — `confirm()`. `ModalCard` не менялся: ручные `haptics.confirm()` в `BackupScreen`/`EditCategoryScreen`/`PrivacyHintDialog` остались (перенос в компонент дал бы двойной тик). Инструментальные тесты: `FloatingTabBarHapticsTest`, `SwipeButtonLayoutHapticsTest`.

---
## 12. Остатки независимого аудита (2026-10-06)

### P0-остаток

**12.1 Восстановление из бэкапа не атомарно**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** введены `data/TransactionRunner` + `RoomTransactionRunner` (`database.withTransaction`) и `data/BackupRestoreRepository(Impl).replaceAll(...)`: очистка трёх таблиц и все вставки идут в одной транзакции; `BackupViewModel.restoreAll` проверяет только политику (пустой разбор → отказ) и маппит отчёт. Пропуск битых категорий/целей сохранён, `CancellationException` и отказы БД пробрасываются → откат. Проверено JVM-тестами + mutation check (см. `docs/history.md` за 2026-10-06).
**Осталось:** откат на устройстве не наблюдался (структурный тест + семантика Room). Нужен instrumented-тест «вставка падает после очистки → наполнение на месте» — добавлен в 12.2.

**12.2 Прогон instrumented-тестов не подтверждён**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** `./gradlew connectedDebugAndroidTest` на эмуляторе `Pixel_9_Pro` — **63 теста / 0 падений** (10 файлов). Счётчики в `AGENTS.md` обновлены: 57/8 классов/9 файлов → 63/9/10 (добавлен `ModalHeroTest` (4), `PrivacyHintDialogTest` 5→7). Попутно исправлен новый `ModalHeroTest.hero_circle_uses_brand_colors_by_default`: `captureToImage()` узла вернул весь корень композиции (1280×2856), поэтому процентильные сэмплы били мимо круга 72.dp — координаты пересчитаны от bounds иконки и `density`, тест проверен на эмуляторе.
**Осталось (в этот прогон не вошло):** три теста, которые 12.2 просил добавить, всё ещё не написаны — атомарность восстановления (12.1), восстановление состояния формы (`StateRestorationTester`, 12.12), порядок «загрузка → пусто» на экране операций (12.13). Прогон подтверждает существующий набор, но эти три сценария остаются не покрытыми.

---
### P2

**12.17 Release-сборка без страховки R8**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** в `app/proguard-rules.pro` мёртвый пакет `com.example.financetrackercompose.data/viewmodels` заменён на реальный `com.example.marle.data` / `com.example.marle.viewmodels` — правила `-keep` снова что-то защищают. `CSVHelper.kt` больше не пишет содержимое строк в logcat: три `logger.log(...)` логируют `(${row.length} chars)` вместо `$row` (в строке — сумма, категория и заметка пользователя). `-assumenosideeffects` для Log не добавлен: чувствительные данные убраны не вырезанием логирования, а отказом логировать их.
**Осталось:** правила `-keep …data.**/viewmodels.**` остаются широкими; сужение — при первом реальном release-прогоне (не входило в правку).

**2026-10-29, первый реальный release-прогон после мультимодульной миграции:** `./gradlew :app:assembleRelease` (minify + shrinkResources) — `BUILD SUCCESSFUL` (per-module AAR + R8, ~3.5 мин, повторный ~1.5 мин). Мёртвый `-keep class com.example.marle.viewmodels.**` удалён — пакет не существует с переезда на `:core:presentation`+`:feature:*`; строка была безвредной (не совпадала ни с чем), поэтому удаление не может сломать сборку. Сужение `-keep com.example.marle.data.**` оставить как есть, пока не появится повод: CSV/JSON-бэкап не ходит по рефлексии, но контролировать это - работа на отдельный заход. 3 warningа `READ_MEDIA_* tools:node="remove"` — pre-existing (backlog 1.4), сформированы манифестом и не связаны с миграцией.

**12.18 `tools:node="remove"` на `InitializationProvider` снимает все `androidx.startup`-инициализаторы**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** в `AndroidManifest.xml` снятие всего `InitializationProvider` заменено на `tools:node="merge"` + точечный `tools:node="remove"` на `meta-data androidx.work.WorkManagerInitializer`. Проверено по фактическому merged-манифесту (`app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`): `ProfileInstallerInitializer` и `EmojiCompatInitializer` на месте, `WorkManagerInitializer` отсутствует. On-demand инициализация WorkManager сохранена: `MarleApplication` реализует `Configuration.Provider`, `getInstance()` вызывается в `onCreate` через `schedulePeriodic()`.
**Fix:** `tools:node="remove"` на конкретный `meta-data`.

**12.19 Аудит разрешений**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** `READ_EXTERNAL_STORAGE` удалён (не использовался — импорт идёт через SAF `GetContent`, разрешение не запрашивалось нигде); `WRITE_EXTERNAL_STORAGE` `maxSdkVersion` 29→28 (нужен максимум для legacy-экспорта на API ≤28, на 29+ используется MediaStore); `ACCESS_NETWORK_STATE` снят `tools:node="remove"` (тянется `androidx.work`, но ни один `WorkRequest` не задаёт `NetworkType`).

**12.20 Лишняя и недостающая зависимости**
**Status:** closed (2026-10-07)
**Проблема (была):** `app/build.gradle.kts` объявляет `kotlinx-serialization-json` в `implementation` с комментарием про `room-migration`, которой в прямых зависимостях нет, а `kotlinx.serialization` не импортируется ни в одном `.kt`; комментарий у `lint` называл AGP 9.3.1, тогда как `libs.versions.toml` — `9.3.3`.
**Проверка (2026-10-07):** пункт «убрать зависимость» оказался неверным — это версия-пин, а не мёртвый вес. `./gradlew :app:dependencyInsight` показывает: `androidx.room:room-migration:2.8.5` приходит транзитивно через `room-testing` (androidTest) и требует serialization-json 1.8.x, тогда как `navigation` и `lifecycle-viewmodel-savedstate` тянут 1.7.3. Без явной строки `debugRuntimeClasspath` разрешает 1.7.3, а AGP consistent resolution наследует это значение в тестовый classpath (`room-migration 1.8.1 -> 1.7.3`) — миграционные тесты Room получили бы несовместимую версию. Объявление в `implementation` намеренное: именно app-конфигурация задаёт версию для тестов.
**Fix:** код и зависимости не менялись; исправлены только вводящие в заблуждение комментарии — AGP приведён к 9.3.3, комментарий у `kotlinx-serialization-json` переписан как обоснование версия-пина.

**12.21 Миграции: покрытие и расхождения**
**Status:** closed (2026-10-07)
**Проблема (была):** расхождение имени индекса: `MIGRATION_8_9` создаёт `index_transactions_unique`, схема — `index_transactions_date_amount_category_note` (краша нет, Room сравнивает индексы с префиксом `index_` по составу, а не по имени); `seedDefaultCategory` при апгрейде не выполнялся бы, и категория «Доход» могла отсутствовать; `MIGRATION_8_9` объявлена не по порядку версий; покрытие исторических переходов 1→…→7 отсутствует.
**Отклонено (wontfix):** тесты и схемы исторических переходов 1→…→7 — установок со старых версий нет, ценность нулевая (2026-10-06). Имя индекса в `MIGRATION_8_9` — wontfix по решению 2026-09-15 (запись 11.16.1, проверка по исходникам room-runtime): `TableInfo.Index.equals` игнорирует имена с префиксом `index_` (`DEFAULT_PREFIX`), рассинхрон безвреден; подтверждено эмпирически — instrumented-прогон миграционных тестов на текущем Room 2.8.5 (2026-10-06) зелёный, валидация 8→9 против схемы проходит несмотря на имя.
**Закрыто по факту (2026-10-07):** сид «Доход» при апгрейде — любая цепочка 1→12 проходит через `MIGRATION_7_8`, которая делает `INSERT OR IGNORE 'Доход'`; свежие установки сидят через `seedDefaultCategory` (onCreate). Покрытие миграций актуально: 5 instrumented-тестов (8→9, 9→10, 10→11, 11→12, полная цепочка на raw-фикстурах без schema-JSON стартовых версий).
**Сделано (2026-10-07):** `MIGRATION_8_9` перенесена на числовое место (между `7_8` и `9_10`) — порядок объявлений соответствует возрастанию версий; имена констант и SQL не менялись, регистрация в `AppModule` без изменений.

**12.22 Паритет тестов и воспроизводимость**
**Status:** closed (2026-11-03) — `FinanceViewModel`, round-trip JSON и детерминизм дат — 2026-10-07; evaluateExpression/Converters/тавтологии/порядок — 2026-10-07; диспетчер агрегаций — 2026-10-07; контракт маршрутов навигации — 2026-10-21; регистрация и back-stack графа — 2026-11-03
**Проблема:** `FinanceViewModel` (главный экран и ввод операций) не покрыт тестами вовсе; не покрыты экспорт и round-trip бэкапа, `AddTransaction.evaluateExpression`, `Converters`, `LauncherIconState.apply`-путь через VM, `NavGraph`, `ThemeLogic`. Воспроизводимость: `DateUtilsTest.kt:131,137` привязаны к 2026 году и реальным часам (покраснеют с 01.01.2027), `AppLocaleManagerTest.kt:44` вызывает `Locale.setDefault` без `@After` (набор зелёный только потому, что хост ru-RU), есть тавтологичные тесты (`ExampleUnitTest.kt:15`, `ColorContrastTest.kt:84-87`, `HapticsTest.kt:47-61`), `GoalDaoTest.kt:149-157` требует порядок без `ORDER BY` в `GoalDao.kt:33`.
**Fix:** закрыть дыры по приоритету риска (сначала `FinanceViewModel` и round-trip), убрать реальные часы из тестов, изолировать локаль.
**Сделано (2026-10-07):** `FinanceViewModelTest` (16 тестов) — потоки, делегирование, события; round-trip `buildJSON → importFromJSON` (+3 теста, `buildJSON` стал `internal`); `DateUtilsTest` детерминирован через overload с явным `now`; `AppLocaleManagerTest` восстанавливает локаль в `@After`. Итог: 402 теста, 0 падений.
**Сделано (2026-10-07, повторный заход):** `AddTransactionTest` (+15 тестов: приоритет `*/` перед `+-`, десятичные `,`/`.`, деление на ноль, ведущий минус, пробелы, битый ввод `5*`/пусто/текст) и `ConvertersTest` (+4 теста: round-trip имён enum, fallback на `EXPENSE` для битых данных); удалены тавтологичные тесты — `ExampleUnitTest` целиком, `ensureTextContrast never returns null` (не-null тип), `NoOp не бросает` и «разные типы отклика»; `getAllGoalsOnce` получил `ORDER BY id ASC` (детерминизм, как в `getAllGoals`). Итог: 428 тестов, 0 падений.
**Сделано (2026-10-07, третий заход):** агрегатные потоки `FinanceViewModel` переведены на инъецируемый `computationDispatcher` (default `Dispatchers.Default`, `@Provides` в `AppModule`) — 5× `flowOn` больше не хардкодит пул; +2 теста агрегаций (`allMonthsData` по месяцам, `allYearsData` по годам со склейкой категорий) на `UnconfinedTestDispatcher`. Итог: 430 тестов, 0 падений.
**Сделано (2026-10-21):** `MarleNavGraphTest` (instrumented, 2 теста) — контракт строк маршрутов: стартовый и основные маршруты (`overview`, `add_transaction`, `settings`, `overview_beta`, `cashback`) + шаблоны с аргументами (`edit_transaction/{id}`, `edit_goal/{id}`, `category_transactions/{name}/{year}/{month}`). Новых зависимостей нет.
**Сделано (2026-11-03):** добавлена `androidx.navigation:navigation-testing` (androidTest only). Маршруты сведены в реестр `MarleDestination` (`app/navigation/MarleDestination.kt`): 17 второстепенных destination'ов, route + аргументы; `NavGraph` обходит реестр через `marleScreens`, содержимое экранов — исчерпывающий `when` (новый маршрут без ветки не компилируется), стартовый маршрут — `MARLE_START_ROUTE`. `MarleNavGraphTest` вырос до 9 instrumented-тестов: регистрация всех 17 маршрутов в графе, старт на `overview`, переход вперёд и возврат по back-stack, парсинг аргументов (`id`, `goalId`, `name/year/month`) из реального route. `ThemeLogic` фактически покрыт `ThemeModeTest` (все 6 веток `isDark`); `LauncherIconState.apply` покрыт `LauncherIconControllerTest` (порядок enable-первым и ровно один включённый алиас) — эти два пункта закрыты по факту, отдельные тесты не нужны.
**Остаётся (сознательно вне scope):** deep links и проверка «какой экран нарисован на каком маршруте» — тест подставляет no-op content и проверяет контракт графа; экраны покрыты своими модульными тестами. Ручной smoke на эмуляторе (Overview → Settings → Backup) выполнен при закрытии.

**12.23 Доступность и мелочи UI**
**Status:** closed (2026-10-11)
**Проблема:** 32dp-кружки выбора цвета без семантики и подписи (`AddCategoryScreen.kt:153-165`, `EditCategoryScreen.kt:228-240`, `AddGoalScreen.kt:175-187`, `EditGoalScreen.kt:214-226`); `contentDescription = iconOption.name` — английские идентификаторы иконок; тач-таргеты < 48dp (`Chip.kt:55,108,147-154`, `AppSearchField.kt:175-180`); кликабельный текст без роли (`Dashboard.kt:291-298`); дубли фокус-таргетов (`ThemeScreen.kt:129+149`, `LanguageScreen.kt:117+135`); вкладки нижнего бара без `selected`/`Role.Tab` (`FloatingTabBar.kt:122-131`); `AccordionItem.kt:66` кладёт действие в `stateDescription`. Отдельно `ModalCard.kt`: обе ветки `scrimStyle` дают один цвет (`:115-119`), пустой `clickable {}` на карточке (`:194-198`), `swipeDownToDismiss` без `rememberUpdatedState` (`:309-321`).
**Fix:** семантика выбора для кружков, локализованные описания, минимальные зоны касания, чистка `ModalCard`.

**12.24 Локализация и форматирование денег**
**Status:** closed (2026-10-21)
**Проблема:** пользовательские строки вне ресурсов — русские названия месяцев и «Сегодня»/«Вчера» (`DateUtils.kt:13-26,221-225`), `NoteBuckets.kt:21` (`otherLabel = "Другое"` по умолчанию). `FormatUtils.kt` жёстко на `ru-RU` (игнорирует выбранный язык), KDoc `formatMoney` не соответствует фактическому выводу, `moneyFormat` — общий мутабельный `NumberFormat` (не потокобезопасен), `parseAmountEdit` не понимает `en`-формат, из-за чего кнопка «Сохранить» молча не срабатывает (`EditTransactionScreen.kt:127-129`).
**Сделано (2026-10-07):** `formatMoney`/`formatAmountEdit` считают по `Locale.getDefault()` (формат на каждый вызов, без общего мутабельного состояния), добавлен необязательный `locale`; `parseAmountEdit` понимает `,` и `.` (при двух — последний десятичный); при неразобранной/нулевой сумме показывается `transaction_amount_invalid` вместо тихого игнора. Строки в `values/` и `values-en/`.
**Сделано (2026-10-21):** русские названия месяцев (именительный/родительный/предложный/сокращённый) и «Сегодня»/«Вчера» перенесены в строковые ресурсы — `res/values/date_strings.xml` (ru) и `res/values-en/date_strings.xml` (en); чистые функции `DateUtils` принимают `MonthNames` вместо `Locale`, `MonthNames.from(resources)` собирает их в UI-слое из ресурсов языка приложения (CLDR-ветка удалена: короткая форма даёт «янв.» вместо «янв», предложного падежа в CLDR нет, а при SYSTEM-локали de/fr весь UI уже русский — «März» было аномалией); мёртвое поле `label` в `MonthSummary`/`YearSummary`/`MonthData` удалено, подпись донаута считается в UI. KDoc `formatMoney` актуализирован: число — по правилам локали, символ/сторона/пробел — по `Currency`, знак перед символом.
**Закрыто ранее:** `«Другое»` (`NoteBuckets.kt`) уже вынесено в ресурсы (`otherLabel` — параметр, экран передаёт `stringResource(R.string.donut_other)`).

**12.25 Даты и DST**
**Status:** closed (2026-10-07)
**Проблема:** `History.kt:560,570,580` считали границы периодов как `startOfToday() - 24ч*N` — в зонах с переходом времени около полуночи (Santiago, Havana, Beirut, Tehran и др.) начало периода сдвигается на час и операции выпадают. `DateMask.kt:43-47` при неоднозначном локальном времени выбирает более ранний offset; та же логика продублирована в `EditTransactionScreen.kt:249-258` в обход утилиты. Семантика `date` несогласована (`atStartOfDay` в бэкапе, время суток в редактировании, `System.currentTimeMillis()` при добавлении).
**Fix:** `startOfDaysAgo` в `DateUtils` считает границы календарно (`LocalDate.minusDays`); `History.kt` использует её; `DateMask.dateMillisWithTimeOf` сводит дубль из `EditTransactionScreen`. Семантика `Transaction.date` не менялась (отдельная задача). Тесты: `DateUtilsTest` (граница через DST-переход), `DateMaskTest` (сохранение времени суток).

**12.26 `Haptics.select()` не работает на API 26**
**Status:** closed (2026-10-07)
**Проблема:** `Haptics.kt:23` использует `HapticFeedbackType.TextHandleMove`, а `HapticFeedbackConstantsCompat` для SDK < 27 отображает его в `NO_HAPTICS`, то есть при `minSdk = 26` отклик на чипах/тумблерах/чекбоксах отсутствует. Семантически для «выбора» уместнее `KeyboardTap`/`VirtualKey`.
**Fix:** `select()` переведён на `HapticFeedbackType.KeyboardTap` (Android-константа `KEYBOARD_TAP` = 3, доступна с API 3; `ViewCompat` не понижает её). Тесты `HapticsTest` обновлены.

**12.27 Гигиена репозитория и документации**
**Status:** closed (2026-10-07)
**Проблема:** в рабочем дереве лежат untracked и не игнорируемые `data/library.file.json` (24 МБ), `config/`, `specs/`; `.superpowers/sdd/.gitignore` содержит `*`, при этом 12 файлов внутри отслеживаются; `docs/history.md` структурно сломан — шесть самых свежих записей дописаны в конец файла после «Current State / Known Issues / Change Log»; `docs/about.md` как «полный справочник» неверен почти в каждом поле (стек, версии, schema version, число миграций, экраны/маршруты, включая удалённый `SearchScreen`, компоненты, токены, счётчики тестов) и объявляет «Blocked» то, на чём проект фактически собирается.
**Fix:** расширить `.gitignore`/убрать мусор, привести порядок записей в `history.md`, либо переписать `about.md`, либо удалить его как источник недостоверных данных.
**Сделано (2026-10-07):** `about.md` переписан и актуализирован (19 экранов, 42 компонента, схема v12/11 миграций, 383+64 теста, версии — ссылкой на `libs.versions.toml`); архитектура вынесена в `adr/`, `AGENTS.md` сокращён до навигационно-операционного. Далее: `history.md` — все 230 датированных блоков сведены в единый `## Change Log` по хронологии, устаревшие `Current State`/`Known Issues` удалены (живые заметки перенесены в `about.md` → «Неочевидные детали реализации», остальное дублировало `about.md`/`backlog.md`); мусор specs-cli (`config/`, `specs/`, `data/`, `.idea/.name`) добавлен в `.gitignore`; `.superpowers/sdd/` разотслежен и игнорируется, вложенный `.superpowers/sdd/.gitignore` удалён, `.superpowers/audit/*` оставлен отслеживаемым как evidence для `backlog.md`.

**12.32 Идея — собственный пак ассетов (по образцу `melpnz/rblp`)**
**Status:** idea
**Идея:** держать ассеты (логотипы банков, иконки) в своём репозитории-паке с предсказуемыми именами (`logo_<presetKey>`), лицензией и наборами плотностей, а в проект подтягивать скриптом в `res/drawable-*` — вместо ручных файлов. Сейчас 10 логотипов взяты из публичного пака [melpnz/rblp](https://github.com/melpnz/rblp) (`drawable-nodpi`, по одному PNG 120×120 на банк, вариант «знак на брендовой плашке»), лицензия в том репозитории не указана.
**Зачем:** снимает вопрос прав на ассеты, даёт версионирование и одну команду обновления, а заодно место для плотностей (сейчас один PNG на все экраны, в чипсе 20 dp он даунскейлится). Выгрузка новых ассетов из макетов уже автоматизирована инструментом `figma_export_image` (см. `docs/figma-mcp.md`).
Оценка (2026-10-19, замеры): *объём* — не проблема: текущие 10 файлов 18,5 КБ (0,5–4,5 КБ/шт, в среднем 1,9 КБ); полный банковский набор rblp (286 банков) — 502 КБ значков, 676 КБ «значок на плашке», 486 КБ SVG; экстраполяция: 50 банков ≈ 118 КБ, 1000 картинок ≈ 1,7–2,4 МБ. Вектор: 6 из 286 SVG крупнее 10 КБ, но без встроенного растра (похоже, конвертируемы), остальные мелкие. *Труд* — дефицитный ресурс: автоматика (скачать/переименовать/выгрузить из Figma) — секунды на десятки файлов; человек — 10–20 с на ассет из пака с готовыми именами (весь банковский набор 1–2 ч), +30–60 с на проверку лицензии при импорте из лицензированных источников (2,5–5 ч на 286), 5–20 мин на знак при своей отрисовке (10 банков 1–3 ч, 286 — 24–95 ч, то есть для покрытия нереально). Мерчанты: в банковских паках их нет, нужен отдельный источник списка + поиск логотипа по каждому (≈8–17 ч на 1000) и раньше этого — сущность «мерчант» в приложении.

---
## 13. Аудит после мультимодульной миграции (2026-10-29)

### HIGH

**13.1 `MaskedAmountText`: `Modifier.blur` не работает на API 26–30 — суммы видны без маски**
**Status:** done (2026-10-29)
**Проблема:** маскировка реализована через `modifier.blur(blurRadius)` (`core/ui/components/MaskedAmountText.kt:36`), а по KDoc этот эффект поддерживается только на Android 12 (API 31+). На API 26–30 (а minSdk = 26) `blur` — no-op: при `masked = true` сумма показывается **как есть** с contentDescription «скрыто». Приватность-дефект на всех 5 экранах с маской.
**Сделано:** на API < 31 текст посимвольно заменяется на «•» (ширина сохраняется), на API ≥ 31 — blur; сигнатура и contentDescription не менялись. Коммит `e278408`.
**Осталось:** ручная проверка на устройстве/эмуляторе с API < 31 (автотест рендеринга в JVM не пишется).

**13.2 `ReminderWorker`: `catch (e: Exception)` глотает `CancellationException`**
**Status:** done (2026-10-29)
**Проблема:** `feature/reminders/ReminderWorker.kt:106-108` ловил все исключения и делал `Result.retry()`. При отмене воркера (переустановка периода, лимиты WorkManager) `CancellationException` обрабатывался как обычный сбой → `retry()` перезапускал то, что уже отменили.
**Сделано:** `catch (e: CancellationException) { throw e }` перед общим catch — паттерн `SafeLaunch`/`BackupViewModel`/`RepositoryFlow`. Коммит в `docs/history.md` за 2026-10-29.
**Осталось:** поведение в отмене проверяется вручную (JVM-тест работу WorkManager не эмулирует).

---
### P1

**13.3 `MarleApplication`: голый `applicationScope.launch` без защиты**
**Status:** done (2026-11-01)
**Проблема:** `MarleApplication.kt:53-55` — `applicationScope.launch { getOrInitFirstInstallAt() }` без try/catch и без handler у scope: отказ DataStore (IO-ошибка при чтении/первой записи) = необработанное исключение в корутине = креш процесса в фоне. 12.11 закрыл блокирующий вызов переносом в scope, но защиту запуска не добавил.
**Сделано:** внутри `launch` — `catch (CancellationException) { throw }` и `catch (Exception)` с `AndroidLogger.log(Level.WARNING, ...)`, по образцу `safeLaunch`. Блокирующий `runBlocking` для локали не менялся.

**13.4 БД-инструментед-тесты и 24 теста чужого кода живут в `:app`**
**Status:** done (2026-11-01)
**Проблема:** 1059 строк БД-тестов (`app/src/androidTest`) и ~24 unit-теста в `app/src/test` тестировали код `:core:data`/`:core:common`. Плюс хак `assets.directories.add("$projectDir/../core/data/schemas")` в `app/build.gradle.kts` (Room-схемы для instrumented), который нарушал изоляцию модулей.
**Сделано:** тесты разъехались по модулям-владельцам (`git mv`, история сохранена): 6 DAO/migration-файлов → `:core:data`; 6 компонентных → `:core:ui`; `CashbackWidgetTextOverflowTest` → `:core:designsystem`; `MonthNamesResourcesTest` → `:core:presentation`; 5 unit-файлов utils → `:core:common`; 2 unit-файла компонент → `:core:ui`. Хак со схемами удалён: `core:data` сам подключает `schemas` как androidTest-assets. В `:app` остались только интеграционные `MarleNavGraphTest`, `ExampleInstrumentedTest`, `CashbackPresetsTest`. Попутно выявлено и исправлено: library-модулям не хватало `androidx.test:runner` в тестовом APK (в `:app` он приходил транзитивно из espresso) — добавлен явный алиас. `MigrationTest` больше не тянет `:core:ui` (сторож иконок переехал в комментарий со ссылкой на `CashbackPresetsTest` — границы модулей).
**Проверено:** unit 481/0 (app 76→12, core:common 15→71, core:ui 9→17 — суммы сохранены); instrumented на эмуляторе 91/0 в 5 модулях; `checkModuleBoundaries` зелёный.

---
### P2

**13.5 `docs/about.md` устарел по цифрам миграции**
**Status:** done (2026-11-01)
**Проблема:** известные неточности: схема v12 → фактически v15; instrumented 64 → 91; маршрутов 20 → 22 (cashback); пути `data/…` → `core/data/…`; `ui/tokens/` → `core/designsystem/.../tokens`; «42» компонента → 43 + SplashScreen в `:app`.
**Сделано:** сверено с кодом и исправлено: схема v15 и 14 миграций (v1→v15), 22 маршрута, 43 компонента, путь токенов, раскладка тестов по модулям и счётчики (unit 481 в 10 модулях, instrumented 91 в 5 модулях), добавлена отметка «Актуально на 2026-11-01».

**13.6 `NavGraph`: 17 дублей transition-блока**
**Status:** done (2026-10-30)
**Проблема:** в каждом `composable(...)` повторялись 4 одинаковых transition-строки (`forwardTransition/backwardTransition/popForward/popBackward`). 22 маршрута × 4 строки — шум при чтении и источник ошибок при добавлении нового экрана.
**Сделано:** хелпер `NavGraphBuilder.screen(route, arguments, content)` в `core/ui/navigation/ScreenTransitions.kt` с 4 стандартными переходами; 17 маршрутов в `NavGraph` переведены на `screen(...)`, 5 табов (`Overview/History/Goals/Categories/Settings`) оставлены на дефолтах `NavHost` (поведение не менялось). `return@composable` → `return@screen`. Сигнатур приёмных экранов не трогали.
**Осталось:** ручной прогон переходов на устройстве не делался (автотестов навигации нет).

**13.7 `MonthNamesFixtures` — 4 копии months в 3 модулях**
**Status:** wontfix (осознанно изолированные копии) — консолидация в общий test-fixture-модуль избыточна. Переоткрыть, если месяцы изменятся.

**13.8 Полный `connectedDebugAndroidTest` падает на модулях без instrumented-тестов**
**Status:** done (2026-11-02)
**Проблема:** `./gradlew connectedDebugAndroidTest` запускает задачу во всех модулях, включая `:feature:*`, где нет `src/androidTest` и не подключён `androidx.test:runner`. AGP собирает пустой test APK с дефолтным раннером, класса `androidx.test.runner.AndroidJUnitRunner` в APK нет → `ClassNotFoundException` и FAILED (наблюдалось на `:feature:backup`: «Starting 0 tests … Process crashed»). Дефект существовал и до 12.8, просто полный прогон делался по модулям с тестами.
**Сделано:** в корневом `build.gradle.kts` подпроектам без каталога `src/androidTest` отключается задача `connected*AndroidTest` — пустые прогоны не нужны, новых зависимостей нет. Проверено: `:feature:backup:connectedDebugAndroidTest` → SKIPPED; полный `./gradlew connectedDebugAndroidTest` → BUILD SUCCESSFUL, 96/0 в 5 модулях с тестами. Альтернатива «добавить раннер во все модули» отвергнута: 9 пустых APK добавляли ~1,5 мин каждый к прогону.
**Ограничение:** модуль с пустым каталогом `src/androidTest` вернёт падение; тесты должны лежать в этом source set.

---
## 19. Экраны кешбэка: расхождения с макетом — 2026-11-17

### 19.3 `maxAvatars = 4` вместо трёх в списке кешбэка
**Status:** done (2026-11-18, переписан экран по макету)
**Источник:** Figma `6890:78936`, карточки `Frame 2087328618` и далее

**Было:** в макете у карточки категории справа всегда три аватара 40 dp
с шагом 24; `CashbackScreen` передавал `maxAvatars = 4`, из-за чего стек
из четырёх банков ужимал левую колонку.

**Стало:** при переписании экрана по видимым слоям `6890:78936` стопка
`BankAvatarStack` и строка «Банк 5%, …» полностью убраны из карточки.
Справа теперь пилюли «аватар 24 + процент» высотой 34 (`CashbackBankPill`
из `CashbackCalc`); банки с равным процентом объединяются в одну пилюлю.
Проблема `maxAvatars` исчезла вместе со стопкой — отдельной правки не требуется.
`BankAvatarStack` остался в `:core:ui` для виджета обзора. Подробности —
`docs/history.md`, запись «feat: экран кешбэка по видимым слоям» и
`docs/superpowers/specs/2026-11-18-cashback-screen-design.md`.

---
## 21. Карточки на `backgroundSurface01` без тени — 2026-12-01

### 21.1 Тело `GoalDeadlineCard` и карточки срока в форме задачи
**Status:** done (2026-12-02, `docs/history.md` — «строки истории и плашки срока»)
**Источник:** `feature/goals/.../GoalDeadlineCard.kt:46`, `feature/tasks/.../TaskFormScreen.kt:308`

**Проблема:** у обеих карточек уже есть `figmaShadow(style = SHADOW_1)`, но фон —
`backgroundSurface01` (`#FAFAFA`), то есть тот же, что у экрана под ними. В Figma
карточка на плоскости — `elevated/01` (`#FFFFFF`), поэтому сейчас карточка
читается только по тени.

**Fix:** заменить `backgroundSurface01` на `backgroundElevated01` в двух местах,
сверить с макетами сроков, добавить структурные проверки в существующие тесты
`:feature:goals` / `:feature:tasks`.

## 12. Затеи технического долга (2026-10-06)

**12.4 Двоеточие в поисковом запросе ломает поиск**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** двоеточие убрано из «выбрасываемых» символов и добавлено в разделители токенов (`ftsSplitRegex = [\s:\-]+`): «встреча 10:30» → `встреча* 10* 30*` — ровно те токены, что в индексе; заодно нейтрализован колоночный синтаксис (`note:обед` → `note* обед*`). Тест, закреплявший прежнее (ошибочное) поведение, переписан, добавлен тест на колоночный синтаксис. См. `docs/history.md` за 2026-10-06.
**Осталось:** сама выборка по MATCH проверяется только instrumented-тестом `TransactionDaoTest`, чей прогон не подтверждён (12.2).

---

**12.5 `catchDbErrors` завершает Room-Flow после первой ошибки**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** перед `catch` добавлен `retryWhen` — до 3 повторных подписок с задержкой 300/600/900 мс, поэтому временная ошибка (блокировка, закрытое соединение) больше не превращается в постоянную пустоту; `default` и событие в `onError` отдаются после исчерпания попыток, событие ровно одно. Покрыто 3 тестами, включая `verify(exactly = 4)` обращений к DAO. См. `docs/history.md` за 2026-10-06.
**Осталось:** при устойчивой ошибке экран остаётся пустым, но уже с сообщением «Ошибка загрузки»; повторная подписка выполняет запрос заново (4 выполнения вместо одного).

---

**12.6 Ошибка чтения трактуется как «дубликата нет»**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** `getLastTransactionDate()` пробрасывает исключение вместо `null` («операций нет» — осмысленное значение, на которое действует `ReminderWorker`; теперь он уходит в `Result.retry()` и не сжигает флаг `EMPTY_DB`); удалён `countByUnique` из репозитория — в main-коде его никто не вызывал, а ошибка маскировалась нулём (метод DAO и его instrumented-тест оставлены). См. `docs/history.md` за 2026-10-06.

---

**12.31 Скалярные чтения подменяют отказ значением по умолчанию**
**Status:** closed (закрыто 2026-10-07)
**Проблема:** `getTransactionCount()` → 0, `getAverageMonthlyAmount()` → 0.0, `CategoryRepository.getAllOnce()` → `emptyList` при ошибке. Пользователь уведомлён событием в `onError` («Ошибка загрузки»), но конкретное число/список в интерфейсе может быть неверным: «средний расход 0», «0 операций» на экране бэкапа, пустой список существующих имён категорий при импорте (из-за чего повторные вставки упираются в UNIQUE и тихо пропускаются).
**Сделано:** по образцу `getLastTransactionDate` (12.6) — `getTransactionCount()`, `getAverageMonthlyAmount()`, `getCategorySumByTypeAndPeriod()` (`TransactionRepositoryImpl`) и `CategoryRepository.getAllOnce()` логируют, шлют `_onError.tryEmit(Unit)` и `throw e` вместо значения по умолчанию; сигнатуры не менялись. Все 8 прод-вызовов уже были под защитой: 7 — `safeLaunch` (экспорт/импорт бэкапа, `refreshTotalCount` после 12.30, дубль-проверки в `CategoriesViewModel`), 1 — экран `CategoryTransactionsScreen`: `computeComparisonBase` обёрнут в try/catch (переброс `CancellationException`), на ошибке тег сравнения скрывается, причина видна в снакбаре через `onError`. `getCategorySumByTypeAndPeriod` (4-й близнец, вне списка) конвертирован заодно — иначе годовой и месячный виды вели бы себя по-разному. См. `docs/history.md` за 2026-10-07.
**Осталось:** при отказе чтения в бэкап-экране счётчик показывает предыдущее значение (0 без данных) рядом со снакбаром — заглушка «недоступно» не добавлялась намеренно (минимализм).

---

**12.7 Напоминания: флаги сгорают, если показ не удался; уведомления не отменяются**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** `NotificationController.show()` возвращает `Boolean` (недоступно/отказ публикации → `false`), добавлен `cancel(type)`; `ReminderPolicy.activeReminders()` отвечает «чьё условие выполнено сейчас», и воркер снимает всё, чего в нём нет, а флаги двигает только для реально показанных типов; `MainActivity` на `ON_STOP` пересчитывает напоминания через `ReminderScheduler.scheduleImmediate()`, поэтому условие, закрытое действием пользователя, снимается сразу. Проверено 14 новыми тестами + mutation check (см. `docs/history.md` за 2026-10-06).
**Осталось:** окно между действием и уходом приложения (уведомление видно в шторке до сворачивания); `show(): Boolean` не покрыт на уровне контроллера — сборка уведомления в JVM требует настоящего `Context`.

---

**12.8 Деньги как `Double`**
**Status:** done (2026-11-02)
**Проблема:** `amount: Double` + `REAL` в схеме, `SUM(amount)` по REAL, точное сравнение `amount = :amount` в `countByUnique`/поиске по сумме и в уникальном индексе, нигде нет нормализации (`BigDecimal`/копейки в main-коде отсутствуют).
**Сделано:** деньги переведены на `Long` в копейках с единой шкалой `MINOR_UNITS_PER_UNIT = 100`; конвертация только на границах через `core/common/Money.kt` (`minorToDecimal`, `BigDecimal/Double.toMinorUnits()` с HALF_UP, `divideRounding`, `formatMoney(Long)`, `formatMoneyEdit`/`parseMoneyEdit`). Поля переименованы явно (`amountMinor`, `targetAmountMinor`, `initialAmountMinor`, `progressMinor`, `*Minor` в сводках/дашборде/виджетах), DAO/агрегаты/репозитории/VM/экраны переведены на `Long`; `Double` остался только для выражений ввода и процентов кешбэка. Схема v16: `MIGRATION_15_16` пересоздаёт `transactions`/`goals`, конвертирует значения в Kotlin через `BigDecimal` HALF_UP, схлопывает ставшие идентичными строки (`MIN(rowid)`), пересобирает FTS и 4 триггера, ставит индекс `(date, amountMinor, category, note)`. JSON-бэкапы остаются `formatVersion = 2`, пишут `amount` + `amountMinor` (истина — `amountMinor`), старые файлы читаются через `Double.toMinorUnits()`; CSV/XLSX остаются в рублях с конвертацией на границе. См. `docs/history.md` за 2026-11-02.
**Осталось:** ручная проверка обновления устройства со старой (v15) сборкой не проводилась — путь миграции покрыт `MigrationTest`; откат на старый APK после обновления невозможен (принято осознанно).

---

**12.9 Импорт/экспорт CSV не тождествен и портит текст**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** `parseCsvRow` понимает удвоенную кавычку (возвращает одну литеральную вместо выбрасывания обеих) и не подрезает поля в кавычках, сохраняя значимые пробелы; экспорт пишет дату с миллисекундами, импорт принимает три формата (мс → секунды → legacy без секунд), поэтому round-trip больше не сдвигает метку времени и дедупликация по ключу `(date, amount, category, note)` работает. См. `docs/history.md` за 2026-10-06.
**Осталось:** 1) точность суммы — экспорт по-прежнему `%.2f` (осознанно: значения из UI двухзначные, полная точность испортила бы читаемость). Перевод строки (12.28) и нейтрализация формул (12.29) закрыты 2026-10-07.

---

**12.28 CSV: значение с переводом строки не читается обратно**
**Status:** closed (закрыто 2026-10-07)
**Сделано:** `importFromCSV` читает поток через новый `readCsvRecords` (учитывает кавычки и удвоенную кавычку), а не `reader.readLines()`; перевод строки внутри поля в кавычках остаётся частью значения, `\r` от CRLF-терминатора срезается. Кавычка открывает поле только в его начале, поэтому потерянная кавычка в правленом файле больше не склеивает остаток файла (правка по ревью 2026-10-07). Тесты: многострочная заметка (`\n`), CRLF внутри кавычек, потерянная кавычка, регресс остальных сценариев CSV.

---

**12.29 CSV-инъекция формул**
**Status:** closed (закрыто 2026-10-07, вариант «а»)
**Сделано:** `csvEscape` ставит ведущий `'` текстовому полю, начинающемуся с `=`, `+`, `-`, `@`, причём **до** квотирования (иначе апостроф встал бы перед открывающей кавычкой и Excel разбил бы поле по `;` — правка по ревью 2026-10-07); `unescapeFormula` снимает его на импорте — round-trip сохраняет исходный текст. Числовые поля (amount, targetAmount, colorIndex, initialAmount) не затрагиваются, отрицательные числа не превращаются в текст. См. `docs/history.md` за 2026-10-07.

---

**12.10 `viewModelScope.launch` без обработки ошибок**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** девять мест в `ThemeViewModel`, `LanguageViewModel`, `SettingsViewModel`, `RemindersViewModel` переведены на `safeLaunch` с новым ключом `settings_save_error`; в конструкторы добавлены `eventHelper`/`context` (Hilt-граф не менялся, новые провайдеры не нужны), +4 теста «сбой записи → ERROR-снакбар, не краш». См. `docs/history.md` за 2026-10-06.
**Осталось:** 12.30 — три `onError.collect` и `refreshTotalCount` оставлены без обёртки как безопасные по построению.

---

**12.30 Безопасные по построению запуски корутин без обёртки**
**Status:** closed (2026-10-07)
**Сделано:** три `onError.collect` (`FinanceViewModel`, `CategoriesViewModel`, `GoalsViewModel`) и `BackupViewModel.refreshTotalCount` — последние голые `viewModelScope.launch` — переведены на `safeLaunch` (`R.string.error_load`, то же сообщение, что уже слалось внутри коллекторов): `safeLaunch` теперь единственный способ запуска корутин из VMs, поведение на happy-path не меняется, дефективный путь даёт ERROR-снакбар вместо краша процесса. См. `docs/history.md` за 2026-10-07.

---

**12.11 `runBlocking` в `MarleApplication.onCreate`**
**Status:** closed (закрыто 2026-10-06, осознанно частично)
**Сделано:** `getOrInitFirstInstallAt()` (чтение и возможная запись в DataStore) вынесено из `runBlocking` в `applicationScope` (`SupervisorJob() + Dispatchers.IO`) — потенциальная запись больше не на главном потоке. `localeManager.initFromPreferences()` оставлен блокирующим осознанно: `MainActivity.attachBaseContext` берёт `cachedLocale` до первого кадра, и асинхронное чтение дало бы запуск интерфейса на системном языке с исправлением только при следующем создании Activity; это одно чтение маленького файла настроек (комментарий в коде).
**Осталось:** если в `onCreate` появится ещё один блокирующий вызов с побочной записью — выносить в `applicationScope` так же.

---

**12.12 Формы теряют несохранённые правки при повороте**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** в `EditTransactionScreen`, `EditCategoryScreen`, `EditGoalScreen` добавлен saveable-маркер «для какой записи поля уже заполнены» — эффект заполнения срабатывает один раз на запись и больше не затирает восстановленные правки; в `RemindersScreen` лямбда-намерение заменено на saveable-`PendingReminderToggle`, поэтому согласие в диалоге разрешения не теряется при повороте. См. `docs/history.md` за 2026-10-06.
**Осталось (не входило в правку):** 1) отказ в разрешении на уведомления по-прежнему молчит — нет объяснения и ссылки в системные настройки; 2) окно, когда форма уже показана с кнопкой «Сохранить», а объект ещё грузится; 3) тест восстановления состояния (`StateRestorationTester`) — в 12.2.

---

**12.13 `LoadingBlock` недостижим на двух экранах**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** «загружено» определяется первым эмитом Flow (`collectAsStateWithLifecycle(initialValue = null)`), а не `snapshotFlow` по `initialValue`: ветка `LoadingBlock` перестала быть мёртвой, подписка на Room осталась одна. См. `docs/history.md` за 2026-10-06.
**Осталось:** тест на порядок «загрузка → пусто» (Compose) — в 12.2; ошибка чтения БД по-прежнему выглядит как «нет операций» — это 12.5.

---

**12.15 `PullToRefresh` — заглушка на 5 экранах**
**Status:** closed (закрыто 2026-10-06)
**Сделано:** заглушка (`isRefreshing = false, onRefresh = {}`) убрана с `Dashboard`, `CategoriesScreen`, `GoalsScreen`, `CategoryTransactionsScreen`, `GoalTransactionsScreen` — обёртка заменена на `Box` с тем же модификатором, разметка сохранена. Реальный refresh в `History.kt:461` и сам компонент `PullToRefresh.kt` не тронуты. См. `docs/history.md` за 2026-10-06.
**Осталось:** если появится реальный источник перезагрузки (например, сетевой), жест можно вернуть — компонент в проекте.

---

**12.16 Датчик гравитации может остаться зарегистрированным в фоне**
**Status:** closed (2026-10-07)
**Проблема:** `SettingsViewModel` регистрирует сенсор по двум независимым событиям — эмиссии DataStore (`privacyHideEnabled.collect`) и lifecycle-колбэкам (`MainActivity` → `onAppBackgrounded`/`onAppForegrounded`). Если настройка включалась уже после `ON_STOP`, `registerSensor()` срабатывал в фоне: переворот телефона в кармане скрывал бы суммы.
**Fix:** добавлен флаг `isForegrounded` как единственный источник истины. `registerSensor()` возвращается при `!isForegrounded`; `onAppBackgrounded` сбрасывает флаг и отменяет регистрацию, `onAppForegrounded` восстанавливает её по текущему значению настройки. Оба пути (настройка и lifecycle) проходят один гейт. +2 теста с mocked `SensorManager`: включение в фоне не регистрирует, уход в фон отменяет регистрацию. Mutation check: без гейта первый тест падает (registerListener вызван 1 раз вместо 0).

---

## 22. Быстрые фиксы дизайн-системы (2026-12-07)

**14.2 `caption_strong` — Medium вместо SemiBold**
**Status:** done (2026-12-07)
**Сделано:** `caption_strong` переведён на `FontWeight.SemiBold` 12/16 — как Figma `caption1-strong`. Правка глобальная, по всему набору токенов: все бейджи и мелкие подписи получили новый вес одновременно.

---

**14.4 `CategoryAvatar`: круг вместо r16**
**Status:** done (2026-12-07)
**Сделано:** `CircleShape` заменён на `RoundedCornerShape(Radius.lg)` в обеих ветках `CategoryAvatar` (фото и иконка). `CategoryChipRow` из описания пункта в коде отсутствует — правка не потребовалась. Нахлёсты аватаров не изменились: ряд раскладывается по фиксированным 40×40 боксам, скругление геометрию не трогает.

---

**15.3 Content bottom 16 вместо 24**
**Status:** done (2026-12-07)
**Сделано:** контент `UniversalBottomSheet` получил `bottom = Spacing.lg` (24). Чтобы не задвоить отступ, `ButtonBar` берёт нижний паддинг из `LocalButtonBarBottomPadding` (по умолчанию `Spacing.sm`), а шторка провайдит `0.dp`: сумма та же 24, полноэкранные бары (`AddCashbackScreen`, `CategoriesScreen`) сохранили прежние 8.

---

**17.1 `error`-вариант `checkbox` не воспроизведён**
**Status:** done (2026-12-07)
**Сделано:** в `Checkbox` добавлен `error: Boolean = false`; ветка рамки — `errorHard` (`support/error/hard`), приоритет `disabled → error → selected → default`, то есть disabled сильнее ошибки. Ни один существующий вызов не меняется: параметр по умолчанию `false`. Включать на форме, где выбор обязателен.

---

**19.1 Подпись чипа: `label2_strong` вместо 14/20 SemiBold**
**Status:** done (2026-12-07)
**Сделано:** решено, что `strong` = SemiBold: `label1_strong` (16/24) и `label2_strong` (14/20) переведены на `SemiBold`. `WizardChip` использует `label2_strong`, поэтому подпись чипа совпала с макетом без правки самого чипа.

---

**19.2 `SegmentedControl`: равные доли и зазор «иконка → подпись»**
**Status:** done (2026-12-07)
**Сделано:** ширины сегментов считаются по контенту через `rememberTextMeasurer` (подпись в `h6` + иконка 16 + зазор 14 + паддинг 24), веса раздаются `weight(...)`, индикатор двигается по сумме весов предыдущих сегментов. Зазор «иконка → подпись» — 14, горизонтальный паддинг — `Spacing.ms` (12). Анимация индикатора (`animateDpAsState`) и guard `selectedEnabled` сохранены.

---

**20.1 Неиспользуемые строки сводки**
**Status:** done (2026-12-07)
**Сделано:** из `feature/overview/src/main/res/values/strings.xml` и `values-en/strings.xml` удалены `cashback_widget_range`, `cashback_widget_summary` и plurals `cashback_widget_categories` / `cashback_widget_banks`. `cashback_widget_empty`, `cashback_widget_title` и `transactions_count_percent` остались.

---

**20.2 `buildCashbackSummary` / `CashbackSummary` без потребителя**
**Status:** done (2026-12-07)
**Сделано:** удалены data class, функция и три юнит-теста в `CashbackCalcTest`. `parsePercentInput` и остальная арифметика кешбэка не тронуты; проверка — `git grep buildCashbackSummary` пуст.

---

## 23. Удалён мёртвый `Bar` (2026-12-08)

**14.5 `Bar` остался без вызовов**
**Status:** done (2026-12-08)
**Сделано:** `core/ui/.../components/Bar.kt` удалён (`git grep -I '\bBar('` находил только собственное объявление). `BarCloud`/`ChipsBar` не тронуты: `ChipsBar` остаётся единственным контейнером чипов (`History`, пресеты периода), `BarCloud` — в `AddCashbackScreen`. Заодно из `History.kt` убраны два мёртвых импорта — `Bar` и `BarCloud`. Проверки: `:core:ui:compileDebugKotlin`, `:feature:transactions:compileDebugKotlin`, `:feature:cashback:compileDebugKotlin` — BUILD SUCCESSFUL.

## 24. Закрытие 16.2 — нижний инсет `ButtonBar` (2026-12-08)

**16.2 Полоса `navigation-bar` в `ButtonBar`**
**Status:** done (2026-12-08)
**Решение:** в `ButtonBar` добавлен `navigationBarsPadding()` — после фона и до padding 8/16, поэтому фон бара по-прежнему уходит под жест, а кнопки нет. Шторки получают инсет сами от `ModalBottomSheet`, поэтому заведён `LocalButtonBarAppliesNavigationInset` (по умолчанию `true`), а `UniversalBottomSheet` передаёт `false` — иначе отступ удвоился бы. **Проверка:** Pixel_10, жестовая навигация, инсет 24 dp (`InsetsSource` кадр `[0,2361][1080,2424]`): «Сохранить» в «Новой записи», «Добавить категорию», «Добавить цель» стоят над полосой; до правки полоса рисовалась поверх кнопки.

## 25. Закрытие 12.32 — FTS4 правки не требует (2026-12-08)

**12.32 Дрейф триггеров и бэкфилл FTS**
**Status:** closed — не воспроизводится
**Решение:** обе половины пункта уже покрыты кодом. `MIGRATION_6_7` создаёт те же четыре триггера `room_fts_content_sync_transactions_fts_*` (тела совпадают с DDL Room из экспортированной схемы), а `MIGRATION_15_16` сносит и пересоздаёт `transactions_fts` и выполняет `INSERT INTO transactions_fts(transactions_fts) VALUES('rebuild')` — индекс собирается заново для всех существующих строк. Установок ниже версии 16 нет, поэтому «старые строки не индексируются» недостижимо. **Проверка:** `:core:data:connectedDebugAndroidTest` на эмуляторе — 86 тестов, 0 падений, включая `migration_15_to_16_rebuilds_fts_and_keeps_uniqueness` и `migration_1_to_13_full_chain`.
## 26. Шторки на всю высоту не раскрывались (2026-12-08)

**16.3 (регрессия) Шторка illMaxHeight открывалась наполовину - кнопки за экраном**
**Status:** done (2026-12-08)
**Источник:** проверка 16.2 на устройстве, Pixel_10 (жесты, 1080x2424 / 420 dpi)

**Проблема:** в шторках выбора срока не было видно кнопок: календарь обрезан на 20-м числе, до «Применить» / «Отмена» не добраться. Первичная гипотеза (контент не влезает в высоту шторки) не подтвердилась: dumpsys/uiautomator показали, что верх шторки стоит ровно на y=1212 = половина экрана - это якорь PartiallyExpanded. Проверка на том же компоненте: TaskFormScreen и шторка периода в History передают skipPartiallyExpanded = true и рисуют кнопки корректно - разница только в этом флаге.

**Fix:** UniversalBottomSheet при illMaxHeight = true принудительно отключает полураскрытие: sheetSkipsPartialExpansion(skipPartiallyExpanded, fillMaxHeight) = skip || fillMaxHeight (BottomSheet.kt). Шторка на всю высоту в полураскрытом состоянии смысла не имеет - видна только половина контента. Вызовы AddGoalScreen, EditGoalScreen, EditTransactionScreen не менялись: они передают illMaxHeight = true и получили раскрытие автоматически. Выбранные в бэклоге варианты (isScrollable, ottomBar, weight(1f)) не понадобились.

**Проверка:** :core:ui:testDebugUnitTest (новый BottomSheetPartialExpansionTest), 	estDebugUnitTest checkModuleBoundaries - зелёные; :app:installDebug; на устройстве шторка «Срок» в «Новая цель» раскрыта полностью, календарь целиком (28-31 видны) и обе кнопки нажимаются.

**Остаток:** под кнопками при illMaxHeight остаётся пустая область ~200 dp - контент короче шторки. Решение о том, прижимать ли бар к низу (weight(1f) у пикера), не принималось: это правка макета, не регрессии.
## 27. Закрытие 18.4 - мёртвая копия ActionCard (2026-12-09)

**18.4 Три реализации строки (EntityRow + два ActionCard)**
**Status:** closed (2026-12-09)
**Источник:** аудит дизайн-системы 2026-10-06

**Проблема:** пункт утверждал, что строку сущности реализуют трижды. Проверка git grep показала другое:
core/ui/.../components/ActionCard.kt (154 строки, Card с иконкой 48, заголовком и подписью, шевроном) не вызывалась **нигде**, кроме собственных @Preview. :app подключает пакет через components.*, поэтому имя в превью-файле тоже не всплывало. Документация ДС (docs/design-system/components/action-card.md) всё время описывала overview-версию, то есть core-копия была ещё и недокументированной.

**Fix:** git rm core/ui/src/main/java/com/example/marle/core/ui/components/ActionCard.kt. Оставшиеся компоненты дублями не являются: EntityRow - ctionCard макета (64 dp, слот аватара 52/52, 8 вызовов в cashback/settings), eature/overview/ActionCard - wrapper (328x76, r20, тень SHADOW_1, один вызов в OverviewScreen как блок «Предстоящие события»). Сводить их в один - не дедупликация, а смена макета.

**Проверка:** git grep -I 'ActionCard' - остались только overview-версия и её импорт; :core:ui:compileDebugKotlin :feature:overview:compileDebugKotlin :app:compileDebugKotlin - BUILD SUCCESSFUL; 	estDebugUnitTest checkModuleBoundaries - зелёные.
## 28. Таббар убран, осталась одна кнопка добавления (2026-12-09)

**5.5 Отказ от таббара**
**Status:** done (2026-12-09)
**Источник:** продуктовая договорённость 2026-11-10

**Решение:** нижняя навигация с табами «Финансы» / «Настройки» удалена. На главном экране осталась одна плавающая кнопка добавления операции. «Настройки» открываются с аватара в OverviewTopBar — этот вход был и раньше, поэтому таб для них ничего не добавлял, кроме второго пути к тому же экрану.

**Что сделано:**
- FloatingTabBar.kt удалён вместе с TabIndexForRouteTest и FloatingTabBarHapticsTest: логика выбора таба и хаптика переключения исчезли вместе с табами.
- Новый core/ui/components/FloatingAddButton.kt — круг 48 dp, randDefault, тень LARGE, Role.Button; 
avigationBarsPadding() держит кнопку над полосой жеста. Живёт в слоте ottomBar внешнего Scaffold, поэтому высоту резервирует Scaffold и контент не перекрывается.
- MarleApp.kt: mainRoutes и isMainScreen по списку маршрутов заменены на currentRoute == Screen.Overview.route — кнопка есть только на Обзоре.
- Строка 
av_settings удалена из alues/strings.xml и alues-en/strings.xml. 
av_overview оставлена: она — заголовок в Dashboard.kt.
- Комментарий в core/ui/build.gradle.kts про FloatingTabBar поправлен; зависимость 
avigation-compose осталась нужна из-за Screen и ScreenTransitions.

**Проверка:** :app:compileDebugKotlin, 	estDebugUnitTest checkModuleBoundaries, :app:assembleDebug — успешно. На устройстве (Api36Test, Android 16, жесты): на Обзоре одна кнопка «+» с отступом 28 dp от низа экрана, тап открывает «New entry» без нижней панели, возврат восстанавливает кнопку, аватар в шапке открывает настройки; на остальных экранах кнопки нет.

**Остаток:** .idea/deploymentTargetSelector.xml всё ещё хранит run-конфиг превью FloatingTabBarPreviewDark — это файл IDE, в git-коммит не входит.

## 29. Импорт бэкапа больше не теряет строки молча (2026-12-10)

**Находка полного аудита 2026-12-09**

**Проблема:** в `BackupViewModel.importAll` четыре цикла (категории, цели, мерчанты, задачи) ловили `catch (_: Exception) { }`. Если репозиторий бросал исключение на вставке, строка не появлялась в базе и нигде не считалась — ни в логе, ни в итоге импорта. Пользователь видел «успешно», а после восстановления части данных не было. `ImportResult` уже умел сообщать о пропусках (`skippedRows`, `merchantSkipped`), но для исключений этот механизм не использовался.

**Fix:**
- четыре пустых `catch` заменены на `logger.warning(...)` + `failedRows++`; `CancellationException` по-прежнему пробрасывается;
- в `ImportResult` добавлено поле `failedRows: Int = 0`;
- в `importFile` при `failedRows > 0` показывается предупреждение `settings_import_failed` («Не удалось перенести строк: %1$d») — тем же путём, что `skippedRows`;
- новый ключ `settings_import_failed` в обеих локалях.

**Проверка:** `BackupViewModelTest.import counts rows that failed to insert` (падают категория и цель → предупреждение с числом 2). Red-proof: возврат `catch (_: Exception) { }` роняет тест, после восстановления зелёный. `:feature:backup:testDebugUnitTest` и `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL.

**Остаток:** причина сбоя строки пишется только в лог (`AndroidLogger.warning`); текст предупреждения общий. `restoreAll` не менялся — там вставка идёт одной транзакцией репозитория и откатывается целиком.

## 30. Заливка нижнего бара убрана — бар прозрачный, как в Figma (2026-12-10)

**Пункт бэклога:** 16.1
**Источник:** спека `2026-11-17-buttons-design.md` (Figma `buttonBar` `6966:25389`)

**Проблема:** `ButtonBar` имел `enum BarBackground { TRANSPARENT, SEMI_TRANSPARENT, OPAQUE }`, и 14 экранов передавали `SEMI_TRANSPARENT` → `FinanceTheme.colors.alphaWhiteSoft` (белый с alpha 0.50). Этот токен — `overlay/static-light/soft`, оверлей, а не заливка поверхности. В тёмной теме белый 50 % поверх почти чёрного фона давал светло-серую полосу под кнопками.

**Phase 1:** проверены все 14 вызовов — каждый бар лежит в `Scaffold(bottomBar = ...)`, то есть высоту резервирует `Scaffold` и контент под баром не проезжает. Премиса бэклога «нужен surface-фон, где контент проезжает» не подтвердилась. Спека `buttonBar` прямо говорит: «Собственной заливки нет — бар прозрачный».

**Fix:**
- из `ButtonBar.kt` удалены параметр `background`, `enum BarBackground` и расчёт `bgColor`/`bgMod`; KDoc объясняет, почему бара без фона;
- из 14 вызовов удалены строки `background = BarBackground.SEMI_TRANSPARENT` и соответствующие импорты (`VisualPicker` использовал компонент через `core.ui.components.*`);
- `BarOrientation` и `navigationBarsPadding()` не тронуты.

**Проверка:** `compileDebugKotlin testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL; `:app:installDebug`; на устройстве (Api36Test, Android 16) в тёмной и светлой теме экран «New entry» — область бара совпадает с фоном экрана, полосы нет; кнопка «Сохранить» на месте над полосой жеста.

**Остаток:** если в будущем появится бар поверх скролла (контент под баром), фон придётся вернуть осознанно — но тогда по токенам поверхности, а не белым оверлеем.

## 31. Закрытие 20.1 — суммы перерисовываются при смене языка (2026-12-10)

**20.1 Локаль по умолчанию в `FormatUtils`/`CashbackCalc`**
**Status:** closed — не воспроизводится
**Источник:** аудит 2026-12-10, пункт заведён при починке `GoalContributionCalculator`

**Проблема:** пункт утверждал, что `formatAmountEdit`, `formatMoneyEdit`, `formatPercent` и `formatMoney` берут `Locale.getDefault()` значением по умолчанию, поэтому «вызов из composable без параметра не перерисуется при смене языка». Условие недостижимо: смена языка всегда пересоздаёт Activity — `LanguageScreen.kt` (стр. 69-76) явно вызывает `(context as? Activity)?.recreate()`, а в `AndroidManifest.xml` нет `android:configChanges`, поэтому и системная смена конфигурации пересоздаёт Activity. `AppLocaleManager.apply` при этом делает `Locale.setDefault(cachedLocale)`, и новая composition читает уже новую локаль. Дополнительно проверено: все вызовы форматтеров (≈26) лежат в composable или `remember`, ни один не форматирует сумму в ViewModel — то есть пережившее `recreate()` состояние отформатированных сумм не хранит.

**Формулировка пункта:** упоминание `parseMoneyEdit` некорректно — он вообще не принимает локаль, разбор суммы от неё не зависит. Эта часть предмета не существует.

**Проверка:** Api36Test (Android 16, `emulator-5554`). Дашборд на английском (`ui1.xml`): `-615,000 ₽`. «Профиль → Язык → Русский» (тап по второй строке) → `recreate()` → дашборд на русском (`Доступно в декабре`, `Доходы`, `Расходы`), та же сумма отрисована как `-615 000 ₽` (`ui4.xml`, скриншоты до/после). Форматирование следует за языком.

**Остаток:** при `LanguageMode.SYSTEM` поле `systemLocale` снимается один раз в конструкторе синглтона (`AppLocaleManager.kt:16`), поэтому смена языка системы при живом процессе оставит `wrapLocale` на прежней локали. На устройстве не проверялось; вынесено отдельным пунктом 20.2.

## 32. Закрытие 20.2 — SYSTEM-режим слушает язык системы (2026-12-12)

**20.2 `LanguageMode.SYSTEM` игнорировал смену языка системы**
**Status:** closed (2026-12-12)
**Источник:** проверка 20.1 на устройстве

**Проблема:** `AppLocaleManager` снимал системную локаль один раз — в конструкторе синглтона (`systemLocale = Locale.getDefault()`), а `cachedLocale` пересчитывался только в `apply()` (старт процесса и смена режима). При `SYSTEM` смена языка системы не вызывает `Application.onCreate`: Android обновляет конфигурацию и пересоздаёт Activity, но `attachBaseContext` оборачивал её прежним `cachedLocale`. `Locale.getDefault()` система при этом уже обновила, поэтому суммы форматировались по-новому, а строки оставались старыми — половина интерфейса на одном языке, половина на другом.

**Воспроизведение:** Api36Test, приложение в режиме `System` (язык системы — английский), процесс `pid 5335` жив. `adb shell cmd locale set-app-locales com.example.marle --locales ru-RU` даёт приложению ту же конфигурацию, что и смена языка системы: Activity пересоздаётся, процесс и `Application` — нет. Результат: `Available in December`, `Income`, `Cashback` — английские, суммы `-615 000 ₽`, `-20 000 ₽` — в русском формате (скриншот + uiautomator dump).

**Fix:** в `AppLocaleManager.wrapLocale` для `SYSTEM` локаль берётся из `base.resources.configuration.locales[0]` — это конфигурация, которую система выдала текущей Activity; явные `RU`/`EN` по-прежнему используют `cachedLocale`. Если вычисленная локаль отличается от `cachedLocale`, она записывается и в кэш, и в `Locale.setDefault`, чтобы строки и суммы не расходились. `apply()` дополнительно запоминает режим в поле `mode` (`@Volatile`, стартовое значение `SYSTEM` — безопасный дефолт, если настройка ещё не прочитана).

**Проверка:** новый `:core:data` androidTest `AppLocaleManagerWrappingTest` (3 кейса: `SYSTEM` берёт локаль базового контекста, `RU` её игнорирует, `Locale.setDefault` синхронизируется) — 3/3 зелёные на Api36Test; red-proof: со старым `wrapLocale` тесты падают на утверждении локали, после возврата правки — зелёные. `AppLocaleManagerTest` — 3/3 (в тесте `wrapLocale` добавлен `initFromPreferences()`, иначе режим оставался `SYSTEM` и мок-`Configuration` без locales ронял NPE). `:app:installDebug`; повтор сценария на устройстве — строки и суммы на русском в том же процессе, после снятия override — снова английский. Полный `:core:data:testDebugUnitTest` на Windows содержит 7 падений `UserPreferencesRepositoryTest` — они pre-existing (воспроизводятся на чистом `HEAD`), вынесены в бэклог 20.3.

**Остаток:** проверен один переход (en↔ru) на эмуляторе; смена только региона (`en-GB` при `en-US`) не проверялась.

## 33. Закрытие 20.3 — тесты `UserPreferencesRepositoryTest` проходят на Windows (2026-12-12)

**20.3 `UserPreferencesRepositoryTest` падал на Windows (7 из 26)**
**Status:** closed (2026-12-12)
**Источник:** прогон `:core:data:testDebugUnitTest` при правке `AppLocaleManager`

**Проблема:** на Windows стабильно падали 7 тестов — ровно те, что пишут в DataStore дважды: `IOException: Unable to rename ...test.preferences_pb.tmp to ...test.preferences_pb. This likely means that there are multiple instances of DataStore for this file`. Второго экземпляра не было: у каждого теста свой `TemporaryFolder` и одно хранилище, тесты с одной записью проходили.

**Причина:** `FileStorageConnection.writeScope` (datastore-core 1.2.1) пишет данные в `<file>.tmp` и публикует их через `File.atomicMoveTo`. Для Android это `Files.move(REPLACE_EXISTING)`, но в локальных JVM-тестах `Build.VERSION.SDK_INT` равен 0, поэтому выполняется fallback `File.renameTo`, а он на Windows отказывается заменять существующий файл. Первая запись создаёт файл, вторая падает. На Linux `renameTo` заменяет файл, поэтому CI был зелёным; на устройстве работает ветка NIO.

**Fix:** тестовая обёртка `WindowsFileStorage` в `core/data/src/test/.../UserPreferencesRepositoryTest.kt`. Внутри — настоящий `FileStorage` с `PreferencesFileSerializer`, а `writeScope` удаляет целевой файл перед записью: это та же семантика «переименовать поверх», которую DataStore получает от POSIX и от `Files.move`. Продовый код и зависимости не менялись, все 26 тестов по-прежнему идут через настоящие DataStore и FileStorage.

**Проверка:** `:core:data:testDebugUnitTest --tests UserPreferencesRepositoryTest` — 26/26 на Windows (до правки 7 падений); весь модуль `:core:data` — 117 тестов, 0 падений.

**Остаток:** обёртка компенсирует только JVM-специфику и опирается на контракт `StorageConnection` из datastore 1.2.1 — при мажорном обновлении библиотеки helper нужно проверить вместе с ней.
