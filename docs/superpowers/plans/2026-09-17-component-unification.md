# Унификация использования компонентов + adoption неиспользуемых (2026-09-17, master)

**Goal:** Починить неправильно используемые настройки дизайн-системы и внедрить неиспользуемые компоненты в реальные экраны (без удаления самих компонентов).

**Architecture:** 13 независимых задач, каждая — один коммит + запись в docs/history.md. Две системные (чипы, шторки) переиспользуют согласованные с пользователем конструкции (единый `Chip`; параметр `title` в `UniversalBottomSheet`).

**Tech Stack:** Kotlin, Jetpack Compose BOM 2024.11 (material3 1.3.1), Hilt, Room.

## Global Constraints
- Gate перед коммитом: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat compileDebugKotlin --console=plain` и `.\gradlew.bat testDebugUnitTest --console=plain` → SUCCESS / **184 tests, 0 failed**.
- Ни один компонент не удаляется; только private-дубликаты (`ChipItem`, `ChipBar`) схлопываются в `Chip` (согласовано).
- Все строки через `stringResource` (новых строк не требуется — ключи существуют).
- Каждая задача: safe-fix Phase 1–4, запись в `docs/history.md`, один коммит.
- `valueColorOverride` (CategoryTransactions.kt:302, GoalTransactions.kt:187) — оставляем нейтральным, не трогаем.

---

## Task 1: Чипы — единый `Chip`, анимированный слот сброса

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/ui/components/Chip.kt`.

Один публичный `Chip` (текст + `AnimatedVisibility` для крестика сброса: `enter = expandHorizontally() + fadeIn()`, `exit = shrinkHorizontally() + fadeOut()`; контейнер крестика 24×24 рисуется только при `onReset != null && selected && showResetIcon` — никакой скрытой тап-зоны и зарезервированного 32dp-слота); `ChipFlow` делегирует в `Chip`; `ChipItem`/`ChipBar` удалены как private-дубликаты; tint `brandOnDefault`, дрифт White 0.7/0.8 устранён одной константой.

**Верификация:** `grep ChipBar` = 0; gate; `docs/history.md`; commit `refactor: чип — единый компонент, анимированный слот сброса`.

## Task 2: Шторки — `title` в `UniversalBottomSheet`, одна логика, фикс overflow даты

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/ui/components/BottomSheet.kt`, `app/src/main/java/com/example/financetrackercompose/screens/History.kt` (339, 456), `app/src/main/java/com/example/financetrackercompose/screens/EditTransactionScreen.kt` (212).

`UniversalBottomSheet(..., title: String? = null, content)` вместо скрин-`header`: `PanelHeader.onClose` только при `title == null`; заголовок (h2 + close 48×48) рендерится самим компонентом; единая `dismissSheet` (hide→onDismiss).
- History:339 — убрать header-блок, `title = stringResource(R.string.select_period)`.
- History:456 — `isScrollable = false`, `title = stringResource(R.string.select_type)`, удалить `Text(h4, padding(bottom = 16.dp))`.
- EditTransaction:212 — убрать header-блок, `title = stringResource(R.string.transaction_date_label)`, добавить `fillMaxHeight = true` (страховка от клиппинга DatePicker).

**Верификация:** `grep "header = {"` = 0; gate; commit `refactor: шторки — единый title-заголовок (тип-пикер приведён, дата без клиппинга)`.

## Task 3: note-поле редактирования — multiline

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/screens/EditTransactionScreen.kt` (198).

Добавить `singleLine = false` в поле note (согласуется с `singleLine=false` комбо-поля AddTransaction:279 и keywords-полями). Избыточные `singleLine = true` (7 сайтов) не трогать (не баг).

**Верификация:** gate; commit `fix: note в редактировании — многострочный, как в добавлении`.

## Task 4: Loadings через `LoadingBlock`

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/screens/SearchScreen.kt` (115-132), `app/src/main/java/com/example/financetrackercompose/screens/History.kt` (320-331).

- Search — слить два идентичных загрузочных блока в один: `currentResults == null || searchQuery != debouncedQuery -> LoadingBlock(modifier = Modifier.fillMaxSize())`; удалить ставшие ненужными импорты (`CircularProgressIndicator`, `FinanceTheme` если не используется, `Alignment`/`Box`).
- History pagination — `item { LoadingBlock(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) }` вместо Box+CircularProgressIndicator.

**Верификация:** gate; commit `refactor: загрузка через LoadingBlock (Search, пагинация Истории)`.

## Task 5: Save-кнопка в `ButtonBar` для AddGoal/AddCategory

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/screens/AddGoalScreen.kt` (155), `app/src/main/java/com/example/financetrackercompose/screens/AddCategoryScreen.kt` (143).

Шаблон — EditGoalScreen.kt:63-90: `Scaffold(bottomBar = { ButtonBar(background = BarBackground.SEMI_TRANSPARENT, primaryButton = { Button(L/PRIMARY, enabled = <та же валидация>) { Text(<существующая строка save>) } }) })`; инлайн-`Button` и хвостовой `Spacer` из Column удалить.

**Верификация:** gate; commit `refactor: save в bottomBar ButtonBar на AddGoal/AddCategory`.

## Task 6: PullToRefresh на 7 список-экранах

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/ui/components/PullToRefresh.kt`; `app/src/main/java/com/example/financetrackercompose/screens/{Dashboard, Categories, Goals, Search, History, CategoryTransactions, GoalTransactions}.kt`.

- `PullToRefresh.kt` — удалить неиспользуемый импорт `rememberPullToRefreshState`.
- На каждом экране обернуть скролл-контент внутри Scaffold paddingValues в `PullToRefresh`:
  - `var isRefreshing by rememberSaveable { mutableStateOf(false) }` + `val scope = rememberCoroutineScope()`.
  - `onRefresh`: History → `scope.launch { pagedTransactions.refresh() }`; остальные → `scope.launch { isRefreshing = true; delay(600); isRefreshing = false }`.
  - Оборачивать только список (не Loading/Empty ветки).

**Верификация:** gate; commit `feat: pull-to-refresh на список-экранах (7)`.

## Task 7: `ProgressBar` в `GoalProgressCell`

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/ui/components/GoalProgressCell.kt` (122-131).

Заменить `LinearProgressIndicator` на `ProgressBar(progress = progress, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(Radius.sm)), color = FinanceTheme.colors.successSoft, trackColor = FinanceTheme.colors.backgroundSurface03)`. Проверить внутреннюю геометрию `ProgressBar`; удалить неиспользуемые импорты.

**Верификация:** gate; commit `feat: ProgressiveBar в GoalProgressCell (сегодня raw LinearProgressIndicator)`.
⚠️ Риск: визуальное совпадение с прежним — цвет заполнения successSoft передать явно.

## Task 8: `ErrorBlock` на экран История

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/screens/History.kt` (221-229).

Заменить EmptyState-ветку refresh-ошибки: `ErrorBlock(title = stringResource(R.string.error_load), onRetry = { pagedTransactions.retry() }, modifier = Modifier.fillMaxSize())`. EmptyState-ветку «нет данных» (232) не трогать.

**Верификация:** gate; commit `feat: ошибка Истории через ErrorBlock`.

## Task 9: 2 диалога → `ModalCard`

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/screens/EditCategoryScreen.kt` (211-234), `app/src/main/java/com/example/financetrackercompose/screens/BackupScreen.kt` (119-141).

- EditCategory delete: `ModalCard(isVisible = showDeleteDialog, onDismiss = { showDeleteDialog = false }, title = category_delete_dialog_title)`; контент — `Text(message)` + `ButtonBar(VERTICAL, primaryButton = Button(M/PRIMARY){delete}, secondaryButton = Button(M/SECONDARY){cancel})`.
- Backup import mode: `ModalCard(isVisible = showModeDialog, onDismiss = { showModeDialog = false }, title = settings_import_restore_title)`; контент — `Text(msg)` + `ButtonBar(primary = Button(M/PRIMARY){restore}, secondary = Button(M/SECONDARY){merge})`. Логика действий без изменений.

**Верификация:** `grep "AlertDialog("` → только `PrivacyHintDialog.kt`; gate; commit `feat: диалоги удаления категории и импорта через ModalCard`.
⚠️ Визуал меняется (центрированный модал вместо AlertDialog) — согласовано.

## Task 10: `RadioButton` кастомный в ThemeScreen

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/screens/ThemeScreen.kt` (18).

Импорт `androidx.compose.material3.RadioButton` → `com.example.financetrackercompose.ui.components.RadioButton`. Сайт-код (119-122) не меняется.

**Верификация:** gate; commit `fix: ThemeScreen — кастомный радио вместо raw material3`.

## Task 11: Dashboard → `MaskedAmountText`

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/screens/Dashboard.kt` (128-146 и 259-269).

- Расход за месяц: `MaskedAmountText(text = formattedExpense, masked = masked, style = FinanceTypography.h1, color = FinanceTheme.colors.textDefault, modifier = Modifier.fillMaxWidth(), blurRadius = 12.dp)` (заменить if/else).
- Ячейка категории: `valueContent = { MaskedAmountText(text = item.formattedValue, masked = masked, style = FinanceTypography.label1_strong, color = if (item.cat.amount >= 0) successDefault else textDefault, blurRadius = 8.dp) }`.
- Удалить ставшие неиспользуемыми импорты (`ui.draw.blur`, `semantics.contentDescription`).

**Верификация:** gate; commit `refactor: Dashboard маскирует суммы через MaskedAmountText`.

## Task 12: Галерея и helper-иконки

**Files:** Modify `app/src/main/java/com/example/financetrackercompose/ui/components/ComponentPreview.kt` (100-124), `app/src/main/java/com/example/financetrackercompose/screens/History.kt` (108-110).

- PreviewFilterChips: 3 raw `FilterChip` → `Row(Arrangement.spacedBy(Spacing.sm)) { Chip("Все", true), Chip("Доходы", false), Chip("Расходы", false) }`; удалить импорт `FilterChip`/`OptIn` если не нужен.
- History: `Icon(Icons.Default.Search,...)` → `SearchIcon()`, `Icon(Icons.Default.Category,...)` → `CategoryIcon()`. При неиспользуемых импортах `Icons.Default.Search/Category` — удалить.

**Верификация:** gate; commit `refactor: галерея и helper-иконки навигации через дизайн-систему`.

## Task 13: Документация

**Files:** Modify `docs/about.md:117`, `docs/backlog.md` (4.1 → done; новая запись 11.31 «аудит использования компонентов 2026-09-17»), инлайн-записи `docs/history.md` по каждому таску.

**Верификация:** commit `docs: аудит использования компонентов — итоги и adoption`.