# Task Tracker — приведение к спеке (4 пункта) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: use executing-plans/subagent-driven-development. Steps use `- [ ]`.

**Goal:** Привести незакоммиченный MVP трекера задач в соответствие с 4 пунктами спеки и Figma.

**Architecture:** Rightening в существующем worktree `merchants`; не трогать посторонние audit-fix правки. Изменения идут по одному коммиту на пункт.

**Tech Stack:** Kotlin, Compose, Room 24→25, Hilt, Kotest/JUnit4, MockK/Turbine.

**Spec:** `docs/superpowers/specs/2026-05-21-task-tracker-design.md` + 4 пункта пользовательской спеки + Figma `7311:87135`, `7311:87825`, `7342:21135`, `7081:37377`.

## Global Constraints

- Новые библиотеки запрещены. Compose UI-тесты не добавляются (ruling R5: нет ui-test зависимостей).
- Схема БД меняется только с миграцией и обновлённым `allMigrations()` + schema JSON.
- `GlobalScope` запрещён — только `viewModelScope`/`safeLaunch`.
- Каждая правка: Phase 1–4 `docs/safe-fix.md`, запись в `docs/history.md`, коммит только своих файлов.
- Не трогать `.idea/*`, `.superpowers/*` и чужие audit-fix файлы.
- Сообщения коммитов: `fix:`/`feat:` + краткое описание.

## Review Focus

- Пустые/null поля карточки: не занимают высоту, не рисуют Spacer/Tag.
- TalkBack: карточка Overview = одна кнопка, чекбокс = отдельный `Role.Checkbox`.
- Выбор не «протекает» между сегментами; массовый done удалён, одиночный чекбокс работает.
- Миграция 24→25 сохраняет существующие задачи (новые колонки nullable).
- Порядок сегментов одинаков в фильтре, форме и шторке перемещения.

---

### Task 1: Порядок сегментов IN_PROGRESS → TODO → IDEA

**Files:**
- Modify: `feature/tasks/src/main/java/com/example/marle/feature/tasks/TasksScreen.kt:58`
- Test: `feature/tasks/src/test/java/com/example/marle/feature/tasks/TaskSegmentOrderTest.kt`
- Modify: `docs/history.md`

- [ ] Step 1:pedUpdate `TaskSegmentOrderTest` expectation to `listOf(IN_PROGRESS, TODO, IDEA)`.
- [ ] Step 2: Run `:feature:tasks:testDebugUnitTest --tests '*TaskSegmentOrderTest'` → FAIL.
- [ ] Step 3: Change `taskStatusOrder` in `TasksScreen.kt` to `[IN_PROGRESS, TODO, IDEA]` (метки ru/en уже верны).
- [ ] Step 4: Run test → PASS; run `compileDebugKotlin`.
- [ ] Step 5: Add history entry; stage only these files; commit `fix: упорядочить сегменты задач по макету`.

### Task 2: Bottom bar выбора — ровно 2 кнопки

**Files:**
- Modify: `feature/tasks/src/main/java/com/example/marle/feature/tasks/TasksScreen.kt` (wrapper, `TasksScreenContent`, `BulkActions`)
- Modify: `feature/tasks/src/main/res/values/strings.xml`, `values-en/strings.xml`
- Modify: `docs/history.md`

- [ ] Step 1: Verify by read: `BulkActions` has 3 buttons and `onSetDone` is passed only for bulk; no JVM-testable pure logic exists (R5), so the "test" is a compile-time contract check — remove `onSetDone` from `TasksScreenContent` signature first and run `:feature:tasks:compileDebugKotlin` → FAIL (unresolved reference in call site).
- [ ] Step 2: Remove `onSetDone` parameter and its call site; remove `onDone` param and third `Button` from `BulkActions`; remove `tasks_done_button` from both locales. Keep `TasksViewModel.setDone` for single checkbox toggle.
- [ ] Step 3: Run `:feature:tasks:compileDebugKotlin` + `:feature:tasks:testDebugUnitTest` → PASS.
- [ ] Step 4: Add history entry; stage only these files; commit `fix: убрать массовую отметку выполненными из трекера задач`.

### Task 3: Карточка задачи — описание, тег, информер (БД 24→25)

**Files:**
- Modify: `core/data/.../Task.kt`, `FinanceDatabase.kt`, `core/data/schemas/.../25.json` (generated)
- Test: `core/data/src/androidTest/.../MigrationTest.kt`, `core/presentation/src/test/.../TasksViewModelTest.kt`
- Modify: `core/presentation/.../TasksViewModel.kt`, `feature/tasks/.../TasksScreen.kt`, both `strings.xml`
- Modify: `docs/history.md`

- [ ] Step 1: Add failing `TasksViewModelTest` asserting `addTask`/`updateTask` persist `description`, `tag`, `informerTitle`, `informerDescription`; run → FAIL.
- [ ] Step 2: Add failing `MigrationTest.migration_24_to_25_adds_nullable_task_fields` (columns present, old row survives). Instrumented test — no device; verify by compile of androidTest sources and code review, record as unverified at runtime.
- [ ] Step 3: Extend `Task` with 4 nullable fields (defaults `null`); add `MIGRATION_24_25` (4 × `ALTER TABLE tasks ADD COLUMN ... TEXT`), bump version to 25, register in `allMigrations()`.
- [ ] Step 4: Extend `TasksViewModel.addTask/updateTask` with optional params with defaults; pass values into entity/`copy()`.
- [ ] Step 5: Render in `TaskRow`: title (always), description if not blank, `Tag(..., scheme = INFO)` if tag not blank, informer banner (title/description) if either not blank. No Spacer for missing fields.
- [ ] Step 6: Extend `TaskFormSheet` with 4 optional fields and screen state; `openForm` loads/clears them; `onSave` passes them.
- [ ] Step 7: Run `:core:data:testDebugUnitTest :core:presentation:testDebugUnitTest :feature:tasks:testDebugUnitTest compileDebugKotlin checkModuleBoundaries` → PASS; generate/commit `25.json`.
- [ ] Step 8: Add history entry; stage only these files; commit `feat: добавить описание, тег и информер в задачи`.

### Task 4: Вся карточка активных задач кликабельна

**Files:**
- Modify: `feature/overview/.../components/ActiveTasksCard.kt`
- Modify: `docs/history.md`

- [ ] Step 1: Verify by read: current code has `clickable` on title/empty/task name; expected — single `clickable(role = Role.Button)` on `Column`, checkbox separate. No ui-test deps (R5) → compile + code review verification.
- [ ] Step 2: Restore `.clickable(role = Role.Button, onClick = onOpen)` on `Column` before `padding`; remove three internal `clickable` modifiers; update KDoc to describe TalkBack semantics.
- [ ] Step 3: Run `:feature:overview:compileDebugKotlin` + full `testDebugUnitTest checkModuleBoundaries assembleDebug` → PASS.
- [ ] Step 4: Add history entry; stage only these files; commit `fix: сделать всю карточку активных задач кликабельной`.

## Self-review

- Spec coverage: 4/4 points have tasks.
- Types: `Task` fields flow entity → VM → form → row with identical names/nullability.
- Review Focus covered by Task 2 (bulk), Task 3 (null fields, migration), Task 4 (accessibility), Task 1 (order).
- Proportion: plan shorter than code it describes.
