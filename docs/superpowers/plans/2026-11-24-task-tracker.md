# Task Tracker MVP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Добавить офлайн-трекер общих задач: экран «Задачи», блок «Активные задачи» на Overview и локальное хранение в Room.

**Architecture:** Вариант A из спеки: `Task`/DAO/repository в `:core:data`, общий activity-scoped `TasksViewModel` в `:core:presentation`, UI в новом `:feature:tasks`. Room обновляется с 23 до 24; `isDone` хранится отдельно от статуса-сегмента, поэтому выполненная задача остаётся в своём сегменте.

**Tech Stack:** Kotlin, Jetpack Compose, Room/KSP, Hilt, Coroutines/Flow, JUnit4 + Kotest + MockK + Turbine, Gradle Kotlin DSL.

**Spec:** `docs/superpowers/specs/2026-05-21-task-tracker-design.md`

## Global Constraints

- Статусы ровно три: `TODO` / `IN_PROGRESS` / `IDEA`; подписи «Сделать» / «В процессе» / «Идеи».
- Пользовательские поля задачи в MVP: только `title`; описание, тег и informer не добавлять.
- Overview показывает первые 3 задач с `!isDone`; чекбокс переключает `isDone` без смены статуса.
- Бэкап/восстановление задач, поиск, история и фильтры в MVP не входят.
- Новые библиотеки не добавлять; границы модулей — `openspec/specs/module-boundaries/spec.md`.
- Сохранить существующие uncommitted audit-fix правки; не стейджить и не перезаписывать их.
- **Коммиты, пуш и PR не делать без отдельного запроса пользователя.** Каждая задача заканчивается проверкой отсутствия нового коммита.
- Локализация: `values/strings.xml` (ru) и `values-en/strings.xml` (en) в каждом модуле, где добавляются строки.

## Review Focus

- Обновление с v23 с существующими финансовыми данными: таблица `tasks` создаётся, остальные таблицы не пересоздаются → тест миграции 23→24 в Task 1.
- Битое/неизвестное значение `status` в БД: fallback в `TODO`, без краша → тест конвертера в Task 1.
- Пустой или пробельный `title`: задача не создаётся и не сохраняется → тест `addTask` в Task 3.
- `isDone` независим от сегмента: toggle сохраняет `status`, move сохраняет `isDone` → тесты в Task 3.
- Пустой набор id для массовых действий: не вызывается ни один DAO-метод, UI не показывает действия при 0 выбранных → тест в Task 3; в Task 4 это проверяется ревьюером по коду, Compose UI-тесты в MVP не добавляются.

---

## File Structure

| Файл | Ответственность |
|---|---|
| `core/data/.../Task.kt` | `Task` entity + `TaskStatus` enum (по образцу `Transaction.kt`, где enum живёт рядом с entity). |
| `core/data/.../Converters.kt` | `TaskStatus` ↔ `String` конвертеры Room. |
| `core/data/.../FinanceDatabase.kt` | entity v24, `MIGRATION_23_24`, регистрация миграции. |
| `core/data/.../TaskDao.kt`, `TaskRepository.kt`, `TaskRepositoryImpl.kt` | Чтение/запись задач, обработка ошибок БД. |
| `core/data/.../di/AppModule.kt` | Провайдеры `TaskDao` и `TaskRepository`. |
| `core/presentation/.../TasksViewModel.kt` | Общее состояние `tasks`/`activeTasks` и все действия. |
| `core/presentation/src/main/res/values*/strings.xml` | Строки ошибок ViewModel. |
| `feature/tasks/**` | Новый модуль: `TasksScreen`, строки ru/en, минимальный тест порядка сегментов. |
| `core/ui/.../Screen.kt`, `app/.../MarleDestination.kt`, `NavGraph.kt`, `MainActivity.kt`, `MarleApp.kt` | Маршрут и activity-scoped wiring. |
| `feature/overview/.../OverviewScreen.kt`, `components/ActiveTasksCard.kt` | Блок «Активные задачи» вместо текущей заглушки. |
| `app/src/androidTest/.../MarleNavGraphTest.kt` | Проверка контракта нового маршрута. |
| `docs/history.md` | Запись о реализации. |

---

### Task 1: Room entity, converter и миграция 23→24

**Files:**
- Create: `core/data/src/main/java/com/example/marle/data/Task.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/Converters.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt`
- Test: `core/data/src/test/java/com/example/marle/data/ConvertersTest.kt`
- Test: `core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt`
- Generated (verify): `core/data/schemas/com.example.marle.data.FinanceDatabase/24.json`

**Interfaces:**
- Consumes: существующий `Converters`, `FinanceDatabase.allMigrations()`, schema `23.json`.
- Produces:
  - `enum class TaskStatus { TODO, IN_PROGRESS, IDEA }`
  - `@Entity(tableName = "tasks") data class Task(val id: Long = 0, val title: String, val status: TaskStatus = TODO, val isDone: Boolean = false, val createdAtMillis: Long = System.currentTimeMillis())`
  - `Converters.fromTaskStatus(status: TaskStatus): String`, `Converters.toTaskStatus(name: String): TaskStatus` (неизвестное значение → `TODO`)
  - `FinanceDatabase.MIGRATION_23_24`, `version = 24`, entity `Task::class` в `@Database`.

- [ ] **Step 1: Добавить красные тесты конвертера**

В `ConvertersTest.kt`:

```kotlin
@Test fun `fromTaskStatus stores enum name`() {
    converters.fromTaskStatus(TaskStatus.IN_PROGRESS) shouldBe "IN_PROGRESS"
}
@Test fun `toTaskStatus restores known names`() {
    converters.toTaskStatus("IDEA") shouldBe TaskStatus.IDEA
}
@Test fun `toTaskStatus falls back to TODO for unknown value`() {
    converters.toTaskStatus("UNKNOWN") shouldBe TaskStatus.TODO
}
```

- [ ] **Step 2: Проверить RED**

Run: `./gradlew.bat :core:data:testDebugUnitTest --tests '*ConvertersTest' --console=plain`
Expected: FAIL с unresolved reference `TaskStatus` / `fromTaskStatus`.

- [ ] **Step 3: Создать `Task.kt` и конвертеры**

`Task.kt`: один файл на entity + enum, как в `Transaction.kt`. `@PrimaryKey(autoGenerate = true)` у `id`, все поля `val`. `Converters.kt`: `name`/`valueOf` с fallback `TaskStatus.TODO` по образцу `TransactionType`.

- [ ] **Step 4: Проверить GREEN**

Run: `./gradlew.bat :core:data:testDebugUnitTest --tests '*ConvertersTest' --console=plain`
Expected: PASS.

- [ ] **Step 5: Добавить красный инструментальный тест миграции**

В `MigrationTest.kt`:

```kotlin
@Test
fun migration_23_to_24_creates_tasks_table() {
    helper.createDatabase(TEST_DB, 23).close()
    val db = helper.runMigrationsAndValidate(TEST_DB, 24, true, *FinanceDatabase.allMigrations())
    val columns = mutableListOf<String>()
    db.query("PRAGMA table_info('tasks')").use { c ->
        val i = c.getColumnIndex("name")
        while (c.moveToNext()) columns += c.getString(i)
    }
    columns.toSet() shouldBe setOf("id", "title", "status", "isDone", "createdAtMillis")
    db.execSQL("INSERT INTO tasks(title, status, isDone, createdAtMillis) VALUES('Покупка','TODO',0,1000)")
    db.query("SELECT title, status, isDone FROM tasks").use { c ->
        c.moveToNext() shouldBe true
        c.getString(0) shouldBe "Покупка"
        c.getString(1) shouldBe "TODO"
        c.getInt(2) shouldBe 0
    }
    db.close()
}
```

- [ ] **Step 6: Проверить RED миграции**

Run: `./gradlew.bat :core:data:connectedDebugAndroidTest --tests '*MigrationTest.migration_23_to_24_creates_tasks_table' --console=plain`
Expected: FAIL (не определён `MIGRATION_23_24` в `allMigrations()` или валидация схемы 24). Нужен запущенный эмулятор.

- [ ] **Step 7: Реализовать миграцию**

В `FinanceDatabase.kt`: `version = 24`, `Task::class` в `entities`, `MIGRATION_23_24` с `CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, status TEXT NOT NULL, isDone INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)`, добавить в конец `allMigrations()`. Метод `abstract fun taskDao(): TaskDao` добавляется в Task 2 вместе с самим `TaskDao`, чтобы Task 1 компилировался без отсутствующего типа.

- [ ] **Step 8: Проверить GREEN и схему**

Run: `./gradlew.bat :core:data:connectedDebugAndroidTest --tests '*MigrationTest.migration_23_to_24_creates_tasks_table' :core:data:compileDebugKotlin --console=plain`
Expected: PASS; `24.json` создан KSP в `core/data/schemas/com.example.marle.data.FinanceDatabase/24.json` и содержит таблицу `tasks`. Если эмулятор недоступен — явно отметить миграцию как непроверенную и оставить инструментальный тест на следующий прогон.

- [ ] **Step 9: Проверить отсутствие коммита**

Run: `git log -1 --oneline`, `git status --short`. Expected: HEAD не изменился; audit-fix файлы остаются в `M`.

---

### Task 2: TaskDao и TaskRepository

**Files:**
- Create: `core/data/src/main/java/com/example/marle/data/TaskDao.kt`
- Create: `core/data/src/main/java/com/example/marle/data/TaskRepository.kt`
- Create: `core/data/src/main/java/com/example/marle/data/TaskRepositoryImpl.kt`
- Create: `core/data/src/test/java/com/example/marle/data/TaskRepositoryImplTest.kt`
- Modify: `core/data/src/main/java/com/example/marle/di/AppModule.kt`

**Interfaces:**
- Consumes: `Task`, `TaskStatus`, `catchDbErrors` из `RepositoryFlow.kt`.
- Produces:

```kotlin
interface TaskRepository {
    val onError: SharedFlow<Unit>
    fun observeTasks(): Flow<List<Task>>
    suspend fun getTaskById(id: Long): Task?
    suspend fun insert(task: Task): Long
    suspend fun update(task: Task)
    suspend fun deleteById(id: Long)
    suspend fun deleteByIds(ids: List<Long>)
    suspend fun setDone(ids: List<Long>, done: Boolean)
    suspend fun setStatus(ids: List<Long>, status: TaskStatus)
}
```

DAO — те же операции; `observeTasks()` сортирует `ORDER BY isDone ASC, createdAtMillis DESC`.

- [ ] **Step 1: Написать красные тесты репозитория**

`TaskRepositoryImplTest.kt` (MockK + `runTest`), минимальный набор:

```kotlin
@Test fun `insert delegates to dao and returns id`() = runTest {
    val slot = slot<Task>()
    coEvery { dao.insert(capture(slot)) } returns 7L
    repository.insert(Task(title = "Купить молоко")) shouldBe 7L
    slot.captured.status shouldBe TaskStatus.TODO
}
@Test fun `bulk methods delegate exact arguments`() = runTest {
    repository.setDone(listOf(1, 2), true)
    repository.setStatus(listOf(3), TaskStatus.IDEA)
    repository.deleteByIds(listOf(4, 5))
    coVerify { dao.setDone(listOf(1, 2), true) }
    coVerify { dao.setStatus(listOf(3), TaskStatus.IDEA) }
    coVerify { dao.deleteByIds(listOf(4, 5)) }
}
@Test fun `write errors are rethrown after logging`() = runTest {
    coEvery { dao.insert(any()) } throws IllegalStateException("db locked")
    shouldThrow<IllegalStateException> { repository.insert(Task(title = "x")) }
}
```

- [ ] **Step 2: Проверить RED**

Run: `./gradlew.bat :core:data:testDebugUnitTest --tests '*TaskRepositoryImplTest' --console=plain`
Expected: FAIL с unresolved `TaskDao`/`TaskRepository`.

- [ ] **Step 3: Реализовать DAO и репозиторий**

DAO: `@Query` для `observeTasks`/`getTaskById`/delete/update-наборов, `@Insert` для `insert`, `@Update` для `update`. Добавить `abstract fun taskDao(): TaskDao` в `FinanceDatabase`. `TaskRepositoryImpl`: `observeTasks()` через `.catchDbErrors(logger, "observeTasks", emptyList(), _onError)`; write-методы — `try/catch` с логированием и `throw e`, как в `GoalRepositoryImpl`.

- [ ] **Step 4: Проверить GREEN**

Run: `./gradlew.bat :core:data:testDebugUnitTest --tests '*TaskRepositoryImplTest' --console=plain`
Expected: PASS.

- [ ] **Step 5: Зарегистрировать DI и проверить компиляцию приложения**

В `AppModule.kt`: `provideTaskDao(database) = database.taskDao()`, `@Singleton provideTaskRepository(dao) = TaskRepositoryImpl(dao)`.
Run: `./gradlew.bat :core:data:compileDebugKotlin :app:compileDebugKotlin --console=plain`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Проверить отсутствие коммита**

Run: `git log -1 --oneline`. Expected: HEAD не изменился.

---

### Task 3: TasksViewModel

**Files:**
- Create: `core/presentation/src/main/java/com/example/marle/core/presentation/TasksViewModel.kt`
- Create: `core/presentation/src/test/java/com/example/marle/core/presentation/TasksViewModelTest.kt`
- Modify: `core/presentation/src/main/res/values/strings.xml`
- Modify: `core/presentation/src/main/res/values-en/strings.xml`

**Interfaces:**
- Consumes: `TaskRepository`, `EventHelper`, `@ApplicationContext Context`, `safeLaunch`, `CoreUiR.string.error_load`.
- Produces:

```kotlin
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    @ApplicationContext private val context: Context,
    private val eventHelper: EventHelper
) : ViewModel() {
    val events: Flow<UiEvent>
    val tasks: StateFlow<List<Task>?>
    val activeTasks: StateFlow<List<Task>?> // первые 3 с !isDone
    fun addTask(title: String, status: TaskStatus)
    fun updateTask(id: Long, title: String, status: TaskStatus)
    fun toggleDone(task: Task)
    fun setDone(ids: List<Long>, done: Boolean)
    fun deleteTask(id: Long)
    fun deleteTasks(ids: List<Long>)
    fun moveTasks(ids: List<Long>, status: TaskStatus)
}
```

- [ ] **Step 1: Добавить строки ошибок**

ru: `task_save_error` = «Ошибка сохранения задачи», `task_delete_error` = «Ошибка удаления задачи».
en: `Error saving task`, `Error deleting task`.

- [ ] **Step 2: Написать красные тесты ViewModel**

`TasksViewModelTest.kt` по образцу `GoalsViewModelTest` (`Dispatchers.setMain(UnconfinedTestDispatcher())`, `mockk<TaskRepository>(relaxed = true)`, `every { repo.onError } returns MutableSharedFlow()`, `every { context.getString(any()) } returns "stub"`). Обязательные тесты:

```kotlin
@Test fun `activeTasks takes first three not done`() = runTest // 5 задач, 2 done → 3 остальных в порядке repo
@Test fun `addTask trims title and skips blank`() = runTest // "  Купить  " → insert title="Купить"; "  " → coVerify(exactly=0)
@Test fun `updateTask keeps isDone and createdAtMillis`() = runTest // getTaskById → update(copy(title/status))
@Test fun `toggleDone preserves status`() = runTest // coVerify { setDone(listOf(1), true) }
@Test fun `moveTasks preserves done flag via status-only update`() = runTest // coVerify { setStatus(listOf(1), IDEA) }
@Test fun `empty bulk ids are no-op`() = runTest // deleteTasks(emptyList()), setDone(emptyList(), true), moveTasks(emptyList(), TODO)
@Test fun `repository error emits snackbar event`() = runTest // onError.emit(Unit) → UiEvent.ShowSnackbar
```

- [ ] **Step 3: Проверить RED**

Run: `./gradlew.bat :core:presentation:testDebugUnitTest --tests '*TasksViewModelTest' --console=plain`
Expected: FAIL с unresolved `TasksViewModel`.

- [ ] **Step 4: Реализовать ViewModel**

`tasks`/`activeTasks` через `stateIn(..., WhileSubscribed(5000), null)`; `activeTasks = tasks.map { it?.filter { !task.isDone }?.take(3) }`. Инициализация подписки на `onError` через `viewModelScope.safeLaunch`, как в `GoalsViewModel`. Все операции записи через `viewModelScope.safeLaunch` с appropriate string. `addTask`/`updateTask` делают `trim()` и возвращаются при пустом `title`; `updateTask` берёт текущую задачу через `getTaskById` и меняет только `title`/`status`; `toggleDone` делегирует в `setDone`; пустые списки id — без вызова репозитория.

- [ ] **Step 5: Проверить GREEN**

Run: `./gradlew.bat :core:presentation:testDebugUnitTest --tests '*TasksViewModelTest' --console=plain`
Expected: PASS.

- [ ] **Step 6: Проверить отсутствие коммита**

Run: `git log -1 --oneline`. Expected: HEAD не изменился.

---

### Task 4: Модуль `:feature:tasks` и экран «Задачи»

**Files:**
- Create: `feature/tasks/build.gradle.kts`
- Create: `feature/tasks/src/main/java/com/example/marle/feature/tasks/TasksScreen.kt`
- Create: `feature/tasks/src/main/res/values/strings.xml`
- Create: `feature/tasks/src/main/res/values-en/strings.xml`
- Create: `feature/tasks/src/test/java/com/example/marle/feature/tasks/TaskSegmentOrderTest.kt`
- Modify: `settings.gradle.kts`
- Modify: `app/build.gradle.kts`

**Interfaces:**
- Consumes: `TasksViewModel`, `Task`, `TaskStatus`, `AppHeaderH1`, `CustomNavigationBar`, `SegmentedControl`, `UniversalBottomSheet`, `AppTextField`, `Checkbox`, `EmptyState`, `Button`, `NavController`.
- Produces: `TasksScreen(tasksViewModel: TasksViewModel, navController: NavController)`, `internal val taskStatusOrder = listOf(TaskStatus.TODO, TaskStatus.IN_PROGRESS, TaskStatus.IDEA)`.

- [ ] **Step 1: Подключить модуль**

Скопировать dependency-блок `feature/goals/build.gradle.kts` (без новых библиотек), добавить `":feature:tasks"` в `settings.gradle.kts` и `implementation(project(":feature:tasks"))` в `app/build.gradle.kts`.

- [ ] **Step 2: Добавить строки ru/en**

| key | ru | en |
|---|---|---|
| `tasks_title` | Задачи | Tasks |
| `tasks_add_title` | Новая задача | New task |
| `tasks_edit_title` | Изменить задачу | Edit task |
| `tasks_title_label` | Название | Name |
| `tasks_add_button` | Добавить задачу | Add task |
| `tasks_save_button` | Сохранить | Save |
| `tasks_cancel_button` | Отмена | Cancel |
| `tasks_empty` | Пока нет задач | No tasks yet |
| `tasks_status_todo` | Сделать | To do |
| `tasks_status_in_progress` | В процессе | In progress |
| `tasks_status_idea` | Идеи | Ideas |
| `tasks_delete_button` | Удалить | Delete |
| `tasks_move_button` | Переместить | Move |
| `tasks_done_button` | Отметить выполненными | Mark as done |
| `tasks_move_title` | Переместить в | Move to |

`<plurals name="tasks_selected_count">`: ru one `%d задача`, few `%d задачи`, many `%d задач`; en one `%d task`, other `%d tasks`.

- [ ] **Step 3: Написать красный тест порядка сегментов**

```kotlin
class TaskSegmentOrderTest {
    @Test fun `segments follow approved order`() {
        taskStatusOrder shouldBe listOf(TaskStatus.TODO, TaskStatus.IN_PROGRESS, TaskStatus.IDEA)
    }
}
```

- [ ] **Step 4: Проверить RED**

Run: `./gradlew.bat :feature:tasks:testDebugUnitTest --console=plain`
Expected: FAIL с unresolved `taskStatusOrder`.

- [ ] **Step 5: Реализовать `TasksScreen`**

Один файл с приватными composable-частями. `Scaffold` + `CustomNavigationBar` (back → `popBackStack()`), `AppHeaderH1` с `AddIcon`. `SegmentedControl(segments = taskStatusOrder.map { Segment(label = ...) }, selectedIndex = ...)`, выбранный индекс — `rememberSaveable`, стартовый `TODO`; список фильтруется по `taskStatusOrder[selectedIndex]`. `LazyColumn`: строка = `Text(title)` + `Checkbox(selected = task.isDone, onClick = { viewModel.toggleDone(task) })`; tap по строке открывает форму редактирования, long press включает режим выбора. Пусто → `EmptyState` с `tasks_empty`.

- [ ] **Step 6: Реализовать форму и массовые действия**

Форма: `UniversalBottomSheet` с `AppTextField(label = tasks_title_label)`, `SegmentedControl` для статуса, кнопки `Сохранить`/`Отмена`; `Сохранить` неактивна при пустом `title`. Для новой задачи статус = текущий сегмент; для редактирования — `task.status`. Выбор: `selectedIds` хранится как `rememberSaveable { mutableStateOf(emptyList<Long>()) }`; в режиме выбора tap по строке/чекбоксу переключает выделение (не `isDone`), выделенные строки получают обводку; вверху `pluralStringResource(tasks_selected_count, count, count)`; внизу Row из трёх равных кнопок: `Удалить` → `deleteTasks(ids)`, `Переместить` → второй `UniversalBottomSheet` со списком статусов → `moveTasks(ids, status)`, `Отметить выполненными` → `setDone(ids, true)`. После любого действия выходить из режима выбора. Кнопки не рендерятся при пустом `selectedIds`.

- [ ] **Step 7: Проверить GREEN и сборку модуля**

Run: `./gradlew.bat :feature:tasks:testDebugUnitTest :feature:tasks:compileDebugKotlin --console=plain`
Expected: PASS/BUILD SUCCESSFUL. Compose UI-тесты в MVP не добавлять (в модуле нет ui-test зависимостей); визуальная проверка — отдельный шаг перед завершением.

- [ ] **Step 8: Проверить отсутствие коммита**

Run: `git log -1 --oneline`. Expected: HEAD не изменился.

---

### Task 5: Навигация, Overview-блок, проверки и история

**Files:**
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/navigation/Screen.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/MarleDestination.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/NavGraph.kt`
- Modify: `app/src/main/java/com/example/marle/MainActivity.kt`
- Modify: `app/src/main/java/com/example/marle/MarleApp.kt`
- Modify: `feature/overview/src/main/java/com/example/marle/feature/overview/OverviewScreen.kt`
- Create: `feature/overview/src/main/java/com/example/marle/feature/overview/components/ActiveTasksCard.kt`
- Test: `app/src/androidTest/java/com/example/marle/navigation/MarleNavGraphTest.kt`
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: `TasksViewModel` из Task 3, `TasksScreen` из Task 4, `activeTasks: StateFlow<List<Task>?>`.
- Produces: `Screen.Tasks.route == "tasks"`, `MarleDestination.TASKS`, `OverviewScreen(..., tasksViewModel: TasksViewModel, ...)`.

- [ ] **Step 1: Добавить красный тест маршрута**

В `screenRoutes_haveExpectedStart()` добавить `assertEquals("tasks", Screen.Tasks.route)`. `graph_registers_everySecondaryDestination` уже автопроверит новую запись реестра.

- [ ] **Step 2: Проверить RED**

Run: `./gradlew.bat :app:connectedDebugAndroidTest --tests '*MarleNavGraphTest.screenRoutes_haveExpectedStart' --console=plain`
Expected: FAIL с unresolved `Screen.Tasks`.

- [ ] **Step 3: Зарегистрировать маршрут**

`object Tasks : Screen("tasks")` в `core/ui/.../Screen.kt` (Screen — sealed class, не data class с конструктором); `TASKS(Screen.Tasks.route)` в `MarleDestination`; в `NavGraph` ветка `MarleDestination.TASKS -> TasksScreen(tasksViewModel = tasksViewModel, navController = navController)`.

- [ ] **Step 4: Проверить GREEN навигации**

Run: `./gradlew.bat :app:connectedDebugAndroidTest --tests '*MarleNavGraphTest' --console=plain`
Expected: PASS; new destination зарегистрирован через `marleScreens`.

- [ ] **Step 5: Провести wiring ViewModel**

В `MainActivity`: `val tasksViewModel: TasksViewModel = hiltViewModel()` рядом с другими VM и передать в `MarleApp`. В `MarleApp`: новый параметр `tasksViewModel` и передача в `MarleNavGraph`. В `MarleNavGraph`: новый параметр, передача в `OverviewScreen` и ветку `TASKS`.

- [ ] **Step 6: Заменить заглушку на Overview**

`ActiveTasksCard(tasks = activeTasks.orEmpty(), onToggle = { tasksViewModel.toggleDone(it) }, onOpen = { navController.navigate(Screen.Tasks.route) { launchSingleTop = true } })`. Заголовок — существующий `overview_active_tasks`; при пустом списке — существующий `overview_active_tasks_empty`; не пусто — первые 3 строки с `Checkbox` и названием. Клик по заголовку/карточке (но не по чекбоксу) уводит на `Screen.Tasks`.

- [ ] **Step 7: Полные проверки**

Run (при `JAVA_HOME` из настроек проекта):

```
./gradlew.bat testDebugUnitTest compileDebugKotlin checkModuleBoundaries assembleDebug --console=plain
git diff --check
```

Expected: BUILD SUCCESSFUL, `git diff --check` без вывода; границы модулей соблюдены (15 модулей). Инструментальные тесты из Task 1 и Step 4 уже должны быть прогоняны отдельно.

- [ ] **Step 8: Записать историю**

Добавить в начало `docs/history.md` запись `### 2026-11-24 — feat: локальный трекер задач MVP` с таблицей: 🔍 Root Cause/контекст, 🔧 Fix (v24, DAO/repo, VM, `:feature:tasks`, Overview, навигация), 📡 Blast Zone, 🧪 Тесты и сборка (фактические команды и результаты), ⚠️ Risks (бэкап задач не в MVP; ui-тесты не добавлены; миграция требует эмулятора), ✅ How to Verify (создать задачу в трёх сегментах, отметить/переместить/удалить массово, проверить Overview и повторить граф команд).

- [ ] **Step 9: Финальная проверка без коммита**

Run: `git log -1 --oneline`, `git status --short`. Expected: HEAD не изменился; все новые файлы — untracked/staged не были; audit-fix правки сохранены и не混入 в новую задачу.

---

## Self-review checklist (for implementer)

- [ ] Спека покрыта: 3 сегмента, title-only, массовые действия, Overview, Room v24, локализация, тесты, история.
- [ ] Ни один шаг не добавляет описание/тег/informer, поиск, фильтры или backup задач.
- [ ]Сигнатуры `TaskRepository`, `TasksViewModel`, `taskStatusOrder` совпадают во всех задачах.
- [ ] Новый маршрут не ломает `mainRoutes` (Tasks остаётся второстепенным экраном с back-стрелкой).
- [ ] Коммиты/пуш/PR не выполнялись.
