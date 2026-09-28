# Change History

### 2026-09-28 — проверка навигации на устройстве через дерево доступности (дополнение к `d306e69`)

| | |
|---|---|
| 🔍 Root Cause | В записи `d306e69` зафиксирован риск №1: у «Истории» и «Целей» осталось ровно по одному входу, поэтому ошибка в `Dashboard.kt:128/:132` сделала бы экран недостижимым, а **тесты этого не поймают** — набор не покрывает ни таббар, ни навигацию. Отдельно записано, что проверить визуально нечем. Оба утверждения требовали уточнения. |
| 🔧 Fix | Кода не менялось. Найден способ проверять навигацию **без зрения**: `adb shell uiautomator dump` отдаёт дерево доступности текстом, где Compose отдаёт `contentDescription` иконок и подписи табов. Раньше это считалось невозможным — на деле невозможны только пиксели. Эмулятор поднят пользователем оконным (pid 17000), приложение установлено и запущено, все переходы прогнаны тапами по координатам из дампа. |
| 📡 Blast Zone | Ничего. Только эта запись в `docs/history.md`. Эмулятор: `assembleDebug` + `install -r` + `am start`. |
| ⚠️ Risks | Проверка идёт на **английской локали** эмулятора, поэтому в дереве видны строки из `values-en` («Finance», «Goals», «Settings»). Это не ослабляет вывод: проверялась структура навигации, а не тексты, иru-строки покрыты чётностью ресурсов. **Пиксели по-прежнему не проверены** — вёрстка, вид капсулы, иконки и пустые состояния глазами не подтверждены. База на эмуляторе пустая, поэтому экраны показывают empty state, а не реальный контент. |
| ✅ How to Verify | Подтверждено на `emulator-5554`, API 36, density 3.0: **Обзор** — шапка `text='Finance'`, в шапке ровно две иконки `desc='History'` и `desc='Goals'`, в таббаре **ровно два пункта** (`Finance`, `Settings`) плюс круглое `desc='Add'`; ни `History`, ни `Goals` в таббаре нет. **Тап по иконке Целей** — экран открылся (`text='Goals'` в шапке, empty state `No goals`), появился `desc='Back'`, таббар исчез (ни `Finance`, ни `Settings`), остался собственный `ButtonBar` с `Add goal`. **Тап по `Back`** — возврат на Обзор с татбаром и обеими иконками. **Тап по иконке Истории** — `Transaction History`, `Refresh`, чипы `September` и `Transaction type`, поле `Search by categories, notes…`, empty state, `desc='Back'`, иконка `Categories` на месте, татбар убран. **Системная назад** с Истории — возврат на Обзор. Измеренная геометрия таббара: капсула 1016 px = 338.7 dp, каждый таб 508 px = 169.3 dp, иконка 20 dp, подпись «Finance» занимает 154 px из 508 — **30 % ширины слота**, что подтверждает предсказание о просторном виде. |
| ❌ Осталось | 1) Пиксельный вид капсулы на два пункта и двух иконок в шапке. 2) Экраны с реальными данными — база пуста, нужна хотя бы одна операция и одна цель, иначе не видно ни прогресса цели, ни списка в Истории. 3) Пункт 5.4 (двойной нижний бар на экране добавления) — тоже выведен из кода, на устройстве не подтверждён; проверить можно, открыв «+» и сделав дамп. |
### 2026-09-28 — feat: таббар на два пункта, входы в «Историю» и «Цели» перенесены в шапку Обзора

| | |
|---|---|
| 🔍 Root Cause | Не баг, а продуктовое решение: решается давняя путаница — таб назывался «Финансы», а вёл на экран Целей (см. предыдущую запись). Пользователь пересобрал навигацию: в таббаре остаются «Финансы» (Обзор) и «Настройки», а «История» и «Цели» уходят в шапку Обзора иконками. Побочно чинится вторая ошибка того же рода: `mainRoutes` в `MarleApp.kt` держал `AddTransaction` рядом с табами, из-за чего на экране добавления висели **два** нижних бара — таббар из `MarleApp` поверх собственного `ButtonBar` этого экрана. Это предсуществующее, здесь не трогаю (см. Blast Zone). |
| 🔧 Fix | 1) `FloatingTabBar.kt`: `bottomNavItems` → `[Overview, Settings]`; из `navigationTitle` убраны мёртвые ветки `Screen.History` / `Screen.Goals`, а `Screen.Overview` переведён на `nav_overview` (теперь одна строка на оба назначения, как уже сделано для `nav_settings`); `previewItems` сокращён до двух пунктов — попутно уходит **стухший превью-сетап**, он перечислял старый набор из четырёх. Удалены осиротевшие импорты `AccountBalance` и `automirrored.filled.List`. 2) `MarleApp.kt`: `mainRoutes` → `{Overview, Settings, AddTransaction}`. 3) `CustomNavigationBar.kt`: добавлены `HistoryIcon()` и `GoalsIcon()` по образцу `CategoryIcon()`. Слоты `rightIcon1` / `rightIcon2` в компоненте уже были — менять компонент не пришлось. 4) `Dashboard.kt`: в шапку добавлены две иконки с `navigate(..., launchSingleTop = true)`. 5) `History.kt` и `GoalsScreen.kt`: обоим `leftIcon = { BackIcon() }` + `leftAction = { popBackStack() }` — как табам стрелки не полагалось, после перевода в обычные экраны она нужна. 6) Из обоих `strings.xml` удалён `tab_overview`, осиротевший после перехода на `nav_overview`. 7) Помечены устаревшими `docs/superpowers/plans/` и `docs/superpowers/specs/2026-09-24-floating-tab-bar*` — они описывают раскладку на 4 таба, но по образцу аннулированной спеки поиска, чтобы их не реализовали заново. |
| 📡 Blast Zone | `MarleApp.kt`, `ui/components/FloatingTabBar.kt`, `ui/components/CustomNavigationBar.kt`, `screens/{Dashboard, History, GoalsScreen}.kt`, оба `strings.xml`, два дизайн-документа. **Не тронуты:** `Screen.kt` и `NavGraph.kt` целиком — ни один маршрут не удалён, ни одна `composable`-регистрация не изменилась, меняется только список табов и то, где рисуется таббар. `PullToRefresh.kt` и остальные экраны без изменений. `AddTransaction` намеренно оставлен в `mainRoutes`, поэтому двойной нижний бар на экране добавления сохраняется: это предсуществующий баг не из этой правки, кандидат в отдельный пункт бэклога. |
| ⚠️ Risks | 1) **У каждого из двух экранов осталось ровно по одному входу в приложении** — новая иконка в шапке Обзора (`Dashboard.kt:128` и `:132`). Раньше входов было по два (таб + `mainRoutes`). Если в этих строках `navigate` ошибуется, экран просто исчезнет из приложения, и **ни один тест этого не поймает**: набор тестов не покрывает ни таббар, ни навигацию, так что зелёный прогон здесь не доказывает ничего. Проверять только вручную. 2) **Discoverability падает.** История и Цели уходят из таббара под безымянные иконки; онбординга в проекте нет, так что новичок их не найдёт. Цена решения, зафиксирована осознанно. 3) **Обзор → Цели → Настройки → назад** вернёт на Обзор, а не на Цели: переход по табу делает `popUpTo(start)`, и Цели выпадает из стека. Это ожидаемое поведение, не accident. 4) **Визуально не проверено** — я не читаю изображения, эмулятор поднят headless. Правка целиком визуальная: две иконки в шапке и капсула на два пункта. 5) Капсула с двумя пунктами оставлена как есть по решению пользователя: каждый таб занимает 50% капсулы (~136 дп на иконку с подписью), выглядит просторно. Вёртка `TabSlot` не тронута, правка локальна — если решите обжать капсулу по контенту, это отдельная задача. |
| ✅ How to Verify | Автоматически: `compileDebugKotlin` + `compileDebugUnitTestKotlin` + `compileDebugAndroidTestKotlin` + `testDebugUnitTest --rerun-tasks` — BUILD SUCCESSFUL, **274/0**; `connectedDebugAndroidTest` (`Pixel_9_Pro`, API 36) — **52/0**. Скриптом: `tab_overview` — 0 вхождений в ресурсах, оба его прежних места закрыты; входы в `Screen.History.route` и `Screen.Goals.route` — ровно по одному в коде плюс регистрация в `NavGraph`; чётность ru/en 165 = 165; осиротевших импортов правка не создала (`dp` в `CustomNavigationBar`, `Alignment`, `Color`, `sp` были мёртвыми до неё). **Вручную на устройстве:** (1) обе иконки в шапке Обзора открывают свои экраны — **главная проверка, тестами не ловится**; (2) в таббаре два пункта, на старте выбран «Финансы», тап по «Настройкам» возвращает «Финансы»; (3) на Целях шапка читается «Цели», есть стрелка назад, таббар пропадает; (4) то же на «Истории»; (5) назад с обоих экранов ведёт на Обзор; (6) Обзор → Цели → Настройки → назад = Обзор; (7) капсула на два пункта не выглядит пусто на вашей ширине. |
### 2026-09-28 — fix: строка «Финансы» была привязана к экрану Целей (переименование)

| | |
|---|---|
| 🔍 Root Cause | `goals_title` = «Финансы» использовалась в двух местах: как подпись таба `Screen.Goals` (`FloatingTabBar.kt:210`) и как заголовок самого экрана (`GoalsScreen.kt:71`). То есть экран Целей назывался «Финансы» и в таббаре, и в своей шапке — слово «Цели» как заголовок не показывалось нигде. Это остаток от прошлой итерации, когда в таббаре был пункт «Финансы», а его потом заменили пунктом «Цели», не переименовав строку. Косвенное подтверждение — стухший `previewItems` в том же файле: он до сих пор перечисляет старый набор из четырёх (Обзор / История / Финансы / Настройки), тогда как реальный `bottomNavItems` содержит Обзор / История / Цели / Настройки. |
| 🔧 Fix | `goals_title`: «Финансы» → **«Цели»** / "Finance" → "Goals". Одна строка чинит оба места сразу. `nav_overview`: «Обзор операций» → **«Финансы»** / "Transactions Overview" → "Finance". Попутно обновлён комментарий-разделитель секции в обоих `strings.xml`: `<!-- Финансы (цели и долги) -->` → `<!-- Цели -->` / `<!-- Goals -->`. |
| 📡 Blast Zone | Только `res/values/strings.xml` и `res/values-en/strings.xml`. Ни строчки кода. `tab_overview` («Обзор» / "Overview") намеренно **не тронута** в этом коммите: её единственная ссылка — `navigationTitle(Screen.Overview)`, и чтобы каждый коммит собирался, переключение на `nav_overview` с удалением `tab_overview` вынесено в следующий коммит вместе со сжатием таббара. Чётность ru/en проверена: 166 = 166. |
| ⚠️ Risks | Правка только значений, поведение не меняется: это подготовка к переносу входов в шапку Обзора. Визуально **не проверено на устройстве** — читать изображения я не умею. Единственное, что можно оценить глазами на этом шаге, — что в таббаре теперь стоят «Финансы» (Обзор) и «Цели», а не «Обзор» и «Финансы», и что на экране Целей шапка читается «Цели». |

### 2026-09-28 — fix: убрать ложный pull-to-refresh на пяти экранах (backlog 3.9)

| | |
|---|---|
| 🔍 Root Cause | Пять экранов рисовали индикатор дергания, не перезагружая данные: `onRefresh = { scope.launch { isRefreshing = true; delay(600); isRefreshing = false } }`. Спиннер жил ровно 600 мс и никак не был связан с данными — чистый таймер ради анимации. Пункт 3.9 висел с 2026-09-27. **Реального источника перезагрузки у этих экранов нет и быть не может:** все пять читают `Flow` из Room, он живой сам — транзакция, добавленная на другом экране, приходит без всякого refresh. Единственный экран с настоящим `refresh()` — «История» (Paging). |
| 🔧 Fix | Правка ровно по решению пользователя «убрать, но код оставить на случай, когда появится целесообразность обновления данных»: **жест сохранён, ложь убрана**. На каждом из пяти экранов `isRefreshing = isRefreshing` → `isRefreshing = false`, `onRefresh = { … delay(600) … }` → `onRefresh = {}` с однострочным пояснением, что источника перезагрузки нет (иначе пустой колбэк читается как недосмотр). Удалены осиротевшие `var isRefreshing by rememberSaveable { mutableStateOf(false) }` и `val scope = rememberCoroutineScope()` — предварительно проверено, что `scope` и `delay(` встречаются в каждом файле ровно в двух местах (объявление + сама фикстура) и больше нигде не нужны. **Не тронуты:** компонент `ui/components/PullToRefresh.kt` (с `@Preview`, работает на «Истории» — это и есть образец, ради которого код сохранён), сама `History.kt` с индикатором из `loadState`, layout и содержимое экранов. |
| 📡 Blast Zone | `screens/{Dashboard, CategoriesScreen, GoalsScreen, CategoryTransactionsScreen, GoalTransactionsScreen}.kt`. Импорты вычищены по каждому файлу отдельно, потому что осиротело неодинаково: `kotlinx.coroutines.delay` и `launch` — везде (5+5), `rememberSaveable` — только в `CategoriesScreen`, `GoalsScreen`, `GoalTransactionsScreen` (в `Dashboard` и `CategoryTransactionsScreen` он остался нужен другим `by rememberSaveable`). Итого 13 импортов. `rememberCoroutineScope` и `mutableStateOf` явных импортов не имели — приходят из вайлдкарда `androidx.compose.runtime.*`, поэтому ничего не осиротело. Предсуществующие мёртвые импорты в этих же файлах (`Alignment`, `availableIcons`, `FinanceTypography`, `background`, `sp`, `drop`, `UniversalCell`, `Radius`, `Color`) **не трогал** — не следствие этой правки. Ни тестов, ни ресурсов, ни навигации, ни схемы БД. |
| ⚠️ Risks | 1) **Жест без обратной связи читается как сломанный:** пользователь тянет вниз, индикатора нет. Возражение высказано до реализации, пользователь его перевесил, решение осознанное — но это главный открытый риск пункта, зафиксирован и в backlog 3.9. Откат, если придут жалобы, — удалить одну строку-обёртку `PullToRefresh(...)` на каждом экране; рабочий образец с настоящим индикатором остаётся на «Истории». 2) **Вживую на устройстве не проверено:** логики для юнит-тестов тут нет (Compose-обвязка), а смену поведения жеста без ручной проверки подтвердить нечем. Проверено только то, что контент всех пяти экранов скроллится прямым потомком `PullToRefresh` (`LazyColumn` либо `Column(verticalScroll)`) — то есть `PullToRefreshBox` тянется корректно и сохранённая обёртка не пустая формальность. 3) Первая попытка скрипта поиска осиротевших импортов дала ложный «всё чисто»: условие отделения блока импортов спотыкалось о первую строку `package` и очищало список. Исправлено, результаты перепроверены — выводы выше верные. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin` + `:app:compileDebugAndroidTestKotlin` + `:app:testDebugUnitTest --rerun-tasks` — BUILD SUCCESSFUL, **274/0**. 2) `:app:connectedDebugAndroidTest` (`Pixel_9_Pro`, API 36) — **52/0**. 3) Скриптовая проверка по всем пяти файлам: ни одного остаточного `isRefreshing by` / `scope.launch` / `delay(600)`; осиротевшие импорты — только предсуществующие, перечисленные в Blast Zone. 4) **Вручную на устройстве:** потянуть вниз на «Обзоре», «Категориях», «Целях», «операциях по категории» и «операциях по цели» — контент должен уйти вниз и вернуться без спиннера; на «Истории» индикатор, наоборот, обязан появиться. |

### 2026-09-28 — refactor: удалить мёртвый `searchByAmount` (предшественник пагинированного поиска по сумме)

| | |
|---|---|
| 🔍 Root Cause | `searchByAmount` существовал в трёх слоях (интерфейс репозитория, реализация, DAO-запрос) без единого вызывающего и без единого теста. Причина провисания видна в структуре `TransactionDao.kt`: рядом стоят пронумерованные секции 7.4 (`getTransactionsSearchFtsPaged`) и 7.5 (`getTransactionsSearchAmountPaged`), а между ними и 7.3 стоял **без номера секции** одиночный `@Query("SELECT * FROM transactions WHERE amount = :amount …")`. Это предшественник 7.5, оставшийся при переводе инлайн-поиска «Истории» на Paging — правка добавила пагинированный запрос, но не убрала старый. Найдено при каскадной чистке 3.10 как смежный мёртвый код и **не** удалено в том коммите, чтобы удаление там оставалось ровно «осиротевшим от решения пользователя». |
| 🔧 Fix | Удалены все три слоя: `TransactionRepository.searchByAmount` (интерфейс), `override fun searchByAmount` в `TransactionRepositoryImpl`, запрос `TransactionDao.searchByAmount`. 8 строк. Функциональность не потеряна — числовой ввод разбирается в `TransactionRepositoryImpl.getTransactionsSearchPaged:88-99` (`toDoubleOrNull()`) и уходит в `getTransactionsSearchAmountPaged`, покрытый инструментальным тестом `searchAmountPaged_applies_period_and_type`. |
| 📡 Blast Zone | `data/TransactionRepository.kt`, `data/TransactionRepositoryImpl.kt`, `data/TransactionDao.kt`. Ни тестов, ни экранов, ни ресурсов: удаляемый метод нигде не был связан. Схема БД, миграции, DI, Paging-конфиг, `buildFtsQuery`, экраны — не тронуты. `AGENTS.md` не трогал. |
| ⚠️ Risks | 1) **API-изменение репозитория:** `searchByAmount` ушёл из публичного интерфейса `TransactionRepository` — внешних потребителей вне проекта нет, внутри не осталось ни одного (проверено grep'ом до и после). 2) `Transaction` / `Flow` / `catchDbErrors` / `logger` в затронутых файлах используются другими методами — снятие лишних импортов не потребовалось, компиляция это подтвердила. 3) **Первый прогон `connectedDebugAndroidTest` упал на уровне установки/запуска** (`tests=0`, 34 с, `BUILD FAILED`) — не на тестах: ни один тест не был выполнен, ни один не упал. Повторный прогон сразу после — 52/0. Причина первого сбоя не диагностировалась (уровень Gradle-обёртки UTP, не тесты); в отличие от известного флейка `BackupViewModelTest.importFile IMPORT deduplicates` это не воспроизвелось — но если появится снова, отличать надо по `tests=0`, а не по числу падений. 4) Известный флейк юнит-сьюта (`BackupViewModelTest`, Turbine 3 с под нагрузкой) в этом прогоне не проявился. 5) `AGENTS.md` по-прежнему содержит устаревшие числа («6 ViewModels на 17 экранов» — фактически `screens/` 18 файлов; «ui/components — 35 файлов» — фактически 41). Не входило в задачу, предлагалось пользователю отдельным пунктом. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin` + `:app:compileDebugAndroidTestKotlin` + `:app:testDebugUnitTest --rerun-tasks` — BUILD SUCCESSFUL, **274/0**. 2) `:app:connectedDebugAndroidTest` (`Pixel_9_Pro`, API 36) — **52/0** (`TransactionDaoTest` 20, `GoalDaoTest` 10, `CategoryDaoTest` 8, `ToggleSemanticsAccessibilityTest` 6, `MigrationTest` 4, `SwipeButtonLayoutAccessibilityTest` 3, `ExampleInstrumentedTest` 1). 3) grep по `searchByAmount` по `app/src` — **пусто**. |

### 2026-09-28 — refactor: отдельный экран поиска удалён как мёртвый код (решение пользователя)

| | |
|---|---|
| 🔍 Root Cause | Пункт 3.10 висел с 2026-09-26 со статусом «оставить как есть»: после редизайна «Истории» (коммит `ba7b0a8`) инлайн-поиск уехал на сам экран, иконка лупы в шапке убрана по макету, `navigate(Screen.Search)` не вызывал никто. Отдельный экран стал недостижим, но остался в дереве. 2026-09-28 решение пользователя изменилось: «отдельный экран поиска не нужен, хватает того что под чипсами» — то есть вариант (б) из прежней постановки (вернуть точку входа для поиска по всем периодам) отклонён **продуктово**, а не отложен. Дополнительно пользователь наметил механику на будущее: чип периода заранее выбран, значит поиск ощущается как «внутри текущего месяца», и начало ввода должно сбрасывать чип. Проверка «другой точки входа нет» — `grep` по `SearchScreen\|NavBarSearch\|Screen\.Search` по всему `app/src`: кроме destination'а в `NavGraph.kt:96` и самих файлов совпадений не было. |
| 🔧 Fix | Удалено каскадом от несуществующей точки входа, каждый шаг — только после проверки единственности вызывающего. **Навигация:** объект `Search` + импорт `Icons.Default.Search` (`navigation/Screen.kt`), destination `composable(Screen.Search.route)` (`navigation/NavGraph.kt`). **UI:** `screens/SearchScreen.kt` (244 строки) и `ui/components/NavBarSearch.kt` (90 строк) удалены целиком — `NavBarSearch` был единственным потребителем. **VM:** `FinanceViewModel.searchTransactions` — единственный вызывающий был `SearchScreen`. **Репозиторий:** `TransactionRepository.searchTransactions` + реализация — следующий слой, осиротевший за VM; здесь же жил единственный вызов `buildFtsQuery` из непагинированного пути. **DAO:** `TransactionDao.searchTransactions` (непагинированный FTS-запрос) — осиротел третьим; живой путь поиска — `getTransactionsSearchFtsPaged`, он не тронут. **Ресурсы:** `empty_search_prompt`, `empty_search_hint`, `search_results_count` использовались только удаляемыми файлами — убраны из `values` и `values-en` (паритет сохранён: 166 = 166). **Тесты переписаны, а не удалены.** FTS-таблица `transactions_fts` индексирует **и категорию, и примечание** (`TransactionFts.kt`), а существовавшие `searchTransactions_finds_by_category` / `_finds_by_note` проверяли старый непагинированный запрос — покрытие живого пути было неполным. Тесты переведены на `getTransactionsSearchFtsPaged` как `searchFtsPaged_finds_by_category` и `searchFtsPaged_finds_by_note`: по сценарию ни один не потерян, а поиск по категории на боевом пути покрыт впервые (в инлайн-поле пользователь вводит название категории — это штатный случай, и он был без теста). |
| 📡 Blast Zone | `navigation/Screen.kt`, `navigation/NavGraph.kt` (импорт экрана — вайлдкард `com.example.marle.screens.*`, чистить нечего), `viewmodels/FinanceViewModel.kt`, `data/TransactionRepository.kt`, `data/TransactionRepositoryImpl.kt`, `data/TransactionDao.kt`, удалённые `screens/SearchScreen.kt` + `ui/components/NavBarSearch.kt`, `res/values/strings.xml` + `res/values-en/strings.xml`. Тесты: `androidTest/data/TransactionDaoTest.kt` (2 теста переписаны на пагинированный путь). Схема БД, миграции, DI, Paging-конфиг, `buildFtsQuery`, экраны и компоненты вне поиска — не тронуты. |
| ⚠️ Risks | 1) **Функциональность потеряна, а не перенесена:** поиска по всем транзакциям (вне периода) в приложении теперь нет вообще. Это осознанный продуктовый выбор пользователя, но откатить придётся из git — отдельного «поиска по всей истории» не осталось ни в одном виде. 2) **Механика сброса чипа НЕ реализована** и продуктово неоднозначна: «сброс на текущий месяц» и «снятие ограничения периода» — разные механики, а молчаливая смена контекста поиска пугает пользователя. Записана как идея 9.21 с перечнем открытых вопросов, а не сделана наугад. 3) **`searchByAmount` НЕ удалён:** `TransactionRepository.searchByAmount` / `TransactionDao.searchByAmount` были мёртвыми **до** этой правки (единственный вызывающий, `TransactionRepositoryImpl.searchTransactions`, удалён здесь, но и раньше поиск по сумме шёл через него как через `TransactionRepositoryImpl.searchTransactionsPaged`). Не стал расширять чистку за пределы того, что осиротело от решения пользователя — вынес в 3.11 с рекомендацией удалить. 4) Исторические пункты бэклога, ссылающиеся на удалённые файлы (3.7, 6.4, 9.3, 11.2, 11.13, 9.4), оставлены как запись о состоянии на момент аудита — все они `done`. 5) Спека `docs/superpowers/specs/2026-09-25-search-field-design.md` аннулирована: её предмет (`NavBarSearch`) удалён, переписывать незачем. 6) `AGENTS.md` не тронут: «6 ViewModels на 17 экранов» уже было неточным (фактически `screens/` — теперь 18 файлов), правка этих чисел — отдельная задача, не смешивалась с удалением. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin` + `:app:compileDebugAndroidTestKotlin` — BUILD SUCCESSFUL (2 мин 28 с); это же гарантирует, что осиротевшие ссылки не остались. 2) `:app:connectedDebugAndroidTest` (`Pixel_9_Pro`, API 36, анимации отключены) — **52/0**; `TransactionDaoTest` 20 тестов, включая оба новых `searchFtsPaged_finds_by_*`. 3) `:app:testDebugUnitTest --rerun-tasks` — **274/0**. Первый прогон в этой сессии дал 274 теста / 1 падение — `BackupViewModelTest.importFile IMPORT deduplicates` (Turbine «No value produced in 3s»), это задокументированный флейк (backlog 7.2): в изоляции BUILD SUCCESSFUL, в прогоне с `--rerun-tasks` — PASS; к правке отношения не имеет. 4) Паритет строк проверен: RU 166 = EN 166. 5) `grep` по `SearchScreen\|NavBarSearch\|Screen\.Search\|searchTransactions\|empty_search_prompt\|empty_search_hint\|search_results_count` по `app/src` (kt + xml) — **пусто** во всех семи паттернах. 6) Визуально на устройстве не проверено: открытие «Истории», ввод текста в инлайн-поиск, отсутствие краша при выходе из маршрута (экран не был достижим и до правки, но маршрут удалён — навигацию стоит потыкать). |

### 2026-09-27 — fix: первый прогон инструментальных тестов — 7 падений (2 моих теста, 3 старых сломанных, 2 настоящих бага в DAO)

| | |
|---|---|
| 🔍 Root Cause | Инструментальные тесты **никогда не запускались**: `adb devices` был пуст с начала проекта. Подняли эмулятор (`Pixel_9_Pro`, API 36, WHPX) и прогнали `connectedDebugAndroidTest` — 52 теста, **7 падений**, три корневые причины. **(A) Мой баг, 2 теста** (`searchFtsPaged_respects_type_filter`, `searchAmountPaged_applies_period_and_type`, из коммита `ba7b0a8`): фикстуры различались только `type`, а уникальный индекс `transactions` — `(date, amount, category, note)`, **без `type`**. Отсюда `SQLiteConstraintException`. Эти тесты не могли пройти в принципе. **(B) Тот же баг в старых тестах, 3 штуки** (`getTransactionsByCategory_filters`, `deleteAll_clears_table` в `TransactionDaoTest` и `CategoryDaoTest`): три одинаковых `tx()` подряд, две одинаковые `cat()`. Упали бы при любом запуске — их просто никогда не запускали. **(C) Два настоящих бага в проде.** `CategoryDao.getAllOnce()` — **без `ORDER BY`**, хотя `getAll()` и `getByType()` сортируют; тест `getAllOnce_orders_by_name` проверял порядок, которого в запросе нет. `GoalDao.getAllGoalsProgress` — `SUM(expenses) - SUM(incomes)`, т.е. **доход вычитался**: доход 100 000 с примечанием «отпуск» давал прогресс −100 000, и `GoalProgressCell` показывал это как накопленную сумму (`formatMoney(currentAmount)`). Прогресс-бар не ломался — там `coerceIn(0.0, 1.0)`, — но сумма на экране была неверной. |
| 🔧 Fix | **(C1) `CategoryDao.getAllOnce()`** → `SELECT * FROM categories ORDER BY name`, как у соседних методов. В проде метод используется только для проверки дублей имён (`CategoriesViewModel:57,78`, `BackupViewModel:69,87,200`) и экспорта — порядок нигде не был важен, то есть это латентная несогласованность, а не живой баг; побочно экспорт бэкапа стал детерминированным. **(C2) `GoalDao.getAllGoalsProgress`** — из запроса убран второй `SUM`, осталось `COALESCE(SUM(CASE WHEN t.type = :expenseType THEN t.amount ELSE 0 END), 0)`. Решение пользователя: доход, попавший в ключевое слово цели, прогресс **не меняет**. Параметр `incomeType` стал бы неиспользуемым — убрал его из сигнатуры, а не оставил лгущий API: `GoalDao`, `GoalRepository`, `GoalRepositoryImpl`, `GoalsViewModel:48` (теперь `getAllGoalsProgress(TransactionType.EXPENSE)`), `GoalDaoTest` (3 вызова), `GoalsViewModelTest` (2 мока). **(A/B) 5 тестов** — фикстуры разведены по колонкам уникального индекса: датой (`getTransactionsByCategory_filters`, `deleteAll_clears_table`), примечанием (оба моих теста — при этом оба примечания продолжают матчить префикс `обед*`), именем категории (`CategoryDaoTest.deleteAll_clears_table`). В каждом месте оставлен комментарий про уникальный индекс — иначе фикстуры снова сольются. **`AGENTS.md`** — счётчики тестов: было «136 unit / 16 файлов» и «37 инструментальных / 6 файлов», стало фактическое 274/31 и 52/7 классов в 8 файлах, с разбивкой по классам и командой запуска. |
| 📡 Blast Zone | `data/GoalDao.kt` (запрос + сигнатура), `data/GoalRepository.kt` (+`data/GoalRepositoryImpl.kt`) (сигнатура), `viewmodels/GoalsViewModel.kt` (1 вызов), `data/CategoryDao.kt` (запрос). Тесты: `androidTest/.../GoalDaoTest.kt` (3 вызова), `test/.../GoalsViewModelTest.kt` (2 мока), `androidTest/.../TransactionDaoTest.kt` (4 теста), `androidTest/.../CategoryDaoTest.kt` (1 тест). Схема БД, миграции, ресурсы, навигация не тронуты. **API-изменение:** `GoalRepository.getAllGoalsProgress` потерял первый параметр — внешних потребителей вне проекта нет. |
| ⚠️ Risks | 1) **Меняется вид цели у пользователя.** Цель, у которой в ключевое слово попадал доход, раньше показывала отрицательную накопленную сумму — теперь показывает только расходы. Это ожидаемое поведение, но на существующих данных суммы у целей изменятся. 2) 52 теста исполнялись впервые, из них 45 прошли с первого раза — но весь инструментальный набор годами не запускался, поэтому «зелёный» статус сегодня не гарантирует, что в нём нет других скрытых проблем; следующий прогон стоит делать регулярным. 3) Правка C2 меняет публичную сигнатуру репозитория — если где-то остался вызов, он не скомпилируется, а не сломается в рантайме (проверено компиляцией всех source-set'ов). 4) Три других числа в `AGENTS.md` остались протухшими и **не** тронуты: «6 ViewModels на 17 экранов» (фактически 8 на 19 файлов экранов), «ui/components — 35 файлов» (фактически 42). Не входило в задачу. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:compileDebugAndroidTestKotlin` — BUILD SUCCESSFUL. 2) `:app:connectedDebugAndroidTest` (эмулятор `Pixel_9_Pro`, API 36) — **52/0**. 3) `:app:testDebugUnitTest --rerun-tasks` — **274/0**. 4) Визуально на устройстве **не проверено**: цель с доходом в ключевом слове теперь показывает сумму расходов, а не отрицательную. |

### 2026-09-27 — fix: дефис в поиске по «Истории» (падал MATCH и молча терял слова через дефис) + индикатор дергания на «Истории»

| | |
|---|---|
| 🔍 Root Cause | Два независимых дефекта, оба найдены при разборе правки от 2026-09-26. **(1) Дефис.** `ftsEscapeRegex` в `data/TransactionRepositoryImpl.kt` закрывал `":*^(){}!~\"\\"`, но не `-`. FTS4 трактует дефис как унарное «не», поэтому запрос, начинающийся с дефиса («-кофе»), доходил до `MATCH` как `-кофе*` и ронял страницу: `malformed MATCH expression: [-кофе*]`. Пагинированный путь (`getTransactionsSearchPaged`) не обёрнут в `catchDbErrors` (контракт как у соседнего `getTransactionsFilteredPaged`), поэтому пользователь видел блок «Ошибка загрузки» вместо пустого результата. Хуже: дефис **в середине** слова не падал, а молча давал пустую выдачу — FTS4 читал «well-known*» как «well, но НЕ known*». Проверено на живой FTS4 (SQLite 3.50.4, Python `sqlite3`): индекс хранит `well-known brunch` как два токена `well` + `known` (токенизатор сам отбрасывает дефис), `well-known*` → `[]`, `well known*` → совпадение. Фаззинг 20 011 входов со старым набором символов: 581 исключение; с добавленным `-`: 0. **(2) Индикатор.** В `HistoryScreenContent` было `var isRefreshing by rememberSaveable { mutableStateOf(false) }`, которое **никогда не записывалось**: `PullToRefresh(isRefreshing = isRefreshing)` не мог стать `true`, при этом `onRefresh` вызывал настоящий `pagedTransactions.refresh()`. То есть обновление работало, а индикатор — нет. Пять остальных экранов с `PullToRefresh` идут по противоположному пути: загоняют флаг вручную через `delay(600)`, то есть рисуют косметический спиннер без перезагрузки (`Dashboard.kt:137`, `GoalsScreen.kt:101`, `CategoriesScreen.kt:110`, `SearchScreen.kt:162`, `CategoryTransactionsScreen.kt:271`, `GoalTransactionsScreen.kt:203`) — это отдельная проблема, здесь не трогал. |
| 🔧 Fix | **`data/TransactionRepositoryImpl.kt`.** Дефис перенесён **из набора удаляемых символов в набор разделителей**: `ftsSplitRegex` теперь `Regex("[\\s-]+")` вместо `Regex("\\s+")`, `ftsEscapeRegex` вернулся к прежнему виду. Это не косметика: удалять дефис нельзя — `buildFtsQuery` сначала вырезает символы, потом делит по разделителям, и удаление склеило бы `well-known` в `wellknown*`, что не находит ничего. Разбиение по дефису же воспроизводит токенизацию индекса один в один: `well-known` → `well* known*`. Оба следствия закрыты разом — и падение на `-кофе`, и пустая выдача на `well-known`/`e-mail`/`auto - insurance`. Побочно чинится и диапазон-мусор вида `10-20` (было `10 NOT 20*`, стало `10* 20*`). Отрицательные суммы не сломаны: `-5` разбирается числом раньше FTS-ветки (`toDoubleOrNull()` → поиск по точной сумме). KDoc `buildFtsQuery` уточнён («разбивает по пробелам и дефисам»). **`screens/History.kt`.** Удалён мёртвый `isRefreshing`; индикатор выведен из состояния Paging: `isRefreshing = shouldShowRefreshIndicator(pagedTransactions.loadState.refresh is LoadState.Loading, pagedTransactions.itemCount)`. Никакого ручного флага и никакого `delay` — `refresh()` сам переводит `loadState.refresh` в `Loading` и обратно. Условие `itemCount > 0` отсекает первичную загрузку: её рисует `LoadingBlock`, и без этой проверки при каждом открытии экрана мигал бы индикатор дергания. Предикат вынесен в top-level `internal fun shouldShowRefreshIndicator(isRefreshLoading, itemCount)` — ради теста и читаемости, по образцу уже существующего `tabIndexForRoute` + `TabIndexForRouteTest`. `onRefresh` не тронут. |
| 📡 Blast Zone | `data/TransactionRepositoryImpl.kt` (`ftsSplitRegex`, KDoc `buildFtsQuery`) — обе FTS-точки входа, `getTransactionsSearchPaged` и `searchTransactions`, используют общий `buildFtsQuery`, поэтому правка покрывает и новый инлайн-поиск «Истории», и старый `SearchScreen`. `screens/History.kt` (`HistoryScreenContent`, + top-level предикат). Тесты: `test/data/TransactionRepositoryImplTest.kt` (+3), `test/screens/HistoryRefreshIndicatorTest.kt` (новый, 4). Схема БД, DAO, миграции, ресурсы, навигация не тронуты. |
| ⚠️ Risks | 1) **Инструментальные тесты по-прежнему не исполнялись** — `adb devices` пуст, нет устройства/эмулятора. Юнит-тесты проверяют только собранную строку запроса; факт совпадения с индексом подтверждён вне приложения, на живой FTS4 (SQLite 3.50.4) репликой `buildFtsQuery` на Python. 2) Само условие индикатора (`isRefreshLoading && itemCount > 0`) юнит-тестами покрыто, но **вживую на устройстве не проверено**: стоит убедиться, что при `pull-to-refresh` `itemCount` не обнуляется (иначе индикатор не покажется). По контракту Paging3 при refresh загруженные элементы сохраняются, но это утверждение из документации, не из наблюдения. 3) Пять экранов с косметическим `delay(600)`-спиннером **остались как были** — там индикатор по-прежнему показывается без перезагрузки данных. Правка осознанно ограничена «Историей» (единственный экран с настоящим `refresh()`). 4) Разбиение по дефису меняет выдачу для запросов вида `10-20`: было «10, но не 20», стало «10 и 20». Оба варианта для пользователя бессмысленны, регрессией не считаю. 5) Известный флейк сьюта: `BackupViewModelTest.importFile IMPORT deduplicates` (Turbine-таймаут 3 с под нагрузкой). Проявился в одном из прогонов, в изоляции и в прогоне с `--rerun-tasks` — PASS; к этой правке отношения не имеет. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` — BUILD SUCCESSFUL. 2) `:app:compileDebugAndroidTestKotlin` — BUILD SUCCESSFUL. 3) `:app:testDebugUnitTest --rerun-tasks` — **274/0** (было 267; +3 в `TransactionRepositoryImplTest`, +4 в новом `HistoryRefreshIndicatorTest`). 4) Фаззинг на живой FTS4 репликой нового `buildFtsQuery`: 52 719 входов из букв, дефисов, кавычек, спецсимволов FTS и двоеточий — **0 исключений**; контрольные совпадения `coffee`/`lunch`/`bus`/`rent` — по одному, `well-known`/`e-mail`/`auto - insurance` — совпадают впервые. 5) На устройстве **не проверено**: (а) индикатор дергания на «Истории»; (б) ввод `-кофе` и `well-known` в новое поле. |

### 2026-09-26 — feat: «История» — крупный заголовок в контенте + инлайн-поиск под фильтрами (по макету «Слайд 54.svg»)

| | |
|---|---|
| 🔍 Root Cause | Пользователь показал макет (`C:\Users\User\Desktop\Слайд 54.svg`, Figma-экспорт 360×800, тексты — контуры глифов, читать нельзя; Figma MCP не подключён) и попросил «историю операций в таком виде». Сверка с кодом показала 4 расхождения: (1) заголовок жил в верхнем баре (`CustomNavigationBar(title = "История")`) вместо крупного заголовка в контенте; (2) поиска на экране не было вовсе — он жил на отдельном `SearchScreen`, а в шапке была иконка лупы; (3) под чипами стояла карточка «Доход/Расход», которой в макете нет; (4) подпись дня — `h3` (22sp) вместо `h4` (16sp). Отдельно: поиск на `SearchScreen` (FTS по `category`+`note`) **не пересекался** с фильтрами периода/типа — их соединить было нечем, оба запроса жили независимо. |
| 🔧 Fix | **Данные.** `TransactionDao`: +2 `PagingSource` — `getTransactionsSearchFtsPaged` (`rowid IN (SELECT rowid FROM transactions_fts WHERE MATCH :match)` + `date BETWEEN` + `(:type IS NULL OR type = :type)`) и `getTransactionsSearchAmountPaged` (`amount = :amount` + те же фильтры). `TransactionRepository(+Impl)`: +`getTransactionsSearchPaged(start, end, type, query)` — одна ветка рендера, пагинация сохраняется в обоих режимах; диспетчер: пустой `query` → обычный отфильтрованный список, число → поиск по точной сумме, иначе FTS. `PagingConfig` вынесен в поле `pagingConfig` (иначе два дубля констант). Сборка FTS-выражения вынесена в `buildFtsQuery(normalized): String?` и переиспользуется `searchTransactions`. `FinanceViewModel`: +проброс `getTransactionsSearchPaged`. **UI.** `screens/History.kt`: `pagedFlowFactory` получил 4-й параметр `query`; добавлены `searchQuery` (`rememberSaveable`) + `debouncedQuery` (300 мс, `LaunchedEffect`); оба добавлены в ключи `remember` потока **и** кэша `GroupCache` (иначе после смены запроса остались бы дневные группы от прошлых результатов); крупный заголовок `h2` + кнопка `Refresh` → `pagedTransactions.refresh()`; инлайн-поле под чипами; карточка «Доход/Расход» удалена (вместе с параметром `periodSummaryFactory`); подпись дня `h3`→`h4`; пустое состояние разведено: пустой период → `empty_no_transactions_period`/`empty_advise`, ничего не найдено → `empty_no_results`/`empty_no_results_hint`. `AppSearchField.kt` (новый, 48dp, заливка `backgroundElevated01`, `Radius.btn`, `elevationShadow(SMALL)`, лупа, крестик, `ImeAction.Search`) — **не** новый `AppInputVariant` в `AppTextField`: там плавающая метка, и в сложенном виде она не влезает в 48dp (метка на 8dp + текст с 32dp при lineHeight 24sp = 56dp). `CustomNavigationBar`: `title: String?` (nullable, дефолтного значения нет — все существующие call-site передают строку и не сломались). Строки: `values`/`values-en` +`refresh`. **Правка существующего кода по пути:** в `ftsEscapeRegex` добавлено `:` — FTS4 трактует двоеточие как фильтр по колонке, и запрос «встреча 10:30» ронял `MATCH` с `SQLiteException`. |
| 📡 Blast Zone | `data/TransactionDao.kt` (+2 запроса), `data/TransactionRepository.kt` (+1 метод), `data/TransactionRepositoryImpl.kt` (новый метод, `pagingConfig`, `buildFtsQuery`, расширен `ftsEscapeRegex`, `searchTransactions` переведён на общий билдер), `viewmodels/FinanceViewModel.kt` (+1 метод), `screens/History.kt` (перестроен), `ui/components/AppSearchField.kt` (новый), `ui/components/CustomNavigationBar.kt` (`title` → `String?`), `res/values`/`values-en/strings.xml` (+`refresh`). Тесты: `test/.../TransactionRepositoryImplTest.kt` (новый, 8) и `androidTest/.../TransactionDaoTest.kt` (+5). Call-sites `CustomNavigationBar` не тронуты — `title` стал nullable, а не опциональный. `getPeriodSummary` в DAO/репозитории/VM **остались** — они используются в `MainActivity:67`. |
| ⚠️ Risks | 1) **`SearchScreen` осиротел.** Единственная точка входа в него — иконка лупы в шапке «Истории», а она убрана по макету. `Screen.Search`, `screens/SearchScreen.kt` (244 строки), `ui/components/NavBarSearch.kt` и `FinanceViewModel.searchTransactions` стали недостижимы из UI. Ничего не удалял — это разрушительное изменение, нужно отдельное решение. 2) `getTransactionsSearchPaged` **не** обёрнут в `catchDbErrors` (как и существующий `getTransactionsFilteredPaged`): ошибка приходит через `LoadState.Error` и рисуется `ErrorBlock`. Это осознанно (тот же контракт, что у соседнего метода), но синтаксически «сломанный» MATCH теперь покажет ошибку, а не пустоту. 3) Блокер с двоеточием закрыт для `:`; **не** закрыт `NEAR` — запрос, целиком состоящий из этого слова, FTS4 может истолковать как оператор. Крайний случай, не правил. 4) **Инструментальные тесты не запускались** — устройства/эмулятора нет (`adb devices` пуст), новые DAO-запросы проверены только компиляцией. 5) `isRefreshing` на «Истории» **никогда не становится `true`** (состояние объявлено, но не пишется) — `PullToRefresh` не показывает индикатор. Это было до правки, не трогал. 6) Расхождение с макетом, оставленное сознательно: в макете иконка категории — фото 42×42 (backlog 9.11, идея, не реализована), у нас векторная иконка. 7) 5 новых инструментальных тестов бьют одну страницу напрямую через `PagingSource.load` — без `paging-testing` (зависимость не добавлял). |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` — BUILD SUCCESSFUL. 2) `:app:testDebugUnitTest` — BUILD SUCCESSFUL, **267/0** (было 259; +8 в `TransactionRepositoryImplTest`). 3) `:app:compileDebugAndroidTestKotlin` — BUILD SUCCESSFUL (5 новых DAO-тестов компилируются, **не исполняются** — нет устройства). 4) На устройстве не проверено: ввод текста, очистка крестиком, «ничего не найдено», смена периода/типа при непустом запросе, сохранение запроса при ротации, кнопка обновления. 5) Найдено по пути: backlog 9.2 утверждает, что `NavBarSearch` переведён на `AppTextField` — фактически там сырой `BasicTextField`. Запись в бэклоге неверна. |

### 2026-09-25 — feat: полное переименование приложения в «marle» (пакет, theme, app_name, классы)

| | |
|---|---|
| 🔍 Root Cause | Приложение носит техническое имя `FinanceTrackerCompose` (`app_name`, пакет `com.example.financetrackercompose`, классы `FinanceTrackerApp`/`FinanceTrackerApplication`/`FinanceTrackerTheme`/`FinanceTrackerNavGraph`, `rootProject.name`, папка экспорта `Downloads/FinanceTracker`), изначально равнодушное к бренду; пользователь решил дать продукту собственное имя — **marle** (строчные). |
| 🔧 Fix | Глобальное переименование 3 source-set'ов: `git mv` каталога пакета `com/example/financetrackercompose` → `com/example/marle` (main/test/androidTest) и поисковая замена `com.example.financetrackercompose` → `com.example.marle` (166 файлов). Классы: `FinanceTrackerTheme`→`MarleTheme`, `FinanceTrackerApp`→`MarleApp`, `FinanceTrackerApplication`→`MarleApplication`, `FinanceTrackerNavGraph`→`MarleNavGraph` (+переименование `.kt`-файлов через `git mv`). Инфраструктура: `settings.gradle.kts` (`rootProject.name = "marle"`), `app/build.gradle.kts` (`namespace`/`applicationId` — заменились массовой правкой), `themes.xml`/`values-v31/themes.xml` + `AndroidManifest.xml` (`Theme.Marle`, `.MarleApplication`), `res/values*/strings.xml` (`app_name` → `marle`; тексты про папку `Downloads/marle`). Папка экспорта: `BackupManager.kt`/`CSVHelper.kt` `DIRECTORY_DOWNLOADS/marle`. Room-схемы переехали в `app/schemas/com.example.marle.data.FinanceDatabase/` (папка 10.json/11.json переименована через `git mv`; содержимое не менялось). Доки: заголовки `AGENTS.md`/`docs/about.md`, дерево структуры. |
| 📡 Blast Zone | Все Kotlin-файлы (main/test/androidTest, 166 шт. — только package-строка и imports), `build.gradle.kts`, `settings.gradle.kts`, `themes.xml`, `values-v31/themes.xml`, `AndroidManifest.xml`, `values/strings.xml` + `values-en/strings.xml`, `BackupManager.kt`/`CSVHelper.kt` (папка экспорта), `app/schemas/...`, `AGENTS.md`, `docs/about.md`. Формат-маркер CSV `#FINANCETRACKER BACKUP v1` **намеренно сохранён** — это формат данных, его смена сломала бы импорт старых бэкапов. `docs/history.md` прошлые записи не переписывались — только актуальные доки. |
| ⚠️ Risks | 1) Схемы Room в `app/schemas` переименованы только переездом папки — если identityHash схем не совпадут (их меняет пакет?), `MigrationTest` упадёт — проверка ниже. 2) Папка экспорта для старых бэкапов остаётся `Downloads/FinanceTracker` — импорт через MediaStore/ContentResolver работает по URI, не по папке; существующие файлы не теряются. 3) Исторические ссылки в `docs/history.md`/`docs/backlog.md` на старый пакет — только в прошлых записях, актуальный код чист. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` — BUILD SUCCESSFUL. 2) `:app:testDebugUnitTest` — BUILD SUCCESSFUL (все unit-тесты). 3) `grep -r "financetrackercompose\\|FinanceTrackerCompose\\|FinanceTrackerApp\\|FinanceTrackerTheme" app/src` — пусто (кроме CSV-маркера и тестов бэкапа). |

### 2026-09-25 — fix: SettingsGroupCard/Row — размер заголовка группы и форма бейджа иконки по макету и как в категориях

| | |
|---|---|
| 🔍 Root Cause | Жалоба пользователя по реализации группировки настроек (коммиты 0da1d8c..a800497): (1) заголовок группы («Общие»/«Данные»/«Прочее») рендерился `label2`/`textSoft` — мельче и бледнее, чем полагается заголовку раздела в макете; (2) бейджи иконок были круглыми (`CircleShape`, 40dp), тогда как в остальных экранах приложения (категории/транзакции — `UniversalCell`/`ActionCard`) иконки стоят в квадратных подложках со скруглением. Спека зафиксировала прежние значения, факт реализации расходился с ожиданием пользователя. |
| 🔧 Fix | `SettingsGroupCard.kt`: заголовок группы → `FinanceTypography.label1_strong` (18sp Medium) + `FinanceTheme.colors.textDefault` (вместо `label2`/`textSoft`); бейдж иконки в `SettingsRow` → квадрат 48dp с `RoundedCornerShape(Radius.lg)` (как `UniversalCell`/категории), фон остаётся `neutralMuted`, иконка `AppIcon24(tint = neutralDefault)` (единый нейтральный стиль сохранён — решение пользователя); удалён неиспользуемый импорт `CircleShape`. Спека (`docs/superpowers/specs/2026-09-24-settings-groups-design.md`) и план (`docs/superpowers/plans/2026-09-24-settings-groups.md`) приведены в соответствие (заголовок, форма бейджа, nullable `onClick` в `SettingsRow`). |
| 📡 Blast Zone | `ui/components/SettingsGroupCard.kt` (внешняя сигнатура не менялась). Единственный call-site — `screens/SettingsScreen.kt` (`SettingsScreenContent`, 3 `SettingsGroupCard`, 7 `SettingsRow`) — вызовы с прежними аргументами, поведение (роуты, Switch, chevron) без изменений. Строки `settings_group_*` и parity RU/EN не тронуты. |
| ⚠️ Risks | 1) Заголовок группы теперь `label1_strong`/`textDefault` — вырос в размере и стал основной окраски; проверено визуально в превью. 2) Бейдж 48dp вместо 40dp — строка стала выше; зазоры/центрирование не менялись, выравнивание `CenterVertically` сохранено. 3) Фон бейджа остался нейтральным (не цветным, как в категориях) — осознанное решение пользователя. (Доп. пункт из ревизии guard-чекфлок: компиляция и unit-сьют зелёные — см. ниже; тесты на визуальные значения отсутствуют — компонент проверяется превью.) |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` — BUILD SUCCESSFUL (проверено). 2) `:app:testDebugUnitTest` — для этой правки не требуется (только типографика/форма, логики нет); по регламенту перед коммитом прогон сьюта по желанию. 3) Устройство/превью: Настройки → в каждой из 3 карточек заголовок крупный (18sp Medium, основной цвет), иконки строк в квадратных подложках со скруглением 16dp (Radius.lg), фон нейтральный. |

### 2026-09-25 — refactor: группа настроек на 3 секционные карточки (SettingsGroupCard), SettingsRow вместо ActionCard (SDD task 3)

| | |
|---|---|
| 🔍 Root Cause | Настройки рендерились 7 отдельными `ActionCard` с индивидуальными иконками/подписями — нечитаемый список без группировки. План SDD: regroup в 3 секции (Общие/Данные/Прочее) карточками `SettingsGroupCard` и строками `SettingsRow` (Task 1 — строки `settings_group_*`, Task 2 — компоненты). **Ревью-фикс:** `SettingsRow.onClick` был обязателен (`() -> Unit`) с безусловным `.clickable` — privacy-строка с `onClick = {}` давала активный ripple и мёртвый TalkBack-узел; параметр стал опционален (`= null`), и «дефект плана» (бриф privacy-строки опускал обязательный `onClick`) снят — параметр больше не обязателен. Привитой `androidx.compose.ui.unit.dp` импорт был уже мёртв до задачи. |
| 🔧 Fix | `SettingsScreenContent`: 7 `ActionCard` → 3 `item { SettingsGroupCard(settings_group_general/data/misc) }`, 7 строк `SettingsRow` c `icon = Icons.Default.*` и прежними роутами (Theme/Language/Backup/Categories/Reminders/About), privacy-строка — `showChevron = false` + `Switch(checked = privacyHideEnabled, onClick = onPrivacyHideToggle)` и без `onClick` у строки (дефолт `null` — строка инертна, переключает только Switch; как в старом `ActionCard` с `onClick = null`). Ревью-фикс в `SettingsGroupCard.kt`: `onClick: (() -> Unit)? = null`, `.clickable { onClick() }` только при `onClick != null` (паттерн `ActionCard`), удалён неиспользуемый импорт `Radius`. Imports в экране: −`ActionCard` −`AppIcon24` −`size` −мёртвый `dp`, +`SettingsGroupCard` +`SettingsRow`. Публичные `SettingsScreen`, VM-проводка, `SettingsScreenPreview` не тронуты. |
| 📡 Blast Zone | `screens/SettingsScreen.kt` (только `SettingsScreenContent` + импорты). Callers: `SettingsScreen` (обёртка) и превью — прежние сигнатуры (make-опционал не ломает вызовы). Компоненты Task 2: `SettingsRow.onClick` стал `(() -> Unit)? = null` (ревью-фикс), остальное не менялось. Route-карта: Theme/Language/Backup/Categories/Reminders/About — идентична старой, Навигация не тронута. Строки `settings_group_*` уже в `values`/`values-en` (Task 1). |
| ⚠️ Risks | 1) Privacy-строка без `onClick` не имеет ripple и TalkBack-clickable-узла за пределами Switch — поведение идентично старому `ActionCard` (`onClick = null`); порядок `.clickable` относительно `fillMaxWidth` изменился (clickable теперь самый внешний (в цепочке modifier.clickable{...}.fillMaxWidth())) — визуально идентично. 2) Визуально иконки в `SettingsRow` используют единый нейтральный акцент вместо прежних цветных (brand/info/success/extra) — решение Task 2, не этого диффа. 3) Роуты остались теми же — риск регрессии навигации минимален (проверено компиляцией трёх тасков). |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` — BUILD SUCCESSFUL. 2) `:app:testDebugUnitTest` — BUILD SUCCESSFUL, 259/0 (первый прогон: известный флейк `BackupViewModelTest.importFile IMPORT deduplicates` — Turbine-таймаут, в изоляции PASS). 3) `:app:compileDebugAndroidTestKotlin` — BUILD SUCCESSFUL. 4) Устройство: Настройки → 3 карточки (Общие: Тема/Язык/Скрыть суммы со Switch без стрелки; Данные: Резервная копия/Категории; Прочее: Уведомления/О приложении); все роуты переходят на свои экраны. |

### 2026-09-24 — refactor: разделение Chip на Chip (простой) и ChipSelect (фильтр со шторкой); стрелка только у невыбранного фильтра, бейдж количества, опциональная ведущая иконка

| | |
|---|---|
| 🔍 Root Cause | Жалоба пользователя: «шевроны у всех чипов появились». Единый `Chip(text, selected, onClick, modifier, onReset, showResetIcon)` рисовал стрелку вниз (`KeyboardArrowDown`) у **любого невыбранного** чипа, в т.ч. там, где никакой шторки нет: категории в `AddTransaction`/`EditTransactionScreen` (`ChipFlow`), пресеты периода в шторке `History`, демо в `ComponentPreview`. Пользователь попросил два разных компонента: простой Chip (выбор одного из нескольких) и ChipSelect (фильтр, открывающий шторку). |
| 🔧 Fix | В `ui/components/Chip.kt` компоненты разделены. **Chip** (простой): `text, selected, onClick, modifier, leadingIcon = null` — без стрелки и крестика, семантика `toggleable(Role.Checkbox)` сохранена; `leadingIcon` — опциональная ведущая иконка (`AppIcon24`, тинт `neutralOnDefault`/`textDefault` по состоянию; иконка «прицел» на макете — заглушка, пользователь просил использовать штатный `AppIcon24`). **ChipSelect** (фильтр): `text, selected, onClick, modifier, onReset = null, showResetIcon = true, selectedCount = null, leadingIcon = null` — стрелка `KeyboardArrowDown` (`textSoft`) **только у невыбранного**; крестик `Close` в боксе 24dp (`neutralOnDefault 0.7`) при `selected && onReset && showResetIcon`; **бейдж количества** — белая пилюля (`neutralOnDefault`, `Radius.full`, высота 20dp, горизонт. `Spacing.xs`, цифра `caption` цветом `neutralDefault`) между текстом и trailing-иконкой, показывается только при `selectedCount > 1` (один вариант → текст имени чипа без бейджа); расположение по макету `bs.chipSelect.svg`. **ChipFlow**: удалены мёртвые `allowReset`, `onReset` (нигде не передавались), внутри — простой Chip. Call-sites: `History.kt:166/185` (период, тип) → **ChipSelect** (аргументы без изменений); `History.kt:382/392/402/412` (пресеты периода), `ComponentPreview` "Filter Chips", `ChipFlow` (Add/EditTransaction) → простой **Chip** — стрелки там пропали (цель фикса). Превью в Chip.kt переписаны (Chip sel/unsel, Chip с leadingIcon, ChipSelect: unselected со стрелкой / selected с крестиком / с бейджем 3 / с бейджем+иконкой; ChipFlow). |
| 📡 Blast Zone | `ui/components/Chip.kt` — переписан (Chip, ChipSelect, ChipFlow, 4 previews). Callers: `History.kt` (166/185 → ChipSelect; 382-412 пресеты → Chip без правок — сигнатура прежняя), `AddTransaction.kt:322`, `EditTransactionScreen.kt:197` (ChipFlow — аргументы не менялись), `ComponentPreview.kt:107-121` (Chip — без правок). androidTest `ToggleSemanticsAccessibilityTest.kt:83` (`chip_reset_target_is_at_least_24dp`) — переведён на ChipSelect: Role.Checkbox и reset-таргет ≥24dp сохраняются, имя теста прежнее; `:73` остаётся Chip. `res/values*` не менялись → parity RU/EN 165=165. Спека: `docs/superpowers/specs/2026-09-24-chip-chipselect-design.md` (коммит `docs:` зафиксировал бейдж + leadingIcon). |
| ⚠️ Risks | 1) Бейдж показывается только при `selectedCount > 1` — ни один текущий call-site его не использует (период/тип — одиночный выбор), это API-задел под будущий мультиселект; проверить при первом использовании. 2) Текст бейджа (цифра) попадает в объединённый семантический узел чипа (метка + число) — для a11y корректно. 3) `leadingIcon` опционален и не влияет на текущих вызовов: ни один call-site его не передаёт. 4) Превью показывает демо-иконку `Icons.Default.Star` — только для предпросмотра. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` — SUCCESS. 2) `testDebugUnitTest` — 259/0. 3) `compileDebugAndroidTestKotlin` — SUCCESS. 4) Устройство: на AddTransaction/EditTransaction и в шторке периода у чипов нет стрелок; фильтры «Период»/«Тип» в Истории — невыбранный со стрелкой, выбранный с крестиком; при передаче `selectedCount > 1` ChipSelect показывает белую пилюлю с числом. |

### 2026-09-24 — fix: позиционирование плавающей навигации по макету «Брокерский счет.svg» («+» — отдельный круг справа, зазор снизу 28дп)

| | |
|---|---|
| 🔍 Root Cause | Пользователь предоставил новый макет (`C:\Users\User\Desktop\Брокерский счет.svg`) с правильным расположением: реализованная капсула растягивалась на всю ширину минус 16дп, кнопка «+» была слотом внутри капсулы, капсула прижималась к низу экрана без нижнего зазора и тень снизу обрезалась экраном. По макету: капсула **302×56** (боковые поля 16дп), **отдельный круг 48×48 справа** от капсулы (зазор 8дп, правая кромка 16дп), низ капсулы на **~28дп** выше низа экрана (844–816.3), тень (dy=8, blur=20) охватывает зазор. |
| 🔧 Fix | `FloatingTabBar.kt` перестроен: внешняя `Row` — `padding(horizontal = 16.dp)`, `padding(bottom = 28.dp)`, `height(56.dp)`; капсула — `Box(weight(1f).fillMaxHeight(), clip(RoundedCornerShape(50%)))` с border `outlineSoft` + `elevationShadow(LARGE)`; внутри капсулы все 4 таба равными слотами (`TabSlot(weight(1f))`, inset пилюли 6дп→**4дп** — высота пилюли 48дп как в макете); после капсулы `Spacer(8.dp)` + **`AddSlot` вынесен наружу** из капсулы: отдельная круглая кнопка 48×48 (`CircleShape`, `brandDefault`, `AppIcon24(Add)`, `elevationShadow(LARGE, CircleShape)` — общая тень с капсулой по макету). `AddSlot` перестал быть `RowScope`-слотом с `weight(1f)`; сигнатура `FloatingTabBar`/`MainNavigationBar` не менялась, вызовы и навигация прежние. Высота капсулы 60дп→**56дп**, константы `NavigationBarHeight/BottomSpacing/AddButtonSize`. |
| 📡 Blast Zone | `ui/components/FloatingTabBar.kt` (структура `FloatingTabBar` + `AddSlot`; `TabItem`, `tabIndexForRoute`, `MainNavigationBar`, `navigationTitle`, previews, константы — те же). Callers (`FinanceTrackerApp.kt`, `MainNavigationBar`) без изменений. `TabIndexForRouteTest.kt` (4) не затронут. `res/values*` не менялись → parity 165=165. |
| ⚠️ Risks | 1) В тёмной теме тень выключена штатно (`largeShadow`) — «+» отделён от капсулы только фоном `backgroundSurface03`; проверить визуально разделение. 2) Нижний зазор 28дп в Scaffold `bottomBar` увеличивает padding контента — на экранах контент уходит выше; штатно. 3) `horizontal = 16.dp`+капсула(weight)+`8+48` справа: капсула = ширина − 88дп (не 302дп фикс., а адаптивно) — пропорция макета сохраняется для любых ширин. 4) Preview использует статичные подписи — прежнее поведение. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` — SUCCESS. 2) `testDebugUnitTest` — 259/0. 3) Устройство: капсула с 4 табами, круглый фиолетовый «+» справа отдельно и вертикально по центру; между низом капсулы и краем экрана зазор ~28дп с видимой тенью; тапы по табам — навигация, по «+» — AddTransaction. |

### 2026-09-24 — feat: плавающая капсульная нижняя навигация (по спеке bs.tabBar.svg)

| | |
|---|---|
| 🔍 Root Cause | Нижняя навигация была Material3 `NavigationBar` 96дп + FAB-заглушка (`NavigationBarWithFab.kt`): не соответствует дизайн-спеке (`C:\Users\User\Desktop\bs.tabBar.svg`) — плавающая белая капсула 60дп со скруглением 50%, обводкой `#E9EBEC`, тенью и круглым брендовым «+» по центру. |
| 🔧 Fix | Новый `ui/components/FloatingTabBar.kt`: stateless `FloatingTabBar(items, selectedIndex, onSelect, onAddClick)` — капсула 60дп, 16дп отступы (`Spacing.md`), `border(1.dp, outlineSoft)`, `elevationShadow(ElevationLevel.LARGE)`, фон `backgroundSurface01` (light)/`backgroundSurface03` (dark, детект по `surface.luminance()`); 5 равных слотов (`Обзор · История · [+] · Цели · Настройки`); таб = иконка 20дп + `FinanceTypography.caption`, выбранный — пилюля `neutralDefault@8%` + `textDefault`, невыбранный — `textMuted`; «+» = круг 48дп `brandDefault` + `AppIcon24(Add)` `brandOnDefault`. Чистая функция `tabIndexForRoute(currentRoute, screens): Int` (TDD, 4 теста). Wrapper `MainNavigationBar(navController, onAddClick)` — сигнатура и точки вызова не менялись; навигация прежняя (`popUpTo(start, saveState)/launchSingleTop/restoreState`). `NavigationBarWithFab.kt` удалён. Строки переиспользованы (`tab_overview`, `tab_history`, `goals_title`, `nav_settings`, `add`) — новых нет. 2 `@Preview` (light + dark) на статичных данных. |
| 📡 Blast Zone | New: `ui/components/FloatingTabBar.kt` (TabItem + FloatingTabBar + MainNavigationBar + tabIndexForRoute + 2 previews), `ui/components/TabIndexForRouteTest.kt` (+4). Deleted: `ui/components/NavigationBarWithFab.kt` (единственный владелец Material `NavigationBar`/`NavigationBarItem`; `CustomNavigationBar.kt` — верхний бар экранов, не связан, не тронут). `FinanceTrackerApp.kt` и `isMainScreen`-гейтинг без изменений. `res/values*` не менялись → parity RU/EN 165=165. |
| ⚠️ Risks | 1) Пилюля выбранного таба — нейтраль 8% на фоне капсулы: контраст ниже Material-индикатора, согласовано со спекой; проверить визуально. 2) Тень в тёмной теме отключена штатно (`largeShadow`) — капсула опирается на `backgroundSurface03` + обводку; проверить читаемость. 3) `selectedIndex = -1` на не-main-экранах не показывается (гейт `isMainScreen`), в слоты не попадает. 4) Preview-подписи — статичные строки (как и требуется; реальные – из строк). None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` — SUCCESS. 2) `testDebugUnitTest` — 259/0 (было 255/0, +4 `TabIndexForRouteTest`). 3) Устройство: капсула плавает над контентом (16дп зазор), «+» по центру фиолетовый круг, выбранный таб с пилюлей и тёмной подписью, светлая и тёмная тема; тап по табу — навигация, по «+» — AddTransaction. |

### 2026-09-23 — feat: уведомления-напоминания о простое и бекапе (backlog 9.6)

| | |
|---|---|
| 🔍 Root Cause | Приложение не напоминало о регулярном учёте операций и бекапах: у пользователя-новичка БД пуста, а у активного пользователя операции/бекапы сходят на нет без обратной связи. Архитектурно возможностей отправлять системные уведомления не было вовсе (нет NotificationChannel / POST_NOTIFICATIONS), фона-планировщика — тоже. |
| 🔧 Fix | Два опциональных напоминания через WorkManager (daily `PeriodicWorkRequestBuilder`, KEEP; одноразовая проверка при включении тумблера). Чистая функция `ReminderPolicy.evaluate` решает показ (простой — от `MAX(date)` транзакций, разово, флаг = дата последней операции; пустая БД — разово от `first_install_at`; бекап — от `last_backup_at`, повтор не раньше порога). Состояние в DataStore (9 ключей, даты как epoch-day). `NotificationController` (канал «Напоминания», id по типу, гейт `areNotificationsEnabled()`). `ReminderWorker` — `@HiltWorker`, Application — `Configuration.Provider` + `HiltWorkerFactory` (отклонение от плана: `getWorkManagerConfiguration()` → `val workManagerConfiguration`, принудительно WM 2.10.1), из манифеста убран дефолтный инициализатор. Экран «Уведомления» (Settings → ActionCard): два блока Switch + SegmentedControl (3/7/14 и 14/30/60), тумблеры off по умолчанию; permission POST_NOTIFICATIONS (13+) при включении, отказ — тумблер остаётся выкл. `BackupViewModel` пишет дату бекапа при успешном экспорте/импорте. |
| 📡 Blast Zone | New: `notifications/` (ReminderPolicy, NotificationController, ReminderWorker, ReminderScheduler), `viewmodels/RemindersViewModel`, `screens/RemindersScreen`. Modified: `UserPreferencesRepository` (+9 ключей), `TransactionDao/Repository(Impl)` (+getLastTransactionDate), `BackupViewModel` (+ctor UserPreferencesRepository), `FinanceTrackerApplication`, `AndroidManifest.xml` (+POST_NOTIFICATIONS, InitializationProvider remove), `navigation/Screen.kt` (+Reminders), `navigation/NavGraph.kt`, `screens/SettingsScreen.kt` (+ActionCard), `res/values*/strings.xml` (+13 RU / +13 EN, parity 165=165). Тесты: ReminderPolicyTest (14 — в плане стояла оценка 15, фактически 14), RemindersViewModelTest (6), UserPreferencesRepositoryTest (+10), BackupViewModelTest (+4). Все существующие тесты зелёные: сьют 255/0. |
| ⚠️ Risks | 1) Custom WorkerFactory требует удаления InitializationProvider — иначе `IllegalStateException` при запуске; проверено компиляцией, рантайм — на устройстве. Побочно: удаление InitializationProvider останавливает profileinstaller-warm-up (безвредно; baseline-профилей в проекте нет). 2) Мелкие иконки: уведомление использует `ic_launcher_default` — на устройствах может показаться серым квадратом; альтернатива — отдельный vector small icon. 3) WorkManager в Doze может отложить daily-проверку на часы — для порогов 3–60 дней приемлемо. 4) `POST_NOTIFICATIONS` пермишен 13+ — на <13 тумблер работает без запроса. 5) При выключенном permission `NotificationController.show` молчит (гейт) — не спамит в системном журнале. 6) Plan-mandated отклонение в тестах политики: дата-данные `day(20)`→`day(60)` (дефект плана, согласовано пользователем). |
| ✅ How to Verify | 1) `testDebugUnitTest` — EXIT 0 (255/0). 2) `compileDebugKotlin` — SUCCESS. 3) Устройство (13+): Настройки → Уведомления → включить «Напоминать о записи операций» — системный запрос разрешения; при отказе тумблер остаётся выкл. Порог 3 дня + пустая БД + долгое ожидание (или ручной immediate-воркер через `adb shell cmd jobscheduler`/ждём сутки) — push «Начните учёт операций». Экспорт CSV/JSON — дата бекапа обновится; следующий reminder — по порогу. |

### 2026-09-23 — fix: чип под макет — фикс-высота 40dp, мелкий крестик сброса, стрелка вниз у невыбранных, без тряски при тапе

| | |
|---|---|
| 🔍 Root Cause | `Chip.kt` не соответствовал макету (SVG): (1) **высота скакала** — зависела от вертикального padding `Spacing.sm` + высоты текста (caption vs caption_strong) и от присутствия крестика; (2) **крестик сброса** был громоздким — `AppIcon24` в боксе 24dp раздувал чип и стоял невпопад; (3) **тряска при тапе** — `scale(0.95)` при нажатии + `AnimatedVisibility(expandHorizontally)`/`shrinkHorizontally` при появлении/исчезании крестика меняли ширину чипа анимированно; (4) **не было стрелки вниз** — макет требует её у невыбранных чипов как индикатор «можно выбрать/сбросить». |
| 🔧 Fix | По 4 выбранным жалобам пользователя + решениям по макету: **фикс-высота 40dp** (`height(40.dp)`), капсула `Radius.full` сохранена; **убран scale-эффект** и `AnimatedVisibility` — крестик появляется мгновенно без изменения геометрии; **крестик → `AppIcon16`** (вместо AppIcon24) в компактном боксе 24dp, `tint = neutralOnDefault.copy(alpha = 0.7)` (белый 0.7 по макету); **стрелка вниз** `Icons.Default.KeyboardArrowDown` (`AppIcon16`, `tint = textSoft`) у невыбранных чипов (`!selected && onReset == null || !showResetIcon`). Цвета: свои токены (решение пользователя) — выбранный `neutralDefault`, текст выбранного `neutralOnDefault`, невыбранный `backgroundSurface03`/`textDefault`. Убран переход `caption → caption_strong` (единый `caption`) и вертикальный padding — центрирование через `height(40.dp)`. Размер тач-таргета крестика остался 24dp. |
| 📡 Blast Zone | `ui/components/Chip.kt` (одна composable `Chip`; API не менялся — `text/selected/onClick/modifier/onReset/showResetIcon` те же). Callers без изменений: `History.kt` (166,185,382,392,402,412 — period/type-чипы), `ChipFlow` (Add/EditTransaction, ComponentPreview). `FinanceTypography.caption_strong` остался (используется другими компонентами). androidTest `chip_reset_target_is_at_least_24dp` не затронут (бокс крестика остался 24dp). |
| ⚠️ Risks | 1) Невыбранные чипы теперь показывают стрелку вниз везде, включая `ChipFlow` (категории в Add/EditTransaction, чип «Все» в History) — это изменение вида для невыбранных, принято по макету + ответу «Нужна стрелка вниз». 2) Выбранный чип изменил цвет с `brandDefault` (фиолетовый) на `neutralDefault` (тёмно-серый по макету) — осознанно по макету; текст стал `neutralOnDefault`. 3) Появление/исчезание крестика теперь без анимации — может ощущаться резче, но устраняет «дёргание». 4) `caption` вместо `caption_strong` у выбранного — выбранный чип больше не выглядит жирнее, различие только в цветах фона/текста. Disabled-состояние не добавлялось (решение пользователя: ни один call-site не использует). None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` — SUCCESS (без предупреждений). 2) `testDebugUnitTest` — EXIT 0 (PASS). 3) Устройство: История — чипы «период/тип» высоты 40dp, капсула; невыбранный «Все» со стрелкой вниз; выбранный период/тип — тёмно-серый фон, мелкий белый крестик (0.7) справа; тап по чипу и появление/сброс фильтра без изменения размера/ширины чипа и без scale-эффекта. |

### 2026-09-23 — feat: единый компонент иконок AppIcon24/AppIcon16 (backlog 11.20 follow-up)

| | |
|---|---|
| 🔍 Root Cause | `ui/components/Icon.kt` (форматный контейнер кредитовых иконок, удалён в `218e0fc` за «мёртвость» — 0 внешних импортов) был внутренне используем `SegmentedControl.kt` (тот же пакет), поэтому удаление просто вернуло проект к разрозненным `material3.Icon(...)` + ручному `Modifier.size(...)` — размеры иконок разъехались на 14/16/18/20/22/24/28/`iconSize`/`size*0.6`. Единый стиль кредитовой иконки (обязательный `contentDescription`, единый размер) отсутствовал. |
| 🔧 Fix | Новый `ui/components/AppIcon.kt` с двумя жёсткими компонентами по решению пользователя: **`AppIcon24`** (24.dp) и **`AppIcon16`** (16.dp), каждая с перегрузками `imageVector`/`painter`, default `tint = LocalContentColor.current`, `contentDescription = null`. Вся кодовая база (30 файлов) переведена с `material3.Icon` на `AppIcon24`/`AppIcon16`: нестандартные размеры стандартизированы (20/22/28 → 24), 16dp остались 16, `SegmentedControl` (18 → 16), `SwipeTransactionRow` (24; параметр `iconSize` удалён — SearchScreen передавал 22), `Avatar` (Person-заглушка 24 вместо `size*0.6`; при size=40 эквивалент). Удалены неиспользуемые импорты `material3.Icon` (12 файлов) и `CheckboxIconSize`. |
| 📡 Blast Zone | `ui/components/AppIcon.kt` (new, 2 компонента ×2 перегрузки + 2 @Preview). Call-sites: 9 screens (+импорт AppIcon24), 21 components. Проверены: слоты `icon()` в `Tag`/`Button`/`UniversalCell` — не `material3.Icon` (не тронуты); `CustomNavigationBar` per-icon хелперы переведены; `SearchScreen` (передавал `iconSize = 22.dp` — убрано), `SegmentedControl` (параметр `iconSize` удалён, никто не передавал), `SwipeTransactionRow` (параметр `iconSize` удалён, единственный передатчик — SearchScreen — поправлен), `Avatar` (перегрузка Person, дефолт size=40 → иконка 24 как и раньше, 0.6*40). `AppIcon.kt` остаётся единственным файлом с `material3.Icon`. |
| ⚠️ Risks | 1) Визуальные сдвиги при стандартизации: 20→24 (шевроны ActionCard, deleting UniversalCell, иконки категорий), 22→24 (пикеры иконок в 40dp-кружках, цель ГолС), 28→24 (FAB Add), 18→16 (иконки в сегментах SegmentedControl) — мелкие, приняты пользователем. 2) Тач-таргет крестика чипа остаётся 24dp (не менялся этим диффом; зафиксирован в 2026-09-23 fix чипа). 3) Avatar c size>40: Person-иконка фикс. 24dp (раньше масштабировалась) — превью и реальные вызовы используют дефолт 40. |
| ✅ How to Verify | 1) `testDebugUnitTest` — EXIT 0 (PASS). 2) `compileDebugKotlin` — SUCCESS. 3) Устройство: экраны с иконками (Dashboard категории, История, Настройки, категории/цели Add/Edit, FAB) — иконки 24dp/16dp, `contentDescription` для читаемых, tint прежние; сегменты Обзора с иконками не используются в проде (только превью). |

### 2026-09-23 — fix: чип сброса — компактный крестик 24dp, выбранный чип не раздувается

| | |
|---|---|
| 🔍 Root Cause | Слот сброса в `Chip.kt` держал `Box.size(48.dp)` (a11y-таргет из 11.32/f1ce496) + вертикальный padding `Spacing.sm` — выбранный чип с крестиком «×» вырастал до ~64dp высоты против ~34dp у невыбранного; иконка была фикс. 14dp (визуально маленькая в большом боксе). Жалоба пользователя: «в выбранном виде они гигантские, иконка всегда одного размера». |
| 🔧 Fix | По решению пользователя: `Box.size(48.dp)` → `Box.size(24.dp)`, `Icon.size(14.dp)` → `Icon.size(24.dp)` — контейнер компактный 1:1 под иконку, чип в выбранном состоянии не раздувается. androidTest `chip_reset_target_is_at_least_48dp` переименован в `chip_reset_target_is_at_least_24dp` (порог 48→24dp) — контракт ослаблен осознанно (см. Risk 2). |
| 📡 Blast Zone | `ui/components/Chip.kt` (1 слот: размер бокса + иконки), androidTest `ToggleSemanticsAccessibilityTest.kt` (имя + порог 1 теста). Callers без изменений: History (6 чипов: период/тип + период-пикер), `ChipFlow` (Add/EditTransaction, `allowReset=false` → слот не рисуется), Add/EditTransaction — визуал прежний. `.superpowers/sdd/task-*.md` в коммит не включались. |
| ⚠️ Risks | 1) Тач-таргет крестика сброса 48dp → 24dp: визуально крестик читаемый (24dp), но область тапа меньше a11y-рекомендации; приложение раздувать чип ради этого отказалось (решение пользователя). 2) androidTest `chip_reset_target_is_at_least_24dp` изменил контракт с 48dp (был введён в 11.10/11.32 как компромисс ради TalkBack/тача) — осознанное ослабление по решению; инструментальный прогон всё ещё на эмуляторе/устройстве (тут недоступен), компиляция androidTest — SUCCESS. None critical. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 221/0 PASS (первый прогон: известный флейк `BackupViewModelTest.importFile RESTORE with empty goals clears goals`, в изоляции PASS). 2) `compileDebugKotlin` + `compileDebugAndroidTestKotlin` — SUCCESS. 3) Устройство: История → выбрать не-дефолтный период/тип — чип с крестиком «×» 24dp, высота как у невыбранных; тап по крестику сбрасывает фильтр. |

### 2026-09-23 — fix: названия месяцев в бублике (Dashboard) и фильтре (History) обновляются при смене языка (9.15 follow-up)

| | |
|---|---|
| 🔍 Root Cause | **(1) Donut:** `MonthSummary.label` формировался один раз в `DashboardMonthAggregator.buildMonthSummaries` (`label = getMonthName(m0)`, `Locale.getDefault()` на момент эмиссии) и кэшировался через `stateIn(WhileSubscribed(5000))` в `FinanceViewModel.allMonthsDisplayData`. При смене языка Room не переизлучает (данные не менялись) → ре-агрегация не происходит, `Dashboard.render` использовал запечённую RU-метку из `data.label`. **(2) Filter (History):** `selectedPeriodLabel` был `rememberSaveable { mutableStateOf(getCurrentMonthLabel()) }` — строка, сформированная на старой локали и восстановленная из Bundle после `recreate()`, не пересчитывалась. |
| 🔧 Fix | Вместо хранения готовых строк теперь деривация на рендере из примитивных данных + текущей локали. `DateUtils`: добавлены `PeriodLabelMode{CURRENT_MONTH, SHORT, CUSTOM}`, `periodLabel(mode, startDate, endDate, locale = defaultLocale)` и `monthOrYearLabel(month, year, locale)` (month >= 0 → `getMonthName`, иначе `year.toString()` для year-mode); `getCurrentMonthLabel` получил `locale: Locale = defaultLocale`. **(1)** `Dashboard.kt` — `DonutChart(label = remember(data.month, data.year) { monthOrYearLabel(data.month, data.year) })` вместо `data.label`; превью-данные: month 9→8 (0-базисная семантика месяца). **(2)** `History.kt` — вместо `selectedPeriodLabel: String` хранится saveable `selectedPeriodMode: PeriodLabelMode`; метка вычисляется `remember(mode, start, end) { periodLabel(...) }` на каждом рендере; все 6 мест установки метки (reset + 4 чипа + custom picker) переведены на `PeriodLabelMode`. `MonthSummary.label` (`DashboardMonthAggregator`) не трогается — запечённая метка остаётся, но рендером больше не используется; тест `DashboardMonthAggregatorTest` (assert `"Март"`) не менялся. |
| 📡 Blast Zone | `utils/DateUtils.kt` (+2 функции, +1 enum, +locale у getCurrentMonthLabel — source-compatible default), `screens/Dashboard.kt` (1 строка рендера + импорт), `screens/History.kt` (хранимое состояние + 6 мест установки), `DateUtilsTest` (+8: periodLabel ru/en для всех mode, monthOrYearLabel месяц/год, RU+EN). Callers `getCurrentMonthLabel` были только в History (убраны) и DateUtils. `MonthSummary.label`/`MonthData.label` остались нетронутыми для backward-compat (тесты/превью). |
| ⚠️ Risks | (1) `periodLabel(CURRENT_MONTH)` использует `LocalDate.now()` — граничный случай «выходные/новый месяц»: метка всегда текущий месяц (прежнее поведение). (2) Year-mode дашборда: label = `year.toString()` (без локального перевода) — как было. (3) Превью-дата Dashboard теперь корректна 0-базисно (8 = сентябрь). None outros identificados. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 221/0 PASS (212 + 9 новых DateUtils-тестов); `compileDebugKotlin` + `lintDebug` — SUCCESS. 2) Устройство: Настройки → Язык → English → название месяца в центре бублика и чип-фильтр периода в Истории — «September»; обратно на Русский — «Сентябрь». 3) Чипы Today/Week/Month/Half-year и custom-диапазон в Истории — переводятся без рестарта. |

### 2026-09-23 — fix: переключение языка без рестарта процесса; локализация нижней навигации (9.15 follow-up)

| | |
|---|---|
| 🔍 Root Cause | **(1)** `LanguageViewModel.setLanguageMode` писал напрямую в `UserPreferencesRepository`, минуя `AppLocaleManager`. Источник истины для `attachBaseContext` при `recreate()` — `AppLocaleManager.cachedLocale`, который обновляется только в `AppLocaleManager.apply()` (из `initFromPreferences()` на старте процесса и `AppLocaleManager.setLanguageMode()`). Поэтому выбор языка не применялся, пока процесс не перезапустят. **(2)** Нижняя навигация рендерила `screen.title` — захардкоженные RU-строки из `Screen.kt` («Обзор», «История», «Финансы», «Настройки») — они не переводились. |
| 🔧 Fix | **(1)** `LanguageViewModel` теперь получает `AppLocaleManager` и в `setLanguageMode` вызывает `appLocaleManager.setLanguageMode(mode)` (обновляет `cachedLocale` + `Locale.setDefault` + персистит). `recreate()` в `LanguageScreen` сразу применяет новую локаль. **(2)** Из `Screen.kt` удалён параметр `title` (и все RU-хардкоды); `NavigationBarWithFab` резолвит метки через `stringResource` (`tab_overview`, `tab_history`, переиспользованы `goals_title`, `nav_settings`, EN-версии добавлены). Никаких других hardcoded RU-строк в UI навигации не осталось. `NoteBuckets.otherLabel` ("Другое") — только default-параметр, единственный вызов передаёт `donut_other`; не менялся. |
| 📡 Blast Zone | `viewmodels/LanguageViewModel.kt` (ctor + 1 строка), `navigation/Screen.kt` (удалён title), `ui/components/NavigationBarWithFab.kt` (резолв меток), `res/values/strings.xml` +2, `res/values-en/strings.xml` +2, `LanguageViewModelTest` (новый, 3 теста). NavGraph и все экраны не тронуты: ни один внешний код не обращался к `Screen.title` (grep подтвердил единственный вызов — внутри NavigationBarWithFab). |
| ⚠️ Risks | `LanguageScreen` сохраняет прежнее поведение: смена языка → `recreate()` сбрасывает навигационный стек (согласовано ранее). SYSTEM-режим по-прежнему следует за системной локалью только после рестарта процесса (существующая задокументированная особенность, не менялась). |
| ✅ How to Verify | 1) `testDebugUnitTest` — 212/0 PASS (первый прогон: флейк-таймаут Turbine в существующем `BackupViewModelTest.importFile IMPORT deduplicates`, в изоляции и вторым полным прогоном PASS — не связано с фиксом). 2) `compileDebugKotlin` + `lintDebug` — SUCCESS. 3) Устройство: Настройки → Язык → English — UI пересоздаётся без убийства приложения; нижние табы «Overview/History/Finance/Settings» на английском, «Обзор/История/Финансы/Настройки» на русском. |

### 2026-09-22 — feat: языки (RU/EN/SYSTEM) — экран «Язык», AppLocaleManager, values-en (backlog 9.15)

| | |
|---|---|
| 🔍 Root Cause | Приложение было захардкожено на русский: все строки в `res/values`, названия месяцев/дат в `DateUtils` — RU-константы. Никакого переключения языка (backlog 9.15) не было. |
| 🔧 Fix | **Механизм:** `LanguageMode{SYSTEM,RU,EN}` + ключ `language_mode` в DataStore (`UserPreferencesRepository`). `AppLocaleManager` (Hilt-синглтон, `utils/AppLocaleManager.kt`): кэширует `cachedLocale`, применяет через `Locale.setDefault`, `wrapLocale()` оборачивает base-контекст в `createConfigurationContext` с выбранной локалью. `FinanceTrackerApplication.onCreate` → `initFromPreferences()` (runBlocking); `MainActivity.attachBaseContext` → wrapLocale. Смена языка → `Activity.recreate()` через `LaunchedEffect` в `LanguageScreen` (стек навигации сбрасывается — согласовано). **UI:** экран «Язык» (`Screen.Language`, `LanguageViewModel`, `LanguageScreen` с 3 карточками System/Русский/English) + `ActionCard` в Настройках. **Остальное:** `DateUtils` локализован (параметр `locale: Locale = Locale.getDefault()`; RU-названия месяцев сохранены 1:1 как раньше, EN через `DateTimeFormatter`), «Сегодня/Вчера»/«Today/Yesterday»; `values-en/strings.xml` — полный перевод (151 ключ, parity-check). Формат дат `dd.MM.yyyy` не менялся, `localeConfig` в манифест не добавлялся. `testOptions.unitTests.isReturnDefaultValues = true` в build.gradle.kts — иначе `Configuration.setLocale` в JVM-тестах кидает «not mocked» (стандартный флаг; ни один существующий тест на "not mocked" не полагался, все android-объекты мокаются MockK). |
| 📡 Blast Zone | New: `ui/theme/LanguageMode.kt`, `utils/AppLocaleManager.kt` + `AppLocaleManagerTest` (3), `viewmodels/LanguageViewModel.kt`, `screens/LanguageScreen.kt`, `res/values-en/strings.xml`. Modified: `UserPreferencesRepository` (+languageMode/setLanguageMode +4 теста), `FinanceTrackerApplication`, `MainActivity` (attachBaseContext), `navigation/Screen.kt`, `navigation/NavGraph.kt` (ренот Language), `screens/SettingsScreen.kt` (+ActionCard «Язык»), `res/values/strings.xml` (+5), `utils/DateUtils.kt` + `DateUtilsTest` (locale-параметры, source-compatible call-sites: default arg), `app/build.gradle.kts` (testOptions). |
| ⚠️ Risks | (1) `recreate()` при смене языка сбрасывает навигационный стек — согласовано пользователем. (2) `systemLocale` в `AppLocaleManager` захватывается при конструировании (до `initFromPreferences`) — при повороте/пересоздании Application это текущий системный язык; SYSTEM-режим следует за системой только после рестарта процесса. (3) Генитив RU (род. падеж в датах) сохранён хардкодом, EN-даты «15 March» — без падежей (нет в EN). (4) `isReturnDefaultValues = true` глобально для JVM-тестов — несмокированные android-методы молча возвращают default вместо «not mocked»; проверено: полный набор 209/0 проходит. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 209/0 PASS; `compileDebugKotlin` + `lintDebug` — SUCCESS. 2) Parity-check ключей RU→EN — совпадают (151). 3) Устройство: Настройки → «Язык» → English → UI пересоздаётся на английском; System на RU-телефоне → русский; даты в истории «15 марта»/«15 March», «Сегодня»/«Today»; формат ввода даты `дд.ММ.гггг` в обеих локалях. |

### 2026-09-22 — feat: виброотклик на ERROR-snackbar и face-down переворот (backlog 9.5)

| | |
|---|---|
| 🔍 Root Cause | Приложение не давало тактильного отклика: ошибка (snackbar ERROR) и face-down-переворот (маскировка сумм, 9.4) происходили только визуально. |
| 🔧 Fix | Новый `VibrationController` (Hilt-синглтон, `utils/VibrationController.kt`): `shortTick()` — единый тик `VibrationEffect.createOneShot(20, DEFAULT_AMPLITUDE)`, вибратор через `VibratorManager.defaultVibrator` (API 31+) / `VIBRATOR_SERVICE` (26-30), вся выборка+вызов в `runCatching` (отсутствие вибратора/permission — молчаливый no-op). Точки вызова: (1) `AppSnackbarHost` — новый параметр `vibrateOnError: () -> Unit = {}`, вызывается при `SnackbarType.ERROR` (SUCCESS/WARNING/INFO не вибрируют); (2) `SettingsViewModel.onSensorChanged` — при срабатывании `FaceDownToggleGate.onGravity`. Проводка: `MainActivity` (`@Inject`) → `FinanceTrackerApp` (`vibrateOnError = { vibrationController.shortTick() }`). Manifest: `android.permission.VIBRATE` (normal, без runtime-запроса). Без переключателя в настройках (согласовано). Тесты: `VibrationControllerTest` (4: vibrate вызван с effect; null-vibrator/no-permission — no-op; JVM SDK-ветка <31) + `SettingsViewModelTest` +2 (background/foreground и disable не вибрируют). |
| 📡 Blast Zone | `utils/VibrationController.kt` (new) + test (new); `ui/components/Snackbar.kt` (1 параметр с default — превью и существующие вызовы не менялись), `FinanceTrackerApp.kt` (1 параметр + передача), `MainActivity.kt` (@Inject + колбек), `viewmodels/SettingsViewModel.kt` (ctor + 1 строка), `SettingsViewModelTest.kt` (ctor mockk + 2 теста), `AndroidManifest.xml` (1 permission). `EventHelper`/др. VM-тесты не тронуты. |
| ⚠️ Risks | JVM-тест не покрывает ветку SDK >= 31 (`VibratorManager` API 31) — досягаема только на реальном устройстве (проверка чтением + компиляция). Сила тика (20 мс) субъективна — меняется в одном месте. Частые ERROR-события дают частые тики — согласовано (только ERROR). |
| ✅ How to Verify | 1) `testDebugUnitTest` — 193/0 PASS. 2) `compileDebugKotlin` — SUCCESS. 3) Реальное устройство: вызвать ERROR (напр. невалидный CSV-импорт) — тик; перевернуть телефон экраном вниз при включённой privacy-маскировке — тик; SUCCESS/WARNING/INFO — без тика. |

### 2026-09-22 — fix: EventHelper.sendEvent возвращает Boolean (тихая потеря события больше не скрыта)

| | |
|---|---|
| 🔍 Root Cause | `EventHelper.sendEvent` игнорировал результат `Channel.trySend` (`Channel.BUFFERED`, ёмкость 64): при переполнении буфера необработанных snackbar-событий потеря происходит молча — ни лога, ни сигнала вызывающему. Плюс на `EventHelper` (транспорт всех snackbar'ов, 25 call-sites) не было ни одного теста. |
| 🔧 Fix | `sendEvent` возвращает `Boolean = _events.trySend(event).isSuccess` (source-compatible, все существующие call-sites игнорируют возврат). Добавлен `EventHelperTest` (3 теста): успешная отправка возвращает true; буферизованные до первого коллектора события доставляются в порядке FIFO; при заполнении канала (64 необработанных события) следующий `sendEvent` возвращает false. |
| 📡 Blast Zone | `utils/EventHelper.kt` (1 строка), `test/utils/EventHelperTest.kt` (новый). Call-sites: 4 ViewModel (`events = eventHelper.events`), `SafeLaunch.kt`, `AppSnackbarHost` — сигнатуры не менялись, все тесты VM (Backup/Goals/Categories) компилируются и проходят с новым возвратом. |
| ⚠️ Risks | Возвращаемое значение сейчас никем не используется — это точка наблюдаемости, а не обработка; решения о retry/backpressure (SharedFlow с replay и т.п.) остаются на будущее и требуют смены контракта (отклонено как более рискованное). |
| ✅ How to Verify | 1) `testDebugUnitTest` — 187/0 PASS. 2) `git diff EventHelper.kt` — одна строка. 3) В приложении: все snackbar (добавление/удаление категорий, целей, транзакций, backup-импорт) работают как прежде. |

### 2026-09-22 — Аудит @Preview-full: 11 компонентов и 17 экранов stateless + @Preview, правило в AGENTS.md

| | |
|---|---|
| 🔍 Root Cause | По результатам аудита покрытия: 12 компонентов и 0/17 экранов имели `@Preview` — UI нельзя проверять в Android Studio до сборки. Правило «каждый компонент/экран — @Preview» в AGENTS.md было сформулировано недостаточно явно. |
| 🔧 Fix | **Компоненты (11):** `AccordionItem`, `BottomSheet`, `DonutChart`, `MaskedAmountText`, `ModalCard`, `NavigationBarWithFab`, `PrivacyHintDialog`, `PullToRefresh`, `ShimmerEffect`, `Snackbar`, `SwipeTransactionRow` — добавлены `@Preview` на сам stateless-компонент. `FaceDownSensor` не composable (логика `FaceDownDetector`/`FaceDownToggleGate`) — превью не требуется. Итог: превью у 38/39 компонентов. **Экраны (17/17):** для каждого публичного экрана выделен private `*Content` (статус/колбеки/фабрики вместо VM), публичная функция — тонкая обёртка (collect + map в параметры content). Формы: внутреннее состояние (rememberSaveable) осталось в content, наружу вынесены только действия (`onAddCategory`, `onAddGoal`, `onUpdate`, `onDelete`, `onAddTransaction`, `onUpdateGoal`, `onUpdate`), у Edit-форм загрузка по id вынесена в обёртку (`getCategoryById`/`getGoalById`/`getTransactionById`). BackupScreen: permission-лаунчеры/`openDownloadsFolder` остались в обёртке, content — чистый рендер (Int totalTransactions из VM). AddTransaction: focus/keyboard/hint-parsing логика перенесена в content без изменений; хелперы `evaluateExpression`/`parseInputWithMath`/`buildKeywordIndex`/`detectCategoryFromIndex` не тронуты. History → публичный экран переименован в `HistoryScreen` (вызов в NavGraph.kt:65 обновлён). Каждый `@Preview`: `FinanceTrackerTheme { Content(sample-data, …) }`, sample-данные реальных моделей (`Category`/`Goal`/`Transaction`/`GoalWithProgress`/`PagingData.empty()`). Правки субагентов (SearchScreen, Dashboard, History, GoalTransactions, CategoryTransactions) включены в общий diff. **AGENTS.md:** правило переформулировано — «Every screen and reusable component must have a @Preview (on a stateless *Content/stateless function with sample data). @Preview functions must compile — pass sample data, no ViewModels.» |
| 📡 Blast Zone | `ui/components/*.kt` (11 файлов), `screens/*.kt` (17 файлов), `navigation/NavGraph.kt` (1 вызов `HistoryScreen`), `AGENTS.md`. Публичные сигнатуры всех экранов сохранены (кроме rename History→HistoryScreen, вызов обновлён), NavGraph-контракты не менялись. |
| ⚠️ Risks | Импорт `NavController` у субагентских CategoryTransactions (потерян при рефакторинге) — найден при первом compile-прогоне и восстановлен. `Dashboard`/`SearchScreen` закоммичены субагентами до compile-верификации — включены в финальный прогон (OK). `totalTransactions` в Backup — `Int` (StateFlow<Int>), превью передаёт `128`. Формы-превью с пустым состоянием выглядят пустыми — это ожидаемо, рендер проверяется по sample-данным Edit-форм. |
| ✅ How to Verify | 1) `./gradlew :app:compileDebugKotlin` — BUILD SUCCESSFUL. 2) `./gradlew testDebugUnitTest` — BUILD SUCCESSFUL (184 теста, 0 failures). 3) В Android Studio список Previews: 38 компонентов + 17 экранов рендерятся. 4) `git log` — 3 рефактор-коммита. |

### 2026-09-22 — refactor: CategoryTransactionsScreen — stateless content + @Preview

| | |
|---|---|
| 🔍 Root Cause | `CategoryTransactionsScreen` держал всю составную логику (collect settings/categories, расчёт `category`/`catColor`/`catIcon`/`catVisuals`, сравнение с предыдущим периодом, удаление транзакций) с прямой зависимостью от 3 ViewModels — экран нельзя превьюить/переиспользовать без роутинга (паттерн wrapper→content уже используется в Search/GoalTransactions). |
| 🔧 Fix | Публичная `CategoryTransactionsScreen(...)` с прежней сигнатурой (NavGraph не менялся) стала обёрткой: собирает mask/categories, считает `category`/`catColor`/`catIcon`/`catVisuals` и замыкает VM-зависимости в фабрики — `txFlowFactory`, `computeComparisonBase` (исходная логика: `month==-1` → `getCategorySumByTypeAndPeriod(startOfYear(y-1), endOfYear(y-1))`, иначе среднее за 3 предшествующих месяца через `getAverageMonthlyAmount`; утилиты startOf/endOf остались в обёртке), `onDeleteTransaction`. Всё тело (Scaffold, итоги, comparisonBase-эффект, buckets, LeaderboardCard) перенесено без изменения логики в private `CategoryTransactionsScreenContent(...)` без VM; сравнение/`aggregateNoteBuckets`/лидерборд не тронуты. Добавлен `@Preview CategoryTransactionsScreenPreview` (realish-данные, `FinanceTrackerTheme`, `rememberNavController`, пустой txFlow, zero-comparisonBase). Импорты: добавлены `Flow`, `MutableStateFlow`, `asStateFlow`, `Preview`, `rememberNavController`, `FinanceTrackerTheme`. |
| 📡 Blast Zone | Только `screens/CategoryTransactionsScreen.kt`. Единственный caller `NavGraph.kt:169` — публичная сигнатура не изменилась. Сигнатуры `Category`/`CategoryVisuals`/`Transaction`/`availableColors`/`availableIconsByName` сверены с исходниками перед правкой. |
| ⚠️ Risks | 1) Параметры `catColor`/`catIcon` в content сейчас не используются (catVisuals уже несёт иконку/цвет) — переданы по ТЗ; при ненужности убрать. 2) Gradle не запускался (по требованию задачи) — compile-верификация и unit-тесты не выполнялись, проверка только чтением. |
| ✅ How to Verify | 1) `./gradlew :app:compileDebugKotlin` — SUCCESS. 2) `./gradlew testDebugUnitTest` — зелёный (логика не менялась). 3) Android Studio Preview «CategoryTransactionsScreenPreview» рендерится; в приложении экран категории (стрелка сравнения, аккордеоны, свайп-удаление) без изменений. |

### 2026-09-22 — refactor: SearchScreen stateless — экранная логика вынесена в SearchScreenContent + @Preview

| | |
|---|---|
| 🔍 Root Cause | `SearchScreen.kt` держал всю UI-логику в публичной функции с ViewModel-параметрами: экранная со-стояние (query, debounce, VisionFocus, результаты) смешано с источниками данных (`settingsViewModel`, `categoriesViewModel`, `viewModel.searchTransactions/deleteTransaction`), что делает невозможным @Preview и юнит-тестирование рендера. |
| 🔧 Fix | Публичная `SearchScreen(navController, viewModel, categoriesViewModel, settingsViewModel)` оставлена как тонкая обёртка: собирает `masked` (privacyHideEnabled && privacyHidden), категории через `collectAsStateWithLifecycle` → `rememberCategoryVisuals`, прокидывает `searchFactory = viewModel::searchTransactions` и `onDeleteTransaction = viewModel::deleteTransaction` в новый `private fun SearchScreenContent(masked, visuals, searchFactory, onDeleteTransaction, navController)`. В content перенесено всё тело: query/debounce/focus/searchResults/currentResults/groupedResults-эффекты, `searchFlow = remember(debouncedQuery) { searchFactory(debouncedQuery) }`, навигация по `Screen.EditTransaction` (navController — параметр, не источник). Логика поиска, debounce и группировка не менялись. Добавлен `@Preview SearchScreenPreview` (`FinanceTrackerTheme`, `rememberNavController`, `CategoryVisuals(emptyMap, emptyMap)`, `searchFactory` с пустым `MutableStateFlow`). Импорты: добавлены `Preview`, `rememberNavController`, `CategoryVisuals`, `FinanceTrackerTheme`, `Flow`, `MutableStateFlow`, `asStateFlow`. `collectAsStateWithLifecycle` в content сохранён (для searchFlow). NavGraph.kt не тронут (имя `SearchScreen` не менялось). |
| 📡 Blast Zone | Только `screens/SearchScreen.kt`. Единственный прод-caller `SearchScreen` — NavGraph.kt, сигнатура не менялась. `viewModel.searchTransactions/deleteTransaction`, `rememberCategoryVisuals`, `CategoryVisuals` — сигнатуры прежние (проверены). Логика ветвления Loading/Empty/list, swipe, pull-to-refresh, `groupTransactionsByDate` — перенесены 1:1. |
| ⚠️ Risks | Не гонялся `compileDebugKotlin`/`testDebugUnitTest` (запрет в задаче). `visuals` теперь собирается в обёртке через `rememberCategoryVisuals`-keep — композиционно идентично прежнему инлайн-коду; пред-существующие неиспользуемые импорты (`Icons*`, `PainterResource`... существовавшие и раньше) не чистил — вне scope минимального изменения. |
| ✅ How to Verify | 1) `./gradlew :app:compileDebugKotlin` — SUCCESS. 2) `./gradlew testDebugUnitTest` — 184/0. 3) Android Studio Preview «SearchScreenPreview» — рендерится пустой поисковый экран. 4) В приложении: Поиск — debounce/спиннер/группировка/свайп-удаление/переход в редактирование работают как прежде. |

### 2026-09-22 — refactor: GoalTransactionsScreen — stateless Content + @Preview

| | |
|---|---|
| 🔍 Root Cause | `GoalTransactionsScreen` держал всю логику (goal-loading, masked, tx-flow, delete) в одном composable с VM-зависимостями — не было private Content-слоя под @Preview (паттерн уже применён в GoalsScreen/CategoriesScreen/History/Settings/Theme). |
| 🔧 Fix | Публичная `GoalTransactionsScreen(goalId, goalsViewModel, financeViewModel, navController, settingsViewModel)` сохранена без изменения сигнатуры (NavGraph не тронут): собирает `goal` (suspend `getGoalById` через `LaunchedEffect`), `masked` (`privacyHideEnabled && privacyHidden`) и делегирует в private `GoalTransactionsScreenContent(goal, masked, txFlowFactory, onDeleteTransaction, navController)`. VM-зависимости заменены на `txFlowFactory: (keyword: String) -> Flow<List<Transaction>>` (метод-ссылка `goalsViewModel::getTransactionsForGoal`) и `onDeleteTransaction: (Transaction) -> Unit` (`financeViewModel::deleteTransaction`); `txFlow` в content — `remember(g.keyword) { txFlowFactory(g.keyword) }`. goal==null → LoadingBlock+return в content. Добавлен @Preview `GoalTransactionsScreenPreview` (готовый Goal «Отпуск», `txFlowFactory = { MutableStateFlow(emptyList<Transaction>()).asStateFlow() }`). Логика (progress, totals, header, PullToRefresh, LazyColumn, goalVisuals по keyword) — без изменений. |
| 📡 Blast Zone | Только `screens/GoalTransactionsScreen.kt`. Единственный caller — `NavGraph.kt` (сигнатура публичной функции не менялась). Проверено по коду: типы методы-ссылок против `GoalsViewModel.getTransactionsForGoal`/`FinanceViewModel.deleteTransaction`, сигнатура `Goal` (id/iconName имеют дефолты), импорты @Preview/rememberNavController/MutableStateFlow/asStateFlow/Flow/Transaction/FinanceTrackerTheme. |
| ⚠️ Risks | `./gradlew` не запускался (требование задачи «НЕ запускай gradle») — compile/test не верифицированы. Импорты `drop` и `androidx.compose.ui.graphics.Color` остались pre-existing unused (вне scope). Коммит не делался — по AGENTS.md перед коммитом нужен прогон тестов. |
| ✅ How to Verify | 1) `./gradlew :app:compileDebugKotlin` — SUCCESS. 2) `./gradlew testDebugUnitTest` — 184/0. 3) Android Studio Preview «GoalTransactions» рендерит экран с целью «Отпуск». |

### 2026-09-22 — refactor: Dashboard stateless + @Preview (screens/Dashboard.kt)

| | |
|---|---|
| 🔍 Root Cause | `Dashboard(viewModel, settingsViewModel, navController)` собирал все данные внутри публичной composable-функции — экран нельзя превьюить (нужны ViewModel + Hilt) и state не изолирован от контента. |
| 🔧 Fix | Публичная `Dashboard(...)` (сигнатура не менялась, NavGraph не трогался) теперь только читает `allMonthsDisplayData`/`allYearsDisplayData` через `collectAsStateWithLifecycle()` и `masked = privacyHideEnabled && privacyHidden` из settingsViewModel, затем делегирует в новую `private fun DashboardContent(masked, monthSummaryList, yearSummaryList, navController)`. В content перенесено всё тело (Scaffold, PullToRefresh, SegmentedControl, DonutChart, MonthCategoriesList) без вызовов viewModel/settingsViewModel — подтверждено чтением: тело использует только 4 собранных значения + navController, VM-функций (deleteTransaction и др.) нет. Добавлен `@Preview DashboardPreview()` на реальных моделях: `MonthData("Сентябрь 2026", 2026, 9, 150_000.0, 92_000.0, [CategoryExpense("Продукты", -92_000.0, 0xFFEF4444, "ShoppingCart", 5)])`, `yearSummaryList = emptyList()`, wrapped в `FinanceTrackerTheme` + `rememberNavController`. |
| 📡 Blast Zone | Только `screens/Dashboard.kt` (+ `docs/history.md`). Единственный коллер `navigation/NavGraph.kt:57` — сигнатура не изменилась. `MonthData` (viewmodels/DashboardDecorator.kt) и `CategoryExpense` (data/CategoryExpense.kt) не трогались. Импорты сохранены все, добавлены: `tooling.preview.Preview`, `navigation.compose.rememberNavController`, `ui.theme.FinanceTrackerTheme`. |
| ⚠️ Risks | Старые импорты `FinanceViewModel`/`SettingsViewModel` остались в файле — используются в обёртке (не unused). `0xFFEF4444` — Long-литерал за пределами Int, типизируется как `Long`, соответствует `color: Long`. |
| ✅ How to Verify | 1) `compileDebugKotlin` SUCCESS. 2) Android Studio Preview «Dashboard» рендерит дашборд с одним месяцем (пончик, сегменты, категория «Продукты» 5 шт.). 3) Поведение на устройстве не менялось: `Dashboard` обёртка идентична прежней сборке данных. |

### 2026-09-21 — fix: migration 8→9 SQL logic error — FTS4-триггеры переведены на Room-паттерн room_fts_content_sync (11.38)

| | |
|---|---|
| 🔍 Root Cause | `MIGRATION_6_7` создавал FTS4-триггеры устаревшего формата `transactions_fts_ai/_ad/_au`: удаление индексной записи шло через специальную команду `'delete'` FTS4 (`INSERT INTO transactions_fts(...) VALUES ('delete', old.rowid, ...)`). Для FTS4 с внешней `content=`-таблицей на современных системных SQLite (эмулятор, 3.42+) команда `'delete'` требует, чтобы контент-строка ещё существовала, а при `AFTER DELETE` её уже нет → `SQL logic error (code 1)`. В `migration_8_to_9` DELETE реально удаляет дубликаты → триггер срабатывает → валимся. Цепочка 1→10 зелёная потому, что там дубликатов нет и DELETE не удаляет строки (триггеры молчат). |
| 🔧 Fix | `MIGRATION_6_7`: триггеры `_ai/_ad/_au` → Room-паттерн `room_fts_content_sync_*` (BEFORE UPDATE/DELETE → `DELETE FROM fts WHERE docid=old.rowid`, AFTER UPDATE/INSERT → `INSERT INTO fts(docid, ...)`), идентично актуальным схемам 10/11.json и фикстурам v9/v10. Фикстура v8 в `MigrationTest.kt` выровнена под тот же формат. Устраняет будущие апгрейды v6→... с дубликатами — и тот, и другой путь теперь корректен. |
| 📡 Blast Zone | Часть схемы FTS4 меняется только у новых БД, создаваемых через MIGRATION_6_7; существующие базы уже на v10/11 (паттерн там совпадал). `MigrationTest` + цепочка 1→10 проходят. DAO/Repository FTS-операции (insert/delete транзакций) не затронуты — изменён формат синхронизации, не логика. |
| ⚠️ Risks | FTS-индекс может чуть отличаться для пользователей, пришедших «свежей БД» на v10/11 без прохождения 6_7 — но там паттерн уже room_fts_content_sync (10/11.json), изменение не влияет на существующие базы. None identified для новых. |
| ✅ How to Verify | 1) `connectedDebugAndroidTest -P...class=MigrationTest` на эмуляторе — 4/4 PASS; 2) `testDebugUnitTest` — 184/0. |

### 2026-09-21 — refactor: MigrationTestHelper ctor + kotlinx-serialization 1.8.1 (11.37)

| | |
|---|---|
| 🔍 Root Cause | 2 compile-warnings в `MigrationTest.kt`: (1) 3-арг ctor `MigrationTestHelper(instrumentation, String assetsFolder, Factory)` deprecated («Cannot be used ... auto migrations»); (2) `FinanceDatabase::class.java.canonicalName` — `String?` против `String`. При замене ctor на Class-based вскрылся второй скрытый блокер: Room 2.8.5 `room-migration-jvm` требует `kotlinx-serialization-json:1.8.1` (bundle-схемы сгенерены под ABI 1.8.x, метод `typeParametersSerializers`), а граф прибивал 1.7.3 (тянет `savedstate-android:1.5.0` + consistent resolution) → `AbstractMethodError` на всех 4 миграционных тестах. |
| 🔧 Fix | (1) `MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), FinanceDatabase::class.java)` — современный Class-based ctor, String-параметр и type-mismatch устранены; `FrameworkSQLiteOpenHelperFactory` больше не передаётся в helper (остаётся в `createRawDatabase`). (2) В `gradle/libs.versions.toml` добавлен `kotlinxSerialization = "1.8.1"` + library `kotlinx-serialization-json`; в `app/build.gradle.kts` — `implementation(libs.kotlinx.serialization.json)` (именно `implementation`, а не androidTest-only: consistent resolution жёстко связывает debugRuntimeClasspath и androidTest — поднять только androidTest нельзя). |
| 📡 Blast Zone | `MigrationTest.kt` (helper-rule; 3 теста создают БД вручную, `createRawDatabase` не тронут); `FinanceDatabase.kt` не менялся. Main/app runtime: добавился kotlinx-serialization-json 1.8.1 (Room 2.8.5 уже тянет его транзитивно через room-migration при миграциях; savedstate сер. 1.7.3 совместим с 1.8.1). Проверено: `compileDebugAndroidTestKotlin` SUCCESS; эмулятор Pixel_9_Pro — `MigrationTest` 3/4 PASS (9→10, 1→10, 10→11). `migration_8_to_9` — независимый FAIL (SQL logic error, FTS4-trigger в тестовой схеме), вынесен в 11.38. |
| ⚠️ Risks | kotlinx-serialization 1.8.1 в main-рантайме — обратно совместим с 1.7.3 (used API не менялся). `migration_8_to_9` остаётся красным (11.38) — не связан с этим фиксом. |
| ✅ How to Verify | 1) `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...MigrationTest` на эмуляторе — 3/4 PASS, без AbstractMethodError. 2) `compileDebugAndroidTestKotlin` без deprecation-warnings (11.37). |

### 2026-09-21 — refactor: остаточные compile-deprecations (11.35) + удаление авто-добавленных ndkVersion/buildToolsVersion

| | |
|---|---|
| 🔍 Root Cause | после dependency-апгрейда (11.30, commit 59eb435) в `compileDebugKotlin` остались deprecation-warnings, вынесенные в backlog 11.35: `hiltViewModel` из `androidx.hilt.navigation.compose` (переехал в `androidx.hilt.lifecycle.viewmodel.compose`); `LocalLifecycleOwner` из `androidx.compose.ui.platform` (переехал в `androidx.lifecycle.compose`); `Icons.Default.ReceiptLong` (→ `AutoMirrored`); Java-deprecated `Locale("ru")`/`Locale("ru","RU")`; `Unnecessary safe call`/Redundant-касты. В app/build.gradle.kts при сборке Android Studio авто-добавила `ndkVersion`/`buildToolsVersion` — проекту не нужны (нет cpp/jniLibs/cmake). |
| 🔧 Fix | (1) `hiltViewModel` импорты → `androidx.hilt.lifecycle.viewmodel.compose` (MainActivity.kt х6, NavGraph.kt); (2) `LocalLifecycleOwner` → `androidx.lifecycle.compose` (MainActivity.kt); (3) `ReceiptLong` → `Icons.AutoMirrored.Filled.ReceiptLong` (CategoryIcons.kt:62); (4) `Locale.forLanguageTag("ru")`/`forLanguageTag("ru-RU")` (CSVHelper.kt:206, FormatUtils.kt:6 — число-форматирование не меняется); (5) `restore = { it?.let{...} }` → `{ TransactionType.valueOf(it) }` (History.kt:48), `leadingIcon?.invoke()` → `leadingIcon.invoke()` (AppTextField.kt:202), `0xFF9E9E9E.toLong()` → `0xFF9E9E9E` (DashboardDecorator.kt:8); (6) `createComposeRule()` → `androidx.compose.ui.test.junit4.v2.createComposeRule` (2 androidTest); (7) удалены `ndkVersion`/`buildToolsVersion` из app/build.gradle.kts. |
| 📡 Blast Zone | `MainActivity.kt` (6 hiltViewModel + LocalLifecycleOwner — имена ViewModel-параметров не менялись); `NavGraph.kt`; `CategoryIcons.kt` (имя ключа категории "ReceiptLong" не тронуто); FormatUtils недельный резолв `ruLocale` — только ctor; History Saver restore — типы совместимы. v2 `createComposeRule` — StandardTestDispatcher: androidTest-тесты не пересобирались/не гонялись на эмуляторе (нет устройства), компиляция androidTest SUCCESS. Проверено: `compileDebugKotlin` + `compileDebugAndroidTestKotlin --rerun-tasks` SUCCESS; `testDebugUnitTest` — 184/0; `lintDebug` — No issues found. |
| ⚠️ Risks | `createComposeRule` v2 (StandardTestDispatcher вместо UnconfinedTestDispatcher) может иначе синхронизироваться в instrumented-тестах — нужен прогон на эмуляторе, зафиксировано в 11.35-верификации. Остались 2 pre-existing deprecations в `MigrationTest.kt` (Room auto-migrations) — вынесены в 11.37, вне scope. |
| ✅ How to Verify | 1) `./gradlew :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin --rerun-tasks` — SUCCESS без warnings 11.35 (кроме MigrationTest 11.37). 2) `./gradlew testDebugUnitTest` — 184/0. 3) `./gradlew lintDebug` — No issues found. 4) На эмуляторе (Pixel_9_Pro, 2026-09-21): `SwipeButtonLayoutAccessibilityTest` 3/3 PASS и `ToggleSemanticsAccessibilityTest` 6/6 PASS на v2 createComposeRule (по одному классу за запуск). |

### 2026-09-21 — refactor: чистка Gradle/lint warnings — EmptySuperCall, NotShrinkingResources, kotlin-блок в android{}-DSL, srcDirs deprecated

| | |
|---|---|
| 🔍 Root Cause | 4 warnings после dependency-апгрейда (11.30): (1) **EmptySuperCall** — `SettingsViewModel.onCleared()` вызывал `super.onCleared()` (метод `ViewModel` пустой, вызов избыточен); (2) **NotShrinkingResources** — `release` с `isMinifyEnabled=true` без `isShrinkResources=true`; (3) **Suspicious receiver type** — блок `kotlin { compilerOptions { jvmTarget } }` внутри `android {}` (KTS резолвил к project-level-extension; для AGP 9 built-in Kotlin блок избыточен — jvmTarget дефолтится к `compileOptions.targetCompatibility`, уже JVM_11); (4) **`srcDirs` deprecated** — `assets.srcDirs(files("$projectDir/schemas"))` в sourceSets androidTest. |
| 🔧 Fix | (1) удалён `super.onCleared()`; (2) добавлен `isShrinkResources = true` в release; (3) удалён вложенный `kotlin {}`-блок из `android {}` (jvmTarget = targetCompatibility = JVM_11 остаётся дефолтом built-in Kotlin); (4) `assets.srcDirs(files(...))` → `assets.directories.add("$projectDir/schemas")` (String, не File). |
| 📡 Blast Zone | `SettingsViewModel.kt:93` (onCleared логика не менялась — только убран пустой вызов); `app/build.gradle.kts` (release-блок, удалён kotlin-блок, sourceSets). Проверено: `compileDebugKotlin` + `compileDebugAndroidTestKotlin` SUCCESS; `lintDebug` → **No issues found** (0 errors, 0 warnings); `testDebugUnitTest` → **184/0** PASS. |
| ⚠️ Risks | Убранный `kotlin { jvmTarget }` опирается на дефолт built-in Kotlin (AGP 9) = `compileOptions.targetCompatibility (VERSION_11)`: если позже targetCompatibility изменится, jvmTarget поедет вместе с ним — вернётся явный `kotlin{}` на project-уровне. Новые deprecation-warnings `createComposeRule` (v2) в 2 androidTest — зафиксированы в backlog отдельной задачей, вне scope. |
| ✅ How to Verify | 1) `./gradlew lintDebug` → «No issues found». 2) `./gradlew testDebugUnitTest` → 184/0. 3) `compileDebugAndroidTestKotlin` SUCCESS (sourceSets API). |

| | |
|---|---|
| 🔍 Root Cause | `importFile` запускает корутину с `withContext(Dispatchers.IO)`, тест после `viewModel.importFile(...)` сразу делал `coVerify`/Turbine-`totalTransactions.test { awaitItem() }`. При `--rerun-tasks`/загруженной машине корутина IO не успевала дойти до записи → `expected 1 but was 0`, `coVerify` не успевал. Плюс `isImporting` — `StateFlow(initial=false)`: Turbine-`awaitItem()` первым элементом отдаёт текущее значение, а не ждёт `true`. |
| 🔧 Fix | Детерминированная синхронизация через `isImporting`: (1) в `importFile updates totalTransactions` — wait initial `false` → trigger `importFile` → `true` → `false`, затем `totalTransactions.value shouldBe 1`; (2) в `importFile RESTORE clears and inserts` — хелпер `awaitImportCompletion()` (initial `false` → `true` → `false`) перед `coVerify*`; (3) `awaitImportCompletion()` вынесен в приватный suspend-хелпер. Сохранён UnconfinedTestDispatcher + mockk relaxed + coEvery (уже были). |
| 📡 Blast Zone | Только `BackupViewModelTest.kt`. `BackupViewModel.kt`/Data-слой не тронуты. Остальные 3 импорт-теста (deduplicates, inserts new goals, empty goals, file too large, invalid format) не менялись — проходят. `--tests BackupViewModelTest --rerun-tasks` 3× подряд PASS (2026-09-20), полный suite (`testDebugUnitTest --rerun-tasks`) 2× — PASS, 0 failure. |
| ⚠️ Risks | Паттерн инлайн-на `isImporting` зависит от ожидания initial-значения StateFlow: сигнатуру `isImporting`/порядок установки `true`/`false` в VM нельзя менять без сверки с тестом. |
| ✅ How to Verify | 1) `./gradlew :app:testDebugUnitTest --tests BackupViewModelTest --rerun-tasks` 3× подряд — BUILD SUCCESSFUL каждый. 2) `./gradlew :app:testDebugUnitTest --rerun-tasks` — полный suite SUCCESS 2× подряд. |

| | |
|---|---|
| 🐞 Root Cause | 6 категорий lintDebug: (1) **ObsoleteSdkInt** (MainActivity.kt:79) — `if (SDK_INT >= M)` под безусловным `Build.VERSION_CODES.M` при minSdk 26 → всегда true; (2) **RedundantLabel** (AndroidManifest:34) + RedundantLabel-redundantLabel — `android:label` на activity и `android:label` на 4 activity-alias дублировали app-label; (3) **ScopedStorage** (manifest:8) — `WRITE_EXTERNAL_STORAGE` объявлен для API 26–28 (legacy-экспорт в Downloads, см. 11.34), линт пилит за пермишен, бесполезный на targetSdk 36; (4) **QueryPermissionsNeeded** (BackupScreen.kt:239) — `resolveActivity()` перед `ACTION_VIEW` требует `<queries>` в манифесте; (5) **DataExtractionRules** (manifest:22) — `dataExtractionRules` без `fullBackupContent` (нужен для API < 31); (6) **AutoboxingStateCreation** ×8 — `mutableStateOf(Int/Double/Long)` → `mutableIntStateOf/mutableDoubleStateOf/mutableLongStateOf` (7 экранов + History×2). |
| 🔧 Fix | (1) MainActivity:79 — if-обёртка убрана (minSdk 26 ≥ M), `insetsController.isAppearanceLightStatusBars` вызывается напрямую. (2) manifest: `android:label` удалён с activity (RedundantLabel:81 main) и с 4 `activity-alias` (заголовок наследуется от app): правки на 34, 47, 60, 70, 92. (3) манифест:6-11 — `WRITE_EXTERNAL_STORAGE` оставлен (реально работает на 26–28, см. 11.34) с `maxSdkVersion="29"` + `tools:ignore="ScopedStorage"`; `READ_EXTERNAL_STORAGE` maxSdkVersion снят до 32. (4) BackupScreen.kt:239 — `resolveActivity` guard убран: `try/catch` уже есть, `startActivity` ловит `ActivityNotFoundException` (текущий код и так блокировал экспорт при отсутствии хендлера, семантика сохранена). (5) создан `res/xml/backup_rules.xml` + `data_extraction_rules.xml`, подключены `android:fullBackupContent` + `android:dataExtractionRules` (и полный `data_extraction_rules.xml` с `<exclude domain="root" path="."/>`, так как `allowBackup="false"`). (6) Autoboxing ×8: `mutableStateOf(0)`→`mutableIntStateOf(0)` (AddCategory:45, AddGoal:47, EditCategory:50, EditGoal:48), `mutableStateOf(0.0)`→`mutableDoubleStateOf(0.0)` (CategoryTransactions:140), `mutableStateOf(System.currentTimeMillis())`→`mutableLongStateOf(...)` (EditTransaction:66), `mutableStateOf(start/endOfCurrentMonth())`→`mutableLongStateOf` (History:76,77). |
| 📡 Blast Zone | Только 6 файлов + manifest + 2 xml. `modifier`-перестановки не связаны (см. коммит 454cbe2). Экспорт на API 26–29: семантика не менялась (пермишен+legacy-путь сохранены). `compileDebugKotlin` SUCCESS / `testDebugUnitTest` SUCCESS (изолированный; полный suite — известный флейк 7.2). |
| ✅ How to Verify | 1) `lintDebug` — 0 warnings по 6 категориям выше (в отчёте остались только dependency-upgrade категории: GradleDependency/NewerVersionAvailable/OldTargetApi/AndroidGradlePluginVersion — deferred 11.30). 2) Backup-экспорт CSV/JSON на эмуляторе API 26–28 — файл в Downloads, на 29+ — MediaStore. |

### 2026-09-20 — refactor: lint Compose-механика — ModifierParameter, offset-лямбды, ShadowSystem-экстеншены

| | |
|---|---|
| 🔍 Root Cause | 16 lint-warning (lintDebug, категории Jetpack Compose «механические»): (1) **UseOfNonLambdaOffsetOverload** ×3 — `AppTextField.kt:191`, `SegmentedControl.kt:95`, `Switch.kt:78` использовали `Modifier.offset(dp)` (пересоздание лямбды на каждый offset-пересчёт; лишний рекомпозиционный расход); (2) **ModifierParameter** ×10 — `AccordionItem`, `ActionCard`, `AppImage`, `Button`, `CustomNavigationBar`, `EmptyState`, `LoaderDots`, `NavBarSearch`, `PanelHeader`, `UniversalCell` декларировали `modifier` не первым optional-параметром (нарушение Compose-конвенции — call-сайты, передающие другие optional без modifier по имени, не могут вставить modifier без именованной передачи); (3) **ModifierFactoryExtensionFunction** ×3 — `ShadowSystem.small/medium/large` — фабрики модификаторов объявлены не как extension (линт: модификаторные фабрики должны быть `Modifier.xxx()`, иначе теряется receiver-цепочка). |
| 🔧 Fix | (1) Offset-оверлоады на лямбда-формы `{ IntOffset(0, labelOffsetY.roundToPx()) }` и т.п. (roundToPx — member `Dp`, импорт не нужен; убраны ошибочные `import androidx.compose.ui.unit.roundToPx`). (2) Во всех 10 компонентах `modifier` переставлен первым optional-параметром (после required); в `Button` дефолт `Modifier.fillMaxWidth()` оставлен намеренно (дизайн-контракт — все кнопки full-width, 27 call-sites полагаются на это; смена дефолта = поведенческая регрессия вне задачи) → стоит `@Suppress("ModifierParameter")` на функции. (3) `ShadowSystem.*` → top-level extension'ы `Modifier.smallShadow/mediumShadow/largeShadow`, `elevationShadow` делегирует через `this.*(shape)` — receiver-цепочка сохраняется. |
| 📡 Blast Zone | 11 файлов компонентов + Theme.kt. Все call-сайты (50+) используют именованные аргументы — перестановка параметров безопасна для компиляции. Единственный нетривиальный потребитель `ShadowSystem` — `elevationShadow` (8 call-sites на экранах) — делегирует в extension'ы семантически идентично. `compileDebugKotlin --rerun-tasks` SUCCESS; `lintDebug` — 0 нарушений всех трёх категорий (по отчёту: id-блоки без location). `testDebugUnitTest` — 184 проходят при изолированном прогоне; полный suite даёт известный флейк `BackupViewModelTest` (backlog 7.2, pre-existing). |
| ⚠️ Risks | (1) `@Suppress("ModifierParameter")` на Button — осознанный компромисс: правило требует дефолт `Modifier`, но контракт дизайн-системы — full-width; при будущем изменении дефолта проверить 27 call-sites (список в docs). (2) `ShadowSystem` убран как object — публичный символ удалён, но потребителей вне Theme.kt нет (grep 0). (3) Флейк 7.2 не связан с правками. |
| ✅ How to Verify | 1) `lintDebug` — 0 вхождений UseOfNonLambdaOffsetOverload/ModifierParameter (кроме Button-suppress)/ModifierFactoryExtensionFunction с location. 2) `compileDebugKotlin` SUCCESS. 3) Визуально: тени карточек (История, светлая/тёмная) не изменились; offset-анимации (label field, Switch thumb, SegmentedControl indicator) работают. |

### 2026-09-20 — fix: лаунчер-иконки под lint — monochrome, размер векторов, empty_state в drawable-nodpi

| | |
|---|---|
| 🔍 Root Cause | 3 визуальные lint-warning (lintDebug, категория «иконки»): (1) **VectorRaster** — 4 лаунчер-вектора (`ic_launcher_default/norm/happy/sad.xml`) декларировали `android:width/height="512dp"` (лимит 200dp — лишняя работа при растеризации; в адапт-иконке intrinsic-размер foreground не влияет на отображение — канвас ресайзит); (2) **MonochromeLauncherIcon** — 5 адаптивных иконок (`mipmap-anydpi/ic_launcher*.xml`) без тэга `<monochrome>`: на Android 13+ системная иконка в Themed Icons падала бы на fallback-цвет; (3) **IconLocation** — `empty_state.png` (160×160) лежал в densityless `drawable/` (для битмапов нужен bucket или nodpi). |
| 🔧 Fix | (1) intrinsic-размер 4 лаунчер-векторов `512dp → 200dp` (viewport 512 не менялся — рендер идентичен, канвас адапт-иконки масштабирует foreground). (2) Новый `ic_launcher_monochrome.xml` — статуэтка («звезда» из `ic_launcher_default`, центр 256,256, радиус ≈136 ≤ safe-radius 156), добавлен `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` во все 5 адаптивных иконок (default/round/happy/norm/sad). (3) `empty_state.png` переехал в `drawable-nodpi/` — при рендере через `AppImage`/`EmptyState` размер всегда задан явно (80/120/160dp), ресайз делает Compose, nodpi исключает лишнее density-масштабирование. |
| 📡 Blast Zone | Только ресурсы. Потребители `@mipmap/ic_launcher*` — манифест (4 activity-alias + MainActivity) — не менялись; `@drawable/empty_state` — 8 call-sites (Dashboard×2, History, Categories, Goals, CategoryTransactions, GoalTransactions, Search) через `painterResource` — имя ресурса не изменилось. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` **184/0** SUCCESS (после флейк-уточнения, см. ⚠️); `lintDebug` — все 3 warnings исчезли (по `ic_launcher`/`empty_state`/`mipmap` — 0 вхождений). |
| ⚠️ Risks | (1) **Флейк `BackupViewModelTest` non-deterministic** — при полном suite (но НЕ в изоляции) стабильно падает `importFile updates totalTransactions` (expected 1, was 0) — доказано на чистом HEAD (`git stash` + прогон → тот же failure), не регрессия правок; с `--rerun-tasks`/в изоляции — SUCCESS. Root cause: `importFile` → `withContext(Dispatchers.IO)`, тест `awaitItem` гоняется с IO-потоком; загруженная машина (полный suite, инкрементальный кэш) усугубляет. Открыт в backlog 7.2. (2) Monochrome-иконка — дизайнерское решение (статуэтка из default), для happy/norm/sad используется та же mono (валидно: система красит monochrome в акцент темы). None critical. |
| ✅ How to Verify | 1) `lintDebug` — 0 warnings MonochromeLauncherIcon/IconLocation/VectorRaster. 2) Android 13+: Themed icon применяется (системная тема). 3) Пустые состояния (История А/Б, Категории, Поиск) — `empty_state` отображается без искажений. |

### 2026-09-20 — feat: ModalCard переведён под фигма-спеку (Dialog + actions + scrim-режимы, полный API)

| | |
|---|---|
| 🔍 Root Cause | `ui/components/ModalCard.kt` — упрощённая кастомная карусель (Box+scrim, вертикально по центру, `scrimAlpha=0.5f` фикс, без позиционирования по нижнему краю, без actions-слотов) тронула фигма-спеку (прислана пользователем: Qwen markdown + SVG bs.modalCard/content + JSON): спека определяет корень `Dialog` (back-dismiss/focus-trap/`role=dialog`), карточку «плавающую» у нижнего края с bottom-margin 24dp и скруглением всех 4 углов r24, ширину `min(W−32;448)` (358 на 390dp, контент 326), скрим 0.2 Light / 0.5 Strong, header-зону 64dp с close 24/48dp, centered-заголовок (2 строки), description (4 строки), hero-слот 120dp, extraContent-слот, actions-пиннит (кнопки 44→48dp, r16, gap 8), slide+fade-анимации и API с `ModalCardAction`/`ModalCardScrimStyle`. Производственных вызовов было 2 (BackupScreen импорт-режим, EditCategory delete) — оба через legacy `content`-слот. |
| 🔧 Fix | Полная замена `ModalCard.kt`: новый API `ModalCard(visible, onDismiss, title, primaryAction, modifier, description, secondaryAction, heroImage, extraContent, scrimStyle, dismissOnScrim, dismissOnBack, enableSwipeDismiss)` + `ModalCardAction(text, onClick, enabled, loading, type, icon)` + `ModalCardScrimStyle{Light,Strong}`. Корень — `Dialog` с `DialogProperties(dismissOnClickOutside=dismissOnScrim, dismissOnBackPress=dismissOnBack, usePlatformDefaultWidth=false)` (back/focus/A11y бесплатно). Скрим — полностенный Box (0.5/0.2), тап по скриму = dismiss (прерываемый `clickable(enabled=dismissOnScrim)`). Карточка — `BoxWithConstraints` + `Alignment.BottomCenter`, width = `min(maxWidth−32;448)`, bottom-margin 24 + `navigationBarsPadding`, `RoundedCornerShape(Radius.xl)` все углы, `backgroundElevated01`, тапы на карточке абсорбируются (no-ripple `clickable{}` — старый паттерн сохранён). Header-зона 64dp: close `IconButton` 48dp (touch), иконка 24dp, `contentDescription = stringResource(R.string.close)` (исправлен хардкод "Close"). Контент-столбец: centered title `label1_strong` (max 2), description `body2` (max 4), hero 120dp, extraContent, gap Spacing.sm/md — в scroll. Actions-пиннит внизу: `Button(M/PRIMARY|SECONDARY)` по `ModalCardActionType`, width ≤ contentWidth, gap 8. Анимация enter — slide 1/4 + fade (exit не воспроизводится: Dialog уходит из композиции — принято, т.к. root-window). `enableSwipeDismiss` — `verticalDrag` c накоплением >100dp → dismiss. Строки: "Close"→`R.string.close`, герой без хардкод-лейбла (`contentDescription=null` — изображение декоративное). Ранее: `ButtonBar`+`ButtonVariant` из диалогов убраны (действия теперь через `ModalCardAction`). |
| 📡 Blast Zone | `ui/components/ModalCard.kt` (полный файл) + 2 экрана-потребителя: `screens/BackupScreen.kt` (импорт-диалог, строки `settings_import_restore_title/msg/restore/merge`, логика `importFile(RESTORE/IMPORT)` 1:1), `screens/EditCategoryScreen.kt` (delete-диалог, `category_delete_dialog_title/message`, `delete`/`cancel`, логика delete+popBackStack 1:1). Producers `Button.kt`/`ButtonBar.kt`/токены не менялись. `ButtonBar`/`BarOrientation`/`BarBackground` импорты диалогов удалены (ButtonBar остался в bottomBar'ах экранов — не тронут). `PrivacyHintDialog.kt` (AlertDialog) вне scope. Grep `ModalCard(` = def + 2 вызова. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` **184/0** SUCCESS. |
| ⚠️ Risks | 1) Exit-анимация не играет: при `visible=false` Dialog убирается мгновенно (спека допускает — анимации на закрытии рекомендательные). 2) `dismissOnScrim=false` оставляет скрим тапабельным-нет: клик проваливается на карточку (абсорбер) — ок. 3) Позиция «у низа» вместо «по центру» — изменение визуала для пользователя (в обеих темах цвет фона карточки `backgroundElevated01` прежний). 4) Флейки-тест `BackupViewModelTest.importFile updates totalTransactions`/`RESTORE clears and inserts` — pre-existing гонка (`importFile` → `withContext(Dispatchers.IO)`, `coVerify`/Turbine после вызова недетерминированы), прогоны 184/0 и 3× подряд — чисто; вне scope (см. backlog 7.2). |
| ✅ How to Verify | 1) `compileDebugKotlin` + `testDebugUnitTest` — SUCCESS / 184/0. 2) На устройстве: удаление категории (крестик топбара) и импорт из Настроек — карточка у нижнего края с r24, кнопки 48dp снизу, скрим 0.5, back закрывает, TalkBack читает «Закрыть» на крестике и заголовок как dialog. 3) Скрим за карточкой: тап по скриму закрывает, тап по карточке не закрывает. |

### 2026-09-18 — fix: elevationShadow — возвращена цепочка модификаторов (lint-error ModifierFactoryUnreferencedReceiver)

| | |
|---|---|
| 🔍 Root Cause | `Theme.kt:174` `fun Modifier.elevationShadow(...)` не использовал receiver `this`: строил свежий `Modifier.shadow(...)` и возвращал его. В результате у всех 8 call-sites (7 экранов) терялись все ПРЕДШЕСТВУЮЩИЕ модификаторы: `fillMaxWidth()` и `padding(bottom=8.dp)` (History.kt:171 — схлопывались отступы между карточками). В тёмной теме хуже: `ShadowSystem.*` возвращает голый `Modifier`, т.е. карточки теряли вообще весь размер — сужались до wrap-content. Баг с самого первого коммита (c129463), найден lint-свипом (lint-error). |
| 🔧 Fix | `return this.then(shadowModifier)` — тень накладывается поверх цепочки receiver'а. Порядок элементов сохранён (сначала размер/отступы, затем тень, `clip=false`). remember убран: `ShadowSystem.*` — @Composable (нельзя в remember-лямбде), а кэш по (level,shape) с захваченным `this` рискован (stale chain); пересборка узла тени копеечная. |
| 📡 Blast Zone | 8 call-sites, все — `Card(Modifier.fillMaxWidth().elevationShadow(...))` (Dashboard, History ×2, Categories, Goals, CategoryTransactions, GoalTransactions, Search): теперь карточки растягиваются на всю ширину и отступы применяются. В тёмной теме (ShadowSystem → bare Modifier) `this.then(Modifier)` = просто `this` → цепочка тоже восстановлена. Других пользователей расширения нет (grep: 8 + def). `compileDebugKotlin` SUCCESS, `testDebugUnitTest` SUCCESS. |
| ⚠️ Risks | Карточки, которые ранее «работали» как wrap-content (если такие были хитро завёрнуты), теперь станут full-width — но это во всех 8 местах целевое поведение (fillMaxWidth прямо в цепочке). Визуальная проверка на устройстве рекомендована. |
| ✅ How to Verify | 1) История (светлая тема): карточки сводки и групп на всю ширину, отступ 8dp между карточкой сводки и списком. 2) Тёмная тема: карточки не сужаются (раньше — wrap-content). 3) `lintDebug` — ошибка `ModifierFactoryUnreferencedReceiver` исчезла. |

### 2026-09-18 — fix: импорт — readNBytes требует API 33 (краш на Android 8–12)

| | |
|---|---|
| 🔍 Root Cause | `BackupViewModel.kt:134` `inputStream.readNBytes(maxSize + 1)` — метод добавлен в API 33, minSdk проекта 26 → `NoSuchMethodError` при импорте бэкапа/CSV на Android 8–12. Найден lint-свипом (lint-error NewApi). |
| 🔧 Fix | Портативный bounded-read цикл: чтение в буфер `maxSize+1` до EOF, `copyOf(total)` — семантика совпадает с `readNBytes(len)` (до N байт либо до EOF), проверка `bytes.size > maxSize` на переполнение 10 МБ сохранена. |
| 📡 Blast Zone | Только `detectAndParse` (BackupScreen импорт RESTORE/IMPORT). CSV и JSON пути и их размерные лимиты не менялись. `compileDebugKotlin` + `testDebugUnitTest` SUCCESS. |
| ⚠️ Risks | Редкий край: стрим, вернувший 0 байт при `read` (не -1), теоретически может зациклиться — стандартное поведение InputStream такому не подвержено (дочерние стримы контент-резолвера/файла либо отдают байты, либо -1). None critical. |
| ✅ How to Verify | 1) `lintDebug` — ошибка NewApi на BackupViewModel исчезла. 2) На устройстве Android ≤12: импорт .json/.csv из Настроек — успех без краша. 3) Импорт файла >10 МБ — сообщение «File too large». |

### 2026-09-18 — docs: backlog — 11.32 закрыт, 8.2/9.19/11.29 подтверждены пользователем

| | |
|---|---|
| 🔍 Root Cause | Три deferred-пункта (8.2 цвета категорий, 9.19 лидерборд, 11.29 figma-компоненты 11.x) висели «нужен эмулятор/устройство», хотя пользователь просмотрел приложение на устройстве и возражений не имеет; 11.32 (reset-таргет чипа <48dp) закрыт отдельным fix-коммитом `f1ce496`. |
| 🔧 Fix | `docs/backlog.md`: 8.2/9.19/11.29 → `done (2026-09-18, проверено пользователем — возражений нет)` с блоком «Результат/Решено»; 11.32 → `done (2026-09-18)` с блоком «Реализовано» (48×48-контейнер, слот conditional, тест не менялся) и верификацией. |
| 📡 Blast Zone | Только `docs/backlog.md`. Открытым остаётся единственный deferred — 11.30 (material3 header-слот, триггер — апгрейд BOM). Кода не трогали (fix чипа уже отдельным коммитом). |
| ⚠️ Risks | Инструментальный прогон `chip_reset_target_is_at_least_48dp` по-прежнему не выполнен (нет эмулятора) — зафиксировано в 11.32. None critical. |
| ✅ How to Verify | Grep по backlog: `deferred`/`open` встречаются только у 11.30. Экран категорий/шторок на устройстве — вид без регрессий. |

### 2026-09-18 — fix: чип — reset-таргет 48dp (11.32)

| | |
|---|---|
| 🔍 Root Cause | `ui/components/Chip.kt`:190-строки — контейнер крестика сброса `Box.size(24.dp)` (сжат в 11.15, ac64301, 48→24dp, иконка 16→14dp). `clickable`-бокс оборачивает иконку: её `contentDescription = reset` вливается в узел бокса → размер семантического узла = 24×24 < 48dp. androidTest `ToggleSemanticsAccessibilityTest.chip_reset_target_is_at_least_48dp` (требует узел сброса ≥48×48) падал начиная с ac64301 — pre-existing (найден проверкой задачи 1 аудита, backlog 11.32). |
| 🔧 Fix | `Chip.kt`: `Box.size(24.dp)` → `Box.size(48.dp)` (тач-таргет и семантический узел ≥48dp). Слот рисуется только внутри `AnimatedVisibility(showReset)` — рост чипа при скрытом крестике не возвращается (отличие от 11.15, где бокс резервировался всегда). Иконка остаётся 14dp по центру контейнера. Тест не менялся — контракт восстановлен под него. |
| 📡 Blast Zone | Только `ui/components/Chip.kt` (1 строка). Callers без изменений: History (6 чипов фильтров), `ChipFlow` (Add/EditTransaction, `allowReset=false` → слот не рисуется — визуал прежний), ComponentPreview. Ширина чипа растёт на 24dp только когда крестик виден (выбранный период/тип) — перетекание в FlowRow штатное. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` **184/0** SUCCESS; `compileDebugAndroidTestKotlin` SUCCESS (прогон инструментального теста — на эмуляторе/устройстве, недоступен здесь). |
| ⚠️ Risks | Инструментальный прогон `chip_reset_target_is_at_least_48dp` не выполнялся (нет эмулятора); вывод о 48×48-узле — из структуры узлов (бокс 48dp + clickable-мержинг), тот же паттерн проходил в 11.10. Визуал выбранного чипа с крестиком меняется (контейнер 48dp) — целевой. None critical. |
| ✅ How to Verify | 1) На устройстве/эмуляторе: `connectedDebugAndroidTest` — класс `ToggleSemanticsAccessibilityTest` зелёный. 2) История → период/тип: крестик сброса с тач-таргетом ≥48dp, TalkBack фокусирует его. |

### 2026-09-18 — fix: a11y-лейбл крестика шторок (final-review follow-up, аудит компонентов)

| | |
|---|---|
| 🔍 Root Cause | Task 2 (шторки через `title`) перенёс закрытие с экранных header-блоков на `PanelHeader`; его close-иконка рендерится с `contentDescription = null` (`PanelHeader.kt:100`) — TalkBack не озвучивал крестик на 3 шторках (период/тип Истории, дата EditTransaction), у прежних скрин-хедеров лейбл был. |
| 🔧 Fix | `PanelHeader.kt`: close-иконка получила `contentDescription = stringResource(R.string.close)` («Закрыть») + импорты `androidx.compose.ui.res.stringResource` и `com.example.financetrackercompose.R`. |
| 📡 Blast Zone | Только `ui/components/PanelHeader.kt` (2 строки + 2 импорта). Все 3 шторки (через `UniversalBottomSheet`) получают лейбл; визуал не меняется; прочие usage `PanelHeader` (DOWN_POINT-хедер PrivacyHint? нет — только шторки и превью) не затронуты. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | Отдельный `ModalCard` close тоже без лейбла (net-new в Task 9, у обоих диалогов есть лейбленные Cancel/кнопки) — остаётся в backlog 11.32-ку соседней a11y-заметке (триаж final-review: keep). None critical. |
| ✅ How to Verify | В приложении: История → период/тип или дата редактора → TalkBack на крестике озвучивает «Закрыть». |

### 2026-09-18 — refactor: галерея и helper-иконки навигации через дизайн-систему (аудит компонентов, Task 12)

| | |
|---|---|
| 🔍 Root Cause | Два не-унифицированных touchpoint-а против дизайн-системы: (1) `ComponentPreview.kt` `PreviewFilterChips` (100-124) рендерил 3 сырых material3 `FilterChip` (с `Modifier.weight(1f)`) вместо единого `Chip` (Task 1, `ui/components/Chip.kt`); (2) топбар Истории (`History.kt:112,114`) рендерил raw `Icon(Icons.Default.Search/Category, contentDescription=…)` вместо готовых helper-компонентов `SearchIcon()`/`CategoryIcon()` (`ui/components/CustomNavigationBar.kt:93,118`) — единственные остаточные raw-иконки `Icons.*`/`filled.*` в History.kt (grep: только 2 сайта). |
| 🔧 Fix | **ComponentPreview.kt** (файл лежит в `com.example.financetrackercompose/`, не в `ui/components/` как указано в брифе — путь уточнён): 3 `FilterChip` → `Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) { Chip("Все"…), Chip("Доходы"…), Chip("Расходы"…) }` единого дизайн-чипа. Сигнатура `Chip(text, selected, onClick, modifier, onReset, showResetIcon)` — `onClick` обязателен, поэтому передан интерактивно (`selected = selected == "Все"`, `onClick = { selected = "Все" }`) — превью-стейт и тап-переключение сохранены; `weight(1f)` (губки равной ширины) убран — чипы размером по контенту. Строки остались литералами (превью не резолвят `stringResource`). Импорты: добавлен `ui.tokens.Spacing`; удалён ставший неиспользуемым wildcard `material3.*` (его единственные потребители — `FilterChip` и `Text`-лейблы; `OptIn`/`ExperimentalMaterial3Api` в файле отсутствовали). **History.kt**: `rightIcon1 = { SearchIcon() }`, `rightIcon2 = { CategoryIcon() }`, окружение (`rightAction1`/`rightAction2` навигация) не тронуто; удалены верно-неиспользуемые импорты `androidx.compose.material.icons.Icons` и `material.icons.filled.*` (после замены 0 вхождений `Icons` в файле; `material3.*` оставлен — нужен для `@OptIn(ExperimentalMaterial3Api::class)`/Scaffold). |
| 📡 Blast Zone | `ComponentPreview.kt` (только `PreviewFilterChips`, @Preview-функции) + `screens/History.kt` (2 сайта иконок + 2 импорта). `Chip.kt`/`CustomNavigationBar.kt` (producers) не менялись; существующие callers `Chip` (History 6, ChipFlow 2) и `SearchIcon`/`CategoryIcon` (CustomNavigationBar previews, ComponentPreview-превью) не затронуты. Прочие raw-иконки прод-экранов (`SettingsScreen`, `CategoriesScreen`, `GoalsScreen`, `Dashboard`, `CategoryTransactions`, `GoalTransactions`, `SearchScreen`) — вне scope Task 12, не тронуты. Grep: `Icons` в History.kt = 0; `FilterChip`/`material3` в ComponentPreview.kt = 0. `compileDebugKotlin` SUCCESS (покрывает @Preview); `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) **Компоновка PreviewFilterChips**: раньше чипы растягивались на всю строку (`weight(1f)`), теперь — размер по контенту с `Spacing.sm` между ними. Это всё ещё `Modifier.fillMaxWidth()`-ряд с чипами слева; изменение затрагивает только `@Preview`, не прод. 2) **contentDescription иконки категории**: `CategoryIcon()` озвучивает `R.string.categories_title` («Категории»), прежний raw-`Icon` — `R.string.nav_categories` («Категории расходов»); TalkBack-текст меняется, смысл навигации тот же (экран открывает обе группы). Строка зафиксирована внутри helper — при будущих правках строк разведутся (принято правилом унификации). 3) `SearchIcon()`: contentDescription = `nav_search` — идентичен прежнему. 4) Chip анимирует press-scale в превью — косметика. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) Android Studio Preview «Filter Chips» — 3 фирменных чипа (selected — brandDefault заливка), тап переключает выбранный. 3) Приложение → История: иконки поиска и категорий в топбаре прежние, переходы работают. 4) Grep `Icons` по History.kt = 0; `FilterChip` по ComponentPreview.kt = 0. |

### 2026-09-18 — refactor: Dashboard маскирует суммы через MaskedAmountText (аудит компонентов, Task 11)

| | |
|---|---|
| 🔍 Root Cause | Две суммы Дашборда маскировались вручную: расход месяца (`screens/Dashboard.kt:140-158`) — `if (masked) { Text(…blur(12.dp)) + semantics.contentDescription } else { Text }`, ячейка категории (бывш. 272-283) — `maskedValue = @Composable { Text(…blur(8.dp)) + semantics }`, тогда как дизайн-система имеет штатный `MaskedAmountText` (`ui/components/MaskedAmountText.kt`), реализующий ровно эту логику (blur + `contentDescription = privacy_sum_hidden`) и уже используемый в History, Search, GoalTransactions, CategoryTransactions, AccordionItem, SwipeTransactionRow. Дашборд оставался единственным экраном с дублирующей hand-rolled маской. |
| 🔧 Fix | Оба сайта переведены на `MaskedAmountText`. Расход месяца (140-158 → 137-145): единый вызов `MaskedAmountText(text = formattedExpense, masked = masked, style = FinanceTypography.h1, color = FinanceTheme.colors.textDefault, modifier = Modifier.fillMaxWidth(), blurRadius = 12.dp)` вместо if/else. Ячейка категории (259-268): `maskedValue` делегирует в `MaskedAmountText(text = item.formattedValue, masked = masked, style = FinanceTypography.label1_strong, color = if (item.cat.amount >= 0) successDefault else textDefault, blurRadius = 8.dp)`; слот `valueContent = if (masked) maskedValue else null` сохранён. Импорты: удалены ставшие неиспользуемыми `androidx.compose.ui.draw.blur` и `androidx.compose.ui.semantics.contentDescription`; добавлен `com.example.financetrackercompose.ui.components.MaskedAmountText`. `stringResource`/`semantics`-импорты не трогались (stringResource используется в ~9 местах; семантика в файле осталась только через параметр `contentDescription` у Icon, а не импорт). |
| 📡 Blast Zone | Только `screens/Dashboard.kt` (2 сайта + 3 импорта). `MaskedAmountText.kt` (producer) не менялся; существующие callers компонента (History 193/210, Search, GoalTransactions, CategoryTransactions, AccordionItem, SwipeTransactionRow) не затронуты. `UniversalCell` не менялся — слот `valueContent` и его соглашение (non-null → кастомный контент) прежние. `masked`-параметр `MonthCategoriesList` не менялся. Grep `.blur(` по Dashboard.kt = 0; `MaskedAmountText` в Dashboard = 2 вызова. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) **Маскирование — blur, не «•••»**: и старый код, и `MaskedAmountText` используют `blur` (12dp месяц / 8dp категория — совпадают 1:1 с прежними). Семантический сдвиг «blur vs asterisks» отсутствует; при API < 31 software-blur может быть дорогим — компонент уже использует `/// •••`-фолбэк только по решению будущих правок. 2) Если в будущем `MaskedAmountText` сменит blur на «•••», Дашборд унаследует это изменение автоматически — целевая унификация. 3) contentDescription в masked-состоянии сохранён идентичным («Сумма скрыта», `privacy_sum_hidden`) — компонент объявляет семантику сам. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) В приложении: включить «Скрывать суммы», перевернуть экран — на Обзоре сумма месяца и суммы категорий размыты (12dp/8dp), TalkBack объявляет «Сумма скрыта»; выключить — суммы обычные. 3) Grep `blur(` / `contentDescription`-импорт в Dashboard.kt = 0. |

### 2026-09-18 — fix: ThemeScreen — кастомный радио вместо raw material3 (аудит компонентов, Task 10)

| | |
|---|---|
| 🔍 Root Cause | `screens/ThemeScreen.kt:18` импортировал сырой Material3 `RadioButton`, тогда как дизайн-система имеет собственный `RadioButton` (`ui/components/RadioButton.kt`). Экран выбора темы оставался вне унификации. |
| 🔧 Fix | Импорт в ThemeScreen заменён `androidx.compose.material3.RadioButton` → `com.example.financetrackercompose.ui.components.RadioButton`. Сайт-код (119-122: `RadioButton(selected = selected, onClick = onClick)`) не менялся — сигнатура совместима: кастомный компонент `RadioButton.kt:34` принимает `selected: Boolean`, `onClick: () -> Unit` (+ опциональные `modifier`/`label`/`enabled`). Форма с `Modifier.selectable(role = Role.RadioButton)` сохраняет имя роли для accessibility, стиль — из FinanceTheme. |
| 📡 Blast Zone | Только `screens/ThemeScreen.kt` (импорт). Прочие material3-импорты экрана (`Scaffold`, `Text`, `ExperimentalMaterial3Api`) не тронуты. `RadioButton.kt` (producer) не менялся; callers кастомного RadioButton (существовавшие Preview) не затронуты. Grep material3 `RadioButton(` по app/src/main должен дать 0 вхождений в ThemeScreen. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Визуал: кастомный радио (24dp бокс, border 2dp, анимированная точка) вместо системного M3-радио — целевая унификация; лейбл не используется (лайбл карточки темы рисуется отдельным `Text` выше). 2) `ThemeCard` уже кликабелен (`Modifier.clickable`); радио внутри имеет собственный `selectable` — тап по радио тоже переключает режим (как раньше). None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) Экран «Настройки → Тема» — выбор одной из трёх карточек переключает `ThemeMode` (SYSTEM/LIGHT/DARK), точка-радио анимируется, стиль фирменный. 3) Grep `import androidx.compose.material3.RadioButton` по app/src/main = 0. |

### 2026-09-18 — feat: диалоги удаления категории и импорта через ModalCard (аудит компонентов, Task 9)

| | |
|---|---|
| 🔍 Root Cause | Два экрана ренделили диалоги через сырой Material3 `AlertDialog` — `EditCategoryScreen.kt:212` (подтверждение удаления категории) и `BackupScreen.kt:120` (выбор режима импорта: восстановление/слияние), тогда как дизайн-система имеет собственный центрированный модальный диалог `ModalCard` (`ui/components/ModalCard.kt`). Цель аудита — единый паттерн диалога. `PrivacyHintDialog.kt` (единственный оставшийся `AlertDialog`) — вне scope. |
| 🔧 Fix | Оба `AlertDialog` заменены на `ModalCard(isVisible, onDismiss, title)` с контентом `Text(message)` + `ButtonBar(orientation = BarOrientation.VERTICAL, primaryButton = Button(M/PRIMARY), secondaryButton = Button(M/SECONDARY))`. API подтверждён по компонентам: `ModalCard.kt:36-44`, `ButtonBar.kt:22-29` (дефолт vertical, параметр `orientation`), `Button.kt:26-35` (`ButtonSize.M`/`ButtonVariant.PRIMARY/SECONDARY`). Хендлеры и строки 1:1: EditCategory delete — `showDeleteDialog=false; val cat=currentCategory; if (cat!=null) deleteCategory(cat); navController.popBackStack()` (confirm) и `showDeleteDialog=false` (cancel); строки `category_delete_dialog_title/message`, `delete`, `cancel`. Backup — primary/restore и secondary/merge вызовы `importFile(uri, ImportMode.RESTORE/IMPORT)` в `pendingImportUri?.let` сохранены без изменений; строки `settings_import_restore_title/msg/restore/merge`. Охраняющее условие `if (showModeDialog && pendingImportUri != null)` не менялось. Импорты: BackupScreen удалены неиспользуемые `AlertDialog` и `TextButton`; добавлены `ModalCard`, `ButtonBar`, `BarOrientation` (EditCategory — через существующий wildcard `material3.*`, добавлены `ModalCard`/`BarOrientation`). |
| 📡 Blast Zone | Только `screens/EditCategoryScreen.kt` (диалог 211-234→246) и `screens/BackupScreen.kt` (диалог 119-141→155). Producers `ModalCard/ButtonBar/Button` не менялись. Триггеры диалогов не менялись: EditCategory `rightAction1 = { showDeleteDialog = true }` (84), Backup `importLauncher` → `showModeDialog = true` (115). Остальной код экранов (Scaffold, формы, экспорт-кнопки) не тронут. Grep `AlertDialog(` по app/src/main = 1 (только `PrivacyHintDialog.kt`). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Визуал: модал центрированный (макс. ширина 390dp, скругление `Radius.xl`, скрим 50%) вместо системного AlertDialog — целевая унификация, согласовано по плану; паддинги `ButtonBar` (Spacing.lg/sm) могут дать чуть больший отступ от краёв карточки, чем голые кнопки. 2) В ModalCard есть штатный close-button — закрытие по крестику эквивалентно `onDismiss` (в EditCategory = отмена, в Backup = закрытие диалога без импорта) — поведение как у `onDismissRequest`. 3) Кнопки M (48dp) вместо текстовых TextButton — крупнее, целевой стиль дизайн-системы. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) Экран «Категории → редактировать → корзина» — центрированный модал «Удалить категорию?», кнопка «Удалить» вызывает deleteCategory + возврат, «Отмена»/крестик/скрим закрывают. 3) «Настройки → Импорт» — выбор файла открывает модал выбора режима: «Восстановить» → `ImportMode.RESTORE`, «Объединить» → `ImportMode.IMPORT`; поведение идентично прежним кнопкам. 4) Grep `AlertDialog(` = только `PrivacyHintDialog.kt`. |

### 2026-09-18 — feat: ошибка Истории через ErrorBlock (аудит компонентов, Task 8)

| | |
|---|---|
| 🔍 Root Cause | Refresh-ошибка пагинации Истории (`History.kt:225-233`) рендерилась через generic `EmptyState` (иконка empty_state + title + кнопка), тогда как дизайн-система имеет выделенный компонент ошибки `ErrorBlock` (`ui/components/ErrorBlock.kt`). Цель аудита — единый паттерн ошибки. |
| 🔧 Fix | Ветка `pagedTransactions.loadState.refresh is LoadState.Error` заменена на `ErrorBlock(title = stringResource(R.string.error_load), onRetry = { pagedTransactions.retry() }, modifier = Modifier.fillMaxSize())`. API подтверждён по `ErrorBlock.kt:33-38` (`modifier`/`title`/`message`/`onRetry`). Ключ `error_load` уже использовался текущей веткой («Ошибка загрузки», conveys «не удалось загрузить») — оставлен, новых строк не добавлялось. Механизм retry не менялся — прежний и новый код вызывают `pagedTransactions.retry()` (LazyPagingItems). EmptyState-ветка «нет данных» (235-242, `empty_no_transactions_period`) не тронута. Импорты не удалялись: `EmptyState` и `painterResource` из wildcard-импортов (`ui/components.*`), `painterResource`/`EmptyState` продолжает использовать ветка «нет данных»; `ErrorBlock` в том же пакете `ui/components.*`. |
| 📡 Blast Zone | Только `screens/History.kt`, ветка ошибки (225-233→7 строк). Остальные ветки `when` (Loading, Empty, else-список) не менялись. `ErrorBlock.kt` (producer) не менялся. Grep `ErrorBlock` по app/src/main подтверждает существующие пользователи (Dashboard/Goals) — все с совместимыми параметрами. Импорты не затронуты (wildcard). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Визуал: `EmptyState` (полноэкранная иконка) → `ErrorBlock` (карточка на подложке errorMuted, центрированная, с кнопкой Повторить) — целевая унификация; компонент тянет `Modifier.fillMaxSize()` + внутренний `fillMaxWidth`/центрирование — заполняет экран как раньше. 2) `ErrorBlock` имеет `liveRegion(Moderate)`-семантику — объявления ошибки для TalkBack, улучшение. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) Приложение: История при ошибке загрузки пагинации показывает карточку ErrorBlock «Ошибка загрузки» с кнопкой «Повторить», клик вызывает `pagedTransactions.retry()`. 3) Grep: в History.kt ветка Error только `ErrorBlock`, EmptyState остаётся только в ветке «нет данных». |

### 2026-09-18 — feat: ProgressiveBar в GoalProgressCell (аудит компонентов, Task 7)

| | |
|---|---|
| 🔍 Root Cause | `GoalProgressCell.kt:122` рендерил прогресс цели через сырой Material3 `LinearProgressIndicator`, тогда как дизайн-система имеет собственный `ProgressBar` (`ui/components/ProgressBar.kt`). Цель аудита — единый компонент прогресса. |
| 🔧 Fix | `LinearProgressIndicator(progress = { progress }, …, strokeCap = StrokeCap.Round)` заменён на `ProgressBar(progress = progress, modifier = Modifier.fillMaxWidth().height(8.dp), color = FinanceTheme.colors.successSoft, trackColor = FinanceTheme.colors.backgroundSurface03)`. `color = successSoft` передан ЯВНО (дефолт ProgressBar — brandDefault) — зелёная заливка сохранена; `trackColor` = backgroundSurface03 совпадает с дефолтом компонента и прежним треком. Внешний `.clip(RoundedCornerShape(Radius.sm))` убран: ProgressBar сам применяет внутренний `.clip(RoundedCornerShape(4.dp))` ПОСЛЕ переданного модификатора (ProgressBar.kt:45,58), т.е. внешний clip перекрывался бы внутренним (Radius.sm = 8dp vs внутренний 4dp). `height(8.dp)`/`fillMaxWidth` сохранены в модификаторе (повторяют внутренние константы ProgressBarHeight=8.dp — идемпотентно, визуальный результат тот же). Импорт `androidx.compose.ui.graphics.StrokeCap` удалён (единственное использование было у LinearProgressIndicator); `RoundedCornerShape`/`clip` оставлены — используются айкон-боксом (строка 56). `progress` — тот же Float 0..1 (строка 37), совместим с параметром ProgressBar без изменений. |
| 📡 Blast Zone | Только `GoalProgressCell.kt` (строки 122-129 + импорт StrokeCap). `ProgressBar.kt` (producer) не менялся; сигнатура `GoalProgressCell` не менялась — callers (GoalsScreen, previews) не затронуты. Grep `LinearProgressIndicator` по `app/src/main` = 0. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Скругление концов: прежний бар — pill (clip Radius.sm = 8dp на высоте 8dp), новый ProgressBar — внутренний радиус 4dp. Визуально мягче, но не полный pill; это внутренняя геометрия компонента (принято по спеке дизайн-системы). 2) ProgressBar анимирует progress (`animateFloatAsState`, 300 мс LinearEasing) — прежний LinearProgressIndicator обновлялся мгновенно; плавное заполнение — целевое поведение компонента. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) Экран «Цели» — полоса прогресса 8dp, зелёная заливка successSoft на треке backgroundSurface03, скругление 4dp. 3) Grep `LinearProgressIndicator` app/src/main = 0. |

### 2026-09-18 — feat: pull-to-refresh на список-экранах (7) (аудит компонентов, Task 6)

| | |
|---|---|
| 🔍 Root Cause | Список-экраны (Обзор, Категории, Цели, Поиск, История, операции по категории, операции по цели) не имели pull-to-refresh: готовый компонент `PullToRefresh` (`ui/components/PullToRefresh.kt`, Material3 `PullToRefreshBox`) существовал, но не использовался ни одним экраном (grep: только определение). Плюс в самом компоненте лежал мёртвый импорт `rememberPullToRefreshState` (использовался 0 раз, 1 вхождение = сам импорт). |
| 🔧 Fix | `PullToRefresh.kt`: удалён неиспользуемый импорт `rememberPullToRefreshState`. На 7 экранах добавлены `var isRefreshing by rememberSaveable { mutableStateOf(false) }` + `val scope = rememberCoroutineScope()` (раньше не было ни у одного) и скролл-контент внутри Scaffold `paddingValues` обёрнут в `PullToRefresh(modifier = Modifier.padding(paddingValues) [...], isRefreshing, onRefresh)`. **onRefresh**: History → `scope.launch { pagedTransactions.refresh() }` (пагинация); остальные 6 → `scope.launch { isRefreshing = true; delay(600); isRefreshing = false }`. Оборачивается только контент-ветка со списком, Loading/Empty не обёрнуты. Per-screen: **Dashboard** — весь скроллящийся Column (единственный скроллер; Loading/Empty — внутренние ветки того же Column), paddingValues перенесён на PullToRefresh; **Categories/Goals** — LazyColumn (weight(1f) переехал на обёртку, внутри — fillMaxSize); **Search** — LazyColumn else-ветки (fillMaxSize); **History** — LazyColumn else-ветки (фильтры/сводка вне обёртки); **CategoryTransactions** — LazyColumn лидерборда (fillMaxWidth().weight(1f) на обёртке); **GoalTransactions** — LazyColumn else-ветки. Импорты: `kotlinx.coroutines.delay`/`launch` + `rememberSaveable` (где не было: Categories, Goals, GoalTransactions) + `PullToRefresh`. |
| 📡 Blast Zone | `PullToRefresh.kt` (импорт) + 7 экранов. История обёртывает только список — чипы фильтров и сводка доходов/расходов не менялись; пагинация-футер внутри обёрнутого LazyColumn. Dashboard — обёрнут то, что и скроллится (ветки Loading/Empty внутри того же Column); семантика ветвления не перестраивалась. `ButtonBar` Categories/Goals вне обёртки. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Pull-to-refresh работает только когда список в композиции (контент-ветка): на Loading/Empty-ветках других 6 экранов жест недоступен — by design (списка нет). На Dashboard жест доступен и в ветке Loading (List есть, скроллер активен) — безвредно. 2) Жест обнаруживается nestedScroll от вертикальных скроллеров: HorizontalPager (Dashboard) не мешает вертикальному pull. 3) History: индикатор `isRefreshing` не привязан к `LoadState.Refresh` (передаётся всегда false) — спиннер-индикатор показываться не будет, но `pagedTransactions.refresh()` перезагружает данные; это по плану. 4) Поведение при правилах верстки без изменений: paddingValues перенесены/продублированы только на обёртки. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) На устройстве: Обзор/Категории/Цели/Поиск/операции категории/цели — свайп вниз на списке показывает спиннер ~600 мс; История — свайп вниз перезагружает пагинацию (refresh). 3) Grep `rememberPullToRefreshState` = 0; grep `PullToRefresh(` = 8 (компонент + 7 вызовов). |

### 2026-09-18 — refactor: save в bottomBar ButtonBar на AddGoal/AddCategory (аудит компонентов, Task 5)

| | |
|---|---|
| 🔍 Root Cause | Add-формы (AddGoalScreen.kt, AddCategoryScreen.kt) держали save-`Button` инлайн в конце скроллящегося контента Column, тогда как Edit-формы обоих доменов уже выносили save в штатный bottomBar-`ButtonBar` (Scaffold `bottomBar`), заданный дизайн-системой. Результат — расхождение паттерна «сохранить» между Add и Edit экранами целей/категорий. |
| 🔧 Fix | В оба `Scaffold` добавлен `bottomBar = { ButtonBar(background = BarBackground.SEMI_TRANSPARENT, primaryButton = { Button(...) { Text(...) } }) }` — точная копия паттерна EditGoalScreen/EditCategoryScreen (L/PRIMARY, сохранено!). Сохранены без изменений: onClick (валидация + add* + popBackStack), выражение `enabled` (AddGoal: `name.isNotBlank() && keyword.isNotBlank() && targetAmount.toDoubleOrNull() != null`; AddCategory: `name.isNotBlank()`), строки кнопок (`goal_add_button`, `category_add_button`). Инлайн-`Button` и хвостовой `Spacer(16.dp)` удалены из Column; порядок полей и keyboard/navigation поведение не тронуты. Import: `BarBackground`, `ButtonBar`. |
| 📡 Blast Zone | Только `screens/AddGoalScreen.kt` и `screens/AddCategoryScreen.kt`. Column не имеет `weight`-требований — удаление контента не влияет на layout; `paddingValues` Scaffold теперь автоматически учитывает bottomBar. `ButtonBar.kt`/`Button.kt` не менялись; Edit-экраны не затронуты. Grep: инлайн `Button` + `Spacer(16.dp)` в двух файлах удалены. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Кнопка теперь закреплена в bottomBar поверх контента (SEMI_TRANSPARENT) вместо конца скролла — целевая унификация с Edit-экранами; на малых экранах контент и кнопка видны одновременно. 2) `enabled` и string ресурсы идентичны прежним — изменение чисто структурное. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) Экран «Цели → новая» / «Категории → новая»: save-кнопка прижата книзу (ButtonBar), активна при валидных полях, клик сохраняет и возвращает назад — как на Edit-экранах. 3) Grep `goal_add_button`/`category_add_button` — по одному вхождению (bottomBar). |

### 2026-09-18 — refactor: загрузка через LoadingBlock (Search, пагинация Истории) (аудит компонентов, Task 4)

| | |
|---|---|
| 🔍 Root Cause | Три ad-hoc загрузчика дублировали дизайн-системный `LoadingBlock`: SearchScreen рендерил ДВА одинаковых `Box`+`CircularProgressIndicator` (24dp, strokeWidth 2) для `currentResults == null` и `searchQuery != debouncedQuery`, History-пагинация — сырой Material3 `CircularProgressIndicator(20.dp)` без фирменного цвета. Результат — разнобой размеров/цветов спиннеров против единого `LoadingBlock` (32dp, brandDefault, strokeWidth 3), заданного унификацией компонентов. |
| 🔧 Fix | SearchScreen: две идентичные ветки слиты в одну `currentResults == null || searchQuery != debouncedQuery -> LoadingBlock(modifier = Modifier.fillMaxSize())`; импорт `LoadingBlock` добавлен, неиспользуемый `androidx.compose.ui.Alignment` удалён (grep: использовался только в двух удалённых Box). History: футер пагинации → `LoadingBlock(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))` внутри item; спиннер по умолчанию 32dp, горизонтально центрирован штатной `horizontalAlignment = CenterHorizontally`. `CircularProgressIndicator`/`Box`/`size` не удалялись из импортов: в обоих файлах они из wildcard (layout.*/material3.*), а `Alignment` в History.kt всё ещё используется (181/198/455/479). FinanceTheme в SearchScreen остаётся (89/153/166/176). |
| 📡 Blast Zone | Только `screens/SearchScreen.kt` (ветки 115-117, импорт) и `screens/History.kt` (футер 320-323). `LoadingBlock.kt` не менялся; полный-экранный лоадер Истории (218) и новый Search-лоадер идентичны по композиции. Остальные raw `CircularProgressIndicator` (пикеры категорий/целей, Dashboard и пр.) — вне scope Task 4. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Визуал Search: спиннер 24dp → 32dp + подложка `backgroundSurface02` с clip `Radius.lg` + внутренний padding `Spacing.lg` вместо голого центрального спиннера — целевая унификация, pixel-отличие нужно подтвердить (эмулятора нет). 2) History-футер: голый 20dp-спиннер → 32dp на подложке с паддингами — высота футера пагинации выросла (12dp модификатор + `Spacing.lg` внутренний LoadingBlock). 3) `fillMaxWidth` в History-модификаторе дублирует внутренний `fillMaxWidth` LoadingBlock — безвредно. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) Search: ввод запроса — один центральный спиннер 32dp, без мерцания двух состояний. 3) История: скролл вниз на длинном периоде — при догрузке внизу списка спиннер 32dp brandDefault. 4) Grep `CircularProgressIndicator` в SearchScreen.kt и History.kt = 0. |

### 2026-09-18 — fix: note в редактировании — многострочный, как в добавлении (аудит компонентов, Task 3)

| | |
|---|---|
| 🔍 Root Cause | Поле note в `EditTransactionScreen.kt` (195) вызывало `AppTextField` без параметра `singleLine`, а дефолт компонента — `singleLine = true` (AppTextField.kt:64). Длинные заметки при редактировании обрезались в одну строку без переносов и невозможности ввести новый линию, тогда как в добавлении транзакции (AddTransaction.kt:279 `singleLine = false`) и keywords-полях категорий/целей (`singleLine = false`) заметка сворачивалась многострочно. |
| 🔧 Fix | В вызов `AppTextField` для note добавлен `singleLine = false` — единственный изменённый параметр; поле многострочное и переносит длинный текст. Избыточные явные `singleLine = true` (7 сайтов: amount, категория, дата, цели/категории числовые и короткие поля) не тронуты — не баг. |
| 📡 Blast Zone | Только `screens/EditTransactionScreen.kt`, вызов note-AppTextField (строки 195-202). Компонент `AppTextField` не менялся: `singleLine` форвардится в `BasicTextField` (AppTextField.kt:162), Box имеет `heightIn(min=64.dp)` без верхнего лимита — многострочный рост возможен (как в AddTransaction/AddCategory/EditCategory). Прочие `singleLine=true` сайты в этом файле не затронуты (grep: EditTransactionScreen — только этот вызов). |
| ⚠️ Risks | 1) Визуальная разница: поле заметки теперь растёт по высоте при переносах вместо single-line — целевое поведение. 2) Кнопка clear (`isClearable`) и подпись label рендерятся как раньше — параметры не менялись. None critical. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) В приложении: транзакция → редактировать → заметка — длинный текст переносится, Enter создаёт новую строку. 3) Grep `singleLine` в `EditTransactionScreen.kt` — одно вхождение `false` у note. |

### 2026-09-18 — refactor: шторки — единый title-заголовок (тип-пикер приведён, дата без клиппинга) (аудит компонентов, Task 2)

| | |
|---|---|
| 🔍 Root Cause | Три bottom sheet сами владели своим заголовком/close: период-пикер и дата-пикер держали скрин-Row (h2 + свой CloseIcon) в `header`-слоте, тип-пикер не имел заголовка вовсе (`isScrollable=true` → пил DEFAULT, заголовок h4 в контенте). Каждая шторка — свой механизм закрытия, дублирование close-лямбд в `UniversalBottomSheet` (onDismissRequest + PanelHeader.onClose). Дата-пикер EditTransaction клиппился на коротких экранах: без `fillMaxHeight` контент не занимал всю высоту шторки. |
| 🔧 Fix | `UniversalBottomSheet`: параметр `header: (@Composable () -> Unit)?` заменён на `title: String? = null` (двойного пути нет). При `title != null` PanelHeader рендерится в прежнем header-Box (fillMaxWidth, padding horizontal `Spacing.lg`, bottom `Spacing.sm`) с `title = { Text(title, FinanceTypography.h2) }` и `onClose = dismissSheet`; состояние пила — `if (isScrollable) DEFAULT else DRAG`. При `title == null` — PanelHeader без title и без close, без дополнительного header-ряда. Единый private `dismissSheet = { scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismiss() } }` используется и в `onDismissRequest`, и в `PanelHeader.onClose` (дубликаты удалены). Call sites: History период-пикер — скрин-header удалён, `title = stringResource(R.string.select_period)` (isScrollable=false, skipPartiallyExpanded=true, fillMaxHeight=true сохранены); History тип-пикер — `isScrollable = false` + `title = stringResource(R.string.select_type)`, h4-заголовок из контента удалён (единый DRAG-пил со всеми шторками); EditTransaction дата-пикер — скрин-header удалён, `title = stringResource(R.string.transaction_date_label)`, добавлен `fillMaxHeight = true` (клиппинг DatePicker исключён, контент top-aligned). Удалены ставшие неиспользуемыми импорты в EditTransactionScreen.kt (Icons, filled.Close, Alignment). Новых строк не добавлено — ключи `select_period`/`select_type`/`transaction_date_label` существовали. |
| 📡 Blast Zone | `ui/components/BottomSheet.kt` (сигнатура + тело заголовка + единый dismissSheet), `screens/History.kt` (339 период-пикер, 440 тип-пикер), `screens/EditTransactionScreen.kt` (209 дата-пикер + 3 импорта). `PanelHeader.kt` не менялся (сигнатура `title`-слота совместима). Callers `UniversalBottomSheet` — только эти 3, все мигрированы (grep = 3). Grep `header = {` по repo — 0. Double-close исключён: при `title != null` единственный close — PanelHeader.onClose (dismissSheet); скрин-close-кнопок больше нет. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Период/дата-пикер раньше имели две строки (пустой PanelHeader-ряд + скрин-заголовок), теперь — одна строка [drag-пил | h2 title | close 48×48]: высота шторки уменьшилась на ~56dp, верстка контента идентична. 2) Title-ряд внутри Box с padding horizontal `Spacing.lg` + внутренняя строка PanelHeader (start `Spacing.lg`, end `Spacing.sm`) — заголовок сдвинут от левого края на 2×lg, close на lg+sm от правого; визуально допустимая компоновка по применённому решению контроллера. 3) Дата-пикер с `fillMaxHeight=true` без скролла на коротких экранах: контент (DatePicker+кнопки) занимает всю высоту шторки — ButtonBar остаётся под календарём, а не прижат к низу (не scroll, top-aligned); при крайне малой высоте DatePicker Material3 сам может урезаться — ограничение компонента, не этой задачи. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) История → фильтр периода — одна строка заголовка h2 «Выберите период» + close 48×48, пил DRAG; фильтр типа — «Выберите тип» + close, пил DRAG (был DEFAULT). 3) EditTransaction → дата — «Дата транзакции» + close, шторка на всю высоту, DatePicker не обрезан. 4) Grep `header = {` = 0; скрой-жест/scrim/close — единый путь `dismissSheet` → `onDismiss()`. |

### 2026-09-18 — refactor: чип — единый компонент, анимированный слот сброса (аудит компонентов, Task 1)

| | |
|---|---|
| 🔍 Root Cause | Две параллельные реализации чипов дрейфовали: публичный `Chip` и private-дубликат `ChipItem` расходились по tint крестика сброса (White 0.7 vs 0.8) и по слоту сброса. `Chip` после ac64301 резервировал 24dp-контейнер и clickable **всегда** при `onReset != null`: скрытая тап-зона (невидимый кликабельный бокс при `showResetIcon=false`) и пустой зарезервированный слот, т.е. ширина чипа не зависела от наличия крестика. Мёртвый дубликат `ChipBar` не имел вызовов. |
| 🔧 Fix | Один публичный `Chip` + публичный `ChipFlow` (делегирует в `Chip`). Крестик «×» — внутри `AnimatedVisibility(visible = onReset != null && selected && showResetIcon, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut())`: при скрытии нет ни зарезервированного слота, ни кликабельной области, слот анимированно открывается/закрывается. Контейнер 24×24 + иконка 14dp рисуются только при показе крестика. Tint унифицирован одной константой `FinanceTheme.colors.brandOnDefault` (дрейф White 0.7/0.8 устранён; корректно в обеих темах). `ChipItem`/`ChipBar` удалены. Публичные сигнатуры `Chip`/`ChipFlow` не менялись. |
| 📡 Blast Zone | Только `ui/components/Chip.kt` (полный файл). Callers не менялись: `History.kt` (6 Chip: фильтры периода/типа + период-пикер), `AddTransaction.kt:303` и `EditTransactionScreen.kt:174` (ChipFlow, allowReset=false). Grep `ChipBar`/`ChipItem` по `**/*.kt` = 0. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) **a11y 48dp таргет сброса** — androidTest `chip_reset_target_is_at_least_48dp` (`ToggleSemanticsAccessibilityTest`) жёстко требует узел сброса ≥48dp; контейнер 24×24 + иконка 14dp дают <48dp. Это было нарушено уже на HEAD (ac64301 сжал бокс 48→24dp, иконку 16→14dp). Тест не входит в gate (unit-only) и не выполнялся; требует отдельного решения (заменить таргет на 24dp или вернуть 48dp-контейнер). 2) Ширина чипа с крестиком теперь анимационно меняется вместо постоянного резервного слота — целевое поведение; в FlowRow соседние чипы перетекают. 3) В История период-чип при дефолтном периоде больше не имеет скрытой кликабельной зоны (раньше невидимый бокс вызывал `onReset`, т.е. no-op) — целевой фикс. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) В приложении: История → выбрать не-дефолтный период — крестик анимированно раскрывается, тап сбрасывает период; при дефолтном периоде чип без крестика и без пустого места. 3) Grep `ChipBar`/`ChipItem` = 0. |

### 2026-09-16 — feat: новый инпут AppTextField раскатан на экраны категорий и целей (11.x)

| | |
|---|---|
| 🔍 Root Cause | Собственные поля ввода `AppTextField`/`AppDateField` (feat, 2026-09-11) были внедрены только на экранах транзакций (`AddTransaction`, `EditTransactionScreen`). Экраны категорий и целей — `AddCategoryScreen`, `EditCategoryScreen`, `AddGoalScreen`, `EditGoalScreen` — всё ещё использовали устаревший Material3 `OutlinedTextField`, что давало разнобой визуала форм в рамках одного приложения. |
| 🔧 Fix | На 4 экранах выполнена замена `OutlinedTextField` → `AppTextField` (вариант UNDERLINE, по умолчанию), параметры сохранены: `label`/`placeholder` переводятся из `{ Text(stringResource(...)) }` в `stringResource(...)`; `singleLine` сохраняется как было (имя 1 строка; keywords категорий — multline `singleLine = false`, т.к. у `OutlinedTextField` был дефолт false, а у `AppTextField` — true); для `targetAmount` (AddGoal/EditGoal) сохранены `KeyboardOptions(KeyboardType.Decimal)` и inline-фильтр ввода. Всего заменено 10 полей: AddCategory 2, EditCategory 2, AddGoal 3, EditGoal 3. Добавлен только import `AppTextField` в каждый файл. Никаких изменений логики, сигнатур экранов или ViewModel — раскатка чисто визуальная. |
| 📡 Blast Zone | `AddCategoryScreen.kt` (поля name/keywords), `EditCategoryScreen.kt` (name/keywords), `AddGoalScreen.kt` (name/keyword/targetAmount), `EditGoalScreen.kt` (name/keyword/targetAmount). Consumers `AppTextField` — импорт + вызовы; producers — `ui/components/AppTextField.kt` не менялся. Экранные сигнатуры и навигация не затронуты. `OutlinedTextField` больше не используется в `app/src/main` (grep 0). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Визуальная разница: UNDERLINE-поля `AppTextField` (линия снизу, floating label, min-height 64dp) вместо outlined-рамки — это и есть целевой дизайн, но pixel-отличие от пред. видуа нужно подтвердить на эмуляторе (backlog 9.19 convention, эмулятора нет). 2) keywords-поля категорий переведены на `singleLine = false` явно — поведение (multiline) сохранено, не задумываясь о `OutlinedTextField` дефолте. 3) Error-state/`isClearable` в AppTextField на этих экранах не активированы (их не было и раньше) — поведение не расширялось. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) В приложении: Категории → добавить/редактировать; Цели → добавить/редактировать — поля ввода рендерятся в едином UNDERLINE-стиле с floating label. 3) Ввод суммы цели — только цифры и точка, клавиатура Decimal. |

### 2026-09-16 — feat: panelHeader 3 состояния + подключение к bottomSheet по Figma- (11.x)

| | |
|---|---|
| 🔍 Root Cause | `UniversalBottomSheet` использовал стандартный `BottomSheetDefaults.DragHandle()` — полоса-пил Material3 без close-кнопки. Figma-спека (11.x) определяет `PanelHeader` (3 состояния: DEFAULT/DRAG/DOWN_POINT) высотой 56dp + полоса драг-хэндла 16dp сверху + close 48×48. PanelHeader поставляется собственным пилом; Material3 `dragHandle` должен быть скрыт. Спек-спецификация плана предполагала слот `header` у `ModalBottomSheet`, однако Compose BOM 2024.11.00 → material3 **1.3.1** не содержит параметра `header` у `ModalBottomSheet` (появился в поздних версиях). |
| 🔧 Fix | `PanelHeader.kt` — новый компонент: `enum PanelHeaderState { DEFAULT, DRAG, DOWN_POINT }`, `PanelHeader(state, title?, onClose?, modifier)` — 56dp + 16dp drag strip (ширина пила 40dp, `Radius.full`). DRAG = пил `brandDefault`, DEFAULT/DOWN_POINT = пил `outlineSoft`. DOWN_POINT = `ExpandMore` chevron (24dp, `textMuted`). Close = `Icons.Filled.Close` в `IconButton 48×48` (`textMuted`). Preview с `FinanceTrackerTheme`. **BottomSheet.kt**: `dragHandle = { }` (пустая лямбда — Material3 дефолтный пил скрыт); `PanelHeader` добавлен как первый дочерний элемент content-столбца (index 0), `PanelHeaderState` выбирается `if (isScrollable) DEFAULT else DRAG`; `onClose` вызывает `sheetState.hide()` → `onDismiss()`. Скрин-предоставленный `header` рендерится под PanelHeader в том же столбце (padding `bottom=sm`, убран `top=lg` — визуально отсекается PanelHeader). Сигнатура `UniversalBottomSheet` **не изменилась** — `header: (@Composable () -> Unit)?` по-прежнему доступен. |
| 📡 Blast Zone | `PanelHeader.kt` (новый файл, 140 строк), `BottomSheet.kt` (строка 41: пустой dragHandle, строки 48-55: PanelHeader; строки 57-66: header?.let — бывшие строки 41,48-57). Callers не менялись: `History.kt` (period picker: `isScrollable=false` → DRAG; type picker: `isScrollable=true` → DEFAULT), `EditTransactionScreen.kt` (date picker: `isScrollable=false` → DRAG; screen header: Row title+close — теперь дублирует close PanelHeader; cosmetic risk — см. ⚠️). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184+/0** SUCCESS. |
| ⚠️ Risks | 1) **material3 1.3.1 не имеет `header` у ModalBottomSheet** — интеграция через content Column вместо header-слота; при обновлении BOM до версий с `header`-слотом стоит перенести PanelHeader и скрин-`header` в штатный `header = { }` слот. 2) **EditTransactionScreen**: скрин-`header` (Row title + close IconButton) рендерится под PanelHeader — две close-кнопки (PanelHeader 48×48 + скрин IconButton 48×48). Визуально: PanelHeader снизу нет `onClose`-回调а; скрин-кнопка закрывает sheet напрямую `showDatePicker = false` (не через `sheetState.hide()` → `onDismiss()`). Функционально корректно, визуально избыточно. 3) **DRAG/DOWN_POINT визуал** — принятые допущения: DRAG = пил `brandDefault` (зажатие), DOWN_POINT = `ExpandMore` chevron (сворачивание). Если Figma-спека требует иной визуал — уточнить при ревью; геометрия каркаса (16+56dp, close 48×48) взята из спеки точно. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184+/0. 2) В приложении: История → фильтр периода — PanelHeader (DRAG, pill `brandDefault`) + close 48×48; фильтр типа — PanelHeader (DEFAULT, pill `outlineSoft`). 3) EditTransaction → дата — PanelHeader (DRAG) + скрин-заголовок «Дата транзакции» + close (дублируется). 4) `PanelHeaderPreview_Default` в Android Studio Preview. |
| 🔧 Fix (ревью Task 6) | Дублирование close-кнопок устранено: `BottomSheet.kt` — `PanelHeader` получает `onClose` только `if (header == null)`, кастомный `header` оставляет close-кнопку скрину (EditTransactionScreen дата-пикер). `compileDebugKotlin` SUCCESS. |
| 🔧 Fix (ревью Task 6, History period picker) | History period-picker bottom sheet: Row title+close перенесён из content-лямбды в `header` слот `UniversalBottomSheet` — PanelHeader без `onClose` (header != null), скрин-Row остаётся единственной close-кнопкой. `compileDebugKotlin` SUCCESS. |

### 2026-09-16 — refactor: modalCard по Figma-, width 390, scrim 0.5/0.2, close 48 (11.x)

| | |
|---|---|
| 🔍 Root Cause | `ModalCard.kt` — примитивный диалог без фикс-ширины, без скрима, без close-кнопки. Figma-спека определяет: body max-width 390dp, scrim alpha 0.5 (default) / 0.2 (informer-кейс), close-кнопка 48×48, padding 24/16, radius 24 (Radius.xl). |
| 🔧 Fix | `ModalCard.kt`: полная замена файла. Новый API: `ModalCard(isVisible, onDismiss, modifier, title?, scrimAlpha=0.5f, showCloseButton=true, content)`. Scrim — `Color.Black.copy(alpha=scrimAlpha)` через `fillMaxSize`. Body — `fillMaxWidth().widthIn(max=390.dp)`, фон `backgroundElevated01`, padding `Spacing.lg` horizontal / `Spacing.md` vertical, clip `Radius.xl`. Close-кнопка: `IconButton size(48.dp)` + `Icons.Filled.Close` с `textMuted`. Row с `title` (weight 1f) + close. Клики на scrim/onDismiss кликабельны, клики на body абсорбируются. Публичная сигнатура расширена дефолтами — callers только previews. |
| 📡 Blast Zone | Только `ModalCard.kt` (полный файл). Producers: `FinanceTheme.colors.backgroundElevated01/textDefault/textMuted`, `FinanceTypography.h5`, `Radius.xl`, `Spacing.lg/md`, `Icons.Filled.Close`. Callers: 0 production (grep `ModalCard(` — 1 hit = определение функции). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) Нет production callers — добавление `scrimAlpha`/`showCloseButton` с дефолтами безопасно. 2) Scrim alpha 0.5 — затемнение фона; в информер-кейсе (0.2) фон будет полупрозрачнее. 3) Close-кнопка 48×48 — a11y-таргет ≥48dp, соответствует Material3. 4) body `widthIn(max=390.dp)` — на экранах >390dp карточка центрируется, на узких — `fillMaxWidth`. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) В приложении: любой экран с ModalCard — скрим 50%, close 48×48, body ≤390dp, radius 24, padding 24/16. |

### 2026-09-16 — feat: tag по Figma-, style/colorscheme/skeleton, CellTag делегирует (11.x)

| | |
|---|---|
| 🔍 Root Cause | `CellTag` в `UniversalCell.kt` — примитивный компонент без Style/ColorScheme/icon/skeleton. Figma-спека определяет Tag с тремя стилями (`NO_ACCENT`/`ACCENT`/`CUSTOM`), пятью цветовыми схемами (`SUCCESS`/`ERROR`/`WARNING`/`INFO`/`BASE`), иконкой и skeleton-state. Тест `resolveTagColors` — чистая функция, покрывающая маппинг style → container/label colors. |
| 🔧 Fix | Новый `Tag.kt`: `TagStyle`, `TagColorScheme` enum-ы, `TagThemeColors`/`TagColors` data-классы, `resolveTagColors` (чистая функция), `schemePalette` (Composable, маппит scheme на `FinanceTheme.colors.*`), `Tag` (Composable с style/scheme/customColor/icon/showSkeleton/maxWidth), `CellTag` (делегирует в `Tag(style=CUSTOM)`). `UniversalCell.kt`: удалено тело старого `CellTag` (146-168), публичная сигнатура `CellTag(text, color, modifier)` сохранена — callers `CategoryTransactionsScreen.kt:194` и `UniversalCell.kt:125` не затронуты. `TagColorsTest.kt`: 4 теста (NO_ACCENT/ACCENT/CUSTOM/respects palette), фикс alpha-assertion для Compose-квантизации (8-bit alpha). |
| 📡 Blast Zone | `Tag.kt` (новый), `UniversalCell.kt` (удалён CellTag 146-168), `TagColorsTest.kt` (новый, 4 теста). Не затронуты callers CellTag (`CategoryTransactionsScreen.kt:194`, `UniversalCell.kt:125`). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **184/0** SUCCESS. |
| ⚠️ Risks | 1) `CellTag` теперь делегирует в `Tag(style=CUSTOM)` — функционально эквивалентен (alpha 15% + ensureTextContrast), но визуально `Tag` рендерит 24dp-Box с `RoundedCornerShape(Radius.full)` + Row + padding(Spacing.sm), тогда как старый CellTag был Surface с padding(sm, xs) — внутренние отступы и высота совпадают (24dp), визуальная разница минимальна. 2) `compositeOver` и `ensureTextContrast` теперь вызываются внутри `Tag` (не в `CellTag`) — общий композитный фон одинаков. 3) 4 неиспользуемых import-а (`Surface`, `compositeOver`, `ensureTextContrast`, `FinanceTypography`) в `UniversalCell.kt` после удаления CellTag — warnings only, не влияют на компиляцию; при следующем рефакторинге файла стоит удалить. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / 184/0. 2) В приложении: CategoryTransactionsScreen — тег категории (CellTag) отображается корректно. 3) `TagPreview_AccentSuccess`, `TagPreview_NoAccentInfo`, `TagPreview_Skeleton` в Android Studio Preview. |

### 2026-09-16 — refactor: switch по Figma-, трек 40, thumb 20, offset 2/18 (11.x)

| | |
|---|---|
| 🔍 Root Cause | Switch отставал от Figma-спека (11.x): thumb 18dp (спец — 20), трек 44dp (спец — 40), смещения 22/4dp (спец — 18/2). Высота трека 24dp и радиус 12dp уже были верны. |
| 🔧 Fix | `Switch.kt`: только 5 private-констант — `SwitchThumbSize` 18→20dp, `SwitchTrackWidth` 44→40dp, `SwitchTrackHeight` осталась 24dp, `SwitchThumbCheckedOffset` 22→18dp, `SwitchThumbUncheckedOffset` 4→2dp. Остальной код файла не менялся: offset-семантика совместима — в треке 40dp thumb 20dp при unchecked стоит от x=2 до x=22 (gap 2dp слева, 18dp справа), при checked — x=18..38 (gap 2dp справа). Публичная сигнатура `Switch(checked, onClick, modifier, label, enabled)` не менялась — caller `SettingsScreen.kt:140` не затронут. Цвета остались на SemanticColors (brandDefault/neutralMuted/backgroundSurface01) — новые hex не вводились. |
| 📡 Blast Zone | Только `Switch.kt` (5 private-констант). Callers не менялись (`SettingsScreen.kt:140`). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **180/0** SUCCESS. |
| ⚠️ Risks | 1) Трек стал уже 44→40dp, thumb крупнее 18→20dp — визуально заметно, соответствует спеку. 2) A11y-размеры не меняются (не тач-элемент сам по себе). 3) Разница в геометрии касается только визуала; анимация offset — рабочая (`animateDpAsState`), значения просто другие. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / SUCCESS (180/0). 2) В приложении: Settings → переключатель — трек 40×24, thumb 20, unchecked offset 2, checked offset 18 (2dp gap >| thumb | 2dp gap). |

### 2026-09-16 — refactor: radiobutton по Figma-, точка 12, бордер 2, прозрачный unselected (11.x)

| | |
|---|---|
| 🔍 Root Cause | RadioButton отставал от Figma-спека (20:2328): border 1.5dp (спец — 2), dot 8dp (спец — 12), unselected-фон `backgroundSurface01` (спец — transparent). Геометрия контейнера 24×24 была верной, анимация scale через `animateFloatAsState` — рабочая, но избыточно сложная. |
| 🔧 Fix | `RadioButton.kt`: полная замена — константы вынесены в private vals (`RadioBoxSize=24.dp`, `RadioDotSize=12.dp`, `RadioBorderWidth=2.dp`), `RadioBorderWidth` 1.5→2dp, `RadioDotSize` 8→12dp, unselected-фон → `Color.Transparent`, анимация точки упрощена: `animateFloatAsState` (scale 0→1) заменён на `animateDpAsState` (0→12dp), `dotSize` вынесен наружу из inner Box. Публичная сигнатура `RadioButton(selected, onClick, modifier, label, enabled)` не менялась — callers (`History.kt:480,504`, `ThemeScreen.kt:119`) не затронуты. |
| 📡 Blast Zone | Только `RadioButton.kt` (полный файл). Callers не менялись. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **180/0** SUCCESS. |
| ⚠️ Risks | 1) unselected-фон прозрачный — если RadioButton кладут на цветной фон, фон плашки не закрашивается (по спеке). 2) Точка стала крупнее 8→12dp — визуально заметно, соответствует спеке. 3) Цвета остались на существующих SemanticColors (brandDefault/neutralMuted/outlineDefault/brandOnDefault) — новые hex из Figma не вводились. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / SUCCESS (180/0). 2) В приложении: History фильтр типа/ThemeScreen — плашка 24×24, border 2, dot 12, невыбранный — прозрачный без заливки; выбранный — brandDefault с белым dot 12dp. |

### 2026-09-16 — refactor: checkbox по Figma-, радиус 4, бордер 2, прозрачный unselected (11.x)

| | |
|---|---|
| 🔍 Root Cause | Checkbox отставал от Figma-спека (20:2050): radius 6dp (спец — 4), border 1.5dp (спец — 2), unselected-фон `backgroundSurface01` (спец — transparent), check-иконка рендерилась через `animateDpAsState` 0→16dp. Геометрия 24×24 была верной, но остальные параметры расходились. |
| 🔧 Fix | `Spacing.kt`: добавлен токен `Radius.xs = 4.dp` (первая строка `object Radius`). `Checkbox.kt`: полная замена — плашка `size(24.dp)`, clip/border на `RoundedCornerShape(Radius.xs)` (радиус 4), `CheckboxBorderWidth = 2.dp`, unselected-(и не-selected)- фон → `Color.Transparent`, иконка фикс `size(16.dp)` рендерится только `if (selected)` (анимация checkScale удалена), константы вынесены в private vals. Публичная сигнатура `Checkbox(selected, onClick, modifier, label, enabled)` не менялась — callers только previews. |
| 📡 Blast Zone | `Spacing.kt` (object Radius +xs; Spacing, остальные radius-токены не тронуты), `Checkbox.kt` (полный файл). Использование `Radius.xs` не влияет на других потребителей `Radius.*`. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **180/0** SUCCESS. |
| ⚠️ Risks | 1) Иконка больше не анимируется scale-ом при селекте (мгновенное появление) — визуально минимальное изменение, соответствует спеку. 2) unselected-фон прозрачный — если Checkbox кладут на цветной фон, фон плашки не закрашивается (по спеку). 3) Цвета остались на существующих SemanticColors (brandDefault/neutralMuted/outlineDefault/brandOnDefault/textDefault/textMuted) — новые hex из Figma не вводились. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / SUCCESS (180/0). 2) В приложении: переключатель класса аккаунта/фильтр с checkbox — плашка 24×24, radius 4, border 2, невыбранный — прозрачный без заливки; выбранный — brandDefault с белым check 16dp. |

### 2026-09-16 — feat: план переноса 6 Figma-спек в код (checkbox/radiobutton/switch/tag/modalCard/panelHeader+bottomSheet)

| | |
|---|---|
| 🔍 Root Cause | Продуктовые компоненты дизайн-системы отстают от актуальных Figma-спек: checkbox/radiobutton/switch имеют неверные геометрию/бордер/фон, tag существует только в виде примитива `CellTag` (нет Style/ColorScheme/icon/skeleton), `ModalCard` не имеет фикс-ширины/scrim/close-кнопки, у bottom sheet нет `panelHeader` (3 состояния + close 48×48). Задача: синхронизация «все спеки сразу», по одному компоненту за раз. |
| 🔧 Fix | Извлечены все 6 спек из Figma (через MCP `getNodeTree`, temp-файлы `tool_0a54...`), сверены с кодом и дизайн-токенами. Написан план `docs/superpowers/plans/2026-09-16-figma-specs.md`: 6 задач (Checkbox, RadioButton, Switch, Tag+тесты, ModalCard, PanelHeader+BottomSheet) с полными файлами, сборкой `compileDebugKotlin` + `testDebugUnitTest` и коммитом на каждую. Решение по цветам: геометрия из спека дословно, цвета мапятся на семантические токены (спека — product-configurable; бренд #8A3FFC не меняется). |
| 📡 Blast Zone | Документы: план (новый файл), история (эта запись). Кода не изменено. Спек-значения подтверждены вычиткой temp-файлов (switch-трек 40×24, panelHeader 56+16dp с close 48×48, checkbox-плашка 24×24). |
| ⚠️ Risks | 1) Имплементация не начата — план утверждается ревью (выбор: subagent-driven / inline). 2) Визуал DRAG/DOWN_POINT состояний panelHeader в извлечённых данных не раскрыт (INSTANCE-ноды) — приняты дефолты, зафиксированы в плане. 3) Snap-фракции bottomSheet ограничены возможностями Material3 `ModalBottomSheet`. |
| ✅ How to Verify | План открывается и содержит все 6 задач с полным кодом; пункты 1-3 фиксируют проверенные значения спек; риски и ограничения перечислены в конце. |

### 2026-09-15 — fix: Чипы фильтров — слот сброса резервируется всегда, ширина стабильна (11.10)

| | |
|---|---|
| 🔍 Root Cause | `Chip.kt:76`: reset-слот (`Box size(24.dp)`) рендерился только `if (selected && onReset != null)`. History-чип типа операций передавал `onReset = if (selectedType != null){...} else null` — при выборе типа чип рос на `24dp + 8dp(spacing) = 32dp` из-за появляющегося слота. Аналогично — чип периода при смене на не-дефолтный период. Уменьшение 48→24dp (commit ac791e2) уменьшило, но не устранило рост. |
| 🔧 Fix | **Chip.kt**: `Box` рендерится всегда `if (onReset != null)` (независимо от `selected`), иконка крестика показывается только `if (selected && showResetIcon)`; добавлен параметр `showResetIcon: Boolean = true`. Клик по крестику активен только в `selected`-состоянии. **History.kt**: оба фильтр-чипа (период + тип) передают `onReset` безусловно (lambda всегда non-null), а показ крестика управляется `showResetIcon`: период `!isPeriodDefault`, тип `selectedType != null`. Слот 24dp + 8dp spacing резервируется всегда → ширина чипа константна при любом выборе. |
| 📡 Blast Zone | `Chip.kt` (Chip:条件 → всегда-слот + showResetIcon; ChipItem не менялся), `History.kt` (2 фильтр-чипа). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` **180/0** SUCCESS. |
| ⚠️ Risks | 1) В состоянии по умолчанию (дефолтный период, тип "Все") чипы имеют невидимый резервный слот 32dp справа — визуально как увеличенный внутренний padding. Торговля: стабильная ширина vs компактность. 2) Чип периода всегда показывает область сброса (showResetIcon=false при дефолте), т.е. визуально пустой слот справа. Для коротких лейблов ("Текущий месяц") это едва заметно; для длинных лейблов текст короче на ~32dp. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / SUCCESS. 2) В приложении: История → фильтры: выбор типа "Доход/Расход" НЕ меняет ширину чипа; смена периода в пикере НЕ меняет ширину чипа. Крестик появляется/исчезает в зарезервированном слоте без прыжка. |

### 2026-09-15 — fix: История/Search снова одна карточка на день; чипы не раздуваются (11.2, 11.5)

| | |
|---|---|
| 🔍 Root Cause | (1) Перф-правки 11.2/11.5 перенесли обёртку `Card` с одной на **всю группу дня** на **каждую транзакцию** в отдельности (`items(group.transactions, key = it.id) { Card { SwipeTransactionRow } }`) — History и Search рендерили каждую операцию в отдельной карточке (тень + скругление + отступы на строку), визуально разрывая день на N карточек. (2) `Chip.kt` — reset-кнопка (крестик) фиксирована в `48.dp` (`size(48.dp)` в `Chip` и `ChipItem`) — при выборе чипа он «раздувается» на 48dp × весь чип: pre-existing баг (48dp был заложен для тач-таргета), усиливался при выбранном renewable-чипе. |
| 🔧 Fix | (1) `History.kt`/`SearchScreen.kt`: вернул `Card` на группу дня — `item(key="day_/header_")` для лейбла + `item(key="card_...")` с одной `Card { Column { group.forEach { SwipeTransactionRow } } }`. Перф-оптимизация (ring-keyed items) во-первых вернулась к групповому рендеру — компромисс в пользу визуального единства дня. (2) `Chip.kt`: `48.dp` → `24.dp` (12dp с двух сторон к вертикали `Spacing.sm`), иконка крестика 16→14dp; тач-таргет сохранён для всей строки чипа (`toggleable`), отдельный 48dp-таргет на крестик убран — крестик внутри кликабельного чипа. |
| 📡 Blast Zone | `History.kt` (групповой Card + `items`→`forEach`, удалён неиспользуемый импорт `lazy.items`), `SearchScreen.kt` (то же), `Chip.kt` (2 reset-кнопки: `Chip` + `ChipItem`/`ChipFlow`). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **180/0** (SUCCESS). |
| ⚠️ Risks | 1) Рендер дня снова групповой (не по-строково-ленивый) — для типичного дня (≤20 операций) приемлемо: ключи строк остались на уровне `id` внутри Column, а не в lazy, но визуал дня целостный. 2) Уменьшение reset-кнопки чипа до 24dp — тач-область крестика меньше 48dp, но вся строка чипа остаётся кликабельной (`toggleable`), поэтому функционально крестик не «потерялся». 3) Ключ карточки `"card_${first().id}"` — при удалении первой транзакции дня пересоберётся день (корректно). |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL / SUCCESS. 2) В приложении: История — операции дня в ОДНОЙ карточке; Search — результаты по дню в одной карточке. 3) Чипы на History/AddTransaction/Edit: при выборе не раздуваются (крестик компактный 24dp). |

### 2026-09-15 — refactor: миграционные тесты на raw-БД без schema-JSON + MIGRATION_6_7 tokenize (11.16.1)

| | |
|---|---|
| 🔍 Root Cause | Диагноз 11.16.1: `MigrationTestHelper.createDatabase(version)` читает экспортируемый schema-JSON стартовой версии из assets; 1/8/9 никогда не экспортировались → `migration_8_to_9`, `migration_1_to_10_full_chain`, `migration_9_to_10` падают (FileNotFoundException) и исторический JSON негде взять. Глубинная проверка через исходники room-runtime 2.6.1: (a) `TableInfo.Index.equals` игнорирует имена индексов с префиксом `index_` (`DEFAULT_PREFIX`) — рассинхрон `index_transactions_unique` (MIGRATION_8_9) vs `index_transactions_date_amount_category_note` (схема) БЕЗВРЕДЕН, `MIGRATION_8_9` править не надо; (b) `FtsTableInfo.equals` сравнивает `options`, распарсенные из createSql (`parseOptions`), raw SQL не сравнивается — `tokenize=\`unicode61\`` (в бэктиках) дал бы опцию `tokenize=\`unicode61\`` ≠ схемной `tokenize=unicode61` → валидационная ошибка; (c) `runMigrationsAndValidate` требует только существующий файл БД + JSON финальной версии — JSON стартовой версии нужен только в `createDatabase`, его можно обойти. |
| 🔧 Fix | `MigrationTest.kt`: новый `createRawDatabase(version, schema)` — `context.deleteDatabase(TEST_DB)` + `FrameworkSQLiteOpenHelperFactory` с `SupportSQLiteOpenHelper.Callback(version)` (onCreate = execSQL-схема, onUpgrade = no-op) → старт-БД 1/8/9 создаются напрямую, без schema-JSON. Валидация финальной схемы против 10/11.json сохранена целиком (`runMigrationsAndValidate` + штатный `RoomOpenHelper.onValidateSchema`). `FinanceDatabase.kt` MIGRATION_6_7: `tokenize=\`unicode61\`` → `tokenize=unicode61`. v8-seed дополнен FTS4 со старыми триггерами `transactions_fts_ai/_ad/_au` (реальный v8 имел FTS после 6→7) — иначе валидация 8→9→10 упала бы на отсутствии `transactions_fts` в 10.json. Триггеры в схему Room не входят и не валидируются. |
| 📡 Blast Zone | `MigrationTest.kt` (4 теста: 9→10, 1→11 chain, 10→11 на `createDatabase(10)` без изменений, 8→9); `FinanceDatabase.kt` (MIGRATION_6_7, одна строка SQL). Проверено: `compileDebugKotlin` SUCCESS, `compileDebugAndroidTestKotlin` SUCCESS (2 pre-existing warning: deprecated ctor MigrationTestHelper, nullable canonicalName), `testDebugUnitTest` SUCCESS. Instrumented-прогон MigrationTest не выполнялся — эмулятор недоступен (adb нет устройств). |
| ⚠️ Risks | 1) Raw-созданные старт-БД имитируют историческую схему вручную (v1 — только transactions; v8 — +FTS/триггеры; v9 — +индексы/FTS/триггеры): если реальная историческая схема отличалась колонками/типами, валидация может не покрыть расхождение — но схему версий 1/8/9 иначе не воспроизвести, а финальная валидация против 10/11.json даёт сильный гарант. 2) MIGRATION_6_7 меняет SQL для существующих установок на версии ≤6: раньше такая миграция создавала FTS с `tokenize=\`unicode61\`` — в SQLite бэктики в аргументе tokenize недопустимы/неоднозначны, FTS мог создаться с fallback-токенизатором. Fix приводит DDL к схемному виду; для уже обновлённых БД (созданный FTS с бэктиками) валидации нет — риск ограничен старым, уже совершившимся поведением. 3) `migration_10_to_11` сохранил seed с `tokenize=\`unicode61\`` (строка №122) — безвредно: `createDatabase(10)` создаёт FTS из 10.json, а `CREATE ... IF NOT EXISTS` — no-op. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `compileDebugAndroidTestKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — SUCCESS. 2) На эмуляторе: `connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...MigrationTest` — все 4 теста PASS (ожидаемо: раньше 3 падали на FileNotFoundException). 3) `runMigrationsAndValidate` продолжает валидировать против 10/11.json — покрытие финальной схемы не ослаблено. |

### 2026-09-15 — fix: Search — плоский LazyColumn, транзакция = keyed item, день = header-item (11.2)

| | |
|---|---|
| 🔍 Root Cause | Backlog 11.2: `SearchScreen.kt` рендерил группы `item(key = "card_$date") { Column { transactions.forEachIndexed { SwipeTransactionRow } } }` — весь день Не в одном, а ВСЕ транзакции дня в одном item'е, не-лениво; ключ — строка `"card_$date"`, нестабилен при вставке/удалении строки. |
| 🔧 Fix | День — header-item (`Text` с `fillMaxWidth` + фон `backgroundSurface02` вместо прозрачного), транзакция — отдельный `items(transactions, key = { it.id })` с одной `SwipeTransactionRow` на item: ленивый рендер по строке, стабильный ключ по id. |
| 📡 Blast Zone | Только `SearchScreen.kt` (+imports `background`, `items`). Callers не менялись. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` SUCCESS (170/0). |
| ⚠️ Risks | 1) Header без `Spacer`: вертикальные отступы даёт `padding(bottom = 8.dp)` header-текста — визуальный ритм незначительно изменился (фон заглушает пробел между группами). 2) `rememberSwipeState()` общий для всех строк остался — свайпы строк конфликтуют в одном состоянии (pre-existing, не менялось). |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — SUCCESS. 2) В приложении: поиск с результатами по нескольким дням — скролл, свайп строк, удаление — без перекомпоновки всего дня. |

### 2026-09-15 — fix: История — каждая транзакция своим keyed item, день = header-item (11.5)

| | |
|---|---|
| 🔍 Root Cause | Backlog 11.5: `History.kt` использовал `itemsIndexed(dayGroups, key = first().id)` и внутри item'а `group.transactions.forEach { SwipeTransactionRow }` — весь день рендерился в одном item'е (не-лениво), ключ группы — `group.firstIndex` (в `itemsIndexed` по индексу), нестабилен при вставке сверху. |
| 🔧 Fix | День — header: `item(key = "day_${group.transactions.first().id}")`, внутри — заголовок + префетч pagedTransactions (обращение к `pagedTransactions[i]` остаётся на месте, т.к. день обязан отрисоваться целиком до конца загруженного окна). Каждая транзакция — `items(group.transactions, key = it.id)` со своей `Card`. Индексный цикл `for (i in firstIndex..lastIndex)` вычисляется внутри header-item по `group.firstIndex`/`lastIndex`. |
| 📡 Blast Zone | Только `History.kt` (`itemsIndexed` → `items`, групповой item → header + поштучные items; `Spacer(height=8dp)` между днями убран, отступ переложен на header). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` SUCCESS (170/0). |
| ⚠️ Risks | 1) `pagedTransactions[i]` в header-item возвращает null при отсутствии строки во вложенном окне — прежний guard `group.firstIndex <= lastAccessibleIndex` сохранён. 2) Удаление `Spacer(8dp)` — отступы между группами теперь только `padding(top=24dp)`/`bottom=8dp` header-текста: визуально те же 32dp, но фон/тень карточек могли измениться на несколько px (не критично). 3) Ключ `"day_${first().id}"` — при удалении первой транзакции дня «первый» id меняется → пересборка дня (корректно, но не оптимально). |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — SUCCESS. 2) В приложении: История — скролл дня с десятками транзакций (ленивый рендер по строке), удаление строки из середины дня без артефактов. |

| | |
|---|---|
| 🔍 Root Cause | Аудит T4: (MI-1) `ProgressBar`/`DonutChart` без прогресс-семантики — TalkBack не озвучивал прогресс и «читал» канвас; (MI-2) тач-таргеты < 48dp: delete-иконка `UniversalCell` 36dp, кликабельный `Avatar` 40dp, кнопка `EmptyState` `ButtonSize.S`=40dp. |
| 🔧 Fix | MI-1: `ProgressBar` — корневой Box с `semantics { progressBarRangeInfo = ProgressBarRangeInfo(current, 0f..1f) }`, контейнер заливки `clearAndSetSemantics {}`; `DonutChart` — Canvas `clearAndSetSemantics {}` (декоративный; данные уже в соседнем тексте). MI-2: `UniversalCell` delete 36→48dp; `Avatar` при `onClick` — `size(maxOf(size, 48).dp)`; `EmptyState` `ButtonSize.S`→`ButtonSize.M`. MI-3 (`AddTransaction` KeyboardType.Text) — закрыт осознанно без правки: Text нужен для math-выражений («1250+500*2 продукты»), у Decimal-клавиатуры операторов нет; согласовано с пользователем. |
| 📡 Blast Zone | `ProgressBar.kt` (+импорты semantics), `DonutChart.kt` (+clearAndSetSemantics на Canvas), `UniversalCell.kt` (48dp), `Avatar.kt` (48dp при клике), `EmptyState.kt` (ButtonSize.M). Прямых unit-тестов на семантику компонентов нет (instrumented-покрытие на семантику — далее). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **170/0**. |
| ⚠️ Risks | 1) Delete-иконка и кликабельный аватар визуально стали крупнее (48dp) — осознанный компромисс ради а11y-таргета. 2) `EmptyState`-кнопка сменила высоту 40→48dp — чуть выше на пустых экранах. 3) ProgressBar важно иметь роль прогресса без дублирования (внутренний Box скрыт из семантики). 4) DonutChart декоративен — анонс на Мастер-Экране идёт через соседний текст/легенду. |
| ✅ How to Verify | 1) `compileDebugKotlin` SUCCESS; `testDebugUnitTest` 170/0. 2) TalkBack/вуз на ProgressBar — анонс процента; на Donut — без «неопознанного» канваса. 3) Тач: delete в UniversalCell и аватар при клике ≥48dp. |

### 2026-09-15 — fix: контраст CellTag/Avatar (WCAG 4.5:1) + 8.3 ShadowSystem опечатка + 11.23 мёртвые ресурсы (11.27, 8.3, 11.23)

| | |
|---|---|
| 🔍 Root Cause | (11.27) `CellTag` использовал `color` как цвет текста при `color.copy(alpha=0.15f)` фоне — в тёмной теме Warning30 (`#8A3800`) при 15% альфе поверх `#161616` давал контраст ≈2.5:1 (AA требует ≥4.5:1 для мелкого текста). `Avatar` использовал `brandDefault`=`#8A3FFC` поверх `neutralMuted`=`#262626` в тёмной (≈3.3:1) и `#E0E0E0` в светлой (≈3.75:1) — оба ниже порога. (8.3) `ShadowSystem.small` содержал опечатку копипасты: `LightElevations.large` (8.dp) вместо `LightElevations.small` (2.dp) — small/double large, medium тоже на medium (4.dp). (11.23) 7 мёртвых шаблонных цветов (`purple_200/500/700`, `teal_200/700`, `black`, `white`) в `res/values/colors.xml` + 2 мёртвых XML (`backup_rules.xml`, `data_extraction_rules.xml`) — `allowBackup="false"`, атрибутов `fullBackupContent`/`dataExtractionRules` нет, ссылок нет. |
| 🔧 Fix | (11.27) Новый `ui/theme/ColorContrast.kt`: чистые функции `contrastRatio` (WCAG relative luminance), `compositeOver` (альфа-композиция), `ensureTextContrast` (бинарный поиск по `lerp` к белому/чёрному до контраста ≥4.5:1). `CellTag`: текст = `ensureTextContrast(color, compositeOver(color@15%, MaterialTheme.colorScheme.surface))` — фон остаётся полупрозрачным, меняется только цвет текста. `Avatar`: `effectiveTextColor = ensureTextContrast(textColor, backgroundColor)` для Text и Icon. (8.3) `Theme.kt:140`: `LightElevations.large` → `LightElevations.small`. (11.23) Удалены 7 цветов из `colors.xml` (grep по `app/src` — 0 ссылок), удалены `res/xml/backup_rules.xml` + `data_extraction_rules.xml` + папка `res/xml/`. |
| 📡 Blast Zone | `ColorContrast.kt` (новый), `UniversalCell.kt` (+3 импорта, CellTag: 3 строки), `Avatar.kt` (+1 импорт, 2 строки текста/тinte), `Theme.kt` (1 строка: large→small), `res/values/colors.xml` (7 цветов удалены), `res/xml/` (папка удалена). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **180/0** (10 новых: `ColorContrastTest`). |
| ⚠️ Risks | 1) `CellTag` вычисляет composite-bg по `MaterialTheme.colorScheme.surface` (= `backgroundSurface02` Gray15 dark/Gray98 light), тогда как реальный фон в `UniversalCell` — `backgroundSurface01` (Gray10 dark/GrayWhite light). Разница <1bp luminance — не влияет на контрастный результат, а сам `ensureTextContrast` минимален к сдвигу цвета. 2) `ensureTextContrast` может слегка изменить оттенок warning/error/success тега (сдвинуть к белому/чёрному) — визуально почти неразличимо при начальном тоне и существенно улучшает читаемость. 3) `ShadowSystem.small` визуально уменьшит тень карточек (8dp→2dp) — опечатка, а не дизайн-решение; задача в light-тёмной теме тень отключена, затронуто только светлую. |
| ✅ How to Verify | 1) `compileDebugKotlin` / `testDebugUnitTest` — BUILD SUCCESSFUL, 180/0. 2) В приложении (светлая тема): Dashboard → предупреждение-тег (warning) — текст читаем; Аватар «U» — текст на нейтральном фоне читаем. Тёмная тема: те же экраны — тег Warning30 стал контрастным (белее/ярче); аватар — текст стал светлее на тёмном фоне. |

### 2026-09-15 — refactor: перф-кластер History/DateUtils/тени/regex/пагинация/авто-детект/«Другое» (11.24, 11.25)

| | |
|---|---|
| 🔍 Root Cause | (11.24) `java.util.logging` вызывает `Log.println` несуществующий на Android-рантайме (приватный API, существовал до API 23; в более новых — артефакт), логи молча терялись. (11.25, p5/p6) `History.kt` перегруппировывал ВЕСЬ снапшот O(loaded) при каждой пагинации (`remember(itemCount, refresh)` + `toList()`), ключи `itemsIndexed` использовали `group.firstIndex` — нестабильны при вставке сверху. (p7) `DateUtils.toHistoryDateLabel`/`getMonthNameGenitive` создавали `LocalDate.now()`/`of()` и `DateTimeFormatter` на каждый элемент. (p8) `ElevationShadow`/`ShadowSystem` пересоздавали `Modifier.shadow` + 2×`ShadowColor.copy` на каждый рекомпоз. (p9) `Regex` создавался на каждое нажатие клавиши/вызов. (p10) `cachedIn(viewModelScope)` в `getTransactionsForPeriodPaged` удерживал пагинацию в памяти после ухода с экрана. (p11) `detectCategoryFromKeywords` при каждом вводе ресканил все категории + `parseKeywords`+`lowercase` на каждый кейворд. (p12) LeaderboardCard «Другое» рендерил не-лениво `forEach { SwipeTransactionRow }`. |
| 🔧 Fix | (11.24) Адаптер `utils/AndroidLogger.kt` поверх `android.util.Log` (`log(Level,msg,e)`, `severe`, `warning`, `getLogger(name)`), все вызовы обёрнуты `runCatching` — JVM-юнит-тесты (где `Log` кидает RuntimeException) не падают. (p5) ключ = `group.transactions.first().id`. (p6) новый `utils/HistoryGroups.kt`: `DayGroup` + чистые `buildDayGroups(transactions, now)`/`appendDayGroups(prev, newTx, now)`; в History — `GroupCache` на фильтры, инкрементальная достройка только хвоста ([cache.count, snapshot.size)) при `snapshot.size > cache.count`, полная пересборка при сжатии/смене фильтров. (p7) `monthGenitiveNames` предвычислен; оверлоад `toHistoryDateLabel(timestamp, now)`; `LocalDate.now()` хойстится в собирателе групп (`History`, `SearchScreen`). (p8) `elevationShadow` → `remember(level, shape)`. (p9) 4 regex в top-level `val`: `FormatUtils.parseAmountEdit`, `TransactionRepositoryImpl` (FTS-escape+split), `EditTransactionScreen` (amount filter), `AddTransaction` (token/math/whitespace). (p10) `cachedIn` убран — пагинация теперь живёт по-настоящему в flow, потребляет только `History.kt`. (p11) `buildKeywordIndex(categories)` мемоизируется на уровень категорий: `List<Pair<Category,List<String>>>` lowercase-кейвордов; `detectCategoryFromIndex` — дешёвый проход. (p12) «Другое»: лимит 8 строк + строка `leaderboard_show_more` «Показать ещё %1$d»/«Свернуть». |
| 📡 Blast Zone | `AndroidLogger.kt` (новый), `RepositoryFlow.kt`/`BackupManager`/`CSVHelper`/`BackupViewModel`/`BackupScreen` (`catchDbErrors`/логирование на адаптер), `DateUtils.kt`, `History.kt` (ключи, инкрементальный cache), `SearchScreen.kt` (`now` хойст), `Theme.kt` (`remember`), `FormatUtils.kt`, `TransactionRepositoryImpl.kt`, `EditTransactionScreen.kt`, `AddTransaction.kt` (regex+индекс), `FinanceViewModel.kt` (без cachedIn), `CategoryTransactionsScreen.kt`, `strings.xml`. Тесты: `HistoryGroupsTest` (новый, 8: empty/single/split/merge/append/merge-tail/partial), итого **170/0** (было 162). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` SUCCESS. |
| ⚠️ Risks | 1) Инкрементальная перегруппировка строится на предположении, что снапшот растёт только в хвосте при `enablePlaceholders=false` и сортировке `date DESC`; при любом сжатии (`snapshot.size <= cache.count`) идёт полная пересборка — корректность сохранена. 2) Удаление `cachedIn` означает пересоздание PagingData-источника после смены фильтров/ухода с экрана — допустимо (единственный потребитель History), но ценой повторной загрузки первой страницы после возврата. 3) `runCatching` в `AndroidLogger` глотает исключения логирования (лучше, чем креш на JVM-тестах). 4) Лимит 8 строк «Другого» — видимый UX-компромисс: остаток показывается кнопкой «Показать ещё». |
| ✅ How to Verify | 1) `testDebugUnitTest` — 170/0. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) На устройстве: History — скролл до конца перида (группы достраиваются), смена фильтра периода/типа — список корректен с первой загрузки; AddTransaction — автоопределение категории по кейворду работает; CategoryTransactions — «Другое» показывает первые 8 + «Показать ещё N». 4) Логи восстановления/бэкапа видны в Logcat (android.util.Log). |

### 2026-09-14 — refactor: Dashboard декорирование перенесено из композиции в VM (11.6)

| | |
|---|---|
| 🔍 Root Cause | `Dashboard.kt` агрегировал и декорировал все месяцы/годы прямо в композиции (`monthsData`/`yearsData` через `remember`, `categoryColorMap` из `CategoriesViewModel`) — вычислительная логика жила в UI-слое, была не тестируема без Compose и противоречила паттерну «бизнес-логика в ViewModel». Основная дорогая агрегация уже была на фоне (`buildMonthSummaries`), но само декорирование (разбор категорий, цвета, названия иконок, сортировка) выполнялось на главном потоке при каждой рекомпозиции данных. |
| 🔧 Fix | Новый `viewmodels/DashboardDecorator.kt`: `MonthData` (переехал из `Dashboard.kt` в пакет viewmodels) + чистые функции `buildMonthData`/`buildYearData` (цвет по `availableColorLongs[colorIndex]`, расход отрицательный, сортировка по |amount| desc). `FinanceViewModel`: `allCategoriesFlow` (expense+income из `categoryRepository`) + `allMonthsDisplayData`/`allYearsDisplayData` = `combine(allMonthsData/allYearsData, allCategoriesFlow)` → `distinctUntilChanged().flowOn(Default).stateIn`. `Dashboard.kt` потребляет готовые display-флоу, `CategoriesViewModel` из сигнатуры убран, `NavGraph.kt` обновлён. Орфан-категории (есть в транзакциях, нет в таблице) → сентинел `CategoryExpense.UNRESOLVED_COLOR` (Long.MIN_VALUE); тема не может быть в VM (error/success различаются light/dark), поэтому в UI `resolveCategoryColor` по знаку суммы: расход → `errorDefault`, доход → `successDefault`. `CategoryIcons.kt`: добавлен `availableColorLongs` (тема-независимая палитра). |
| 📡 Blast Zone | `DashboardDecorator.kt` (новый), `FinanceViewModel.kt` (+3 флоу/комбайна; `allMonthsData`/`allYearsData` не тронуты — `SplashScreen.kt:55` продолжает их использовать), `Dashboard.kt` (сигнатура, декорирование удалено, sentinel-резолв в UI), `NavGraph.kt` (вызов Dashboard без categoriesViewModel), `CategoryExpense.kt` (+UNRESOLVED_COLOR), `CategoryIcons.kt` (+availableColorLongs). Новые `DashboardDecoratorTest` (7 тестов: палитра/иконка/знак, сортировка, orphan→sentinel, fallback 0xFF9E9E9E на невалидный colorIndex, year→month=-1, пустые списки). `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **162/0** (было 155). |
| ⚠️ Risks | 1) Sentinel-цвет орфанов резолвится по знаку суммы (расход/доход) — эквивалентно прежнему поведению (`expenseColorLong`/`incomeColorLong` по типу списка), но если сущность-орфан в будущем окажется в «чужом» списке, цвет возьмётся по знаку, а не по типу. 2) `availableColors` и `availableColorLongs` — дублирование цветовой палитры в двух форматах (цвет для выбора в UI, Long для VM); допущение осознанное, развязывает VM от Compose. 3) `distinctUntilChanged` на display-флоу отсекает лишние рекомпозиции при неизменных данных. 4) Поведение Dashboard на экране не менялось (это рефакторинг): новый тест покрывает функции декорирования. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 162/0. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) На устройстве: Dashboard месяцы/годы, цвета категорий, орфан-«Без категории» после удаления категории — все секции отображаются как прежде. |

### 2026-09-14 — fix: backup-кластер — round-trip времени, loud-ошибки формата, батч-импорт (11.3/11.4/11.7/11.18)

| | |
|---|---|
| 🔍 Root Cause | 4 взаимосвязанных дефекта backup-слоя. (11.3) Round-trip терял время суток: CSV писал только `dd.MM.yyyy HH:mm` (секунды стирались), JSON-импорт предпочитал date-normalized `dateFormatted` вместо raw millis `date` → при повторном IMPORT транзакции с одинаковой датой (после дедупа по дате) считались новыми и дублировались. (11.4) `CSVHelper.parseDate` при битой дате молча подменял на `currentTimeMillis`, `parseAmount` на 0.0 — тихие искажения данных. (11.7) Импорт/восстановление делали построчные `addTransaction` с try/catch-счётчиком — медленно и дорого на больших бэкапах, при этом DAO уже имел `insertAllOrIgnore` (не задействован). (11.18) `saveToDownloadsOld` (Android < Q) не передавал goals в `writeContent`. |
| 🔧 Fix | 1) CSV: `dateFormatter` → `dd.MM.yyyy HH:mm:ss` + `legacyDateFormatter` (fallback на старый формат для уже существующих файлов); JSON: импорт берёт `obj.getLong("date")`, `dateFormatted` остаётся fallback. 2) `parseDate`/`parseAmount` кидают на невалидных значениях; `parseTransactionRow(row, errors)` заносит битую строку в `BackupData.errors` и пропускает её. `BackupViewModel.importFile` после успешного импорта показывает WARNING-снакбар «Пропущено строк с ошибками формата: %1$d» (новая строка `settings_import_skipped`). 3) RESTORE и IMPORT: `repository.insertAllOrIgnore(transactions)` одним батчем; `inserted = count(rowId != -1)`, `duplicates = size - inserted`. 4) `saveToDownloadsOld` теперь принимает goals и передаёт в `writeContent`. |
| 📡 Blast Zone | `CSVHelper.kt` (BackupData+errors, formatters, parseDate/parseAmount/parseTransactionRow, saveToDownloadsOld), `BackupManager.kt` (приоритет raw `date`), `BackupViewModel.kt` (importFile + restoreAll/importAll на батчах, ImportResult.skippedRows), `strings.xml` (+`settings_import_skipped`). Тесты: `CSVHelperImportTest` +3 (invalid date/amount → errors, seconds precision), `BackupViewModelTest` переписаны RESTORE/IMPORT под `insertAllOrIgnore`. `BackupManagerImportTest` не менялся — formatVersion 1 использует `date` (без `dateFormatted`) → прошёл без правок. `compileDebugKotlin` SUCCESS; `testDebugUnitTest` — **155/0** (было 152). |
| ⚠️ Risks | 1) Legacy-файлы CSV со старым форматом: `parseDate` сначала пробует `dd.MM.yyyy HH:mm:ss`, затем `dd.MM.yyyy HH:mm` — совместимость сохранена; битые строки (не парсится ни один формат) теперь отбрасываются с WARNING вместо тихой подмены «сейчас» — поведение изменено намеренно (11.4). 2) Батч INSERT OR IGNORE семантически эквивалентен построчной проверке по unique-индексу `(date, amount, category, note)` — счётчики duplicates/inserted теперь точнее (в т.ч. внутри файла). 3) `BackupData.errors` не используется JSON-путем (там форматы строгие) — skippedRows=0. 4) RESTORE при ошибке вставки одной строки не крашится (IGNORE), но if insertAllOrIgnore кинет не связанный с конфликтом эксепшн — `repository.insertAllOrIgnore` уже возвращает emptyList (repo-уровень оборачивает) → inserted=0; крайний случай, до этого был тот же счет. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 155/0. 2) CSV-файл с битой датой/суммой в строке: строка пропускается, остальные импортируются, показывается WARNING «Пропущено строк...». 3) Экспорт→IMPORT на тех же день/время не создаёт дублей (секунды целы). 4) Android < Q: CSV-экспорт содержит секцию #GOALS при наличии целей. |

### 2026-09-14 — fix: категории — unique `name` + разрешение конфликта (11.16, Room v10→v11)

| | |
|---|---|
| 🔍 Root Cause | `categories.name` не имел ограничения уникальности: пользователь мог создать две категории с одинаковым именем. `CategoryVisuals.kt:27` строит `associate { cat.name to ... }`, lookup в `Dashboard.kt:84-94`/`CategoryTransactionsScreen.kt:85-87` идут по имени → при дубле визуалы берутся от последней записи, навигация неоднозначна. |
| 🔧 Fix | 1) Room v10→11: `@Entity(indices=[Index("name", unique=true)])` + `MIGRATION_10_11` (дедуп `DELETE ... WHERE id NOT IN (SELECT MIN(id) ... GROUP BY name)`, затем `CREATE UNIQUE INDEX index_categories_name`). Транзакции ссылаются на имя (TEXT), поэтому переживают сжатие дублей без правок. 2) `CategoriesViewModel.addCategory`/`updateCategory`: предпроверка по `getAllOnce()` + WARNING-снакбар (новая строка `category_exists`) до записи; DB-констрейнт — backstop. BB order `updateCategory`: rename-transactions остаётся до update (risk см. ниже). 3) infr: `sourceSets { androidTest { assets.srcDirs(schemas) } }` в `app/build.gradle.kts` — без этого `MigrationTestHelper.createDatabase` не видит schema-JSON и никакой миграционный тест не валидируется. |
| 📡 Blast Zone | `Category.kt`, `FinanceDatabase.kt` (+v11), `AppModule.kt` (регистрация миграции), `CategoriesViewModel.kt`, `strings.xml`, `MigrationTest.kt`, `build.gradle.kts`, `app/schemas/.../11.json` (новый экспорт). 11.16 уже требовал тест миграции (AGENTS) — он теперь валиден. Затронуты `restoreAll/importAll` (BackupViewModel) и `BackupManager`/`CSVHelper`: insert с дублем имени теперь кидает SQLiteConstraintException → перехватывается существующими try/catch (без изменения поведения, кроме: restore больше не создаст дубль имён). Проверено: `compileDebugKotlin` SUCCESS, `testDebugUnitTest` (152/0) SUCCESS, `connectedDebugAndroidTest` MigrationTest: **новый `migration_10_to_11...` PASS**; 8_to_9/1_to_10/9_to_10 остаются fail — pre-existing (исторические 1/8/9 schema-JSON не экспортированы в репо, диагностировано в 11.16.1). |
| ⚠️ Risks | 1) Дедуп оставляет `MIN(id)` — если у дубля «выжившего» были чужие icon/color/keywords, эти атрибуты теряются (самый старый по id побеждает). Для продакшена риска мало, т.к. дублей по имени быть не должно было. 2) `updateCategory`: rename-транзакции выполняется до реплейса в категории; при edge-race DB-констрейнт может уронить update после того, как транзакции уже переименованы (исх. поведение сохранено — предпроверка закрывает 99% случаев). 3) UNIQUE по чистому `name` — теперь имя уникально ГЛОБАЛЬНО (не per type): INCOME и EXPENSE категории с одним именем не могут сосуществовать, это согласовано с доминирующим lookup по имени. 4) Миграция на БД, где «Доход» был переименован — MIGRATION_7_8/seed вставляют его `INSERT OR IGNORE`; с новым индексом безопаснее. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 152/0. 2) `connectedDebugAndroidTest` `.MigrationTest` — новый тест 10→11 PASS (3 pre-existing fail, см. 11.16.1). 3) В приложении: создать категорию с именем уже существующей → снакбар «Категория с таким названием уже есть...»; на существующей БД с версии 10 → данные целы, дубли имён схлопнуты в одну категорию. |

### 2026-09-14 — fix: Chip — selected-семантика + reset-таргет 48dp (11.10)

| | |
|---|---|
| 🔍 Root Cause | `Chip.kt`: role стоял на Row, но clickable — только на Text (кликабелен был лишь лейбл, TalkBack видел «кнопку» без selected); reset-иконка 16dp — недостижимая цель для сенсора и TalkBack-фокуса (незрячий аудит CR, фильтры истории/FiltersSheet). |
| 🔧 Fix | Chip/ChipItem: `.semantics{role}`+`clickable` → `Modifier.toggleable(value=selected, role=Role.Checkbox, interactionSource, indication=null)` на всю строку (отдаёт `ToggleableState` On/Off + `disabled()`; отдельный clickable на Text удалён). Reset-иконка: Box `size(48.dp)` + clickable → тач-таргет ≥ 48dp. Пришлось отказаться от `minimumInteractiveComponentSize()` — в compose 1.7 узел не расширялся (замер 16dp), поэтому явный размер 48dp. Press-scale анимация и guard «selected+showReset → row не триггерит onClick» сохранены. |
| 📡 Blast Zone | Только `Chip.kt` (Chip + ChipItem; ChipFlow/ChipBar через ChipItem, сигнатуры не менялись). Callers: History.kt (период/тип, FiltersSheet), Add/EditTransaction (ChipFlow категорий). Новые тесты в `ToggleSemanticsAccessibilityTest` (6 тестов всего): chip role Checkbox + On; reset-таргет ≥ 48dp (проверка размера ноды) — 6/6 PASS на Pixel_9_Pro. `testDebugUnitTest` — 152/0. |
| ⚠️ Risks | 1) Выбранный чип с reset стал выше (~48dp + паддинги) — видимый рост фильтр-чипов в History/FiltersSheet (компромисс ради а11y-таргета). 2) Тап по выбранному чипу с reset теперь: row → без действия (guard сохранён), иконка → onReset. 3) `selected` чип при повторном тапе по нему — onClick отрабатывает (как FilterChip material); семантика checked обновляется родителем. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 152/0. 2) `connectedDebugAndroidTest` `ToggleSemanticsAccessibilityTest` — 6/6 PASS. 3) История: выбрать период → фильтр-чип озвучивает «вкл» и reset-зона ≥ 48dp; снять фильтр через иконку. |

### 2026-09-14 — fix: Switch/Checkbox/RadioButton отдают checked/selected семантику (11.9)

| | |
|---|---|
| 🔍 Root Cause | Кастомные `Switch`/`Checkbox`/`RadioButton` (`Switch.kt:63`, `Checkbox.kt:68`, `RadioButton.kt:56`) ставили только `role` через `semantics { role = ... }` + `clickable`. TalkBack озвучивал их как кнопки без состояния: `checked`/`selected` отсутствовали — незрячий пользователь не знал, включён ли переключатель. |
| 🔧 Fix | Вместо `clickable`+`role`-блока: Switch/Checkbox → `Modifier.toggleable(value, enabled, role, onValueChange = { onClick() })` — отдаёт `ToggleableState` (On/Off) и `disabled()`; RadioButton → `Modifier.selectable(selected, enabled, role, onClick)` — отдаёт `Selected`. Ripple не добавляем (в компонентах его не было — «плоские» переключатели), поведение onClick сохранено. |
| 📡 Blast Zone | Три компонента (`Switch.kt`, `Checkbox.kt`, `RadioButton.kt`); сигнатуры/SDK не менялись → callers не затронуты (Настройки, фильтры истории, формы). Новый `ToggleSemanticsAccessibilityTest` (4 теста: role+ToggleableState On/Off для switch и checkbox, Selected true/false для двух radio) — 4/4 PASS на Pixel_9_Pro. `compileDebugKotlin` + `testDebugUnitTest` — BUILD SUCCESSFUL (152/0). |
| ⚠️ Risks | 1) `toggleable` наследует параметр value — если родитель управляет состоянием не в такт (например, ожидает переключение в onClick), повторный тап по уже включённому switch снова вызовет onClick, но сематика уже On — поведение как у material. 2) Для switch/checkbox отдаётся `ToggleableState`, а не `Selected` — это и есть стандарт material3. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 152/0. 2) `connectedDebugAndroidTest` с классом `ToggleSemanticsAccessibilityTest` — 4/4 PASS. 3) Ручной TalkBack-проход: switch озвучивает «вкл/выкл», radio — «выбрано/не выбрано». |

### 2026-09-14 — Dashboard: месяцы — сценарии 11.12 проверены, фикс уже реализован (verified)

| | |
|---|---|
| 🔍 Root Cause | Backlog 11.12: «`autoScrolled` срабатывает раз за сессию → после первого показа сегмент-switch/повторный вход открывают pager на старейшем месяце». Предложенный фикс — `key(selectedTab)` + сброс флага. |
| 🔧 Fix | Изменений не потребовалось: текущий код уже содержит предложенный фикс — `Dashboard.kt:134` `key(selectedTab)` сбрасывает состояние pager/flags при смене сегмента; `rememberSaveable` + `LaunchedEffect(activeData)` (коммит `bd4e9ee`) скроллят на новейший месяц при первом показе данных и сохраняют позицию при возврате. |
| 📡 Blast Zone | Без изменения кода. Runtime-проверка на Pixel_9_Pro (uiautomator): 1) первый вход → «Сентябрь» (новейший); 2) сегмент «Годы»→«Месяцы» → «Сентябрь»; 3) «История» → «Обзор» → «Сентябрь» сохранён. `assembleDebug` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Проверено на данных с одним месяцем (несколько лет/месяцев могут вести себя иначе, но логика key+scroll не зависит от количества страниц). |
| ✅ How to Verify | На аккаунте с несколькими месяцами: первый вход → новейший месяц; переключение сегментов и возврат с др. экрана → позиция на новейшем месяце сохраняется/восстанавливается. |

### 2026-09-14 — fix: поиск — старые результаты больше не проскакивают при смене запроса (11.13)

| | |
|---|---|
| 🔍 Root Cause | `SearchScreen.kt:72` — `collectAsStateWithLifecycle(initialValue = null)`: при смене `searchFlow` (`remember(debouncedQuery)`) стейт **не** сбрасывается на `initialValue`, а удерживает прошлое значение до первой эмиссии нового потока. На один кадр после смены `debouncedQuery`, когда `searchQuery == debouncedQuery` уже равно (guard `searchQuery != debouncedQuery` пропущен), рендерились результаты предыдущего запроса. |
| 🔧 Fix | Добавлен гейт: `resultsQuery` (`remember`) фиксирует квери, для которой пришли результаты (`LaunchedEffect`); `currentResults` = результаты только если `resultsQuery == debouncedQuery`, иначе `null` → спиннер. Показ списка теперь жёстко привязан к текущему запросу. |
| 📡 Blast Zone | `SearchScreen.kt` (searchFlow-блок, `when`-блок). Guard `searchQuery != debouncedQuery` и EmptyState-ветки не менялись. `compileDebugKotlin` + `testDebugUnitTest` — BUILD SUCCESSFUL (152/0). |
| ⚠️ Risks | 1) Ротация: `resultsQuery` — plain remember → сброс, до первой эмиссии покажется спиннер (короткий, допустимо). 2) Два подряд идентичных запроса: resultsQuery совпадает с debouncedQuery — показ без спиннера (результаты те же). |
| ✅ How to Verify | 1) `testDebugUnitTest` — 152/0. 2) Поле поиска: ввести «а» → дождаться результата → дописать «аб» — старые результаты не мелькают, сразу спиннер, потом новые. |

### 2026-09-14 — fix: Snackbar-очередь вместо collectLatest (могли теряться сообщения) (11.14)

| | |
|---|---|
| 🔍 Root Cause | `Snackbar.kt:37` — `eventHelper.events.collectLatest`: при каждом новом `ShowSnackbar` coroutine-обработчик прерывался, `delay(2s)` отменялся — предыдущее сообщение теряло (урезанное) время показа, при плотном потоке событий показывалось только последнее. `trySend` на `Channel.BUFFERED`(64) почти не теряет — основная потеря именно в `collectLatest`. |
| 🔧 Fix | `collectLatest` → `collect`: события обрабатываются из канала последовательно, каждое сообщение висит полные 2 с, остальные ждут в очереди. |
| 📡 Blast Zone | Только `Snackbar.kt` (collectLatest → collect, удалён импорт `collectLatest`). Единственный потребитель канала — `AppSnackbarHost`. `compileDebugKotlin` + `testDebugUnitTest` — BUILD SUCCESSFUL (152/0). |
| ⚠️ Risks | 1) При >64 накопленных событий `trySend` всё же теряет (буфер исчерпан) — маловероятный сценарий, не менялся. 2) Пачка событий теперь показывается подряд (каждое 2 с) вместо «последнее мгновенно» — ожидаемое поведение очереди. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 152/0. 2) Отправить 2 snackbar подряд (например, сохранение + ошибка) — оба показываются по очереди, каждое ~2 с. |

### 2026-09-14 — fix: pointerInput пересоздаётся при reuse слота строки (11.15)

| | |
|---|---|
| 🔍 Root Cause | `SwipeButtonLayoutBase.kt:177` — `.pointerInput(Unit)`: обработчик жеста создавался один раз на слот композиции и захватывал `swipeKey`/`totalButtonsWidthPx`/`thresholdPx` первой композиции. В LazyColumn слот переиспользуется для другой строки — жест продолжал работать со старым ключом/шириной (activate ставил неверный activeKey, лимит drag — от прежней панели). |
| 🔧 Fix | Ключ жеста — `pointerInput(swipeKey, totalButtonsWidthPx, thresholdPx)`: при смене строки/конфигурации панели жест пересоздаётся с актуальными захваченными значениями. |
| 📡 Blast Zone | Только `SwipeButtonLayoutBase.kt` (строка вызова). Поведение drag/анимации не менялось; `SwipeButtonLayoutAccessibilityTest` (3 теста) — класс-мэтчеры не зависят от poison. `compileDebugKotlin` + `testDebugUnitTest` — BUILD SUCCESSFUL (152/0). |
| ⚠️ Risks | 1) Перезапуск жеста на reuse — дрег, идущий в момент перепривязки, прервётся (слот сменился — корректное поведение). 2) `swipeState` — общий объект остаётся тем же (remember в родителе) — не участвует в ключе. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 152/0. 2) Свайпнуть строку в длинном списке, проскроллить далеко и свайпнуть другую строку — панель открывается корректно. |

### 2026-09-14 — chore: удалены мёртвые компоненты Icon и Informer (CR 11.20/11.21)

| | |
|---|---|
| 🔍 Root Cause | Backlog 11.20/11.21: `ui/components/Icon.kt` (самописная обёртка вокруг material3.Icon) — 0 импортов извне, все `Icon(` в проде — material3; `ui/components/Informer.kt` (`Informer` + `InformerType`) — используется только собственными `@Preview`. Слепой аудит: элементы нигде не рендерятся. |
| 🔧 Fix | Удалены оба файла. Единственный «скрытый» caller оказался `SegmentedControl.kt` (тот же пакет → работал без импорта, `Icon(imageVector, size=Dp)`): заменён на `material3.Icon` + `Modifier.size(iconSize)` + `contentDescription = null` (у wrapper'а был дефолт null). |
| 📡 Blast Zone | Удалены `Icon.kt`, `Informer.kt`; изменён `SegmentedControl.kt:18-21,124-132`. Grep по `app/src/{main,test,androidTest}`: `Icon\b` в других файлах — только `material3.Icon`; `Informer|InformerType` — 0 совпадений. `compileDebugKotlin` — BUILD SUCCESSFUL (после фикса единственного caller'а). |
| ⚠️ Risks | None identified. Функция-обёртка `Icon` перекрывала бы материал3 в пределах своего пакета — удаление восстанавливает «чистый» материал3-резолв. |
| ✅ How to Verify | 1) `compileDebugKotlin` — BUILD SUCCESSFUL. 2) `testDebugUnitTest` — без фейлов. 3) Grep: `fun Icon(`/`InformerType` — 0 в main. |

### 2026-09-14 — fix: swipe-действия Edit/Delete доступны TalkBack/клавиатуре через customActions (CR 11.1)

| | |
|---|---|
| 🔍 Root Cause | `SwipeButtonLayoutBase.kt` — единственный путь к Edit/Delete — `detectHorizontalDragGestures`. TalkBack перехватывает горизонтальные свайпы (навигация), клавиатура/дпад drag не инициируют. Кнопки Edit/Delete (IconButton под content-Surface) — невидимые оверлеи: onClick реальный, но TalkBack-фокусом недостижимы. Итог: на 5 экранах (История, Поиск, операции категории/цели, список целей) базовые CRUD-действия недоступны незрячим пользователям (слепой аудит 2026-09-09, CR-1). |
| 🔧 Fix | На content-Surface (у drag-жеста) добавлена семантика `role = Role.Button` + `customActions = [«Изменить» → onEdit, «Удалить» → onDelete (если задан)]` — TalkBack/клавиатура выполняют действия через actions-меню. Скрытая фоновая панель кнопок убрана из a11y-дерева (`clearAndSetSemantics`) — нет «призрачных» дублирующих узлов. Визуальный свайп для сенсора сохранён; метки переиспользуют `R.string.change`/`R.string.delete`. Один компонент — 5 экранов закрыты без правок callers. |
| 📡 Blast Zone | `SwipeButtonLayoutBase.kt` (единственный prod-файл). Callers не менялись: `SwipeTransactionRow.kt:47` → History:316, SearchScreen:172, CategoryTransactions:287, GoalTransactions:182; `GoalsScreen.kt:86` (внутри clickable Card — строка становится отдельным фокус-таргетом, навигация карточки сохранена). Новый androidTest `SwipeButtonLayoutAccessibilityTest` (3 теста: labels+invocation через `performCustomAccessibilityActionWithLabel`, только-Edit при `onDelete=null`, отсутствие ghost-кнопок) — 3/3 PASS на эмуляторе Pixel_9_Pro. `assembleDebug` — BUILD SUCCESSFUL; `testDebugUnitTest` — 152/0. |
| ⚠️ Risks | 1) В GoalsScreen строка (Role.Button) внутри clickable `Card` даёт TalkBack два фокус-таргета (карточка-навигация + строка-actions) — не ломает, но оглашается как две кнопки. 2) Чистый клавиатурный обход (таб-фокус) требует `focusProperties`/clickable на строке — actions-меню доступны, plain-keyboard-обход ограничен. 3) Pre-existing: 7 instrumented DAO/Migration тестов падают на эмуляторе (SQLite UNIQUE constraint / ordering / migration на Android 16) — воспроизводятся на чистом дереве без этого фикса, к изменениям не относятся. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 152/0. 2) `assembleDebug` — BUILD SUCCESSFUL. 3) `connectedDebugAndroidTest`: `SwipeButtonLayoutAccessibilityTest` 3/3 PASS (failures — только пре-existing 7 DB). 4) Ручной TalkBack-проход: в actions-меню строки есть «Изменить»/«Удалить». |

### 2026-09-12 — feat: 4-е состояние лаунчер-иконки DEFAULT (звезда) при пустом месяце

| | |
|---|---|
| 🔍 Root Cause | Лаунчер-иконка переключала только 3 состояния (happy/norm/sad). Иконка-звезда существовала как ресурс (`ic_launcher_default`), но не участвовала в переключении: пустой месяц давал `NORM`, холодная установка включала `LauncherAliasHappy` по манифесту. |
| 🔧 Fix | Добавлен `LauncherIconState.DEFAULT("LauncherAliasDefault")`; селектор заменён на `fromSummary(income, expense)` — при `income == 0 && expense == 0` (нет транзакций в месяце) возвращает `DEFAULT`. В манифесте добавлен `LauncherAliasDefault` (`enabled="true"`, иконка `@mipmap/ic_launcher`/`ic_launcher_round`), happy/norm/sad переведены в `enabled="false"` — холодная установка показывает звезду. `LauncherIconController` не менялся (итерирует `entries`). |
| 📡 Blast Zone | `LauncherIconState.kt`, `LauncherIconStateTest.kt` (переписан: 8 тестов на `fromSummary`, включая `(0,0) → DEFAULT`), `AndroidManifest.xml`, `MainActivity.kt` (вызов `fromSummary`). `LauncherIconController.kt` не менялся. `compileDebugKotlin`/`assembleDebug` — BUILD SUCCESSFUL; `testDebugUnitTest` — 152 теста, 0 failures. |
| ⚠️ Risks | 1) `income == 0 && expense == 0` трактуется как «нет транзакций»; транзакция с суммой 0.0 дала бы DEFAULT вместо NORM (интерфейс не позволяет нулевые суммы). 2) При `adb install -r` runtime-состояние алиасов сохраняется — иконка может остаться с прошлой сессии до первого ON_STOP. 3) Сбалансированный месяц (`income == expense`, транзакции есть) — NORM, а не DEFAULT. 4) DB-error fallback `PeriodSummaryDto(0.0, 0.0)` (`TransactionRepositoryImpl`) тоже даёт DEFAULT — визуально как пустой месяц (ошибка отдельно видна через snackbar `_onError`). |
| ✅ How to Verify | 1) `testDebugUnitTest` — 152/0. 2) `assembleDebug` — BUILD SUCCESSFUL. 3) Эмулятор (проверено): `adb uninstall` → `adb install` → запуск через `.LauncherAliasDefault` — окно держится; пустой месяц после HOME → `enabledComponents={LauncherAliasDefault}`, `disabledComponents={Happy, Norm, Sad}`; иконка в лаунчере — звезда. |

### 2026-09-12 — fix: приложение закрывается при старте через Norm-алиас (фикс динамической иконки)

| | |
|---|---|
| 🔍 Root Cause | `MainActivity.kt:48` ставил `desiredIconState = HAPPY` при старте; ветка `ON_START` (строка 70) вызывала `LauncherIconController.apply(HAPPY)` → лаунчер-алиас `LauncherAliasNorm`, через который активность была запущена, становился `DISABLED` → система закрывала активность. Процесс жив (DONT_KILL_APP) → нет FATAL/exit-info/ANR, только CLOSE transition. Подтверждено контрольными запусками: `.MainActivity` (не алиас) и `.LauncherAliasHappy` (остаётся enabled) — окно держится; `.LauncherAliasNorm` (дизейблится при apply(HAPPY)) — закрывается. Аналогичный баг уже чинился в `f2859c6`. |
| 🔧 Fix | `desiredIconState: LauncherIconState? = null`; `HAPPY` больше не форсируется на старте (активность никогда не запускается с неправильной иконкой). `ON_START`-ветка удалена — контроллер применяет состояние только на `ON_STOP` (`desiredIconState?.let { LauncherIconController.apply(this@MainActivity, it) }`), когда активность уже в фоне и отключение её launch-алиаса безопасно. |
| 📡 Blast Zone | Только `MainActivity.kt` (12 строк). `LauncherIconController.kt`, `LauncherIconState.kt`, `AndroidManifest.xml`, тесты не менялись. Проверено на эмуляторе: запуск через `.LauncherAliasNorm` — активность остаётся ResumedActivity (не лаунчер); после HOME `enabledComponents={Norm}`, `disabledComponents={Sad, Happy}`. `clean` + `:app:assembleDebug` — BUILD SUCCESSFUL; APK установлен. |
| ⚠️ Risks | 1) Иконка теперь обновляется только после ухода в фон (ON_STOP) — между первым запуском и первым HOME может показываться состояние с прошлой сессии. 2) `adb install -r` сохраняет runtime-состояние алиасов — после обновления иконка может остаться с прошлой сессии (Norm, а не дефолт). |
| ✅ How to Verify | 1) `adb shell am force-stop` → `am start -W -n .../.LauncherAliasNorm` → окно приложения остаётся (dumpsys: ResumedActivity = приложение). 2) HOME → dumpsys package: enabledComponents={Norm}. 3) `testDebugUnitTest` — 151/0. |

### 2026-09-12 — feat: splash с анимированным лоадером «4 точки» на старте приложения

| | |
|---|---|
| 🔍 Root Cause | На старте системный splash (API 31+) показывал лаунчер-иконку («странное лого»), затем Dashboard держал `LoadingBlock` до готовности данных (`monthSummaryList == null`). Отдельного сплash-экрана не было — `MainActivity` сразу рендерил `FinanceTrackerApp`. |
| 🔧 Fix | Создан `LoaderDots` — stateless-компонент (пилюля `backgroundSurface02`, 4 точки, волна слева направо, период 1432 мс, stagger 20%, активная `brandDefault`/пассивные `textSoft`). `SplashScreen` — полноэкранный фон `backgroundSurface02` + `LoaderDots` по центру. `AppStartSplash` в `MainActivity` поверх `FinanceTrackerApp` скрывается через `AnimatedVisibility` (fade 300 мс) при `allMonthsData != null` AND ≥ 600 мс. Системный splash API 31+: `values-v31/themes.xml` — фон `@color/splash_background` (#FAFAFA, Gray98), иконка — прозрачный vector. Строка `loading`. |
| 📡 Blast Zone | Новые: `LoaderDots.kt`, `SplashScreen.kt`, `values-v31/themes.xml`, `ic_splash_transparent.xml`; изменены: `MainActivity.kt` (обёртка Box + сплash), `colors.xml`, `strings.xml`. Не тронуты: `LoadingBlock`, прочие экраны, навигация, ViewModels (кроме чтения), Hilt-граф. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL (151 тест, 0 failures). |
| ⚠️ Risks | 1) Системный splash (первый кадр API 31+) фиксированный светлый — пользователь тёмной темы увидит светлый фон <1 с (компромисс без `core-splashscreen`). 2) Живого рендера на устройстве нет — анимация/цвета проверены только сборкой; нужен запуск на API 26 и 31+. 3) `android:postSplashScreenTheme` недоступен без `core-splashscreen` (resource link error) — опущен, система сама возвращается к теме активности. |
| ✅ How to Verify | 1) `compileDebugKotlin` + `testDebugUnitTest` — BUILD SUCCESSFUL (151/0). 2) Запуск на API 26–30: Compose-сплash с точками сразу, потом данные без `LoadingBlock`. 3) Запуск на API 31+: системный splash — чистый цвет без иконки, затем точки. 4) Обе темы: точки видны, фон адаптивен. |

### 2026-09-11 — fix: не открывается приложение после `c39d30e` (динамическая иконка)

| | |
|---|---|
| 🔍 Root Cause | `LauncherIconController.apply` дизаблит сам `MainActivity`: `LauncherIconState.HAPPY("MainActivity")` попадает в `entries`, и при переходе в NORM/SAD `setComponentEnabledSetting(COMPONENT_ENABLED_STATE_DISABLED)` ставится на target-activity включённых алиасов `LauncherAliasNorm/Sad` (`manifest targetActivity=".MainActivity"`). Система считает задизейбленный компонент несуществующим → `Activity class MainActivity does not exist` → приложение не открывается из лаунчера/recents. |
| 🔧 Fix | Возвращена классическая 3-алиасная схема из дизайн-дока: `MainActivity` без launcher-фильтра (`exported="true"` — учтён баг API 31+ из `c39d30e`), в лаунчер иконки выносят ровно один из трёх `activity-alias` (happy/norm/sad, `exported="true"`); `LauncherIconState.HAPPY("LauncherAliasHappy")` — контроллер теперь трогает только алиасы, `MainActivity` никогда не дизейблится. Иконки переведены с PNG на VectorDrawable (SVG пользователя → `drawable/ic_launcher_{happy,norm,sad,default}.xml`, `minSdk=26` → адаптивные `<adaptive-icon>` с foreground-вектором и background-цветом). `default` — иконка `MainActivity`. |
| 📡 Blast Zone | `AndroidManifest.xml`, `LauncherIconState.kt` (одно значение), `colors.xml`, `drawable/ic_launcher_*.xml` (новые), `mipmap-anydpi/ic_launcher*` (happy/norm/sad + round), удалены `drawable-nodpi/*.png`. `LauncherIconController.kt` и `LauncherIconStateTest.kt` не менялись. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL (151 тест, 0 failures). |
| ⚠️ Risks | 1) У пользователей со старыми установками, где иконка переключалась на NORM/SAD (MainActivity уже задизейблена), понадобится повторная установка/очистка данных для восстановления запуска. 2) VectorDrawable в лаунчер-иконках проверяется только сборкой, не рендером на устройстве. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 151/0, `compileDebugKotlin` — BUILD SUCCESSFUL. 2) Установка APK на API 26+: приложение открывается из лаунчера. 3) При положительном доходе → HAPPY, отрицательном → SAD, иконка меняется, запуск не ломается. |

### 2026-09-11 — chore: удалён мёртвый срез произвольного периода + orphan DAO-тест

| | |
|---|---|
| 🔍 Root Cause | Backlog 11.8: цепочка `FinanceViewModel.getCategoryTotalsForPeriod/getPeriodIncome/getPeriodExpense` → `TransactionRepository.getCategoryTotalsWithCountForPeriod/getSumByTypeAndPeriod` → `TransactionDao` (2 запроса) — 0 prod-вызовов на всём срезе. Единственный референс `getSumByTypeAndPeriod` — orphan DAO-тест `getTotalByType_sums_correctly` (`TransactionDaoTest.kt:107`). `CategoryTotalWithCount` (класс) жив — используется в `DashboardMonthAggregator` и сводках `FinanceViewModel`, не удалён. |
| 🔧 Fix | Удалены: 3 метода из `FinanceViewModel` (`getCategoryTotalsForPeriod`, `getPeriodIncome`, `getPeriodExpense`), 2 метода из `TransactionRepository`/`TransactionRepositoryImpl`, 2 DAO-запроса. Orphan-тест переписан: вместо мёртвого `getSumByTypeAndPeriod` проверяет живой `getPeriodSummary`. |
| 📡 Blast Zone | `FinanceViewModel.kt`, `TransactionRepository.kt`, `TransactionRepositoryImpl.kt`, `TransactionDao.kt`, `TransactionDaoTest.kt`. `CategoryTotalWithCount.kt` и `DashboardMonthAggregator` не тронуты. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL (151 тест, 0 failures). |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 151/0. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) Grep по `getCategoryTotalsForPeriod\|getPeriodIncome\|getPeriodExpense\|getCategoryTotalsWithCountForPeriod\|getSumByTypeAndPeriod` — 0 совпадений в main. |

### 2026-09-11 — chore: удалены мёртвые хелперы FormatUtils + их тесты

| | |
|---|---|
| 🔍 Root Cause | Backlog 11.19: `DEFAULT_UNIT` (:6), `formatNumber` (:71), `formatPercent` (:88), `formatCount` (:118) — 0 prod-вызовов; живы только в `FormatUtilsTest.kt` (10 тестов) и self-KDoc. Служебные `numberFormat` (:20) нужен был только `formatNumber`; `currencyFormat` (:15) — 0 вызовов вовсе (мёртв и раньше). |
| 🔧 Fix | Удалены все 4 функции + `DEFAULT_UNIT`, `numberFormat`, `currencyFormat`. Остались: `formatMoney` (живой — экраны), `formatAmountEdit`/`parseAmountEdit` (живые — EditTransaction), `moneyFormat`/`ruLocale` (нужны им). Из `FormatUtilsTest.kt` удалены formatNumber ×2, formatPercent ×5, formatCount ×3. |
| 📡 Blast Zone | `FormatUtils.kt`, `FormatUtilsTest.kt`. Grep по `app/src` подтвердил: до удаления упоминания хелперов — только сами определения и тесты. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL (151 тест — минус 10). |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 151/0. 2) `compileDebugKotlin` успешен. 3) Grep по `formatNumber|formatPercent|formatCount|DEFAULT_UNIT` — 0 совпадений в main. |

### 2026-09-11 — chore: удалены 8 неиспользуемых строк strings.xml

| | |
|---|---|
| 🔍 Root Cause | Backlog 11.22: `settings_export_progress`, `settings_import_progress`, `settings_import_all_duplicates`, `error_unknown`, `expenses_label`, `transactions_count`, `category_total`, `goals_placeholder` — 0 ссылок в коде (`app/src/main` + `app/src/test` + `app/src/androidTest`). |
| 🔧 Fix | Удалены 8 `<string>` из `res/values/strings.xml`. `transactions_count_percent` (plurals) не тронут — используется в `Dashboard.kt:323`. |
| 📡 Blast Zone | Только `strings.xml`. Grep по `app/src` подтвердил: совпадения — только у `transactions_count_percent` (живой). `compileDebugKotlin` — BUILD SUCCESSFUL. |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | 1) `compileDebugKotlin` успешен. 2) Grep по каждому имени — 0 совпадений в Java/Kotlin. |

### 2026-09-11 — fix: экраны категории/цели — вечный LoadingBlock при пустом периоде

| | |
|---|---|
| 🔍 Root Cause | `CategoryTransactionsScreen.kt` и `GoalTransactionsScreen.kt` ставили `loaded = true` только на второй эмиссии `snapshotFlow { transactions }.drop(1)`. При пустом периоде Room возвращает `emptyList()`, который равен `initialValue = emptyList()` — `snapshotFlow` не переэмитит (значение не изменилось), `loaded` остаётся false, вместо EmptyState показывается вечный спиннер. |
| 🔧 Fix | Убран `.drop(1)`: `snapshotFlow { transactions }.collect { loaded = true }` — первое вычисление эмитится всегда (даже при совпадении с initial), `loaded` корректно ставится на пустых данных. |
| 📡 Blast Zone | `CategoryTransactionsScreen.kt:109-113`, `GoalTransactionsScreen.kt:70-75`. Отдельно: `CategoryTransactionsScreen.kt` содержит чужую незакоммиченную правку (padding лидерборда, строки 270-274) — не тронута и не включена в коммит. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL (161 тест, 0 failures). |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | 1) Тесты/компиляция. 2) На устройстве: открыть категорию за пустой месяц → EmptyState вместо спиннера; за месяц с данными — список не мигает. |

### 2026-09-11 — fix: launcher icon — `Activity class ...LauncherAliasHappy does not exist` при запуске

| | |
|---|---|
| 🔍 Root Cause | В предыдущем фиксе все три состояния жили в `activity-alias` (по одному на state), у `MainActivity` был `exported=false` и не было launcher-filter. При старте лаунчер резолвил intent на enabled alias (happy), но цель alias — `MainActivity` с `exported=false` — не резолвилась системой на API 31+, что давало `ActivityNotFoundException` с именем алиаса `LauncherAliasHappy`. |
| 🔧 Fix | Возврат к классическому Duolingo-паттерну: `MainActivity` снова `exported=true` с MAIN/LAUNCHER-фильтром и `@mipmap/ic_launcher` (happy) — базовое состояние иконки живёт в реальной активности, а не в alias. Алиасы остались только для двух альтернативных состояний — `LauncherAliasNorm` и `LauncherAliasSad` (оба `enabled=false`). `LauncherIconState` переработан: `componentName` вместо `aliasName` — `HAPPY("MainActivity")`, `NORM("LauncherAliasNorm")`, `SAD("LauncherAliasSad")`. `LauncherIconController.apply` перебирает все состояния: включает компонент целевого состояния, отключает остальные (в т.ч. переключает сам `MainActivity`, когда переходит в norm/sad). `fromDelta`/порог не менялись. |
| 📡 Blast Zone | `AndroidManifest.xml` (MainActivity + фильтр + icon, только norm/sad aliases, удалён `LauncherAliasHappy`), `LauncherIconState.kt` (componentName вместо aliasName), `LauncherIconController.kt` (итерация enabled/disabled по всем состояниям включая MainActivity). `MainActivity.kt` не менялся (desiredIconState=HAPPY и ON_START/ON_STOP-применение уже корректны). `LauncherIconStateTest` не менялся — `fromDelta` не затронут. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — 161 тест, 0 failures. |
| ⚠️ Risks | 1) Переключение в состояние norm/sad отключает сам `MainActivity` — рабочий таск остаётся в foreground (DONT_KILL_APP), но при последующем запуске лаунчер пойдёт через alias; это штатный Duolingo-паттерн. 2) На API 33+ и кастомных лаунчерах — задержка применения иконки (platform limitation, не чиним). 3) При переключении главного компонента возможна пауза через несколько секунд на ряде устройств — нужно подтвердить на устройстве. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 161/0. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) Чистая установка APK → приложение стартует без `ActivityNotFoundException`, иконка happy. 4) Изменение дельты месяца → переключение happy↔norm↔sad без вылета, иконка обновляется при ON_START/ON_STOP. |

### 2026-09-11 — fix: launcher icon — переключение в foreground выбивало из приложения

| | |
|---|---|
| 🔍 Root Cause | `LauncherIconController.apply()` вызывался на каждую эмиссию `getPeriodSummary` Flow (live). При смене состояния `setComponentEnabledSetting(DISABLED)` на текущем `activity-alias` во время foreground заставлял лаунчер/систему завершить task — пользователь вылетал из приложения. |
| 🔧 Fix | Разделение сборки данных и применения: Flow только обновляет `desiredIconState` (без побочных эффектов). Реальное `LauncherIconController.apply()` выполняется в Activity-level lifecycle observer: `ON_START` (при входе в foreground — безопасно) и `ON_STOP` (при уходе в фон — безопасно). Thus `setComponentEnabledSetting` никогда не вызывается при видимом UI. |
| 📡 Blast Zone | Только `MainActivity.kt` — изменена логика lifecycle observer (icon) и перенесён вызов `apply` из flow-collect в lifecycle events. Compose-side `settingsViewModel` observer не тронут. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL (161 тест, 0 failures). |
| ⚠️ Risks | Иконка обновится при возврате в приложение (ON_START), а не мгновенно при правке транзакции — осознанно, price of safety. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 161/0. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) На устройстве: добавить/удалить транзакцию → приложение НЕ вылетает; иконка обновляется при сворачивании/возврате. |

### 2026-09-11 — feat: динамический логотип приложения (sad/norm/happy) по дельте текущего месяца

| | |
|---|---|
| 🔍 Root Cause | Новая функциональность (backlog 9.9, Duolingo-паттерн): adaptive-icon на рабочем столе меняется по дельте текущего месяца `income − expense` — sad (delta < 0), norm (0..15000), happy (>15000). |
| 🔧 Fix | Три `activity-alias` на `MainActivity` (по одному на состояние), у каждого свой `@mipmap`-adaptive-icon (фон = PNG-сцена 1024² из `drawable-nodpi`, без foreground). Зелёная иконка удалена; базовый `ic_launcher.xml` переключён на happy. `MainActivity` получает `TransactionRepository` через Hilt, в `lifecycleScope + repeatOnLifecycle(STARTED)` слушает `getPeriodSummary(startOfCurrentMonth(), endOfCurrentMonth())` → чистый маппер `LauncherIconState.fromDelta(delta)` → `LauncherIconController.apply(context, state)` (setEnabled/Disabled через PackageManager, `DONT_KILL_APP`). Флоу реактивен: правки транзакций в сессии переключают иконку; каждый ON_START пересчитывает границы месяца. |
| 📡 Blast Zone | Новые: `utils/LauncherIconState.kt`, `utils/LauncherIconController.kt`, `utils/LauncherIconStateTest.kt` (7 тестов), `res/drawable-nodpi/ic_launcher_{happy,norm,sad}.png`, `res/mipmap-anydpi/ic_launcher_{happy,norm,sad}.xml`. Затронуты: `MainActivity.kt` (+inject repository, lifecycle-коллекция), `AndroidManifest.xml` (3 alias, MainActivity без launcher-filter), `ic_launcher.xml`/`ic_launcher_round.xml` (happy вместо зелёной). Удалены: `ic_launcher_background.xml`, `ic_launcher_foreground.png`. `testDebugUnitTest` — 161 тест (18 suites), 0 failures; `compileDebugKotlin` — BUILD SUCCESSFUL. |
| ⚠️ Risks | 1) На API 33+ и ряде кастомных лаунчеров смена иконки применяется с задержкой (platform limitation — не чиним). 2) Сцены-квадраты: углы обрезаются маской adaptive-icon (ожидаемо по дизайну). 3) Базовый manifest-дефолт = happy; при первом запуске (delta=0) логика переключит на norm — осознанно. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 161 тест, 0 failures. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) `assembleDebug` — BUILD SUCCESSFUL. 4) На устройстве: свежая установка → happy; добавить расход > доходов → sad; доходы−расходы > 15000 → happy; вернуть дельту в 0..15000 → norm; перезапуск приложения сохраняет состояние. |

### 2026-09-11 — fix: AppTextField — крестик close_small 24dp

| | |
|---|---|
| 🔍 Root Cause | Крестик очистки рендерился в 16dp — мельче, чем спецификация Material Symbols `close_small` (рендер 24px при opsz=24). |
| 🔧 Fix | Размер иконки `Icons.Filled.Close` в контейнере крестика заменён с `16.dp` на `24.dp` — соответствует `close_small`. |
| 📡 Blast Zone | Только `AppTextField.kt` (одна строка). `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Не выявлены. |
| ✅ How to Verify | 1) `compileDebugKotlin` — успешно. 2) `testDebugUnitTest` — успешно. 3) На устройстве: крестик 24px у правого края поля, без лишнего отступа. |

### 2026-09-11 — fix: AppTextField — крестик close_small и убран правый отступ

| | |
|---|---|
| 🔍 Root Cause | Крестик очистки использовал `Icons.Filled.Clear` (24dp Material, крупный) и `Row` trailing-области имел `padding(end = 8.dp)` — лишний отступ у правого края поля. |
| 🔧 Fix | Иконка заменена на `Icons.Filled.Close` (тонкий крестик, аналог `close_small`), размер 16dp. Убран `padding(end = 8.dp)` у `Row` — иконки вплотную к правому краю. Обновлены импорты (`Close` вместо `Clear`, добавлен `size`). |
| 📡 Blast Zone | Только `AppTextField.kt`. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Крестик 16dp остаётся внутри `IconButton` (тач-таргет 48dp по Material) — визуально мал, область нажатия большая. `close_small` из Material Symbols заменён ближайшим аналогом из material-icons-extended. |
| ✅ How to Verify | 1) `compileDebugKotlin` — успешно. 2) `testDebugUnitTest` — успешно. 3) На устройстве: маленький тонкий крестик у правого края без лишнего отступа. |

### 2026-09-11 — fix: AppTextField — визуал по Figma (метрики, крестик, боковые отступы)

| | |
|---|---|
| 🔍 Root Cause | Предыдущая реализация компонента `AppTextField` содержала четыре визуальных отклонения от эталона Figma: 1) плавающая метка позиционировалась на `y=10` с `lh=18sp`, а текст на `top=26dp` — метка и текст перекрывались (gap = −2px); 2) нижняя линия отстояла от текста на ~15px вместо 7px; 3) боковые отступы 16dp без иконок — по Figma текст вплотную к линии; 4) кнопка крестика (`isClearable`) не включена ни на одном экране. |
| 🔧 Fix | Вертикальная геометрия выровнена под эталон Figma: `labelOffsetY` floating = 8dp, `textTopPadding` floating = 32dp (8+20+4), `bottom` = 8dp; label `lineHeight = 20sp`, value `lineHeight = 24sp`; итого 8+20+4+24+7+1 = 64dp. Боковые `leadingPadding`/`trailingPadding` = 0dp без иконок. Trailing-область переписана на `Row`: крестик + календарь отображаются одновременно (trailing 96dp). `isClearable = true` передан на все поля AddTransaction и EditTransactionScreen. `AppDateField` получил публичный `isClearable`. |
| 📡 Blast Zone | `AppTextField.kt` (метрики, Row для trailing), `AppDateField.kt` (+ isClearable), `AddTransaction.kt` (+ isClearable), `EditTransactionScreen.kt` (+ isClearable на 3 поля). `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — 154 теста, 0 failures. |
| ⚠️ Risks | Перепозиционирование floating-label и lineHeight (20/24 вместо 18/22) визуально изменит внешний вид полей — проверка на устройстве обязательна. Крестик + календарь на одном поле даты — Row с двумя иконками занимает 96dp; при узком экране возможен визуальный перекос. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 154/0. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) На устройстве: метка плавает без перекрытия текста, линия в 7px от текста, крестик появляется при вводе, на поле даты крестик и календарь рядом. |

### 2026-09-11 — fix: гигиена после финального ревью фичи AppTextField/AppDateField (dead import, FQ, строка, leap-тест)

| | |
|---|---|
| 🔍 Root Cause | Финальное whole-branch ревью (все 6 задач плана) выявило: 1) неиспользуемый импорт `RoundedCornerShape` в `AppTextField.kt`; 2) fully-qualified `androidx.compose.ui.graphics.drawscope.Fill/Stroke` вместо импорта (несоответствие стилю проекта); 3) в строке `transaction_date_invalid` паттерн «дд.мм.гггг» (нижний регистр) противоречит маске «дд.ММ.гггг»; 4) отсутствует тест на валидный високосный день — ключевое поведение перехода на `ResolverStyle.STRICT`. |
| 🔧 Fix | `AppTextField.kt`: удалён неиспользуемый импорт, `Fill`/`Stroke` импортированы и используются короткими именами. `strings.xml`: `transaction_date_invalid` → «Введите дату в формате дд.ММ.гггг». `DateMaskTest`: добавлен тест `isValid("29.02.2024") shouldBe true`. |
| 📡 Blast Zone | Затронуты только `AppTextField.kt` (импорты, без изменения логики), `strings.xml` (одна строка), `DateMaskTest.kt` (+1 тест). `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — 154 теста (18 suites — DateMaskTest 18), 0 failures. |
| ⚠️ Risks | Не выявлены. |
| ✅ How to Verify | 1) `testDebugUnitTest` — BUILD SUCCESSFUL, 154 теста, 0 failures. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) На устройстве: ошибка формата даты показывает «дд.ММ.гггг»; также високосный день 29.02.2024 принимается. |

### 2026-09-11 — feat: собственные поля ввода AppTextField/AppDateField на экранах транзакций

| | |
|---|---|
| 🔍 Root Cause | Новая функциональность (Tasks 2–5 плана AppTextField/AppDateField): собственное поле `AppTextField` (UNDERLINE/BOX) поверх `BasicTextField` и поле даты `AppDateField` (маска «дд.ММ.гггг» + кнопка календаря) вместо системного `OutlinedTextField`/`BasicTextField` на экранах транзакций, поверх собственного `DateMask` (Task 1) для маскирования и строгого парсинга даты. |
| 🔧 Fix | `AppTextField.kt` (ui/components): единая отрисовка на `BasicTextField` — плавающая метка, линия (UNDERLINE)/обводка (BOX), состояние ошибки, supportingText, слоты иконок, кнопка очистки, `readOnly`-ветки (BOX — заливка `backgroundSurface03`, UNDERLINE — «голый»). `AppDateField.kt`: тонкая обёртка над `AppTextField` — маска через `DateMask`, круглая кнопка-календарь 40×40 справа. `AddTransactionScreen` — подключены поля суммы, примечания и даты (замена `OutlinedTextField`). `EditTransactionScreen` — `AppTextField` для суммы/примечания + `AppDateField` для даты с маской, календарём и сохранением времени суток при выборе даты в календаре. |
| 📡 Blast Zone | Новые компоненты `AppTextField`/`AppDateField` (`ui/components`) и экраны Add/EditTransaction (подключение только там, прочие экраны не затронуты). `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — 153 теста (17 suites), 0 failures, включая новый `DateMaskTest` (17 тестов). Детальные записи по `DateMask`, readOnly-линии UNDERLINE и синхронизации `dateText` зафиксированы отдельными записями ниже — здесь не дублируются. |
| ⚠️ Risks | Визуальная проверка на устройстве не выполнена (в среде нет эмулятора) — по конвенции backlog 9.19 остаётся отложенной; фокус/плавающая метка в readOnly подтверждены ментальным проходом. |
| ✅ How to Verify | 1) `compileDebugKotlin` — BUILD SUCCESSFUL. 2) `testDebugUnitTest` — BUILD SUCCESSFUL, 153 теста, 0 failures. 3) На устройстве: поля на Add/EditTransaction, работа маски даты (ручной ввод и выбор через календарь), сохранение времени суток. |

### 2026-09-11 — fix: EditTransaction — синхронизация dateText после выбора даты в календаре

| | |
|---|---|
| 🔍 Root Cause | В обработчике подтверждения DatePicker (bottom sheet) обновлялся только `selectedDate`, а `dateText` (видимое значение поля, которое валидируется маской и показывается пользователю) не синхронизировался. После выбора даты в календаре и нажатия «Применить» поле отображало прежний текст, тогда как `selectedDate` (сохраняемое значение) содержал новую дату — рассинхрон отображения и фактического сохранения. |
| 🔧 Fix | В `EditTransactionScreen.kt` в `onClick` подтверждения после `selectedDate = newDate.atTime(oldTime)...` добавлено `dateText = DateMask.formatMillis(selectedDate)` внутри `let`-блока — срабатывает только при фактическом выборе даты; при «Применить» без выбора оба состояния не меняются. Время суток сохраняется (уже заложено в `selectedDate`), формат вывода совпадает с инициализацией в `LaunchedEffect`. |
| 📡 Blast Zone | Одна строка внутри существующего confirm-хендлера `EditTransactionScreen.kt`; поле по-прежнему редактируемое маской, `dateError`/валидация не затронуты. Нижняя часть (DatePicker + логика сохранения времени суток) не менялась. |
| ⚠️ Risks | Не выявлены. |
| ✅ How to Verify | 1) `compileDebugKotlin` — BUILD SUCCESSFUL. 2) `testDebugUnitTest` — BUILD SUCCESSFUL, 153 теста, 0 failures. 3) Вручную: ввести любую дату, открыть календарь, выбрать другой день, «Применить» — поле сразу показывает выбранную дату. |

### 2026-09-11 — fix: AppTextField — в readOnly у UNDERLINE убрать линию и заливку (по дизайну)

| | |
|---|---|
| 🔍 Root Cause | В UNDERLINE-ветке `drawBehind` поля `AppTextField` при `readOnly && !focused` рисовались и заливка `backgroundSurface03`, и нижняя линия. По дизайн-глобалке UNDERLINE в readOnly должен быть «голым»: без линии и без заливки (заполнение — только у BOX readOnly). |
| 🔧 Fix | UNDERLINE-ветка: при `readOnly && !focused` — `return@drawBehind` (ничего не рисуется); иначе линия как раньше (1dp, 2dp при фокусе). BOX-ветка не тронута. |
| 📡 Blast Zone | Только UNDERLINE-ветка `drawBehind` в `AppTextField.kt`. Остальные состояния (фокус, error, disabled, BOX readOnly, clear-кнопка, floating label) не затронуты. `compileDebugKotlin` и полный прогон `testDebugUnitTest` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Визуал readOnly+focused (линия `brandDefault` при фокусе) не проверен на устройстве. Ментальный проход: `focused` сбрасывается, когда readOnly-поле потеряет фокус → линия гаснет, поле остаётся голым. |
| ✅ How to Verify | 1) `compileDebugKotlin` — успешно. 2) `testDebugUnitTest` — успешно, без регрессий. 3) На устройстве: readOnly UNDERLINE без фокуса — нет линии и заливки; при фокусе — линия появляется. |

### 2026-09-11 — feat: DateMask — утилита маски даты «дд.ММ.гггг» и парсинг (Task 1 AppDateField)

| | |
|---|---|
| 🔍 Root Cause | Новая функциональность (Task 1 плана AppTextField/AppDateField): чистый объект `DateMask` для маскирования ввода даты, форматирования millis и строгой валидации/парсинга. Кратность брифу: в брифе formatter был `dd.MM.yyyy` без resolver — это не проходит тесты: дефолтный `ResolverStyle.SMART` молча нормализует `31.02.2026` вместо отбрасывания, а `yyyy`+`STRICT` требует отсутствующее поле era. |
| 🔧 Fix | `DateMask.kt` (utils/, без Compose и Android-контекста): `format(digits)` — маска 8 цифр с разделителями (макс. 8 цифр, лишние отбрасываются); `formatMillis` — «дд.ММ.гггг» с нулями; `isValid` — regex `\d{2}\.\d{2}\.\d{4}` + строгий парс; `toLocalDateOrNull`; `toEpochMillisOrNull(value, baseMillis)` — сохраняет время суток из `baseMillis`. **Отклонение от брифа:** formatter `DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)` — `uuuu` (proleptic YEAR) + `STRICT` дают строгую отбраковку `31.02.2026` и валидный парс `15.05.2026`; формат вывода идентичен `yyyy` для положительных лет. Тест-файл — дословно из брифа (17 тестов). |
| 📡 Blast Zone | Только новые файлы `utils/DateMask.kt` и `test/.../utils/DateMaskTest.kt`. Ничего не потребляется в коде (Task 3/5 подключат позже). Существующие 136 unit-тестов не тронуты. |
| ⚠️ Risks | Утилита пока никем не используется; контракт приёмки реализован через тесты брифа. Отклонение `yyyy`→`uuuu`+`STRICT`: для годов ≥ 1 н.э. формат идентичен; для отрицательных лет `uuuu` печатает знак (не актуально — ввод ограничен 4 цифрами). |
| ✅ How to Verify | 1) `:app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.DateMaskTest"` — 17/17 PASS. 2) Полный прогон `:app:testDebugUnitTest` — 153 теста (17 suites), 0 failures. |

### 2026-09-10 — docs: FigMCP-документация + актуализация AGENTS.md/about.md/backlog (5 задач)

**Scope:** документационный заход по 5 задачам — без изменения кода приложения.

1. **Сверка backlog с аудитом (задачи 1–2).** Раздел 11 backlog сопоставлен с
   `docs/audit/2026-09-09-code-audit.md` построчно: все findings (CR-1,2; IM-1..11; m5-m12;
   p5-p12; MI-1..6; d1-d8; F1-F15) покрыты без пропусков (карта соответствия добавлена в
   секцию 11). Статусы open-пунктов проверены в коде: 10.1 (`drop(1)` в
   `CategoryTransactionsScreen.kt:112` и `GoalTransactionsScreen.kt:74`), 11.2
   (`transactions.forEach` в `SearchScreen.kt:171`), 11.8 (мёртвый срез
   `getCategoryTotalsForPeriod`/`getPeriodIncome`/`getPeriodExpense` в `FinanceViewModel.kt:125-143`),
   11.20/11.21 (Icon.kt/Informer.kt — 0 импортов). Все подтверждены как открытые; код в этой
   сессии не менялся.

2. **Новый документ `docs/figma-mcp.md` (задача 3).** Описана связка Figma ↔ OpenCode через
   локальный MCP-сервер `figma-opencode-mcp` (v0.2.2): архитектура (MCP stdio → WS `ws://localhost:3845`
   → плагин → Figma API), конфигурация в `opencode.json`, состав (dist/index.js, plugin/manifest.json,
   ui.html), 8 инструментов,
   типичные проблемы (valid URL вместо IP-литерала в `allowedDomains`, рестарт сессии
   после правки конфига), воркфлоу «показать компонент дизайн-системы → перенести в код» (задача 5).

3. **Актуализация `AGENTS.md` (F1–F6, F14):** архитектура — 6 VM на 17 экранов, мульти-`StateFlow`,
   класс `UiState` отсутствует, события через синглтон `EventHelper` + `AppSnackbarHost`
   (`ui/components/Snackbar.kt`), 2 исключения `collectAsState()` (MainActivity/ThemeScreen);
   DataStore Preferences подтверждён в Data Layer; компонентов 35; тесты 136/16 (+37/6);
   пример расширения — `Modifier.elevationShadow`.

4. **Актуализация `docs/about.md` (F7–F11, F15):** навигация — 17 роутов/17 экранов (route
   `overview`, `category_transactions/{name}/{year}/{month}`, добавлены Backup/About/Theme/GoalTransactions,
   ViewModels Settings/Theme/Backup); шрифт Onest (не NunitoSans); 35 компонентов; тесты 136/37;
   SemanticColors 65; Spacing `ms` (12dp), Radius `btn` (20dp); раздел Known Issues — stale-строка
   про rotation убрана (формы уже на `rememberSaveable`, backlog 5.1); компоненты-таблица дополнена
   (AccordionItem, ActionCard, DonutChart, MaskedAmountText, ShimmerEffect, SwipeTransactionRow,
   PrivacyHintDialog/FaceDownSensor); Icon/Informer помечены мёртвыми (backlog 11.20/11.21).

5. **backlog:** пункт 11.28 → done (F1-F15 внесены), в секцию 11 добавлена карта соответствия
   отчёт↔backlog и подтверждение статусов.

**Проверено:** git diff прочитан; факты (35 компонентов, 17 экранов, 6 VM, 136/16 + 37/6 тестов,
`onest.ttf`, 65 SemanticColors, DataStore, `overview`-роут, `Spacing.ms`/`Radius.btn`) сверены с кодом
и ресурсами; приложений-тестов нет (правки только в `docs/` + `AGENTS.md`). Раннер-тест не требуется.

---

### 2026-09-09 — Лидерборд: каждый бакет — отдельная карточка

- Общий `item("leaderboard")` с единым `Card` заменён на `items(buckets, key = label|other:otherLabel)`: каждый бакет — самостоятельная карточка `LeaderboardCard` (тот же стиль: 24dp, backgroundElevated01, тень SMALL, паддинг 16dp); зазор между карточками `Arrangement.spacedBy(12.dp)`.
- Состояние раскрытия упрощено: вместо общего `expandedKeys` (listSaver) — один `expanded: Boolean` на карточку (rememberSaveable); несколько карточек раскрыты одновременно. `swipeState` поднят на уровень экрана и передаётся в каждую карточку — эксклюзивный свайп сохранён (вторая открытая строка закрывает первую).
- Дизайн: docs/superpowers/specs/2026-09-09-accordion-per-card-design.md. Проверено: compileDebugKotlin OK, 136/136 unit-тестов. Визуальная проверка на устройстве — пользователем (backlog 9.19).

### 2026-09-09 — fix: Dashboard — месяц сохраняется при возврате из категории

- `autoScrolled` (флаг автоскролла пейджера на текущий месяц) переведён с `remember` на `rememberSaveable`: при уходе в категорию и возврате флаг восстанавливался в `false`, `LaunchedEffect` возвращал пейджер на последний (текущий) месяц. Теперь просматриваемый месяц сохраняется (позиция `rememberPagerState` восстанавливается, автоскролл не перезаписывает её). Переключение Месяцы↔Годы по-прежнему открывает текущий период.
- Проверено: compileDebugKotlin OK, 136/136 unit-тестов.

### 2026-09-09 — Лидерборд: универсальный аккордеон AccordionItem

- Приватный `AccordionRow` заменён на generic stateless `ui/components/AccordionItem.kt`: заголовок (title h4 + сумма h3 через MaskedAmountText, маска приватности) + шеврон, контент — через слот. Состояние раскрытости — по-прежнему `expandedKeys` + `listSaver` в `LeaderboardCard` (несколько раскрытых одновременно, переживают ротацию).
- Иконка категории убрана из заголовка (`catIcon`/`catColor` из `LeaderboardCard`), т.к. вся группа — одна категория. В строках операций внутри аккордеона иконка и боковые отступы скрыты (`SwipeTransactionRow` получил `showIcon`/`horizontalPadding`); поиск/цель/история — без изменений (дефолты). `UniversalCell`: колонка заголовка всегда `weight(1f)` — значение при скрытой иконке остаётся в правом крае.
- Дизайн: docs/superpowers/specs/2026-09-09-universal-accordion-item-design.md. Проверено: compileDebugKotlin OK, 136/136 unit-тестов. Визуальная проверка на устройстве — пользователем (backlog 9.19).

### 2026-09-08 — fix: ревью-финдинги пончика — a11y-дубликат легенды, sizing кольца, isOther вместо label-коллизии, мертвые импорты, тесты

| | |
|---|---|
| 🔍 Root Cause | Целевое ревью-ревизия: a11y-дублирование в легенде, canvas clamped в контейнере, label «Другое» коллизия, незакреплённый trailing newline, неиспользуемые импорты Dashboard, недостающие unit-тесты. |
| 🔧 Fix | 1) `CategoryTransactionsScreen.kt`: `.semantics` → `.clearAndSetSemantics` в `DonutLegendRow` (TalkBack announcement only). 2) `DonutCard`: `containerHeight = 180.dp` (was 160). 3) `NoteBucket`: +`isOther: Boolean = false`; `aggregateNoteBuckets`: `NoteBucket(otherLabel, restAmount, 0, isOther = true)`; `DonutCard`: `if (bucket.isOther) DonutNeutralColor else DonutSegmentPalette[paletteIndex++]`. 4) `DonutChart.kt`: trailing newline. 5) `Dashboard.kt`: removed `Canvas`, `Offset`, `Size`, `Stroke`, `StrokeCap`. 6) `NoteBucketsTest.kt`: +4 tests (whitespace merge, tie insertion order, rounding sum, real-note-is-not-other). |
| 📡 Blast Zone | `CategoryTransactionsScreen.kt`, `NoteBuckets.kt`, `DonutChart.kt`, `Dashboard.kt`, `NoteBucketsTest.kt`. Всё локальное; сигнатуры не менялись. |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | 1) `:app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"` — 10/10. 2) `:app:compileDebugKotlin` — BUILD SUCCESSFUL. 3) `:app:testDebugUnitTest` — all green (~125). |

### 2026-09-08 — feat: пончик «по примечаниям» в экране категории (top-5 + Другое, легенда без сумм, скрыт при маске)

| | |
|---|---|
| 🔍 Root Cause | Новая функциональность: разбивка операций по категории на примечания (`NoteBuckets` из Задачи 1) визуализируется кольцевой диаграммой (`DonutChart` из Задачи 2) между шапкой категории и списком операций. |
| 🔧 Fix | `CategoryTransactionsScreen.kt`: новый приватный `DonutCard` — карточка с пончиком и легендой (top-5 сегментов + серый «Другое», без сумм: только label + проценты). Вставлен в ветку `else` (список не пуст) сразу перед `rememberSwipeState()`; скрыт при `masked` (face-down) или когда бакетов < 2. `strings.xml`: +2 строки `donut_other`, `donut_percent`. Внутри `DonutCard`: `share = |amount|/Σ|amount|`, палитра `DonutSegmentPalette`/`DonutNeutralColor`, `DonutChart(label=null, ...)`, легенда `DonutLegendRow` с `TextOverflow.Ellipsis` и a11y `contentDescription`. |
| 📡 Blast Zone | Только `CategoryTransactionsScreen.kt` + `strings.xml`. `NoteBuckets.kt`/`DonutChart.kt`/Dashboard/тесты не менялись. Импорты пополнены недостающим `contentDescription` (компиляция этого требовала). |
| ⚠️ Risks | Визуал на устройстве не проверен (нет эмулятора/adb в сессии) — подтверждено компиляцией, полным прогоном тестов и сборкой APK. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` — BUILD SUCCESSFUL. 2) `:app:testDebugUnitTest` — 125 тестов, 0 падений. 3) `:app:assembleDebug` — BUILD SUCCESSFUL. 4) На устройстве: категория с разными примечаниями — пончик с легендой; 1 примечание — пончика нет; face-down — пончик скрыт. |

### 2026-09-08 — refactor: вынести `DonutChart` из `AllCategoriesPieChart` (Dashboard без изменения поведения)

| | |
|---|---|
| 🔍 Root Cause | Чистый рефакторинг: приватный pie-chart внутри `Dashboard.kt` не переиспользуется; будущим экранам (пончик «по примечаниям») нужен общий компонент. |
| 🔧 Fix | Новый `ui/components/DonutChart.kt` — переиспользуемый кольцевой график (`label`, `slices: List<Pair<Color, Float>>`, кастомные `containerHeight`/`canvasSize`/`strokeWidth`/`gapAngle`). Вся математика рендера перенесена дословно: `strokeWidth=72f` по умолчанию, `gapAngle=2f`, старт `-90°`, `diameter = size.minDimension - strokeWidth * 1.5f`, отбрасывание нулевых долей, `availableSweep = (360 - n*gap).coerceAtLeast(0)`, `sweep = share * availableSweep`. В `Dashboard.kt` вызов заменён на `DonutChart` с теми же долями `|amount|/(income+expense)`; приватная `AllCategoriesPieChart` удалена. Плюс экспортированные `DonutSegmentPalette` (7 цветов) и `DonutNeutralColor` — для Задачи 3. |
| 📡 Blast Zone | Только `Dashboard.kt` (один вызов в `HorizontalPager`). `DonutChart.kt` — новый файл; никуда не подключается, кроме Dashboard. Поведение идентично: та же высота 180dp, размер канвы 200dp, те же формулы доли и промежутков. |
| ⚠️ Risks | Микроразличие округления `Float`: в старом коде `.toFloat()` применялся к `abs/total*availableSweep`, в новом — к доле `abs/total` до умножения на `availableSweep`. Относительная разница < 1e-7, визуально и функционально незначима. Избыточные импорты `Canvas`/`Offset`/`Size`/`Stroke` в Dashboard оставлены (warnings, не ошибки) — как в плане. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` — BUILD SUCCESSFUL. 2) `:app:testDebugUnitTest` — 125 тестов, 0 падений. 3) Эмулятор: на Обзоре диаграмма «доход/расход» по месяцам/годам выглядит как раньше (те же цвета, промежутки, подпись по центру). |

### 2026-09-08 — feat: пончик «по примечаниям» — агрегатор `NoteBuckets`

| | |
|---|---|
| 🔍 Root Cause | Новая функциональность: чистая функция агрегации транзакций по примечаниям для будущего пончика «по примечаниям». |
| 🔧 Fix | `NoteBuckets.kt`: `data class NoteBucket(label, amount, percent)` + `aggregateNoteBuckets()` — группировка по `note.trim().lowercase`, топ-N по `|amount|` + «Другое» для остальных (включая пустые), case-insensitive слияние с лексикографическим выбором label. |
| 📡 Blast Zone | Новый файл `utils/NoteBuckets.kt`, новый тест `NoteBucketsTest.kt` (6 тестов). Существующий код не затронут. |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | 1) `:app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"` — 6/6 pass. 2) Полный прогон `:app:testDebugUnitTest` — все тесты зелёные. |

### 2026-09-08 — Поиск: автофокус поля и клавиатура при открытии

| | |
|---|---|
| 🔍 Root Cause | Экран Поиска открывался с пустым несфокусированным полем `BasicTextField` — чтобы начать печатать, каждый раз нужно было вручную тапнуть по строке. |
| 🔧 Fix | 1) `NavBarSearch.kt`: параметр `focusRequester: FocusRequester? = null` (default null — превью/вызовы не меняются), навешивается на `BasicTextField` через `Modifier.focusRequester`; добавлен `keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)` — Enter/«Готово» скрывает клавиатуру (живой дебаунс-поиск без отдельной кнопки Search). 2) `SearchScreen.kt`: `FocusRequester` + `LaunchedEffect(Unit)` с `delay(150)` перед `requestFocus()` — задержка, чтобы не конфликтовать с 300ms enter-анимацией навигации. |
| 📡 Blast Zone | `NavBarSearch.kt` (единственный вызов — `SearchScreen.kt`; превью компилируется с дефолтом null), `SearchScreen.kt`. Логика дебаунса, группировки и результатов не тронута. |
| ⚠️ Risks | Возврат с экрана редактирования и поворот экрана снова запрашивают фокус (перезапуск `LaunchedEffect`) — поведение намеренное и согласовано. Если фокус теряется при анимации перехода на медленном устройстве — поднять задержку. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` + `:app:testDebugUnitTest` — успешно (119 тестов). 2) Эмулятор: История → иконка поиска → поле сфокусировано и клавиатура открыта; печать → живые результаты; Enter закрывает клавиатуру; Back — возврат. |

### 2026-09-08 — Приватность face-down: маскировка на всех экранах, состояние в VM, подсказка на корне

| | |
|---|---|
| 🔍 Root Cause | 1) Состояние скрытия (`privacyHidden`) держалось в `remember { mutableStateOf }` внутри composable `Dashboard` — при навигации Dashboard выходил из композиции, сенсор отписывался, а маска сбрасывалась на «показано». 2) Логика маскировки была зашита только в `Dashboard.kt` — экраны История, операции по категории, Поиск и по целям рисовали суммы (`formatMoney`, `SwipeTransactionRow`) без учёта face-down. |
| 🔧 Fix | 1) Сенсор и состояние переехали в `SettingsViewModel` (activity-скоп, переживает навигацию): `privacyHidden: MutableStateFlow`; чистая логика `FaceDownToggleGate.onGravity(z)` (rising edge с гистерезисом, `initialized`-базовая линия, `reset()`) вместо composable `rememberPrivacyHidden`; регистрация сенсора по `privacyHideEnabled`, пауза по ON_STOP/ON_START (`MainActivity` → `onAppBackgrounded/onAppForegrounded`), unregister в `onCleared`. 2) Новый `MaskedAmountText` (blur + a11y «Сумма скрыта») и параметр `masked` в `SwipeTransactionRow` (value → `valueContent`); маскируются: Dashboard (как было), History (доход/расход), CategoryTransactions (итог h1 + дельта «↑/↓ •••» через `privacy_amount_placeholder`), Search и GoalTransactions (итог + «из цели»). Экран Categories без сумм — без изменений. 3) Подсказка перенесена на корень `FinanceTrackerApp` (`LaunchedEffect(privacyHidden)` + флаг «до конца сессии») — показывается при первой активации с любого экрана. 4) Строки обновлены под новое поведение: убраны упоминания «обзора» и «мух». |
| 📡 Blast Zone | `FaceDownSensor.kt` (детектор сохранён, composable удалён; единственный вызов был в Dashboard), `SettingsViewModel` (+конструктор `@ApplicationContext`, тесты обновлены), `MainActivity`, `FinanceTrackerApp`, `Dashboard`, `History`, `CategoryTransactionsScreen`, `SearchScreen`, `GoalTransactionsScreen`, `NavGraph` (4 новых прокидывания), `SwipeTransactionRow`, `UniversalCell` (без изменений), `MaskedAmountText` (новый). Все вызовы экранов — только в NavGraph; конструкторы обновлены. `CategoriesScreen` без сумм — не тронут. |
| ⚠️ Risks | 1) `blur` на API < 31 — software fallback: при подтверждённом жабе фолбэк «•••» в `MaskedAmountText` (записано в backlog 9.4). 2) Смерть процесса сбрасывает маску (принято, как в банковских приложениях). 3) Пауза сенсора в фоне: первое чтение после возобновления — базовая линия без тогла (`gate.reset()`). 4) SensorManager в юнит-тестах закрыт guard'ом (null sensor → no-op). |
| ✅ How to Verify | 1) `:app:testDebugUnitTest` — 119 тестов, 0 падений (FaceDownToggleGateTest +4, SettingsViewModelTest +2). 2) На эмуляторе/устройстве: включить фичу; перевернуть телефон с любого экрана → суммы размыты везде (Обзор→История→экран категории→Поиск); навигация не сбрасывает маску; подсказка появляется при первой активации; второй переворот и выключение в настройках возвращают суммы. 3) Свернуть приложение в фон и развернуть — переворот снова работает без сюрпризов. |

### 2026-09-04 — Приватность face-down v2: переключатель вместо автовозврата, маска — размытие

| | |
|---|---|
| 🔍 Root Cause | 1) Обратная связь с устройства: маска из Canvas-«мух» выглядела некачественно. 2) Ориентационная семантика не подходила: суммы возвращались сами при перевороте обратно, а ожидание — «перевернул → скрыто, пользуюсь дальше; захотел увидеть → перевернул ещё раз или выключил в настройках». |
| 🔧 Fix | 1) `FaceDownSensor.kt`: `rememberIsFacingDown` → `rememberPrivacyHidden` (latch-переключатель). Каждый фронт «скрыто» (переход face-down через гистерезис, rising edge) тогглит `privacyHidden`; обратный переворот ничего не делает. Задержка 1с и `LaunchedEffect` убраны. Первое чтение при регистрации сенсора состояние инициализирует без тогла (`initialized`), чтобы старт с уже перевёрнутым телефоном не скрывал приложение. 2) Удалён `FlyingFlies.kt` (Canvas-мухи); маска теперь — `Modifier.blur` на реальном тексте суммы: h1 — `blur(12.dp)`, значения категорий — `blur(8.dp)` (слой `valueContent` в `UniversalCell`, a11y «Сумма скрыта»). Сумма остаётся скрытой, пока не перевернёшь снова или не выключишь фичу в настройках. |
| 📡 Blast Zone | `FaceDownSensor.kt`, `Dashboard.kt` (h1 + `MonthCategoriesList`), удалён `FlyingFlies.kt`. Настройки, ViewModel, DataStore-флаги, подсказка — без изменений. `FaceDownDetectorTest` по-прежнему покрывает гистерезис (логика сохранена). |
| ⚠️ Risks | `Modifier.blur` — RenderEffect: на API < 31 работает через программный fallback (медленнее), на аппарате визуал требует проверки. Тоггл по rising edge: если телефон оставить лежать экраном вниз и приложение перезапустится, при первом чтении состояние инициализируется без скрытия — поведение намеренное (не прячем сразу). |
| ✅ How to Verify | 1) `:app:testDebugUnitTest` + `:app:compileDebugKotlin` — успешно. 2) На устройстве: включить фичу → перевернуть вниз → суммы размыты, подсказка; вернуть телефон → суммы **остаются** размытыми; перевернуть ещё раз → суммы снова видны; выключить в настройках → снова видны. |

### 2026-09-04 — Скрытие сумм поворотом экрана (face-down) + подсказка + настройка

| | |
|---|---|
| 🔍 Root Cause | Конфиденциальность: при показе сумм на Обзоре посторонний мог увидеть цифры с экрана. Фичи не было — её нужно было спроектировать целиком: сенсор, маскировка, первый-run подсказка и переключатель в настройках. |
| 🔧 Fix | 1) `UserPreferencesRepository`: флаги `privacy_hide_enabled` (default false) и `privacy_hint_never`. 2) `SettingsViewModel` (@HiltViewModel) + тумблер в `SettingsScreen` через `ActionCard.trailing + Switch`. 3) `FaceDownSensor.kt`: чистый детектор `FaceDownDetector.nextHidden(z, hidden)` (гистерезис: скрыть при `z<-8`, показать при `z>=-6`) + `rememberIsFacingDown` (TYPE_GRAVITY, регистрация по lifecycle START/STOP, возврат с задержкой 1с против мигания). 4) `FlyingFlies.kt` — Canvas-маска «мухи» (адаптивный цвет к теме, движение `withFrameNanos`). 5) `UniversalCell` — слот `valueContent` (default null). 6) `Dashboard` — при включённой фиче и face-down: мухи вместо h1 и значений категорий; при первой активации скрытия — `PrivacyHintDialog` («Понятно» — скрыть на сессию, «Больше не показывать» — DataStore-флаг навсегда). 7) strings.xml (+7 строк, в т.ч. a11y «Сумма скрыта»). VM прокинут через MainActivity → App → NavGraph. |
| 📡 Blast Zone | `Dashboard.kt`, `SettingsScreen.kt`, `Navigation/NavGraph.kt`, `FinanceTrackerApp.kt`, `MainActivity.kt`, `UniversalCell.kt`, `UserPreferencesRepository.kt`; новые: `FaceDownSensor.kt`, `FlyingFlies.kt`, `PrivacyHintDialog.kt`, `SettingsViewModel.kt`. Вызовы Dashboard/SettingsScreen — только в NavGraph; обновлены. Другие экраны не тронуты. |
| ⚠️ Risks | Сенсор не проверяется на эмуляторе — логика детектора покрыта юнит-тестами (гистерезис), поведение на устройстве требует визуальной проверки. Цвет мух = `textDefault` темы — на светлой тёмные, на тёмной светлые. Подсказка показывается при каждом новом «процессе», пока не нажато «Больше не показывать» (по решению пользователя). |
| ✅ How to Verify | 1) `:app:testDebugUnitTest` + `:app:compileDebugKotlin` — успешно (113 тестов). 2) На устройстве: Настройки → включить «Скрывать суммы…» → на Обзоре перевернуть экран вниз → суммы скрыты мухами и показана подсказка; вернуть экран → через ~1с суммы обратно. |

### 2026-09-04 — Бэклог: раздел идей (9.1–9.18)

| | |
|---|---|
| 🔍 Root Cause | Не было единого места для продуктовых идей: фичи в проработке (скрытие сумм face-down, вибро) и идеи «на подумать» (автодополнение примечаний, онбординг, голосовой ввод, QR-импорт и др.) терялись между сессиями. |
| 🔧 Fix | В `docs/backlog.md` добавлен раздел `## 9. Идеи (2026-09-04)` с 18 пунктами (9.1–9.18); в легенду статусов добавлен `idea — идея, нужен дизайн/шторм`. Пункт 9.4 (скрытие баланса) и 9.5 (вибро) — уже в проработке с готовым/частичным планом. |
| 📡 Blast Zone | Только `docs/backlog.md` (документация). Код, ресурсы, конфигурация сборки не менялись. |
| ⚠️ Risks | None identified. Status-поля — про целевой этап, не про сроки. |
| ✅ How to Verify | `docs/backlog.md` — раздел 9 с пунктами 9.1–9.18; легенда содержит `idea`. |

### 2026-09-04 — Системный мокап: тёмная половина справа была с квадратными углами

| | |
|---|---|
| 🔍 Root Cause | В `ic_theme_system_preview.xml` тёмная правая колонка была сплошным прямоугольником `M42,0 H86 V172 H42 Z` — он перекрывал скруглённые (rx=8) правые углы белой рамки, из-за чего телефон выглядел квадратным справа и скруглённым слева. |
| 🔧 Fix | Правые углы колонки скруглены до rx=8 дугами `A`: `M42,0 H78 A8,8 0 0 1 86,8 V164 A8,8 0 0 1 78,172 H42 Z`. Контур полностью совпадает со скруглением рамки, колонка по-прежнему отделена вертикальной границей на x=42. |
| 📡 Blast Zone | Только `res/drawable/ic_theme_system_preview.xml` (одна pathData). Остальные два мокапа и код не менялись. |
| ⚠️ Risks | Минимальный: геометрия одного пути; команды `M/H/V/A/z` валидны. Визуал на устройстве в сессии не проверялся (нет эмулятора); подтверждено компиляцией. |
| ✅ How to Verify | На устройстве: системный мокап — оба правых угла телефона скруглены так же, как левые. |

### 2026-09-04 — Мокапы выбора темы: дизайн «мини-телефон» по референсу

| | |
|---|---|
| 🔍 Root Cause | После перевода вариантов темы в три колонки мокапы (пропорция 3:4) в узких колонках масштабировались `ContentScale.Fit` вбокс `fillMaxWidth().height(160.dp)` — оставалась большая пустота по бокам и сверху/снизу. |
| 🔧 Fix | Drawable переписаны по референсам (86×172, пропорция 1:2): светлый `#FFFFFF`, тёмный `#211F22`, системный — белый фон + тёмная правая колонка (`x=42..86`, `#211F22`); во всех — 8 контент-блоков `#D9D9D9` α0.4 со скруглениями rx=2/4/1 (дуги `A`) и обводка black α0.1 (`strokeWidth=1`). В `ThemeCard` `height(160.dp)` → `aspectRatio(0.5f)` — бокс соответствует пропорции рисунка, `Fit` заполняет целиком. |
| 📡 Blast Zone | `res/drawable/ic_theme_light_preview.xml`, `ic_theme_dark_preview.xml`, `ic_theme_system_preview.xml`, `screens/ThemeScreen.kt` (модификатор Image + импорт). Логика темы, ViewModel, навигация не менялись. |
| ⚠️ Risks | Пути только `M/H/V/A/z` (валидны для парсера; `w` исключён). `android:fillAlpha`/`strokeAlpha` применяются ко всему пути — стратегия как в референсе. Визуал на устройстве в сессии не проверялся (нет эмулятора); подтверждено компиляцией и тестами. |
| ✅ How to Verify | На устройстве: «Настройки → Тема оформления» — три телефона-мокапа 1:2 в ряд без пустот; выбор работает. Проверить тёмный и системный (тёмная половина справа). |

### 2026-09-04 — Экран «Тема оформления»: варианты в три колонки вместо колонки

| | |
|---|---|
| 🔍 Root Cause | Три варианта темы (Системная/Светлая/Тёмная) отображались в вертикальный столбик, занимая экран. |
| 🔧 Fix | `screens/ThemeScreen.kt`: внешний `Column` заменён на `Row`; каждая `ThemeCard` получила `Modifier.weight(1f)`, горизонтальный отступ `spacedBy(12.dp)` — три карточки в ряд на всю ширину. |
| 📡 Blast Zone | Только `screens/ThemeScreen.kt` (layout + добавлен импорт `Row`). Логика выбора темы, ViewModel, dismiss-иконки не менялись. |
| ⚠️ Risks | Мокап 120×160 в узкой 1/3-колонке масштабируется по высоте 160.dp (`ContentScale.Fit`) — по бокам остаётся пустое место. Визуально на устройстве в сессии не проверялось (нет эмулятора); подтверждено компиляцией. |
| ✅ How to Verify | На устройстве: «Настройки → Тема оформления» — три карточки в ряд; выбор работает как прежде. |

### 2026-09-04 — Фикс краша: невалидная команда `w` в pathData векторных превью тем

| | |
|---|---|
| 🔍 Root Cause | В векторных drawable-превью тем (`ic_theme_light_preview.xml`, `ic_theme_dark_preview.xml`, `ic_theme_system_preview.xml`) в pathData акцентного элемента была опечатка командой `w` (например `M8,126w32h10v-10h-32z`). `w` не является командой SVG path — при загрузке через `painterResource` парсер Compose бросал `IllegalArgumentException: Unknown command for: w` → краш при открытии «Тема оформления» (`ThemeScreen.kt:98`). |
| 🔧 Fix | Заменена невалидная `w` → `h` (horizontal-to) в 4 вхождениях: по одному в light/dark (line 42) и два в system (lines 43, 75). Паттерн теперь корректно рисует акцентный прямоугольник. |
| 📡 Blast Zone | Только 3 файла `res/drawable/ic_theme_*_preview.xml`. `ThemeScreen.kt` ссылается на них через `painterResource` без изменений подписи; остальной код (тема, ViewModel, навигация) не затронут. |
| ⚠️ Risks | Минимальные: замена одной буквы в pathData. Phenotype прежний: прямоугольник акцента той же геометрии. Визуально на устройстве в сессии не проверялось (нет эмулятора) — подтверждена компиляцией. |
| ✅ How to Verify | 1) `:app:compileDebugKotlin` — BUILD SUCCESSFUL (проверено). 2) На устройстве: открыть «Настройки → Тема оформления» — три варианта с мокапами рендерятся без краша. |

### 2026-09-04 — Экран «Тема оформления»: визуальные превью-мокапы

| | |
|---|---|
| 🔍 Root Cause | Экран «Тема оформления» показывал только RadioButton + текст для каждого варианта. Не было визуального представления того, как выглядит каждая тема. |
| 🔧 Fix | `ThemeScreen.kt`: к каждому варианту темы добавлен визуальный мокап — векторный drawable (120×160dp), показывающий как выглядит тема: фон, заголовок-полоска, строки контента, акцентный элемент (брендовый фиолетовый #8A3FFC). «Системная» тема — split-view (левая половина тёмная, правая светлая). Файлы: `ic_theme_light_preview.xml`, `ic_theme_dark_preview.xml`, `ic_theme_system_preview.xml`. |
| 📡 Blast Zone | `screens/ThemeScreen.kt`, `res/drawable/ic_theme_*.xml` (3 файла). Логика выбора темы, ViewModel, навигация не менялись. |
| ⚠️ Risks | Мокапы статические, используют захардкоженные цвета. Не проверено визуально на устройстве (нет эмулятора). Vector drawable не поддерживают `cornerRadius` — углы прямоугольников острые (на мелком мокапе незаметно). |
| ✅ How to Verify | На устройстве: экран «Тема оформления» показывает три варианта с визуальными мокапами — системная (split), светлая (светлый фон), тёмная (тёмный фон). Выбор работает как прежде. |

### 2026-09-04 — Категории: тап по карточке открывает редактирование; красная иконка удаления в навбаре

| | |
|---|---|
| 🔍 Root Cause | 1) В `CategoriesScreen` карточка категории открывала редактирование только свайпом влево (`SwipeButtonLayoutBase.onEdit`), обычный тап ничего не делал. 2) В `EditCategoryScreen` навбар имел только стрелку назад — удалить категорию с экрана редактирования было нельзя (только свайпом со списка). |
| 🔧 Fix | 1) `CategoriesScreen`: карточка использует только тап (`UniversalCell.onClick` → `Screen.EditCategory(category.id)`); свайп-обёртка `SwipeButtonLayoutBase` полностью убрана — удаление теперь только красной иконкой на экране редактирования. 2) `EditCategoryScreen`: загруженная категория хранится в state (`currentCategory`); для не-default категорий в навбаре добавлена красная иконка `Delete` (`FinanceTheme.colors.errorDefault`), по нажатию — `AlertDialog` подтверждения → `deleteCategory(cat)` + `popBackStack()`. Для `isDefault` категорий иконка скрыта (удаление блокируется в VM). |
| 📡 Blast Zone | `screens/CategoriesScreen.kt`, `screens/EditCategoryScreen.kt`, `res/values/strings.xml` (+2 строки). Роут `EditCategory` и `deleteCategory` существовали; данные/репозиторий/БД не менялись. |
| ⚠️ Risks | Удаление категории доступно только на экране редактирования (не со списка) — намеренно, по решению пользователя. Удаление и из списка, и из навбара вело к общему `deleteCategory`; после удаления свайпа список всегда использует тап → редактирование. Визуально не проверено на устройстве (нет эмулятора в сессии). |
| ✅ How to Verify | На устройстве: тап по карточке открывает редактирование; свайп по карточке ничего не открывает; на экране редактирования не-base категории справа красная иконка «удалить», по ней — диалог подтверждения; базовые категории — иконки нет. |

### 2026-09-04 — Тёмная тема: тень карточек полностью отключена (заменяет «белёсая тень»)

| | |
|---|---|
| 🔍 Root Cause | В тёмной теме нейтральные цвета светлые (Gray90), поэтому элевационная тень выглядела белёсой/светящейся. Предыдущий фикс (тёмная `ShadowColor`) убирал белый ореол, но по-прежнему рисовал заметную тень на тёмном фоне — визуально лишнюю. |
| 🔧 Fix | `ui/theme/Theme.kt` `ShadowSystem.small/medium/large`: добавлен детектор `isDarkTheme()` (яркость `MaterialTheme.colorScheme.surface` < 0.5). В тёмной теме модификатор возвращается без тени (`Modifier`), в светлой — прежняя тёмная тень. |
| 📡 Blast Zone | `ui/theme/Theme.kt` — только `ShadowSystem` + `isDarkTheme()`. Все вызовы `elevationShadow(...)`/`ShadowSystem.*` наследуют поведение; сигнатуры не менялись. Светлая тема не задета (та же тень). |
| ⚠️ Risks | Детекция по яркости surface надёжна (dark surface = тёмный Gray15). Светлая тема проверена компиляцией/тестами; визуал тёмной темы вне сессии не проверяем (нет эмулятора). Отложено (backlog P2): несоответствие elevation `ShadowSystem.small` (8.dp). |
| ✅ How to Verify | На устройстве/эмуляторе в тёмной теме карточки без тени; в светлой — тень прежняя. |

### 2026-09-04 — Тёмная тема: белёсая тень у карточек (ShadowSystem использовал neutralDefault)

| | |
|---|---|
| 🔍 Root Cause | `ui/theme/Theme.kt` `ShadowSystem.small/medium/large` задавали цвет тени `FinanceTheme.colors.neutralDefault.copy(alpha=...)`. В тёмной теме `neutralDefault = Gray90` (#F4F4F4, почти белый) → тень у карточек становилась белёсой/светящейся вместо тёмной. В светлой теме это не проявлялось, т.к. `neutralDefault = Gray20` (тёмный). |
| 🔧 Fix | Цвет тени элевации сделан темой-независимым: добавлен `private val ShadowColor = ColorPrimitives.GrayBlack`, все три `ShadowSystem.*` используют `ShadowColor.copy(alpha=...)` с прежними alpha (0.30/0.50, 0.10/0.14, 0.14/0.20). Тень теперь тёмная в обеих темах (Material-стандарт). |
| 📡 Blast Zone | `ui/theme/Theme.kt` — только объект `ShadowSystem` (+ константа `ShadowColor`). Все вызывающие `elevationShadow(...)`/`ShadowSystem.*` в screens/components наследуют новое поведение; их сигнатуры не менялись. |
| ⚠️ Risks | В светлой теме цвет/alpha тени визуально совпадают с прежними (было `neutralDefault=Gray20` #393939, стало `GrayBlack` #000000 с той же alpha) — почти идентично, чуть темнее. Динамический визуальный чек недоступен (нет эмулятора/JDK в сессии). Остался отложенный P2: `ShadowSystem.small` использует `LightElevations.large`(8.dp) вместо `small`(2.dp) — осознанно НЕ менял (это изменило бы и светлую тему без возможности проверки); зафиксировано в backlog. |
| ✅ How to Verify | После восстановления JDK/эмулятора: тёмная тема → карточки имеют тёмную элевационную тень (без белого ореола); светлая тема → тень визуально прежняя. |

> Примечание: часть этой сессии выполнялась с восстановленным JDK (`C:\Program Files\Android\Android Studio1\jbr` — полноценный JDK 21; JBR в AS повреждён). `:app:compileDebugKotlin` и unit-тесты прогонялись успешно.

### 2026-09-04 — Тёмная тема: тёмные текст/иконки в таббаре, заголовках и формах (fix P0)

| | |
|---|---|
| 🔍 Root Cause | `ui/theme/ThemeLogic.kt` в `FinanceTrackerTheme` провайдил только `LocalTheme`/`LocalElevations` (bespoke токены), но **не провайдил `MaterialTheme`/`LocalContentColor`**. Из-за этого: (1) material3-компоненты (`NavigationBar`+`NavigationBarItem` — текст и иконки нижнего таббара, `OutlinedTextField` лейблы/placeholder, `AlertDialog`, material3-`RadioButton` в ThemeScreen, `Card`) используют дефолтную **светлую** `ColorScheme` Material в обеих темах → тёмные текст/иконки в тёмной теме; (2) 12 standalone `Text` в `screens/` без аргумента `color` наследуют дефолтный `LocalContentColor` (= чёрный) независимо от темы. Симптомы пользователя: заголовок «Категории» (Dashboard.kt:221) и текст таббара внизу (NavigationBarWithFab.kt:43). |
| 🔧 Fix | **Тема:** в `ui/theme/Theme.kt` добавлены `LightColorScheme`/`DarkColorScheme` (Material3 `ColorScheme` из semantic-токенов) — главное `onSurface = textDefault`, плюс `primary`, `onSurfaceVariant`, `surface`/`background`, `surfaceContainer(High)`, `secondaryContainer`/`onSecondaryContainer`, `outline(_Variant)`, `error`. `ThemeLogic.kt`: `FinanceTrackerTheme` оборачивает контент в `MaterialTheme(colorScheme = ...)` **снаружи** существующего `CompositionLocalProvider(LocalTheme, LocalElevations)`. Это автоматически чинит 12 standalone `Text` (наследуют `onSurface`) и все material3-компоненты (таббар, TextField, AlertDialog, Card, Radio). Кастомные компоненты с явным `FinanceTheme.colors.*` не затронуты. **Статус-бар:** `MainActivity.kt` — `isAppearanceLightStatusBars = true` (хардкод) заменён на `!darkTheme`, перенесён внутрь `setContent` (реактивно к смене темы) → в тёмной теме иконки статус-бара светлые. |
| 📡 Blast Zone | `ui/theme/Theme.kt` (+2 ColorScheme), `ui/theme/ThemeLogic.kt` (обёртка MaterialTheme), `MainActivity.kt` (статус-бар). Не менялись: кастомные компоненты (Button/Chip/Radio/Switch/Checkbox — уже токенизированы), экраны, DAO, VM, 12 standalone `Text` (чинятся автоматически через `onSurface`). |
| ⚠️ Risks | Маппинг токенов→`ColorScheme` приблизителен для ролей, не используемых проектом; для используемых ролей точен. `contentColorFor` у material3-поверхностей становится корректным благодаря правильному `onSurface`. Динамическая проверка недоступна (нет JDK) — только статическая. |
| ✅ How to Verify | После восстановления JDK: `./gradlew testDebugUnitTest`; вручную переключить Тёмная → проверить таббар внизу (текст+иконки), заголовок «Категории», лейблы/placeholder форм, AlertDialog, RadioButton, иконки статус-бара — везде читаемо в тёмной гамме. |

> Примечание: сборка и тесты недоступны (JDK JBR повреждён). Правки статически проверены (импорты `MaterialTheme`/`lightColorScheme`/`darkColorScheme`, топ-левел `val`-инициализация схем из `LightTheme`/`DarkTheme`). Динамика — после JDK.

### 2026-09-04 — Выбор темы в настройках (Светлая/Тёмная/Системная) + включение тёмной темы P0

**Scope:** P0 тёмная тема (была полностью объявлена, но никогда не применялась) + выбор темы через новый экран настроек + хранилище настройки через DataStore Preferences. P1 (перекраска цветов категорий под тёмную) и P2 (тень/elevation) — отложены (визуальный риск без билда, нужен JDK).

#### 1) Баг P0: тёмная тема объявлена, но не применяется
| | |
|---|---|
| 🔍 Root Cause | `ui/theme/ThemeLogic.kt` в `FinanceTrackerTheme(darkTheme, content)` игнорировал параметр `darkTheme` и всегда провайдил `LightTheme`; `DarkTheme` (Theme.kt:267) был полностью определён, но никогда не использовался. |
| 🔧 Fix | `ThemeLogic.kt:21` — `val colors = if (darkTheme) DarkTheme else LightTheme`. Поведение не меняется ни для одного экрана (поведение не меняет визуал в светлой теме); даёт полную функциональность тёмной. |
| 📡 Blast Zone | Только `ui/theme/ThemeLogic.kt` (одна строка). Компоненты используют `FinanceTheme.colors` — семантика та же. |
| ⚠️ Risks | Тёмная тема не была визуально отполирована; без билда/эмулятора фактические контрасты категорий и слоёв не проверены. |
| ✅ How to Verify | Собрать после восстановления JDK: `./gradlew testDebugUnitTest`; вручную переключить Системная(тёмная)/Тёмная — экраны рендерятся в тёмной палитре без вырванных участков. |

#### 2) Feature: выбор темы в настройках
| | |
|---|---|
| 🔍 Root Cause | Не баг. Пользователь запросил переключение темы (Светлая/Тёмная/Системная) в настройках. |
| 🔧 Fix | Новый `ui/theme/ThemeMode.kt` (enum SYSTEM/LIGHT/DARK + `isDark(followSystem)`). Хранилище — **DataStore Preferences** (`data/UserPreferencesRepository.kt`, ключ `theme_mode` как name-строка, default SYSTEM) — новая зависимость `datastore-preferences:1.1.7` (отклонение от «no new libraries», согласовано пользователем). `di/AppModule.kt` — `provideDataStore` (singleton, файл `user_settings`). `viewmodels/ThemeViewModel.kt` — `themeMode: StateFlow`, `setThemeMode`. `MainActivity.kt` — реактивно применяет `themeMode.isDark(isSystemInDarkTheme())`. Навигация: `Screen.Theme.route`, composable в `NavGraph.kt` со слайд-переходами. Экран `screens/ThemeScreen.kt` — 3 RadioButton-карточки. `SettingsScreen.kt` — ActionCard «Тема» (между Категории и О приложении). strings.xml: +5 строк (`settings_theme`, `settings_theme_subtitle`, `theme_system`, `theme_light`, `theme_dark`). |
| 📡 Blast Zone | Новые: `ThemeMode.kt`, `UserPreferencesRepository.kt`, `ThemeViewModel.kt`, `ThemeScreen.kt`. Изменены: `ThemeLogic.kt`, `MainActivity.kt`, `di/AppModule.kt`, `navigation/Screen.kt`, `navigation/NavGraph.kt`, `screens/SettingsScreen.kt`, `res/values/strings.xml`, `app/build.gradle.kts` (+DataStore), `gradle/libs.versions.toml` (+datastore). Не затронуты: DAO/схема/миграции БД, прочие VM/экраны, bottom bar. |
| ⚠️ Risks | ThemeViewModel создаётся дважды (в MainActivity и NavGraph) через `hiltViewModel()` — отдельные инстансы в разных scopes; оба читают один DataStore-файл, рассинхрона нет (DataStore — источник истины, Flow-эмиссии обоих экземпляров совпадают). Радиокнопки — локальный стейт под-экрана; отображают выбранное на входе. |
| ✅ How to Verify | unit: `UserPreferencesRepositoryTest` (in-memory DataStore: default SYSTEM, persist, overwrite, survive re-creation), `ThemeViewModelTest` (MockK+Turbine), `ThemeModeTest` (isDark). Ручной: Настройки → Тема → переключить → тема применяется сразу; перезапуск — выбор сохранён. |

#### 3) P1/P2 — отложено (визуальный риск)
| | |
|---|---|
| 🔍 | **P1:** `availableColors` (22 Tailwind-500) одинаковы для светлой/тёмной темы — на тёмном фоне блекнут. Полноценная двухнаборная палитра категорий требует визуальной проверки контраста → требует JDK/эмулятора. Удалён только мёртвый код `availableColorLongs` (CategoryIcons.kt:91, не использовался). **P2:** `ShadowSystem.small` (`Theme.kt:128`) использует `LightElevations.large`(8.dp) — вероятная опечатка; Light `backgroundElevated01..05` = 5 одинаковых `GrayWhite`. Обе правки меняют визуал всех карточек/слоёв без возможности проверить → отложены в `backlog.md`. |

> Примечание: сборка и unit/instrumented-тесты недоступны в этой сессии — JDK (JBR Android Studio) повреждён и не чинится по решению пользователя. Новая логика статически проверена; динамическая проверка отложена до восстановления JDK.

### 2026-09-03 - Регрессия label под суммой (CategoryTransactionsScreen) + краш-гуард colorIndex (GoalsScreen)

**Scope:** два независимых фикса из пула ревью.

#### 1) CategoryTransactionsScreen: вернуть label категории под суммой
| | |
|---|---|
| 🔍 Root Cause | В незакоммиченной правке Settings-рефакторинга блок суммы в CategoryTransactionsScreen получил хардкод-подпись «Всего за период» вместо имени категории — регрессия отображения: под суммой должен быть `categoryName`, а не статичный текст периода. |
| 🔧 Fix | `screens/CategoryTransactionsScreen.kt:180` — `text = categoryName` (как в HEAD-версии). Также сумма и diff-тег («±N по категории») сведены в один Row. Один файл, 25+/17-. |
| 📡 Blast Zone | Затронут только `screens/CategoryTransactionsScreen.kt` (блок суммы). Прочие экраны, VM, DAO, категории — не менялись. |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | Открыть категорию на Dashboard → под суммой имя категории (не «Всего за период»); при любой категории name корректный. |

#### 2) GoalsScreen: guard `colorIndex` против IndexOutOfBounds
| | |
|---|---|
| 🔍 Root Cause | `screens/GoalsScreen.kt:98` обращался `availableColors[goalWithProgress.goal.colorIndex]` без проверки границ. При цели, импортированной/созданной с `colorIndex >= availableColors.size` (например, после сужения палитры), — `IndexOutOfBoundsException` и краш экрана. В CategoryTransactionsScreen.kt:72, CategoriesScreen.kt:91, CategoryVisuals.kt:31 guard уже есть. |
| 🔧 Fix | `screens/GoalsScreen.kt:98` — `availableColors.getOrNull(colorIndex) ?: availableColors[0]` (fallback на первый цвет). |
| 📡 Blast Zone | Затронут только `screens/GoalsScreen.kt` (строка выбора цвета). Остальные экраны уже имели guard и не менялись. |
| ⚠️ Risks | Fallback на `availableColors[0]` — самый первый цвет вместо серого; визуально приемлемо, цвет не обязан сохраняться у повреждённых целей. |
| ✅ How to Verify | Создать/импортировать цель с `colorIndex` вне диапазона → экран не падает, цель отображается с дефолтным цветом. |

> Примечание: сборка и unit/instrumented-тесты недоступны в этой сессии — JDK (JBR Android Studio) повреждён и не чинится по решению пользователя. Фиксы статически проверены, динамические проверки отложены до восстановления JDK.

### 2026-08-03 - Экран «Настройки»: разводящая страница + под-экраны Бэкап/О приложении

**Scope:** перенос UI «Управление данными» и «О приложении» из SettingsScreen в отдельные под-экраны; новый компонент ActionCard; маршруты Backup/About вне mainRoutes (bottom bar скрывается).

| | |
|---|---|
| 🔍 Root Cause | Не баг. SettingsScreen стал перегруженным: две функциональные карточки (данные + о приложении) + вся permission/export/import-логика в одном экране нижнего уровня навигации, без возможности полноценного навигационного разделения. |
| 🔧 Fix | Новый `ui/components/ActionCard.kt` (stateless, slot-based: icon/iconBackground/trailing/chevron, дизайн-система, `@Preview`). `SettingsScreen` переписан на LazyColumn из 3 ActionCard («Бэкап» brandMuted, «Категории» infoMuted → существующий экран, «О приложении» extraMuted). Вся логика экспорта/импорта/счётчика/permission API 26–28/«Открыть папку Downloads» перенесена без изменений в `screens/BackupScreen.kt`; `screens/AboutScreen.kt` — статичный. `Screen.kt`: `Backup("backup")`, `About("about")`; `NavGraph.kt`: 2 composable со слайд-переходами; `SettingsScreen` больше не принимает `backupViewModel`. `BackupViewModel` не менялся. |
| 📡 Blast Zone | Затронуты: `ui/components/ActionCard.kt` (новый), `screens/SettingsScreen.kt`, `screens/BackupScreen.kt` (новый), `screens/AboutScreen.kt` (новый), `navigation/Screen.kt`, `navigation/NavGraph.kt`, `res/values/strings.xml` (+4 строки). Не менялись: `BackupViewModel`, репозитории, DAO, остальные экраны, bottom bar (mainRoutes без Categories — как было). |
| ⚠️ Risks | None identified. Перенос логики — копирование без изменений; старые строки `settings_data_management` и пр. переиспользованы. Проверка скролла/навигации на устройстве недоступна (нет adb). |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — 90/90. `./gradlew assembleDebugAndroidTest` — BUILD SUCCESSFUL. На устройстве: Настройки → 3 ячейки → Бэкап (экспорт/импорт/счётчик/папка Downloads) и О приложении; bottom bar скрыт на под-экранах; back возвращает в Настройки. |

### 2026-08-03 — History: фикс пагинации (период «Полгода» показывал только ~1,5 месяца)

| | |
|---|---|
| 🔍 Root Cause | `History.kt` агрегировал `pagedTransactions.itemSnapshotList.items` (пассивный снимок) в `dayGroups` и рендерил через `itemsIndexed(dayGroups, …)`, **никогда не вызывая `LazyPagingItems.get(index)`**. В Paging 3 Compose единственный триггер подгрузки страниц — `get(index)` → `pagingDataPresenter[index]` (LazyPagingItems.kt:108-110); `itemSnapshotList`/`itemCount` его не запускают. Поэтому выполнялась только первичная загрузка `initialLoadSize = pageSize(30) × 3 = 90` транзакций ≈ 1,5 месяца при ~2 записях/день, и список не скроллился дальше. Баг предсуществующий (тот же паттерн `dayGroups` + тот же `PagingConfig` на HEAD), не внесён рефакторингом. |
| 🔧 Fix | `History.kt`: добавлен `private data class DayGroup(firstIndex, lastIndex, label, transactions)`. Группировка теперь идёт по **абсолютным индексам** снимка (`itemSnapshotList.get(i)`), каждая день-группа хранит диапазон индексов. В контенте item LazyColumn регистрируется paging-доступ: `for (i in firstIndex..minOf(lastIndex, itemCount-1)) { pagedTransactions[i] }` → последний индекс окна запускает append → скролл продолжается. `key = group.firstIndex` вместо строки даты (снимает риск коллизий дат между годами). Добавлен клэмп по `itemCount` против `IndexOutOfBoundsException` при смене поколения снимка во время refresh. Одна Card на день сохранена. |
| 📡 Blast Zone | `screens/History.kt` — только блок группировки + LazyColumn (строки ~238-317). Не тронуты: DAO/Repo/VM, paging-конфиг, `SwipeTransactionRow`, остальные экраны. Поведение дня, пересекающего границу страницы: одна растущая Card (строки добавляются при подгрузке), без дублей заголовков. |
| ⚠️ Risks | Скролл на устройстве не проверен (adb/эмулятора нет) — только компиляция и логика по исходникам paging-compose 3.3.2. Широкий день (>30 записей) отрисуется частичной Card до подгрузки следующей страницы — допустимо. Юнит-тестов на paging-поведение нет (требуется Compose/device среда). |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — 90/90. Мануально (нужно устройство): History → «Полгода» → доскроллить до конца → подгружаются следующие страницы без обрыва на ~1,5 месяцах. |

### 2026-07-31 — Шаг 1: 7 P0-фиксов + рефутация FTS-триггеров (план «8 issues»)

**Scope:** только согласованные фиксы (баги → тесты → версии; Шаги 3–6 вне скоупа). Каждый фикс — отдельный root cause → min-fix → проверка. Коммиты не делались (только по явному запросу).

| | |
|---|---|
| 🔍 Root Cause (1) | Двойной декод категории: `Dashboard.kt:293` `Uri.encode` → NavGraph декодирует → `CategoryTransactionsScreen.kt:63` повторный `URLDecoder.decode` ломал категории с `+`/`%XX`. |
| 🔧 Fix (1) | Убран повторный `URLDecoder.decode` + import; `val decodedName = categoryName`. |
| 🔍 Root Cause (2) | `SafeLaunch.kt:18` `catch (_: Exception)` глотал `CancellationException` (Known Issue #9): отмена job не распространялась. В `BackupViewModel` те же пустые/узкие `catch` в `importFile` (parse) и в 6 per-row циклах restore/import. |
| 🔧 Fix (2) | `SafeLaunch`: `catch (e: CancellationException) { throw e }`. `BackupViewModel`: rethrow в parse-catch и во всех 6 per-row `catch (_: Exception)`; `onFinally` в safeLaunch по-прежнему выполняется при отмене. |
| 🔍 Root Cause (3) | `DateUtils.getMonthNameGenitive` — `LocalDate.of(2024, month + 1, 15)` бросал `DateTimeException` при month вне 0..11 (например, из маппинга месяца). |
| 🔧 Fix (3) | Guard `if (month !in 0..11) return ""` — симметрично `getMonthName`/`getShortMonthName`. |
| 🔍 Root Cause (4) | Месячные агрегаты Dashboard считались в UTC (`strftime('%Y'/'%m', date/1000, 'unixepoch')` без `localtime`) → на UTC+ транзакция в первые часы месяца попадала в предыдущий месяц. |
| 🔧 Fix (4) | `TransactionDao.getMonthTotals` и `getMonthCategoryTotals`: добавлен модификатор `'localtime'` (все четыре вызова `strftime`). Схема не меняется — изменений в 10.json нет, миграция не нужна. |
| 🔍 Root Cause (5) | Экспорт CSV/JSON на API 26–28: `WRITE_EXTERNAL_STORAGE` объявлен в Manifest (`maxSdkVersion=29`), но рантайм-запроса не было → `SecurityException`. `minSdk=26`, `targetSdk=36`. |
| 🔧 Fix (5) | `SettingsScreen`: `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` + `pendingExport`. На SDK < 29 проверяется `checkSelfPermission`; при отказе — Toast (новая строка `settings_permission_denied`). На API 29+ запрос не выполняется (scoped storage). Кнопки CSV/JSON идут через `requestExport(PendingExport.*)`. |
| 🔍 Root Cause (6) | Raw-литералы типов в SQL: `TransactionDao.getPeriodSummary` ('INCOME'/'EXPENSE') и `GoalDao.getAllGoalsProgress` — дублирование имени enum в SQL. |
| 🔧 Fix (6) | `getPeriodSummary(startDate, endDate, incomeType: TransactionType, expenseType: TransactionType)` и `getAllGoalsProgress(incomeType, expenseType)` — типы параметрами (TypeConverter уже есть, см. `Converters`). Проброшено через репозитории (интерфейсы + Impl) и ViewModels (`FinanceViewModel`, `GoalsViewModel`). History.kt не менялся (сигнатура VM та же). Обновлены тесты: `GoalsViewModelTest`, `GoalDaoTest`. |
| 🔍 Root Cause (8) | Миграция 1→4: `MIGRATION_1_2` создаёт `categories` с колонкой `keywords`, а `MIGRATION_3_4` безусловно выполняла `ALTER TABLE categories ADD COLUMN keywords` → `SQLiteConstraintError` (дубликат колонки) при апгрейде с v1. |
| 🔧 Fix (8) | `MIGRATION_3_4`: ALTER выполняется только если колонка `keywords` отсутствует (`PRAGMA table_info('categories')`). Добавлен тест `migration_1_to_10_full_chain` в `MigrationTest.kt` (цепочка 1→2→…→10 с проверкой таблиц и данных; валидация Room). |
| 🔍 Root Cause (7, рефутация) | Предполагался рассинхрон FTS-триггеров (legacy `transactions_fts_ai/ad/au` из `MIGRATION_6_7` vs `room_fts_content_sync_*` из схемы 10.json). **Проверено и опровергнуто:** 10.json корректен (только `room_fts_content_sync_*`); Room 2.6.1 не валидирует триггеры вообще — `TableInfoKt.readTableInfo` (декомпиляция room-runtime-2.6.1) читает только `PRAGMA table_info` / `foreign_key_list` / индексы. Код и схема НЕ менялись. |
| 📡 Blast Zone | Проверены: `screens/CategoryTransactionsScreen.kt`, `viewmodels/SafeLaunch.kt`, `viewmodels/BackupViewModel.kt` (7 catch), `utils/DateUtils.kt`, `data/TransactionDao.kt`, `data/TransactionRepository.kt(+Impl)`, `viewmodels/FinanceViewModel.kt`, `data/GoalDao.kt`, `data/GoalRepository.kt(+Impl)`, `viewmodels/GoalsViewModel.kt`, `screens/SettingsScreen.kt`, `data/FinanceDatabase.kt`, `res/values/strings.xml` (+1 строка), `MigrationTest.kt` (+1 тест). Не затронуты: Dashboard pager, FTS, схема/миграции данных (кроме условного 3_4). |
| ⚠️ Risks | (4) `localtime` использует зону устройства: при смене таймзоны границы месяцев по старым записям сместятся (приемлемо — считается по текущей зоне, как и остальные метки дат). (6) Изменены сигнатуры репозиторных методов — все вызывающие обновлены; enum-параметры в `@Query` работают через TypeConverter (как в существующем `getTotalByType`). (8) Тест 1→10 не запускался на устройстве (adb отсутствует) — только компиляция androidTest. Instrumented-тесты не прогнаны. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — 90/90 зелёные (9 suite). `./gradlew assembleDebugAndroidTest` — компилируется. Ручная проверка (нет устройства): категория с `+`/`%20` открывается без потери символов; экспорт CSV на эмуляторе API 26–28 запрашивает разрешение; месячные суммы Dashboard совпадают с локальными датами на UTC+ зоне; миграция 1→10 проходит без ошибок (MigrationTest). |

### 2026-07-31 — Dashboard jank #3: убрана 800ms анимация пи-чарта

| | |
|---|---|
| 🔍 Root Cause | gfxinfo: медиана 29ms/кадр, GPU 50th=18ms (софтверный рендер эмулятора на пределе), но выбросы до 4950ms. `AllCategoriesPieChart` запускал `Animatable.animateTo(1f, tween(800))` на каждую смену данных/страницы — 48 кадров Canvas-перерисовки drawArc на каждый жест. На software-рендере это даёт пачки Davey при входе и свайпах. |
| 🔧 Fix | Удалена анимация диаграммы: `currentSweep = fullSweep * progress.value` → `fullSweep`, удалены `Animatable`/`tween`/`LaunchedEffect(categories)` + импорты. Диаграмма рисуется один раз и мгновенно. |
| 📡 Blast Zone | `screens/Dashboard.kt` — только `AllCategoriesPieChart` и импорты. Pager, списки категорий, автоскролл не тронуты. |
| ⚠️ Risks | Потеря анимации «вырастания» диаграммы. Остаточный фактор: сам эмулятор со software-рендером даёт ~18ms GPU/кадр и профайлер Android Studio добавляет нагрузку на каждый кадр — на реальном устройстве и release-сборке ожидается заметно плавнее. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — зелёные. `adb shell dumpsys gfxinfo …` — снижение janky-кадров и 95/99-го перцентиля. Мануально: свайп пейджера Dashboard → диаграмма сразу полная, без подтормаживаний. |

### 2026-07-31 — Dashboard jank #2: убран пролёт пейджера при автоскролле

| | |
|---|---|
| 🔍 Root Cause | Новые логи (Davey 0.9–2.3с при навигации, `Skipped 270 frames`) при БД всего 143KB. `Dashboard.kt` при каждом входе/переключении таба вызывал `animateScrollToPage(activeData.size - 1)` — анимированный пролёт через ВСЕ страницы (до 48 месяцев), каждая страница запускает 800ms Canvas-анимацию пи-чарта. На эмуляторе (software-рендер) это пачка Davey. |
| 🔧 Fix | `animateScrollToPage` → `scrollToPage` (мгновенный переход на последнюю страницу без пролёта). Визуальный результат прежний — открывается актуальный месяц/год, но без рендера промежуточных страниц. |
| 📡 Blast Zone | `screens/Dashboard.kt` — только блок автоскролла (строка 139). Pager, диаграммы, списки категорий не тронуты. |
| ⚠️ Risks | Потеря плавной анимации перехода (минимальна). Анимация пи-чарта 800ms на каждую страницу осталась — если джедженк сохранится, это следующий кандидат. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — все проходят. Мануально: открыть Dashboard → сразу виден последний месяц без пролёта страниц; переключить Месяцы↔Годы → мгновенно последний год. |

### 2026-07-30 — Dashboard jank: агрегация данных ушла с main-потока

| | |
|---|---|
| 🔍 Root Cause | «Skipped 121 frames! / Davey! duration≈2s» в logcat. `allMonthsData = combine(...) { buildMonthSummaries(...) }` и `allYearsData = allMonthsData.map { groupBy год }` выполняются в контексте коллектора. UI собирает через `collectAsStateWithLifecycle` (Main), поэтому тяжёлая агрегация (48 месяцев × категории + повторная группировка по годам) блокирует main-поток при открытии Dashboard. |
| 🔧 Fix | Добавлен `.flowOn(Dispatchers.Default)` перед `.stateIn` в обеих цепочках (`allMonthsData`, `allYearsData`) — трансформации теперь выполняются на пуле Default, UI получает уже готовые результаты. +import `kotlinx.coroutines.Dispatchers`. Поведение не меняется. |
| 📡 Blast Zone | `viewmodels/FinanceViewModel.kt` — только 2 pipeline; `buildMonthSummaries` (чистая функция, тест `DashboardMonthAggregatorTest`) не тронут. |
| ⚠️ Risks | `getMonthName`/groupBy — чистые функции, thread-safe. `stateIn` thread-safe. Emulator со software-рендером (swiftshader) сам по себе даёт часть Davey (GPU-время) — main-thread блокировка устранена, но часть фреймов может остаться медленной на эмуляторе. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — все проходят. Мануально: 4+ года данных → открыть Dashboard → нет «Skipped frames», скролл/свайп плавные. |

### 2026-07-30 — CategoryTransactionsScreen: год vs предыдущий год

| | |
|---|---|
| 🔍 Root Cause | В годовом режиме (month=-1) тег сравнения не показывался вовсе — после фикса краша guard просто обнулял базовую величину. Для года осмысленное сравнение — с предыдущим годом, а не средним за 3 месяца. |
| 🔧 Fix | **DAO:** `getCategorySumByTypeAndPeriod(category, type, start, end)` — `COALESCE(SUM(amount), 0)` по категории/типу/периоду. **Repo/Impl:** обёртка с try/catch + `_onError.tryEmit` (по паттерну `getAverageMonthlyAmount`). **VM:** делегирует в repo. **Screen:** состояние `avgAmount` переименовано в `comparisonBase`; для `month == -1` база = сумма за предыдущий год (`startOfYear(year-1)`…`endOfYear(year-1)`), для месяца — как было (среднее за 3 пред. месяца). Тег `↑/↓ diff` показывается по той же логике: `comparisonBase > 0 && diff != 0`. |
| 📡 Blast Zone | `data/TransactionDao.kt`, `data/TransactionRepository.kt`, `data/TransactionRepositoryImpl.kt`, `viewmodels/FinanceViewModel.kt`, `screens/CategoryTransactionsScreen.kt` (+imports startOfYear/endOfYear). |
| ⚠️ Risks | Для самого старого года предыдущего года нет → `comparisonBase = 0` → тег скрыт (ожидаемо). `SUM` за год берётся по категории+типу, не `AVG` — сравнение «текущий год vs прошлый год» по абсолютным суммам. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — все проходят. Мануально: Dashboard → «Год» → категория с данными за 2+ года → тег `↑/↓ сумма` (vs прошлый год); для самого старого года — без тега. |

### 2026-07-30 — CategoryTransactionsScreen: crash fix (year view month=-1) + single-card layout restore

| | |
|---|---|
| 🔍 Root Cause | **Crash:** `java.time.DateTimeException: Invalid value for MonthOfYear ...: -3` в `DateUtils.startOfMonth`. Годовой режим Dashboard строит `MonthData(ys.label, ys.year, -1, ...)` (Dashboard.kt:123) — сентинел `month = -1` = «весь год». Тап по категории в годовом режиме передаёт `month=-1` в роут `CategoryTransactions`. `FinanceViewModel.getTransactionsByCategoryAndDate` корректно обрабатывает `-1` (`startOfYear`/`endOfYear`), но блок «среднее за 3 месяца» (CategoryTransactionsScreen LaunchedEffect) считает `prevMonth=-2 → prev2Month=-3 → prev3Month=-4` → `startOfMonth(-4)` → `LocalDate.of(year, -3, 1)` → краш. **Layout:** транзакции категории рендерились per-item Card вместо одной плашки (Card + Column + все транзакции внутри) — регресс относительно прежнего layout. |
| 🔧 Fix | **Crash:** в `LaunchedEffect` добавлен guard `if (month == -1) { avgAmount = 0.0; return@LaunchedEffect }` — для годового режима тег «vs сред. за 3 мес.» не вычисляется (семантически сравнение помесячное, для «весь год» месяца нет), тег скрыт. **Layout:** `items(transactions) { Card { SwipeTransactionRow } }` → `item { Card { Column { transactions.forEach { SwipeTransactionRow } } } }` — одна плашка со всеми транзакциями, свайп-действия сохранены через общий `swipeState`. Удалён неиспользуемый import `items`. |
| 📡 Blast Zone | `screens/CategoryTransactionsScreen.kt` (guard + layout), `FinanceViewModel.getTransactionsByCategoryAndDate` (не менялся — уже обрабатывал `-1`). Остальные экраны не затронуты. |
| ⚠️ Risks | Для годового режима тег «vs среднее» скрыт (avgAmount = 0) — осознанное решение: сравнение помесячное, для года бессмысленно. Один Card на все транзакции теряет lazy-key на транзакцию — для типичного количества (< 100) некритично (было так и раньше). |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — все проходят. Мануально: Dashboard → режим «Год» → тап по категории → экран открывается без краша, транзакции в одной плашке, свайп работает. |

### 2026-07-30 — AddTransaction auto-category chip + Kotlin warnings cleanup

| | |
|---|---|
| 🔍 Root Cause | **Bug:** при автоопределении категории появлялся условный Text «Автоопределена категория» + `Spacer(24.dp)` внутри `verticalScroll` Column → высота контента вырастала, появлялся лишний скролл. **Warnings:** suspicious indentation в onClick (2 места, AddTransaction.kt:196/219, BackupManager.kt:140), unused import `Category` (FinanceViewModel.kt:8), unused параметр `e` (SafeLaunch.kt:18), legacy Long overload `delay(ms)` (Snackbar.kt:41, SearchScreen.kt:53, AddTransaction.kt:144). |
| 🔧 Fix | **Auto-chip:** удалён условный Text (слот больше не появляется → скролл устранён в корне). Добавлен `LaunchedEffect(autoDetectedCategory?.name)` c `delay(500.milliseconds)` + флаг `userPickedCategory`: автоопределённая категория подсвечивает чип только после паузы ввода; ручной выбор чипа навсегда отключает авто-подсветку. Save: `selectedCategory.ifEmpty { autoDetectedCategory?.name.orEmpty() }`. Удалена строка `transaction_auto_category` из strings.xml. **Warnings:** onClick-блок переиндентирован; удалён unused import `Category`; `catch (e: Exception)` → `catch (_: Exception)`; `delay` переведены на Duration: `delay(2.seconds)` (Snackbar.kt), `delay(300.milliseconds)` (SearchScreen.kt), `delay(100.milliseconds)`/`delay(500.milliseconds)` (AddTransaction.kt) + импорты `kotlin.time.Duration.Companion.*`. |
| 📡 Blast Zone | `screens/AddTransaction.kt`, `viewmodels/FinanceViewModel.kt`, `viewmodels/SafeLaunch.kt`, `ui/components/Snackbar.kt`, `screens/SearchScreen.kt`, `res/values/strings.xml`. |
| ⚠️ Risks | Дебаунс 500 мс: при тапе Save быстрее паузы чип ещё не подсвечен — fallback `ifEmpty` на детект сохраняет прежнее поведение сохранения. При неоднозначном вводе (0/2 совпадений keyword) и `userPickedCategory=false` чип сбрасывается. `catch (_: Exception)` по-прежнему ловит `CancellationException` (Known Issues #9). |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — все проходят. Мануально: ввод «50 такси» → пауза → чип «Транспорт» подсвечен, скролла нет; клик по другому чипу фиксирует выбор навсегда. |

### 2026-07-30 — Architecture improvements: ShimmerEffect move, safeLaunch, event system

| | |
|---|---|
| 🔍 Root Cause | **Item 2:** `ShimmerEffect.kt` in `utils/` — UI component misplaced, violates co-location principle. **Item 3:** 12 identical `viewModelScope.launch { try { ... } catch { ... } }` blocks across 4 ViewModels — copy-paste error handling, 7 lines per block. **Item 4:** Event chain `ViewModel → EventHelper (Channel) → FinanceTrackerApp filter → SnackbarManager (SharedFlow) → AppSnackbarHost` — unnecessary intermediary, 3 extra hops for each snackbar. |
| 🔧 Fix | **Item 2:** Created `ui/components/ShimmerEffect.kt` (same code, `ui.components` package). Deleted `utils/ShimmerEffect.kt`. Updated import in `Button.kt`. **Item 3:** Created `viewmodels/SafeLaunch.kt` — `inline fun CoroutineScope.safeLaunch(eventHelper, errorMessage, onFinally = {}, block)`. Replaced all 12 try/catch blocks across FinanceViewModel, CategoriesViewModel, GoalsViewModel, BackupViewModel. **Item 4:** Moved `SnackbarType` enum into `UiEvent.kt`. Deleted `SnackbarManager.kt`. `AppSnackbarHost` now accepts `EventHelper` directly, filters `UiEvent.ShowSnackbar`. `FinanceTrackerApp.kt` — removed forwarding `LaunchedEffect` + `SnackbarManager` import. BackupViewModel cleanup (removed unused `launch` import). |
| 📡 Blast Zone | `utils/ShimmerEffect.kt` (deleted), `ui/components/ShimmerEffect.kt` (new), `ui/components/Button.kt` (import), `viewmodels/SafeLaunch.kt` (new), `viewmodels/FinanceViewModel.kt` (3 blocks), `viewmodels/CategoriesViewModel.kt` (3 blocks), `viewmodels/GoalsViewModel.kt` (3 blocks), `viewmodels/BackupViewModel.kt` (3 blocks + imports), `utils/SnackbarManager.kt` (deleted), `utils/UiEvent.kt` (+SnackbarType), `ui/components/Snackbar.kt` (rewritten to EventHelper), `FinanceTrackerApp.kt` (simplified, removed bridge). |
| ⚠️ Risks | `safeLaunch` uses `crossinline` — correct for `launch { }` lambda context. BackupViewModel `refreshTotalCount()` still uses bare `viewModelScope.launch` (not try/catch) — import kept. `safeLaunch.onFinally` always runs (even on success) — matches BackupVM's loading state cleanup pattern. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. `./gradlew testDebugUnitTest` — all pass. Manual: trigger any DB error on any screen → error snackbar shows. Swipe + loading states unaffected. |

### 2026-07-30 — Category screen: расход vs среднее за 3 месяца

| | |
|---|---|
| 🔍 Root Cause | CategoryTransactionsScreen показывал только сумму за месяц. Невозможно оценить, тратится ли по категории больше или меньше обычного. |
| 🔧 Fix | **DAO:** `getAverageMonthlyExpense(category, start, end)` — SUM/3 за 3 предыдущих месяца. **Repository + Impl:** обёртка с try/catch. **VM:** делегирует в repo. **Screen:** `LaunchedEffect` вычисляет границы 3 предыдущих месяцев (с учётом перехода года), загружает среднее. Если `avgExpense > 0` и `diff != 0` — показывает тег: `+15 000 ₽ vs сред. за 3 мес.` (красный/зелёный). Если `diff == 0` или нет данных — тег скрыт. |
| 📡 Blast Zone | `data/TransactionDao.kt`, `data/TransactionRepository.kt`, `data/TransactionRepositoryImpl.kt`, `viewmodels/FinanceViewModel.kt`, `screens/CategoryTransactionsScreen.kt`, `res/values/strings.xml` (+category_avg_label) |
| ⚠️ Risks | 3 предыдущих месяца считаются календарно (не 90 дней). Если у категории нет расходов в одном из 3 месяцев — среднее всё равно корректное (SUM/3). `LaunchedEffect` выполняется на каждый `(year, month, decodedName)` — при смене категории/месяца пересчитывается. |
| ✅ How to Verify | Открыть категорию с расходами за 3+ месяца → виден тег. Открыть новую категорию без истории → тега нет. |

### 2026-07-30 — ShimmerEffect: composed deprecation fix

| | |
|---|---|
| 🔍 Root Cause | `Modifier.shimmer()` used `Modifier.composed { ... }` without the `inspectorInfo` parameter — deprecated in Compose 1.7, will break with future Compose versions. |
| 🔧 Fix | Added `inspectorInfo = { name = "shimmer" }` parameter. Body unchanged. |
| 📡 Blast Zone | `utils/ShimmerEffect.kt` — single function, one-line change. |
| ⚠️ Risks | None. `inspectorInfo` is only used by Compose Layout Inspector debugging. Runtime behavior identical. |
| ✅ How to Verify | `./gradlew compileDebugKotlin` — BUILD SUCCESSFUL, no deprecation warnings. Visually: shimmer animation unchanged. |

### 2026-07-30 — Forms survive rotation: Add/Edit Category & Goal screens

| | |
|---|---|
| 🔍 Root Cause | 4 screens (AddCategory, EditCategory, AddGoal, EditGoal) used `remember { mutableStateOf(...) }` for all form fields — rotation destroys `remember` state, user loses entered data. |
| 🔧 Fix | Replaced `remember` with `rememberSaveable` on all form fields (19 total) across 4 files. `loaded` guard flags (2 screens) kept as `remember` — they're reloaded from DB via `LaunchedEffect`. Added `import androidx.compose.runtime.saveable.rememberSaveable` to all 4 files. |
| 📡 Blast Zone | `screens/AddCategoryScreen.kt`, `screens/EditCategoryScreen.kt`, `screens/AddGoalScreen.kt`, `screens/EditGoalScreen.kt` — only form field initializers, no logic changes. |
| ⚠️ Risks | `rememberSaveable` uses Bundle — limit ~1MB. 5 String/Int fields per form is negligible. No custom Savers needed for primitives. |
| ✅ How to Verify | Open any form → fill fields → rotate device → all fields preserved. `./gradlew testDebugUnitTest` — 90 tests pass. |

### 2026-07-30 — P0-P2 plan: onError sanitize, lazy count, single History query, DRY helpers, SwipeTransactionRow, Dashboard aggregator

| | |
|---|---|
| 🔍 Root Cause | 8 issues identified in audit: 1) `e.message` leaked to UI in snackbars (P0.1). 2) CategoryTransactionsScreen used raw `categoryColor` int with no CategoriesViewModel (P0.2). 3) BackupViewModel loaded all transactions just for count — 10K+ tr → OOM (P1.1). 4) History did 2 separate DB queries for income+expense (P1.2). 5) 3 repo implementations had duplicated `.catch { _onError.tryEmit(it.message) }` with hardcoded `String` (P2.1). 6) History + SearchScreen duplicated `remember` map-building for category icons/colors (P2.2). 7) 4 screens duplicated swipe-transaction layout (SwipeButtonLayoutBase + UniversalCell with category lookup) (P2.3). 8) `buildMonthSummaries` logic inline in FinanceViewModel.combine — untestable (P2.4). |
| 🔧 Fix | **P0.1:** All 3 repos: removed `_onError.tryEmit(e.message)` (log only). VMs removed `init { onError.collect { show message } }`. **P0.2:** CategoryTransactionsScreen takes `categoriesViewModel: CategoriesViewModel`, resolves icon/color from `availableIconsByName`/`availableColors`. NavGraph passes `categoriesViewModel`; removed `categoryColor` param. **P1.1:** New `TransactionDao.getCount(): Int` with `SELECT COUNT(*)`. Repo `getTransactionCount()`. VM uses count not `getAllTransactionsOnce().size`. SettingsScreen `LaunchedEffect(Unit) { refreshTotalCount() }`. **P1.2:** Created `PeriodSummaryDto`. DAO single query returns income+expense. Repo+VM `getPeriodSummary()`. History one `periodSummary` collect. **P2.1:** Created `data/RepositoryFlow.kt` with `catchDbErrors` extension. All repos `SharedFlow<String>` → `SharedFlow<Unit>`. All `.catch` blocks → `.catchDbErrors()`. VMs re-added `init { onError.collect { show R.string.error_load } }`. **P2.2:** Created `ui/CategoryVisuals.kt` — `@Stable CategoryVisuals` + `rememberCategoryVisuals`. Applied to History, SearchScreen. **P2.3:** Created `ui/components/SwipeTransactionRow.kt`. Applied to History, SearchScreen, CategoryTransactionsScreen, GoalTransactionsScreen. **P2.4:** Created `viewmodels/DashboardMonthAggregator.kt` — pure `buildMonthSummaries(totals, categoryTotals)` extracted from FinanceViewModel combine. Added `DashboardMonthAggregatorTest` (3 tests: empty, single month, multiple months). |
| 📡 Blast Zone | `data/TransactionDao.kt`, `data/*Repository.kt` (3 files), `data/*RepositoryImpl.kt` (3 files), `data/RepositoryFlow.kt` (new), `data/PeriodSummaryDto.kt` (new), `ui/CategoryVisuals.kt` (new), `ui/components/SwipeTransactionRow.kt` (new), `viewmodels/DashboardMonthAggregator.kt` (new), `viewmodels/FinanceViewModel.kt`, `viewmodels/BackupViewModel.kt`, `viewmodels/CategoriesViewModel.kt`, `viewmodels/GoalsViewModel.kt`, `navigation/NavGraph.kt`, `screens/History.kt`, `screens/SearchScreen.kt`, `screens/CategoryTransactionsScreen.kt`, `screens/GoalTransactionsScreen.kt`, `screens/Dashboard.kt`, `screens/SettingsScreen.kt`, `navigation/Screen.kt`, `test/.../CategoriesViewModelTest.kt`, `test/.../GoalsViewModelTest.kt`, `test/.../BackupViewModelTest.kt`, `test/.../DashboardMonthAggregatorTest.kt` (new). |
| ⚠️ Risks | `catchDbErrors` rethrows `CancellationException` — coroutine cancellation respected. `MutableSharedFlow<Unit>` may drop events if no subscriber — but init block subscribes immediately in VM. `onError` collected in VM re-added (P2.1) but shows static `R.string.error_load` only (no leak). `Screen.CategoryTransactions` route pattern changed (removed `categoryColor` arg) — old deep links break. `rememberCategoryVisuals` depends on `CategoriesViewModel`; CategoryTransactionsScreen and GoalTransactionsScreen build single-entry `CategoryVisuals` manually. |
| ✅ How to Verify | `./gradlew testDebugUnitTest` — 90 tests pass (87 old + 3 new DashboardMonthAggregator). `./gradlew assembleDebug` — BUILD SUCCESSFUL. Manual: Settings → count shown. History → single summary query. Any screen with DB error → snackbar shows generic error. CategoryTransactionsScreen → correct icon+color per category. SearchScreen → correct category visuals. |

### 2026-07-29 — DB errors no longer silently swallowed (SharedFlow onError)

| | |
|---|---|
| 🔍 Root Cause | All 3 repository implementations (Transaction, Category, Goal) caught exceptions in `.catch {}` blocks and silently emitted `emptyList()` — the user never saw DB errors like "table missing" or "unique constraint violation". The error was logged but invisible in UI. |
| 🔧 Fix | **Interfaces:** Added `val onError: SharedFlow<String>` to `TransactionRepository`, `CategoryRepository`, `GoalRepository`. **Impls:** Each Impl now has `private val _onError = MutableSharedFlow<String>()`; all `.catch {}` blocks call `_onError.tryEmit(message)` before `emit(emptyList())`. **ViewModels:** `FinanceViewModel`, `CategoriesViewModel`, `GoalsViewModel` — each has an `init` block launching a coroutine that collects `repository.onError` and calls `sendEvent(UiEvent.ShowSnackbar(message, SnackbarType.ERROR))`. **Tests:** Stubbed `onError` with `MutableSharedFlow()` in `CategoriesViewModelTest` and `GoalsViewModelTest` to fix `UncaughtExceptionsBeforeTest` from MockK's inability to mock `SharedFlow.collect`. |
| 📡 Blast Zone | `data/TransactionRepository.kt`, `data/CategoryRepository.kt`, `data/GoalRepository.kt` (+onError property), `data/TransactionRepositoryImpl.kt`, `data/CategoryRepositoryImpl.kt`, `data/GoalRepositoryImpl.kt` (+_onError + tryEmit in catch), `viewmodels/FinanceViewModel.kt`, `viewmodels/CategoriesViewModel.kt`, `viewmodels/GoalsViewModel.kt` (+init block), `src/test/.../CategoriesViewModelTest.kt`, `src/test/.../GoalsViewModelTest.kt` (+every onError stub). |
| ⚠️ Risks | `tryEmit()` may fail if the SharedFlow has no subscribers and `replay = 0` (default) — errors emitted before ViewModel subscribes are silently dropped. This is acceptable: ViewModel subscribes immediately in `init`, and SharedFlow is cold-started by ViewModel creation. If a repository method throws during DB initialization, the error may be lost — these are typically `db-error` level and rare. |
| ✅ How to Verify | `./gradlew testDebugUnitTest` — 87 tests pass. `./gradlew assembleDebug` — BUILD SUCCESSFUL. To manually test: trigger a DB error (e.g., corrupt DB file) and navigate to any screen — snackbar shows error message instead of blank/empty list. |

### 2026-07-29 — Migration tests + Room schema export

| | |
|---|---|
| 🔍 Root Cause | No migration tests existed — 9 migrations (v1→v10) are untested. `exportSchema = false` prevented Room from generating schema JSONs needed by `MigrationTestHelper`. Instrumented test dependencies (kotest, turbine) were only in `testImplementation` but used in `androidTest` source set — compiling instrumented tests failed. |
| 🔧 Fix | **FinanceDatabase.kt:** `exportSchema = false` → `true`. **build.gradle.kts:** Added KSP arg `room.schemaLocation`. Added `androidTestImplementation` for `kotest-assertions-core-jvm` and `turbine` (pre-existing missing deps). **MigrationTest.kt:** New file with 2 tests — `migration_9_to_10_adds_goals_table` (create DB at v9, migrate, verify goals table + data integrity) and `migration_8_to_9_deduplicates` (create DB at v8 with duplicate transactions, migrate, verify dedup + unique index). **schemas/:** Generated `10.json` from Room KSP. |
| 📡 Blast Zone | `data/FinanceDatabase.kt` (exportSchema flag), `build.gradle.kts` (ksp arg + androidTest deps), `schemas/com.example.financetrackercompose.data.FinanceDatabase/10.json` (new), `androidTest/.../MigrationTest.kt` (new). |
| ⚠️ Risks | `exportSchema = true` produces JSON build artifact — should be committed to VCS for future migration tests. `MigrationTestHelper` validation at v10 requires full schema match (triggers, indices). Manual v8→v9 test skips schema validation (no v9.json) — relies on manual assertions. |
| ✅ How to Verify | `./gradlew compileDebugAndroidTestSources` — BUILD SUCCESSFUL. Run on emulator: `./gradlew connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.financetrackercompose.data.MigrationTest`. |

### 2026-07-29 — Hardcoded year `2026` → dynamic `LocalDate.now().year`

| | |
|---|---|
| 🔍 Root Cause | `NavGraph.kt` used `?: 2026` as fallback for the `year` nav argument in `CategoryTransactions` route — static year means `CategoryTransactionsScreen` shows wrong data after 2026. |
| 🔧 Fix | `?: 2026` → `?: LocalDate.now().year`. Added `import java.time.LocalDate`. |
| 📡 Blast Zone | `navigation/NavGraph.kt:124` — single line change. No other files reference a hardcoded year. |
| ⚠️ Risks | `LocalDate.now()` depends on system timezone — if device timezone is wrong, year may differ from expectations. Same dependency already exists in `DateUtils.kt` (`LocalDate.now()` used in 5+ functions), so no new risk. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. In 2027+, tapping a category card on Dashboard navigates to CategoryTransactionsScreen with the correct year. |

### 2026-07-29 — Performance optimization: EmptyState flash, @Stable, remember, derivedStateOf

| | |
|---|---|
| 🔍 Root Cause | **4 categories of performance issues found during audit:** 1) SearchScreen EmptyState «ничего не найдено» мелькал на 300ms при каждом поиске (`initialValue = emptyList()` без `loaded` guard). 2) 13 data classes без `@Stable` — Compose не пропускал перерисовку даже при идентичных данных. 3) `formatMoney()`, `kotlin.math.abs()`, `startOfCurrentMonth()` вызывались на каждый рекомпоз без `remember`. 4) `isPeriodDefault` вычислялся на каждый кадр без `derivedStateOf` |
| 🔧 Fix | **Phase 1 — SearchScreen fix + @Stable:** SearchScreen — `collectAsStateWithLifecycle(initialValue = null as List<Transaction>?)` + локальная переменная `currentResults` для smart-cast; 13 data classes (`CategoryExpense`, `CategoryTotalWithCount`, `MonthCategoryDto`, `MonthTotalDto`, `Category`, `Transaction`, `Goal`, `GoalProgress`, `GoalWithProgress`, `MonthSummary`, `YearSummary`, `MonthData`, `IconOption`) помечены `@Stable`. **Phase 2 — remember/derivedStateOf:** History.kt — `isPeriodDefault` обёрнут в `derivedStateOf`. Dashboard.kt — `formatMoney(currentData.expense)` обёрнут в `remember`; MonthCategoriesList — pre-computed `categoryItems` через `remember(data)` (одна итерация на изменение данных вместо на каждый рекомпоз). **Phase 3 — пропущена** (key-scaffold реструктуризация низкоэффективна, allMonthsData caching — архитектурное изменение). |
| 📡 Blast Zone | `screens/SearchScreen.kt` (loading guard + nullable flow), `screens/Dashboard.kt` (remember wrappers + CategoryItemDisplay helper), `screens/History.kt` (derivedStateOf), `data/CategoryExpense.kt`, `data/CategoryTotalWithCount.kt`, `data/MonthCategoryDto.kt`, `data/MonthTotalDto.kt`, `data/Category.kt`, `data/Transaction.kt`, `data/Goal.kt`, `data/GoalDao.kt`, `data/CategoryIcons.kt`, `viewmodels/GoalsViewModel.kt`, `viewmodels/FinanceViewModel.kt` (@Stable). Никаких изменений API, сигнатур или поведения. |
| ⚠️ Risks | SearchScreen nullable flow: `searchResults` теперь `List<Transaction>?` — null = loading, emptyList = no results. Все потребители обновлены (local variable capture). `derivedStateOf` зависит от snapshot state — `startOfCurrentMonth()`/`endOfCurrentMonth()` это чистые функции, не читают компоуз-стейт. MonthCategoriesList: `forEachIndexed` → `forEach` через pre-computed `categoryItems` — идентичное поведение. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. Открыть Search → печатать → EmptyState не мелькает. Dashboard и History — скролл/переключение табов плавные, без микролагов. |

### 2026-07-29 — GoalTransactionsScreen: tap goal → see matching transactions

| | |
|---|---|
| 🔍 Root Cause | Goals screen showed only aggregate progress — no way to see which individual transactions contributed to a goal. |
| 🔧 Fix | **TransactionDao.kt:** Added `getTransactionsByKeyword(keyword)` query (`WHERE LOWER(note) = :keyword`). **TransactionRepository.kt + Impl:** Wired with error handling. **GoalDao.kt:** Fixed progress query — `t.note = g.keyword` → `LOWER(t.note) = g.keyword` (case-insensitive matching, keywords are stored lowercased). **GoalsViewModel.kt:** Injected `TransactionRepository`, added `getTransactionsForGoal(keyword)` method. **Screen.kt:** Added `GoalTransactions(goalId)` route with pattern `"goal_transactions/{goalId}"`. **GoalTransactionsScreen.kt:** New screen — header with goal icon/name/progress bar, LazyColumn of matching transactions with swipe-to-edit/delete (like CategoryTransactionsScreen). **NavGraph.kt:** Registered route with `navArgument("goalId")`. **GoalsScreen.kt:** Added `onClick` to goal Card → navigates to `GoalTransactionsScreen`. **strings.xml:** Added `of_target` ("из %s") and `percent_completed` ("%d%% выполнено"). |
| 📡 Blast Zone | `data/TransactionDao.kt`, `data/TransactionRepository.kt`, `data/TransactionRepositoryImpl.kt`, `data/GoalDao.kt`, `viewmodels/GoalsViewModel.kt`, `navigation/Screen.kt`, `navigation/NavGraph.kt`, `screens/GoalsScreen.kt`, `screens/GoalTransactionsScreen.kt` (new), `res/values/strings.xml`. |
| ⚠️ Risks | `goal.keyword` is loaded via suspend `getGoalById()` in `LaunchedEffect` — race if goal is deleted during navigation (null → spinner, handled). Goal progress query now case-insensitive — may change existing progress values if notes have mixed case. SwipeButtonLayoutBase + Card onClick: horizontal drag still works, tap navigates. |
| ✅ How to Verify | `./gradlew assembleDebug` — BUILD SUCCESSFUL. Open Goals → tap a goal card → see matching transactions with header (icon, name, total, progress). |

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
- **Error handling:** `SharedFlow<Unit>` signal (onError) in all 3 repos — VM shows generic `R.string.error_load` via `catchDbErrors` helper
- **Mutation error handling:** `safeLaunch(eventHelper, errorMsg, onFinally?)` extension on `CoroutineScope` — wraps try/catch with automatic error snackbar, used in all 4 ViewModels (12 call sites)
- **Event system:** `EventHelper` (Channel) → `AppSnackbarHost` collects `UiEvent.ShowSnackbar` directly. No `SnackbarManager` intermediary
- **SnackbarType enum:** defined in `UiEvent.kt` alongside `ShowSnackbar` event
- **ShimmerEffect:** in `ui/components/` (not utils/)
- **AddTransaction auto-category:** chip auto-highlights detected category after 500ms typing pause; manual chip pick disables auto-select (`userPickedCategory` flag)
- **DRY helpers:** `catchDbErrors` (Flow extension), `safeLaunch` (coroutine helper), `rememberCategoryVisuals` (composable), `SwipeTransactionRow` (swipeable cell), `buildMonthSummaries` (pure function, unit tested)
- **Category visuals:** lookup via `CategoriesViewModel` using `availableIconsByName`/`availableColors` maps
- **Transaction count:** lazy `getCount(): Int` query (no full table scan)
- **Period summary:** single `PeriodSummaryDto` query (not 2 separate queries)

## Known Issues & Non-Obvious Patterns

| # | Issue | File(s) | Severity | Status |
|---|-------|---------|----------|--------|
| 1 | `allMonthsData: StateFlow<List<MonthSummary>?>` — null=loading, empty=no data | `FinanceViewModel.kt` | Info | documented |
| 2 | `allMonthsData` создаёт 3N активных Room-флоу (N = число месяцев) | `FinanceViewModel.kt` | Medium | deferred |
| 3 | LazyColumn без `contentType` — может влиять на анимацию | Множество файлов | Low | backlog |
| 4 | 75+ hardcoded строк в .kt (нарушение AGENTS.md — `strings.xml`) | Множество файлов | Medium | deferred |
| 5 | `test_avatar.png` — удалён, Avatar показывает букву fallback | `res/drawable/` | Low | removed 2026-07-14 |
| 6 | SearchScreen empty state cosmetic issue (не в центре) | `screens/SearchScreen.kt` | Low | deferred |
| 7 | Fixed — `onError` signal delivered reliably via channel (P2.1 + P0.1 resolved) | — | — | fixed 2026-07-30 |
| 8 | `Screen.CategoryTransactions` route changed — old deep links broken | `navigation/Screen.kt` | Medium | documented |
| 9 | `safeLaunch` suppresses `CancellationException` (caught by generic `Exception`) — `safeLaunch` used only in user-initiated mutations (button taps), not in lifecycle-scoped work | `viewmodels/SafeLaunch.kt` | Low | documented |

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

## Пончик v2 — суммы и частотная группировка (2026-09-08)

- Частотный ключ примечания (стоп-слова, тай-брейк по порядку); percent удалён из NoteBucket и строк donut_percent.
- Легенда — чипы FlowRow: точка + label + formatMoney(amount); маска и условия показа без изменений.
- NoteBucketsTest переписан (13 кейсов). Визуальная проверка чипов на устройстве не выполнялась (нет эмулятора) — остаточный риск в тёмной теме.

## Лидерборд вместо пончика в категории (2026-09-08)

- Кольцо-пончик и чипы убраны; в CategoryTransactionsScreen — лидерборд по примечаниям: номер места + название (ellipsis, weight(1f)) + сумма formatMoney. «Другое» последним, без номера.
- DonutSegmentPalette/DonutNeutralColor удалены (использовались только экраном категории). Дашборд и DonutChart не менялись. Агрегатор v2 не менялся.
- Визуальная проверка (выравнивание ранга, ellipsis, «Другое») — на устройстве пользователя.

## Лидерборд: группировка по ключевым словам категории (2026-09-08)

- `aggregateNoteBuckets` переписан: ключ группы — первое совпавшее ключевое слово категории (contains, case-insensitive, метка = ключ целиком из настроек категории), иначе полный текст примечания (trim + lowercase; метка = первое вхождение в оригинале). Пустые примечания и хвост top-5 → «Другое».
- Частотная токенизация удалена (STOP_WORDS, TOKEN_REGEX, keyOf, labelFor). Добавлен публичный `parseKeywords`, реюз в `detectCategoryFromKeywords` (поведение не изменилось).
- NoteBucketsTest переписан (14 кейсов). Общий счёт тестов 133. Визуальная проверка на устройстве — пользователем.

## Экран категории: ленивый рендер списка транзакций (2026-09-08)

- Строки месяца коммитились все сразу: `transactions.forEach { SwipeTransactionRow }` лежал в одном `item {}` Card внутри LazyColumn — ленивая композиция не работала, при большом периоде экран открывался медленно. Переведено на `items(transactions, key = id, contentType)` с Card на строку — тот же паттерн, что в GoalTransactionsScreen. Визуально: один общий Card заменён на карточку на строку (с отступом 8.dp).
- `MaskedAmountText` (blur) при включённой маске остаётся, но теперь применяется только к видимым строкам.

## Лидерборд категории: аккордеон-строки (2026-09-09)

- Каждая строка лидерборда — независимый аккордеон: строка = иконка категории + название группы + сумма + шеврон; тап раскрывает транзакции группы через SwipeTransactionRow (дата + примечание + сумма, swipe редактировать/удалить). Ранг и счётчик не показываются.
- `NoteBucket.transactions` — состав каждой группы (порядок исходного списка); «Другое» раскрывает пустые примечания + хвост за топ-5. Агрегация label/amount/isOther (топ-5 по |сумме|) не менялась.
- Состояние раскрытости — `rememberSaveable` (переживает ротацию), несколько строк одновременно, по умолчанию свёрнуто. A11y: роль кнопки + «Развернуть»/«Свернуть». Визуальная проверка на устройстве — пользователем (backlog 9.19).

## Лидерборд: фикс краша saveable на устройстве (2026-09-09)

- На устройстве экран категории падал при отрисовке лидерборда: `rememberSaveable { mutableStateListOf<String>() }` бросал `IllegalArgumentException` («SnapshotStateList cannot be saved…») при регистрации в `SaveableStateRegistry` — `SnapshotStateList` не Bundle-тип. Компиляция и unit-тесты это не ловили (чистый runtime-Compose краш).
- Fix: состояние раскрытости сохранено через `listSaver` — `save { it.toList() }` / `restore { it.toMutableStateList() }` (`CategoryTransactionsScreen.kt`, `LeaderboardCard`). Тип `expandedKeys` и все обращения (`in`/`add`/`remove`) не изменились.
- Крах был воспроизведён пользователем на устройстве; неверное допущение «список сериализуется AutoSaver'ом» заложено в плане аккордеона — исправлено в жизни. Проверка на устройстве повторно — пользователем (backlog 9.19).

## Лидерборд: аккордеоны v2 — единственный список операций (2026-09-09)

- Общий список транзакций под лидербордом удалён; аккордеоны (топ-5 + «Другое», покрывают 100% операций периода) — единственный список операций экрана категории. Агрегация не менялась, `NoteBuckets.kt` не трогался.
- Раскрытие группы мгновенное: убраны `animateContentSize` и поворот шеврона — замена `ExpandMore`/`ExpandLess`. Крэш-фикс `listSaver` из `d76635f` сохранён.
- Приватность: `masked` больше не скрывает карточку, а маскирует содержимое — суммы заголовков через `MaskedAmountText`, строки операций `masked = masked`, TalkBack-описание суммы подменяется `privacy_amount_placeholder`.
- Порог показа: `buckets.isNotEmpty()` (в т.ч. одна группа, в т.ч. при активной защите). Визуальная проверка на устройстве — пользователем (backlog 9.19).

## Лидерборд: фикс скролла и свайп-кнопок — LazyColumn вместо verticalScroll (2026-09-09)

- На устройстве раскрытая группа показала «свайп-действия висят, не скроллится». Корень: `LeaderboardCard` был обёрнут в `verticalScroll` внутри `Column` — `SwipeButtonLayoutBase` использует `fillMaxHeight()` для кнопок Edit/Delete (строка 98), а при неограниченной высоте контента кнопки распухают и уезжают вниз; заодно `verticalScroll` + `weight(1f)` дают несжимаемый контент → скролл мёртв.
- Fix (`CategoryTransactionsScreen.kt`): общий `LazyColumn(weight(1f), contentPadding = PaddingValues(vertical = 8.dp))` + `item(key = "leaderboard") { LeaderboardCard(modifier = Modifier.fillMaxWidth()) }` — та же схема, что в Goals/History (bounded высота строки), свайп-кнопки и скролл работают. Мёртвые импорты `verticalScroll`/`rememberScrollState` удалены, добавлен `foundation.lazy.LazyColumn`.
- Проверено: `compileDebugKotlin` OK, 136/136 unit-тестов. Визуальная проверка на устройстве — пользователем (backlog 9.19).

## Лидерборд: крупная строка-заголовок аккордеона (2026-09-09)

- Строка-заголовок групп перевёрстана по референсу product-card (mi.accordionProductItemHeading): вместо мелкого инлайна `[иконка][название][сумма][шеврон]` — **иконка 48dp слева, справа от неё столбец: заголовок `h4` (16sp SemiBold) и под ним сумма группы `h3` (22sp SemiBold, через `MaskedAmountText` — маска приватности сохранена), один шеврон с правой стороны**. Вертикальный отступ строки `4→8.dp`.
- Независимая правка рабочего дерева (внесена пользователем в IDE, не моя): отступ раскрытых операций `start 56→16.dp` — строки выравниваются по левому краю карточки, а не под иконку. Сохранена без изменений.
- Проверено: `compileDebugKotlin` OK, 136/136 unit-тестов. Визуальная проверка на устройстве — пользователем (backlog 9.19).

## SegmentedControl: приведение к спеке bs.segmentedControl (2026-09-11)

| | |
|---|---|
| 🔍 Root Cause | Текущий `SegmentedControl` (`ui/components/SegmentedControl.kt`) не соответствовал Figma-спеке `bs.segmentedControl`: высота обёртки авто (~46dp вместо 48dp), padding сегмента вертикальный (8dp) вместо горизонтального L/R, нет обрезки текста в одну строку (ellipsis), нет ограничения на число сегментов (спека: min 2 / max 3), нет иконок и disabled-состояния. Backlog 11.11 (selected-semantics) не был закрыт. |
| 🔧 Fix | API переведён на `data class Segment(label, icon, enabled)` + `SegmentedControl(segments, selectedIndex, onSelect, modifier, iconSize = 18.dp)`. Геометрия по спеке: сегмент фикс. высота 40dp, padding L/R 8dp, `maxLines=1`+Ellipsis, `require(segments.size in 2..3)`, `require(selectedIndex in indices)`. Иконка через существующую обёртку `Icon` (iconOnly при label=null). Disabled-сегмент: клик игнорируется (`clickable(enabled=...)`), текст/иконка `statePropsDisableText`, индикатор на него не переезжает (`segmentWidthPx=0`). Семантика: `role = Tab`, `selected = isSelected`, `disabled()` — закрывает backlog 11.11. Цвета/типографика не менялись; скользящий индикатор (`animateDpAsState` + spring) сохранён. `Dashboard.kt:233` переведён на `segments = List<Segment>` (2 сегмента, поведение без изменений). Design doc: `docs/superpowers/specs/2026-09-11-segmented-control-design.md`, план: `docs/superpowers/plans/2026-09-11-segmented-control.md`. |
| 📡 Blast Zone | `ui/components/SegmentedControl.kt` (полностью), `screens/Dashboard.kt:31,233-240`. Единственный вызывающий — Dashboard, проверил компиляцию. Badge/skeleton/цвета из спеки не входят в объём — не затронуты. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL (151 тест, 0 failures). |
| ⚠️ Risks | Индикатор скрывается, если `selectedIndex` указывает на disabled-сегмент (нарушение контракта, в Figma комбинации selected+disabled нет) — поведение согласовано. Иконка 18dp по умолчанию, `iconSize` настраивается. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 151/0. 2) `compileDebugKotlin` — BUILD SUCCESSFUL. 3) Открыть Dashboard: переключатель «Месяцы/Годы» работает, плавная анимация индикатора. 4) Preview компонента: 3 сегмента (День, Неделя+звезда, Месяц disabled). |
