---
name: Анализ проекта
overview: "План реализации P0–P2: nav/onError, lazy count + History query, DRY helpers. Без выполнения до явного «execute»."
todos:
  - id: p0-onerror
    content: "P0: ViewModels — snackbar только R.string.error_load; repos — log, без e.message в tryEmit (или Unit)"
    status: pending
  - id: p0-category-nav
    content: "P0: CategoryTransactions — резолв icon/color через CategoriesViewModel; убрать заглушку NavGraph"
    status: pending
  - id: p1-backup-count
    content: "P1: DAO count + BackupViewModel без init scan; Settings LaunchedEffect refresh"
    status: pending
  - id: p1-history-summary
    content: "P1: PeriodSummaryDto + один Flow; History — одна подписка"
    status: pending
  - id: p2-flow-helper
    content: "P2: data/FlowRepositoryExtensions.kt — общий .catch для Flow"
    status: pending
  - id: p2-category-visuals
    content: "P2: rememberCategoryVisuals — Dashboard, History, Search"
    status: pending
  - id: p2-swipe-row
    content: "P2: SwipeTransactionRow composable — History, Search, Category/Goal transactions"
    status: pending
  - id: p2-dashboard-aggregator
    content: "P2 (optional): DashboardMonthAggregator.kt + unit tests"
    status: pending
  - id: verify-and-history-md
    content: "После всех фаз: testDebugUnitTest, assembleDebug, docs/history.md"
    status: pending
isProject: false
---

# План реализации: P0 → P1 → P2

Пользовательский scope: **P0 (nav + onError), P1 (lazy count, History query), P2 (DRY)**.  
Каждая фаза — отдельный mergeable chunk; между фазами — `./gradlew testDebugUnitTest`.

---

## Фаза P0 — nav + onError

### P0.1 Sanitize `onError` → snackbar

**Корневая проблема:** репозитории эмитят `e.message`; ViewModels показывают его пользователю.

**Минимальный fix (рекомендуется):**


| Файл                                                                                                            | Изменение                                                                                                                                             |
| --------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| [FinanceViewModel.kt](app/src/main/java/com/example/financetrackercompose/viewmodels/FinanceViewModel.kt)       | `onError.collect { eventHelper.sendEvent(ShowSnackbar(context.getString(R.string.error_load), ERROR)) }` — **игнорировать** `message`                 |
| [CategoriesViewModel.kt](app/src/main/java/com/example/financetrackercompose/viewmodels/CategoriesViewModel.kt) | то же                                                                                                                                                 |
| [GoalsViewModel.kt](app/src/main/java/com/example/financetrackercompose/viewmodels/GoalsViewModel.kt)           | то же                                                                                                                                                 |
| `TransactionRepositoryImpl`, `CategoryRepositoryImpl`, `GoalRepositoryImpl`                                     | в `.catch` / catch: **только** `logger.log(..., e)`; убрать `_onError.tryEmit(e.message …)` **или** заменить на `tryEmit` без payload (см. P2 helper) |


**Интерфейс `onError: SharedFlow<String>`:** на P0 **не менять** (меньше diff); ViewModels не используют строку. На P2 можно сузить до `SharedFlow<Unit>`.

**Строка:** уже есть [strings.xml](app/src/main/res/values/strings.xml) `error_load` — новых строк не нужно.

**Проверка:** unit-тесты VM не должны ожидать конкретный текст exception; при необходимости — только факт ERROR snackbar.

**Acceptance:** при искусственном сбое Flow (mock DAO) snackbar = «Ошибка загрузки», logcat содержит stack trace, **нет** SQL/путей в UI.

---

### P0.2 CategoryTransactions — icon и color

**Выбранный подход:** резолв на экране через **CategoriesViewModel** (без расширения route — меньше encoding-рисков, работает при любом входе с valid `categoryName`).

**Почему не nav args:** Dashboard уже URI-encode имени; тащить `color`/`iconName` в URL дублирует источник правды (таблица `categories`).


| Файл                                                                                                                       | Изменение                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| -------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [CategoryTransactionsScreen.kt](app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt) | Добавить параметр `categoriesViewModel: CategoriesViewModel`. Собрать expense+income lists; `remember(categoryName, categories)` → найти `Category` по `name` (decode: `Uri.decode(categoryName)` если nav передаёт encoded). `iconName` / `colorIndex` → как в Dashboard (`availableIconsByName`, `availableColors`). Fallback: `Icons.Default.Category`, серый `0xFF9E9E9E`. **Удалить** параметры `categoryColor: Long` и `iconName: String` из сигнатуры **или** оставить optional overrides = null (prefer VM lookup). |
| [NavGraph.kt](app/src/main/java/com/example/financetrackercompose/navigation/NavGraph.kt)                                  | Передать `categoriesViewModel`; убрать `categoryColor = 0xFF000000L`.                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| [Dashboard.kt](app/src/main/java/com/example/financetrackercompose/screens/Dashboard.kt)                                   | Без изменений navigate (name/year/month достаточно).                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |


**Blast zone:** только CategoryTransactions + NavGraph.

**Acceptance:** Dashboard → категория с цветной иконкой → детальный экран — **тот же** цвет/иконка в `UniversalCell`.

---

## Фаза P1 — lazy count + History query

### P1.1 BackupViewModel — не читать всю таблицу при старте


| Файл                                                                                                                 | Изменение                                                                                                                                                                                        |
| -------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| [TransactionDao.kt](app/src/main/java/com/example/financetrackercompose/data/TransactionDao.kt)                      | `@Query("SELECT COUNT(*) FROM transactions") suspend fun getCount(): Int`                                                                                                                        |
| [TransactionRepository.kt](app/src/main/java/com/example/financetrackercompose/data/TransactionRepository.kt) + Impl | `suspend fun getTransactionCount(): Int`                                                                                                                                                         |
| [BackupViewModel.kt](app/src/main/java/com/example/financetrackercompose/viewmodels/BackupViewModel.kt)              | **Удалить** `init { getAllTransactionsOnce().size }`. `refreshTotalCount()` → `repository.getTransactionCount()`. Import/export по-прежнему могут вызывать `refreshTotalCount()` после операции. |
| [SettingsScreen.kt](app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt)                   | `LaunchedEffect(Unit) { backupViewModel.refreshTotalCount() }` — счётчик грузится при первом показе Settings.                                                                                    |


**UX:** на Settings до первого `LaunchedEffect` `totalTransactions` = 0 — acceptable или показать «—» пока 0 и не loaded; минимально: `LaunchedEffect` сразу при compose.

**Acceptance:** cold start без полного `SELECT `*; открытие Settings показывает корректный count; после import count обновлён.

---

### P1.2 History — один запрос сводки периода

**Сейчас:** два Flow `getPeriodIncome` + `getPeriodExpense` ([History.kt](app/src/main/java/com/example/financetrackercompose/screens/History.kt) ~96–104).

**Цель:** один SQL, один collect в UI.


| Шаг              | Детали                                                                                                                                                                                                                                                                                                                                                                                        |
| ---------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| DTO              | `data class PeriodSummaryDto(val income: Double, val expense: Double)` в `data/`                                                                                                                                                                                                                                                                                                              |
| DAO              | `@Query("SELECT COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0), COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) FROM transactions WHERE date BETWEEN :start AND :end") fun getPeriodSummary(start, end): Flow<PeriodSummaryDto>` — Room map через `@Embedded` или два поля interface; при необходимости `@RewriteQueriesToDropUnusedColumns` не нужен |
| Repository       | `fun getPeriodSummary(start, end): Flow<PeriodSummaryDto>` + catch (после P2 — через helper)                                                                                                                                                                                                                                                                                                  |
| FinanceViewModel | `fun getPeriodSummary(...)` делегирует repo; **deprecate/remove** использование двух методов из History (методы `getPeriodIncome/Expense` можно оставить для других call sites — grep перед удалением)                                                                                                                                                                                        |
| History.kt       | Один `remember(start, end) { viewModel.getPeriodSummary(...) }` + `collectAsStateWithLifecycle(PeriodSummaryDto(0,0))`                                                                                                                                                                                                                                                                        |


**Instrumented test (optional P1):** один assert в `TransactionDaoTest` на `getPeriodSummary` для mixed INCOME/EXPENSE.

**Acceptance:** History summary card те же цифры при смене периода; один Room observer вместо двух на тот же диапазон.

---

## Фаза P2 — DRY

Порядок внутри P2: **flow helper → category visuals → swipe row → aggregator (optional)**.

### P2.1 `Flow` catch helper


| Файл                                                              | Содержимое                                                                                                                                                                                                            |
| ----------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Новый** `data/RepositoryFlow.kt` (или `data/util/FlowCatch.kt`) | `internal fun <T> Flow<T>.catchDbErrors(logger, tag, default: T, onError: MutableSharedFlow<Unit>?): Flow<T>` — CancellationException rethrow; log SEVERE/WARNING; optional `onError?.tryEmit(Unit)`; `emit(default)` |


Refactor три `*RepositoryImpl` — заменить повторяющиеся `.catch` блоки. Если P0 уже убрал string emit, `onError` = `SharedFlow<Unit>` + обновить интерфейсы и VM collect (без изменения текста snackbar).

**Объём:** ~150 строк удалённого дублирования; аккуратно не трогать paging `Flow<PagingData>` (без catch в repo сейчас — OK).

---

### P2.2 `rememberCategoryVisuals`


| Файл                              | Содержимое                                                                                                                                                                 |
| --------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Новый** `ui/CategoryVisuals.kt` | `@Stable data class CategoryVisuals(iconMap, colorMap)` + `@Composable fun rememberCategoryVisuals(expense, income): CategoryVisuals` — логика из History/Search/Dashboard |



| Экран                                                                                          | Замена                                                                              |
| ---------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------- |
| [History.kt](app/src/main/java/com/example/financetrackercompose/screens/History.kt)           | `rememberCategoryVisuals(...)`                                                      |
| [SearchScreen.kt](app/src/main/java/com/example/financetrackercompose/screens/SearchScreen.kt) | idem                                                                                |
| [Dashboard.kt](app/src/main/java/com/example/financetrackercompose/screens/Dashboard.kt)       | idem для `categoryColorMap` / части catMap (catMap by name может остаться локально) |


---

### P2.3 `SwipeTransactionRow`

**Scope:** одна строка (Swipe + UniversalCell), не весь LazyColumn — History/Search остаются с grouping.


| Файл                                             | API (черновик)                                                                                                                                                   |
| ------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Новый** `ui/components/SwipeTransactionRow.kt` | `@Composable fun SwipeTransactionRow(transaction, swipeState, categoryVisuals, onEdit, onDelete, modifier)` — icon/color from maps, amount formatting как сейчас |


Заменить дублирующие блоки в History (inner forEach), Search, CategoryTransactions, GoalTransactions.

**Не трогать на P2:** CategoriesScreen / GoalsScreen (другие cell types).

---

### P2.4 Dashboard aggregator (optional, высокая ценность тестов)


| Файл                                                 | Содержимое                                                                                                                                                                                                                |
| ---------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Новый** `viewmodels/DashboardMonthAggregator.kt`   | `fun buildMonthSummaries(totals, categoryTotals): List<MonthSummary>` — pure функция, вынести тело `combine` из [FinanceViewModel.kt](app/src/main/java/com/example/financetrackercompose/viewmodels/FinanceViewModel.kt) |
| **Новый** `test/.../DashboardMonthAggregatorTest.kt` | 2–3 кейса: пусто, один месяц, income+expense                                                                                                                                                                              |


`allYearsData` — второй шаг (можно оставить в VM как map over months).

---

## Порядок выполнения и зависимости

```mermaid
flowchart LR
  P0a[P0 onError]
  P0b[P0 CategoryTx]
  P1a[P1 count]
  P1b[P1 History SQL]
  P2a[P2 Flow helper]
  P2b[P2 Visuals]
  P2c[P2 SwipeRow]
  P2d[P2 Aggregator]
  P0a --> P1a
  P0b --> P2b
  P0a --> P2a
  P2a --> P1b
  P1b --> P2c
  P2b --> P2c
  P2c --> P2d
```



- **P0** можно параллелить (независимые файлы).
- **P1.2** лучше после **P2.1** если меняете `onError` на `Unit` в helper; иначе P1.2 с копией catch, потом refactor.
- Рекомендуемая последовательность коммитов: `P0` → `P2.1` → `P1` → `P2.2–P2.4`.

---

## Self-check (все фазы)


| Check      | Command / action                                                                   |
| ---------- | ---------------------------------------------------------------------------------- |
| Unit tests | `./gradlew testDebugUnitTest`                                                      |
| Compile    | `./gradlew assembleDebug`                                                          |
| Manual P0  | Category detail colors; snackbar on DB error без SQL                               |
| Manual P1  | Settings count; History totals vs старые                                           |
| Manual P2  | Smoke: History, Search, swipe edit/delete                                          |
| Protocol   | [docs/safe-fix.md](docs/safe-fix.md) + запись в [docs/history.md](docs/history.md) |


---

## Вне scope (не делать в этом плане)

- Split FinanceViewModel / navigation-scoped VMs
- Goal keyword semantics / LIKE
- categoryId FK migration
- Merge EventHelper + SnackbarManager
- Compose UI tests

---

## Исходный анализ (сохранён кратко)

Проект — pragmatic offline Compose app; главные риски до этого плана: god VM, denormalized category string, dual event bus. Данный план закрывает **подтверждённые дефекты и low-risk simplification** без архитектурного переписывания.