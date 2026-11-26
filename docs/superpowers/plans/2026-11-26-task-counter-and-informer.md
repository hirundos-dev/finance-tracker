# Task counter and conditional informer Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Показывать на главной число задач в статусе «В процессе» без чекбоксов и показывать информер в карточке задачи только по истечении порога пребывания в текущем статусе.

**Architecture:** Одно новое поле `statusChangedAtMillis` в entity `Task` с миграцией Room 25→26 и backfill из `createdAtMillis`; время обновляется при смене статуса. Счётчик выводится как `StateFlow<Int>` в `TasksViewModel`, карточка главной становится кнопкой с числом. Информер вычисляется чистой функцией в `:feature:tasks` из статуса и времени, текст берётся из ресурсов; старые колонки информера остаются в БД, но не используются.

**Tech Stack:** Kotlin, Jetpack Compose, Room 2.x, Coroutines/Flow, Hilt, JUnit4 + Kotest + Turbine + MockK, Gradle.

**Spec:** `docs/superpowers/specs/2026-11-26-task-counter-and-informer-design.md`

## Global Constraints

- Пороги: `IN_PROGRESS` 14 дней, `TODO` 60 дней, `IDEA` 240 дней; сравнение включительное (`>=`).
- Отсчёт от `statusChangedAtMillis`, не от `createdAtMillis`; для старых строк миграция подставляет `createdAtMillis`.
- Выполненные задачи (`isDone == true`) информер не показывают; `setDone` время статуса не сбрасывает.
- Счётчик: `status == IN_PROGRESS && !isDone`; на главной нет списка задач и чекбоксов; карточка целиком — `Role.Button`, включая ноль.
- Версия БД 25→26, миграция добавляется в `allMigrations()`, генерируется `26.json`; destructive migration запрещена.
- Новые библиотеки не добавлять; `GlobalScope` запрещён; границы модулей проверяются `checkModuleBoundaries`.
- Все пользовательские строки — ru (`values/strings.xml`) и en (`values-en/strings.xml`); короткий дизайн уже утверждён.
- Каждый task заканчивается записью в `docs/history.md` (Phase 1–4 `docs/safe-fix.md`) и отдельным коммитом только своих файлов.

## Review Focus

- Старая БД v25 без `statusChangedAtMillis` → после миграции время равно `createdAtMillis`, данные задач сохраняются. Тест: `migration_25_to_26_adds_status_changed_at` в Task 1.
- Смена статуса через форму и через массовое «Переместить» перезапускает отсчёт, а отметка `isDone` — нет. Тесты: `updateTask resets statusChangedAtMillis only when status differs`, `setStatus passes current time to dao`, `toggleDone preserves statusChangedAtMillis` в Task 2.
- Ровно на пороге информер уже показывается, за день до порога — ещё нет; отсчёт не может быть отрицательным при будущем времени. Тесты в Task 3: `informer appears at thresholds`, `no informer before threshold or in future`, `done task has no informer`.
- Счётчик не учитывает выполненные задачи и статусы «Сделать»/«Идеи», ноль тоже кликабелен. Тест: `inProgressCount counts only active in-progress tasks` в Task 4; код карточки проверяется на отсутствие `Checkbox`/`onToggle`.
- Старые вручную введённые тексты информера перестают отображаться, колонки остаются в БД. Тест: `informer fields are no longer accepted by form` (компиляция: удалённые параметры/строки не используются) в Task 3.

---

### Task 1: Поле времени перехода и миграция 25→26

**Files:**
- Modify: `core/data/src/main/java/com/example/marle/data/Task.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt` (version, `MIGRATION_24_25` сосед, `allMigrations()`)
- Create: `core/data/schemas/com.example.marle.data.FinanceDatabase/26.json` (генерируется KSP)
- Test: `core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt`
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: схема v25 с колонками `description`, `tag`, `informerTitle`, `informerDescription`.
- Produces: `Task.statusChangedAtMillis: Long` (non-null, default `System.currentTimeMillis()`); версия БД 26; `FinanceDatabase.MIGRATION_25_26`; `allMigrations()` включает её.

- [ ] **Step 1: Write the failing test**

В `MigrationTest.kt` добавить тест `migration_25_to_26_adds_status_changed_at`: создать БД v25 через `helper.createDatabase(TEST_DB, 25)`, вставить задачу с `createdAtMillis = 1000`, прогнать `helper.runMigrationsAndValidate(TEST_DB, 26, true, *FinanceDatabase.allMigrations())`, проверить `PRAGMA table_info('tasks')` содержит `statusChangedAtMillis` и что его значение равно 1000.

- [ ] **Step 2: Run test to verify it fails**

Run: `gradlew :core:data:compileDebugAndroidTestKotlin` Expected: FAIL (`MIGRATION_25_26` не существует / версия 26 недоступна).

- [ ] **Step 3: Implement the field and migration**

В `Task.kt` добавить `val statusChangedAtMillis: Long = System.currentTimeMillis()`. В `FinanceDatabase.kt`: `version = 26`; новый `MIGRATION_25_26` с `ALTER TABLE tasks ADD COLUMN statusChangedAtMillis INTEGER` и `UPDATE tasks SET statusChangedAtMillis = createdAtMillis`; добавить в конец `allMigrations()`.

- [ ] **Step 4: Run test to verify it passes**

Run: `gradlew :core:data:connectedDebugAndroidTest --tests '*MigrationTest.migration_25_to_26_adds_status_changed_at*'` Expected: PASS на `emulator-5554`; при отсутствии устройства — хотя бы `:core:data:compileDebugAndroidTestKotlin` PASS, факт отсутствия устройства зафиксировать в отчёте.

- [ ] **Step 5: Commit**

`git add core/data/src/main/java/com/example/marle/data/Task.kt core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt core/data/schemas/com.example.marle.data.FinanceDatabase/26.json core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt docs/history.md` → `git commit -m "feat: хранить время перехода задачи в статус"`

### Task 2: Обновление времени при смене статуса

**Files:**
- Modify: `core/data/src/main/java/com/example/marle/data/TaskDao.kt` (`setStatus`)
- Modify: `core/data/src/main/java/com/example/marle/data/TaskRepositoryImpl.kt` (`setStatus`)
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/TasksViewModel.kt` (`updateTask`)
- Test: `core/data/src/test/java/com/example/marle/data/TaskRepositoryImplTest.kt`
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/TasksViewModelTest.kt`
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: `Task.statusChangedAtMillis`, `TaskRepository.setStatus(ids: List<Long>, status: TaskStatus)`.
- Produces: `TaskDao.setStatus(ids: List<Long>, status: TaskStatus, changedAtMillis: Long)`; `TaskRepositoryImpl.setStatus` подставляет текущее время; `TasksViewModel.updateTask` сохраняет старое время, если статус не изменился, и новое, если изменился.

- [ ] **Step 1: Write the failing tests**

В `TaskRepositoryImplTest`: `setStatus passes current time to dao` — записать `before = System.currentTimeMillis()`, вызвать `repository.setStatus(listOf(3), TaskStatus.IDEA)`, `coVerify { dao.setStatus(listOf(3), TaskStatus.IDEA, match { it in before..System.currentTimeMillis() }) }`. В `TasksViewModelTest`: `updateTask resets statusChangedAtMillis only when status differs` — для `existing` со статусом `TODO` и `statusChangedAtMillis = 123L` проверить, что `updateTask(..., TaskStatus.TODO, ...)` оставляет 123, а `updateTask(..., TaskStatus.IN_PROGRESS, ...)` пишет значение >= `before`. Обновить существующий тест `updateTask keeps isDone and createdAtMillis` под новое поле.

- [ ] **Step 2: Run tests to verify they fail**

Run: `gradlew :core:data:testDebugUnitTest --tests '*TaskRepositoryImplTest*' :core:presentation:testDebugUnitTest --tests '*TasksViewModelTest*'` Expected: FAIL (несовпадение сигнатуры `dao.setStatus` / неизменённое время).

- [ ] **Step 3: Implement minimal changes**

`TaskDao.setStatus`: `@Query("UPDATE tasks SET status = :status, statusChangedAtMillis = :changedAtMillis WHERE id IN (:ids)")` с третьим параметром. `TaskRepositoryImpl.setStatus`: `taskDao.setStatus(ids, status, System.currentTimeMillis())`. В `TasksViewModel.updateTask`: при `task.status != status` подставить `statusChangedAtMillis = System.currentTimeMillis()` в `task.copy(...)`, иначе оставить как есть.

- [ ] **Step 4: Run tests to verify they pass**

Run: те же команды, что в Step 2. Expected: PASS.

- [ ] **Step 5: Commit**

`git add core/data/src/main/java/com/example/marle/data/TaskDao.kt core/data/src/main/java/com/example/marle/data/TaskRepositoryImpl.kt core/presentation/src/main/java/com/example/marle/core/presentation/TasksViewModel.kt core/data/src/test/.../TaskRepositoryImplTest.kt core/presentation/src/test/.../TasksViewModelTest.kt docs/history.md` → `git commit -m "fix: обновлять время статуса задачи при перемещении"`

### Task 3: Условный информер вместо ручных полей

**Files:**
- Create: `feature/tasks/src/main/java/com/example/marle/feature/tasks/TaskInformer.kt`
- Modify: `feature/tasks/src/main/java/com/example/marle/feature/tasks/TasksScreen.kt` (`TaskRow`, `TaskFormSheet`, `TasksScreenContent`)
- Modify: `feature/tasks/src/main/res/values/strings.xml`
- Modify: `feature/tasks/src/main/res/values-en/strings.xml`
- Test: `feature/tasks/src/test/java/com/example/marle/feature/tasks/TaskInformerTest.kt`
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: `Task.statusChangedAtMillis`, `Task.status`, `Task.isDone`.
- Produces: `internal data class TaskInformer(val titleRes: Int, val descriptionRes: Int)`; `internal fun taskInformer(task: Task, nowMillis: Long = System.currentTimeMillis()): TaskInformer?`; внутренние константы порогов 14/60/240 дней.

- [ ] **Step 1: Write the failing test**

`TaskInformerTest` (JUnit4 + Kotest): `informer appears at thresholds` — для каждого статуса проверить `null` за 1 мс до порога и не-null ровно на пороге (14/60/240 дней); `done task has no informer` — задача с `isDone = true` и возрастом 300 дней даёт `null`; `no informer in future` — `statusChangedAtMillis = now + DAY` даёт `null`. Проверить конкретные `titleRes`/`descriptionRes` для каждого статуса.

- [ ] **Step 2: Run test to verify it fails**

Run: `gradlew :feature:tasks:testDebugUnitTest --tests '*TaskInformerTest*'` Expected: FAIL (`Unresolved reference: taskInformer`).

- [ ] **Step 3: Implement helper and wire UI**

Создать `TaskInformer.kt` с чистой функцией и константами. В `TaskRow` заменить чтение `task.informerTitle/informerDescription` на `taskInformer(task)`; показывать блок только при не-null. Удалить параметры `informerTitle`/`informerDescription` из `TaskFormSheet`, его вызова и из `TasksViewModel.addTask/updateTask` вместе с подачей в `Task(...)`/`task.copy(...)`; обновить тест `addTask and updateTask persist optional fields`, оставив проверку `description`/`tag`. В ru/en добавить 6 строк для заголовков/текстов трёх информеров и удалить `tasks_informer_title_label`, `tasks_informer_description_label`.

- [ ] **Step 4: Run tests to verify it passes**

Run: `gradlew :feature:tasks:testDebugUnitTest :feature:tasks:compileDebugKotlin` Expected: PASS.

- [ ] **Step 5: Commit**

`git add feature/tasks/... docs/history.md` → `git commit -m "feat: показывать информер по времени в статусе"`

### Task 4: Счётчик «В процессе» на главной

**Files:**
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/TasksViewModel.kt` (`activeTasks` → `inProgressCount`)
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/TasksViewModelTest.kt`
- Modify: `feature/overview/src/main/java/com/example/marle/feature/overview/components/ActiveTasksCard.kt`
- Modify: `feature/overview/src/main/java/com/example/marle/feature/overview/OverviewScreen.kt`
- Modify: `feature/overview/src/main/res/values/strings.xml`
- Modify: `feature/overview/src/main/res/values-en/strings.xml`
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: `TasksViewModel.tasks: StateFlow<List<Task>?>`.
- Produces: `TasksViewModel.inProgressCount: StateFlow<Int>`; `ActiveTasksCard(inProgressCount: Int, onOpen: () -> Unit, modifier: Modifier = Modifier)`.

- [ ] **Step 1: Write the failing test**

Заменить тест `activeTasks takes first three not done` на `inProgressCount counts only active in-progress tasks`: список из выполненной задачи «В процессе», двух активных «В процессе», активных «Сделать» и «Идеи» → ожидаемое значение 2. Добавить проверку, что при `observeTasks()` = `null` счётчик даёт 0.

- [ ] **Step 2: Run test to verify it fails**

Run: `gradlew :core:presentation:testDebugUnitTest --tests '*TasksViewModelTest*'` Expected: FAIL (`inProgressCount` отсутствует).

- [ ] **Step 3: Implement count and card**

В VM заменить `activeTasks` на `inProgressCount: StateFlow<Int>` (`list?.count { it.status == TaskStatus.IN_PROGRESS && !it.isDone } ?: 0`). В `ActiveTasksCard` убрать `tasks`, `onToggle`, `Checkbox`, список и пустую подпись; оставить карточку-кнопку с заголовком, числом `FinanceTypography.numberXXL_strong` и plural-подписью «в процессе». Добавить plural `overview_tasks_in_progress` в ru/en, удалить `overview_active_tasks_empty`. В `OverviewScreen` собирать `inProgressCount` и передавать только его и `onOpen`.

- [ ] **Step 4: Run tests to verify it passes**

Run: `gradlew :core:presentation:testDebugUnitTest :feature:overview:compileDebugKotlin` Expected: PASS.

- [ ] **Step 5: Commit**

`git add core/presentation/... feature/overview/... docs/history.md` → `git commit -m "fix: показывать на главной число задач в процессе"`

### Task 5: Сквозная проверка и установка на устройство

**Files:**
- Modify: `docs/history.md` (итоговая запись Phase 3/4)

**Interfaces:**
- Consumes: все четыре предыдущих task.
- Produces: подтверждённая сборка и установленная на `emulator-5554` версия с БД 26.

- [ ] **Step 1: Full verification**

Run: `gradlew testDebugUnitTest checkModuleBoundaries assembleDebug --rerun-tasks` Expected: BUILD SUCCESSFUL, 0 failures; `checkModuleBoundaries` — «Границы модулей соблюдены».

- [ ] **Step 2: Install without losing data**

Run: `adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk`, затем запустить приложение и прочитать `PRAGMA user_version` из `databases/finance_database` через `run-as`. Expected: `user_version = 26`, без FATAL EXCEPTION в logcat.

- [ ] **Step 3: Manual spot-check**

Открыть главную — число вместо списка, тап по карточке ведёт в «Задачи»; открыть экран задач и убедиться, что у существующих задач нет информера, пока не пройден порог. Пороги 14/60/240 дней проверены юнит-тестами Task 3; подготовку искусственно состаренных задач БД делать только по отдельному запросу.

- [ ] **Step 4: Commit history entry**

`git add docs/history.md` → `git commit -m "docs: зафиксировать проверку счётчика и информера"`
