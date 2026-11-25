# Task Tracker MVP — Design

**Date:** 2026-05-21  
**Status:** Draft for approval  
**Scope:** Простой локальный трекер общих задач (не финансовых) в marle.

## Context

- Figma (Palka UI / Example app, выделение): `7311:87135`, `7311:87825` — экраны «Задачи»; `7342:21135` — режим выбора; `7311:88326` — `bs.actionCard` (нижняя панель массового действия).
- По макетам: header «Задачи» с правым action; `segmentControl` на 3 сегмента **«В процессе / Сделать / Идеи»**; карточки `actionCard` с заголовком, опц. описанием/тегом/informer, чекбоксом справа; selection mode с «N элемента» и зелёной обводкой выбранных; `bs.actionCard` для массового действия.
- Текущее приложение: на Overview уже есть заглушка блока «Активные задачи» (`feature/overview/.../OverviewScreen.kt`, `ActionCard`, не кликабельна, строки `overview_active_tasks*`). Room v23, shared VM паттерн как у Goals/Cashback.

## Decisions (confirmed)

1. Вход: блок «Активные задачи» на Overview + отдельный экран «Задачи».
2. Статусы/сегменты: 3 статуса макета — **Сделать (`TODO`) / В процессе (`IN_PROGRESS`) / Идеи (`IDEA`)**. Все три статуса доступны.
3. Состав задачи MVP: только `title` (пользовательский ввод) + служебные поля. Описание/тег/informer из макета в MVP не включаем.
4. Действия: добавить, отметить выполненной, редактировать, удалить, массовый выбор; массовые действия — **Удалить / Переместить / Отметить выполненными**. Перенос между категориями = смена статуса (в редактировании и в массовом режиме).
5. Блок на Overview: первые 3 невыполненные активные задачи с чекбоксом + переход на экран «Задачи».
6. Добавление/редактирование: простой диалог/боттомшит с `title` + выбор статуса.
7. Локальное хранение: Room, без истории/фильтров поиска.

## Approaches

| Вариант | Суть | Плюсы | Минусы | Решение |
|---|---|---|---|---|
| A. Goals-like, shared VM | `Task`/DAO/Repo в `:core:data`, `TasksViewModel` в `:core:presentation`, UI в новом `:feature:tasks`, Room v23→v24. | Совпадает с архитектурой marle; Overview и экран задач шарят состояние естественно; чистые границы модулей. | Новый модуль + wiring в app/settings/core/presentation; миграция БД. | **Выбран** |
| B. Минимальный diff | Класть экран в `:feature:overview` или размазать VM. | Меньше модулей. | Нарушает доменную границу, усложняет поддержку, повышает риск регрессий Overview. | Отклонён |
| C. VM в feature | `TasksViewModel` в `:feature:tasks`, шаринг через app wiring. | Изоляция в фиче. | Нестандартно для shared-состояния marle; менее очевидный activity-scope wiring. | Отклонён |

## Design

### Data model (`:core:data`)

```kotlin
enum class TaskStatus { TODO, IN_PROGRESS, IDEA }

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val status: TaskStatus = TaskStatus.TODO,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
```

Notes:
- `TaskStatus` хранится как `String` через Room converter/`@TypeConverters` или простой `name()`-adapter, по паттерну проекта (уточнить в плане по существующим enum-конвертерам).
- `isDone` независим от `status`: пользователь может выполнить задачу в любом статусе. Сегмент фильтрует по `status`; чекбокс отражает `isDone`.
- Сортировка: активные/по статусу — `isDone ASC, createdAtMillis DESC` (невыполненные сверху), либо как уточнит реализация по макету; зафиксировать в плане.

### DAO/Repository

`TaskDao`:
- `observeTasks(): Flow<List<Task>>` — все задачи.
- `getTaskById(id: Long): Task?`
- `insert(task: Task): Long`
- `update(task: Task)`
- `deleteById(id: Long)`
- `deleteByIds(ids: List<Long>)`
- `setDone(ids: List<Long>, done: Boolean)`
- `setStatus(ids: List<Long>, status: TaskStatus)`

`TaskRepository`/`TaskRepositoryImpl`: обёртка над DAO, `onError: SharedFlow<Unit>` по паттерну репозиториев, `catchDbErrors`.

### Room migration

- Bump DB version 23 → 24.
- Migration 23→24: `CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, status TEXT NOT NULL, isDone INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)`.
- Register migration in `FinanceDatabase.allMigrations()` and include entity in `@Database`.
- Add schema JSON `23.json` already exists; generate/commit `24.json` via KSP/Room schema export.
- Add migration test in `:core:data` androidTest (`MigrationTest`) for 23→24.

### Presentation (`:core:presentation`)

`TasksViewModel` (Hilt, activity-scoped in `MainActivity`):
- `tasks: StateFlow<List<Task>?>` from repository.
- `activeTasks`: derived flow/list for Overview — `!isDone`, limit 3 (или все невыполненные, UI берёт первые 3).
- Actions: `addTask(title, status)`, `updateTask(id, title, status)`, `toggleDone(task)`, `setDone(ids, done)`, `deleteTask(id)`, `deleteTasks(ids)`, `moveTasks(ids, status)`.
- UI events via `EventHelper` + `safeLaunch`, generic load/save/delete errors.
- Selection state can live in screen (`rememberSaveable` set of ids) to keep VM simple; VM only performs actions.

### Feature UI (`:feature:tasks`)

New module `:feature:tasks` (namespace `com.example.marle.feature.tasks`), deps like `:feature:goals` + `:core:presentation`.

`TasksScreen`:
- Top: `header-h1` «Задачи»; right action opens add dialog/sheet.
- Segments: «Сделать / В процессе / Идеи» mapped to `TODO/IN_PROGRESS/IDEA`; selected segment filters list by `status`.
- List: task rows with title + checkbox (`isDone`). Tap row = edit dialog (title + status). Long press enters selection mode.
- Empty state per segment: simple text `Пока нет задач` / existing string or task-specific string.
- Add/edit: bottom sheet/dialog with single `AppTextField` title + status selector (3 segments/chips), confirm/cancel. No separate route needed.

Selection mode:
- Trigger: long press or explicit select affordance.
- Top bar shows `N элемента/элементов`.
- Selected cards get visual selection border (match `#c9f938` intent, use design token/closest theme color).
- Bottom `bs.actionCard`/action bar: **Удалить**, **Переместить** (choose target status), **Отметить выполненными**. For MVP, actions can be represented by clear buttons in bottom bar; if `bs.actionCard` component is not reusable as-is, implement equivalent simple bottom action row using existing design system components.

Overview block (`:feature:overview`):
- Replace placeholder `ActionCard` with task-aware block: show first 3 `!isDone` tasks with checkbox; tap block/header navigates to `Screen.Tasks`.
- Checkbox toggles done via `TasksViewModel`.
- Empty: keep current empty subtitle.

### Navigation / wiring

- `Screen.Tasks` in `core/ui/.../Screen.kt`.
- `MarleDestination.TASKS` in `app/.../MarleDestination.kt`; register in `marleScreens`/`NavGraph`.
- `MainActivity`: create activity-scoped `TasksViewModel` (Hilt) and pass to `MarleNavGraph` / Overview.
- `NavGraph`: `composable(Screen.Tasks.route)` or destination entry; pass `tasksViewModel`, privacy flags not needed unless we mask titles (not required now).
- `settings.gradle.kts`: include `:feature:tasks`.
- `app/build.gradle.kts`: implementation `:feature:tasks`.
- `core/presentation` depends on `:core:data` already; add VM only.
- `core/data` DI: provide `TaskDao`, `TaskRepository`.

### Strings

Add to `:feature:tasks` `res/values/strings.xml` and `values-en` (and any locales project expects — follow existing module convention). Reuse/extend overview strings as needed:
- `tasks_title` = «Задачи»
- `tasks_status_todo` = «Сделать»
- `tasks_status_in_progress` = «В процессе»
- `tasks_status_idea` = «Идеи»
- `tasks_empty` / per-status empty
- add/edit/delete/move/done labels, selection count plural.

### Tests / checks

- `:core:data`: DAO/repository unit tests if pattern exists; migration test 23→24; schema 24.json.
- `:core:presentation`: `TasksViewModelTest` (add/update/toggle/move/delete/selection actions, error events).
- `:feature:tasks`: compile + preview; optional Compose UI tests later.
- Full checks before completion: `./gradlew.bat :core:data:testDebugUnitTest :core:presentation:testDebugUnitTest :feature:tasks:testDebugUnitTest` as applicable, `compileDebugKotlin`, `checkModuleBoundaries`, and final `testDebugUnitTest` / `assembleDebug` depending on risk.
- Update `docs/history.md` after implementation.

## Risks / open points

- **Figma MCP deep read partially blocked**: Desktop Bridge plugin was busy after previous long `EXECUTE_CODE`; segment labels were confirmed from `7311:87135`, but `bs.actionCard` exact label/icon and some selection details should be rechecked before pixel-sensitive UI polish.
- **Done vs status semantics**: MVP treats `isDone` as checkbox completion independent of status segment. If product wants “Выполненные” as separate status/list, adjust before implementation.
- **Mass action UI**: exact visual may need small adaptation to existing design system components; behavior is fixed.
- **Backup/restore**: current backup covers transactions/categories/goals/cashback/merchants; tasks likely need backup support in follow-up. Not included in MVP unless requested.

## Approval gate

No product code/scaffolding before explicit approval of this design. After approval: invoke `writing-plans` for implementation plan.