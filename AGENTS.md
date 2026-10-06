# marle — Android

Personal finance tracking app (income/expenses) for Android.
Stack: Kotlin, Jetpack Compose, Room, Coroutines, Flow, Hilt.

## Operating Principles

### Communication
- Начинай с результата; сохраняй важные доказательства и оговорки, убирай преамбулы и повторы.
- Не соглашайся автоматически: обосновывай ошибку или слабость решения и предлагай альтернативу.
- Сложные технические изменения сначала объясняй через продуктовый эффект, компромиссы и риски, затем кратко — через реализацию и проверку.

### Autonomy
- Ответы, объяснения, ревью, диагностика и планы не разрешают изменения; запросы изменить, реализовать или исправить разрешают локальные обратимые действия и релевантные проверки в рамках задачи.
- Спрашивай перед внешними, разрушительными, необратимыми или платными действиями, публикацией, деплоем, раскрытием секретов либо существенным расширением задачи.
- При существенной неоднозначности запроси решение; иначе назови допущение и продолжай.

### Code & Tools
- Определяй инструменты проекта по конфигурации, документации и lock-файлам; не подменяй отсутствующий раннер молча.
- Сохраняй несвязанные пользовательские изменения; не применяй разрушительные git-команды и не завершай процессы, не относящиеся однозначно к задаче.

## Fix Protocol
Every code change must follow `docs/safe-fix.md` — root cause analysis, minimal change, self-check, blast zone verification.

### safe-fix — ABSOLUTELY MANDATORY
**Нарушение = откат.** Перед каждым изменением кода:
1. Phase 1 — Root Cause (обязательно читать затронутые файлы; при баге — установи причину по коду, конфигурации или логам; отделяй подтверждённые факты от предположений)
2. Phase 2 — Минимальный fix
3. Phase 3 — Self-check (проверяй результат пропорционально риску; явно укажи выполненные проверки, непроверенное и оставшиеся риски; не повторяй неработающий подход — изучи новые данные, смени способ)
4. Phase 4 — Запись в docs/history.md

**Без Phase 1–4 ни строчки.** Change-log не обновлён — fix не завершён.

## Change History
All changes and known issues are documented in `docs/history.md` and
`docs/backlog.md`. Read both at the start of every session — they preserve
context between conversations and eliminate the need to re-read the entire
chat history.

## Current Status
See `docs/history.md` for past changes and `docs/backlog.md` for open issues.

## Project Structure
- `data/` — Room DAOs, Repository, entities
- `di/` — Hilt DI модули
- `navigation/` — Screen routes, NavGraph
- `viewmodels/` — ViewModels (8 классов ViewModel на 18 экранов; всего 11 файлов в папке: 3 вспомогательных — DashboardDecorator.kt, DashboardMonthAggregator.kt, SafeLaunch.kt)
- `screens/` — Compose экраны (18 файлов)
- `ui/components/` — переиспользуемые компоненты (41 файл)
- `ui/tokens/` — Spacing, Radius токены
- `ui/theme/` — Theme, Primitives, Typography
- `utils/` — утилиты (DateUtils, FormatUtils, CSVHelper)
- `res/` — строки, темы
- `docs/` — документация (about.md — полный справочник проекта)
- `docs/superpowers/plans/` и `docs/superpowers/specs/` — планы и спеки, здесь им место; имена `YYYY-MM-DD-тема.md` и `YYYY-MM-DD-тема-design.md`

Счётчики в этом списке пересчитываются при изменении структуры. Файлов в папке — не то же, что ViewModel'ов или экранов: считать нужно то, что названо в строке.

## Architecture
- MVVM with unidirectional data flow (UDF). Состав: 8 ViewModels на 18 экранов.
- ViewModel exposes one or more `StateFlow`, collected via `collectAsStateWithLifecycle()` (2 исключения: `MainActivity`, `ThemeScreen` — `collectAsState()`). Класса `UiState` нет.
- UI events are sent via `UiEvent` (sealed interface) through singleton `EventHelper` (`utils/EventHelper.kt`, `Channel<UiEvent>`), collected in `ui/components/Snackbar.kt` (`AppSnackbarHost`, `collectLatest`).
- Business logic lives in ViewModels directly (no use cases layer).

### Data Layer
- **Repository pattern** — each domain has an interface + implementation (`TransactionRepository`, `CategoryRepository`, `GoalRepository`).
- **Room** — single source of truth for all local data (transactions, categories, goals). DAOs return `Flow<List<Entity>>` or `suspend` functions.
- **No network layer** — fully offline app. No Retrofit or OkHttp. DataStore Preferences используется для пользовательских настроек (`UserPreferencesRepository`, ключ `theme_mode`, файл `user_settings`) — согласовано, см. backlog 8.1.
- **Coroutines + Flow** — async operations and reactive data propagation from Room → Repository → ViewModel → UI.

## Coding Conventions

### Kotlin
- Follow official Kotlin Coding Conventions strictly.
- Use `data class` for state, `sealed interface` for events.
- Identifiers are auto-increment `Long` from Room.
- Extensions go in dedicated files (e.g. `Modifier.elevationShadow` in `ui/theme/Theme.kt`).
- All user-visible strings in `res/values/strings.xml`, no hardcoding.
- Date/time via `java.time.*` or wrappers in `DateUtils`.

### Jetpack Compose
- Screen composables are stateless; state lifted to ViewModel.
- Form state: `remember { mutableStateOf() }` only inside composable wrappers; `MutableStateFlow` in ViewModels.
- Every screen and reusable component must have a `@Preview` (on a stateless `*Content`/stateless function with sample data). `@Preview` functions must compile — pass sample data, no ViewModels.
- Theming via `FinanceTheme.colors` (custom `SemanticColors`, `FinanceColors`, `Type`).
- Navigation via Compose Navigation; routes in `sealed class Screen`.
- Animations — minimal, no gratuitous effects.

### Database (Room)
- DAOs return `Flow<List<Entity>>` or `suspend` functions.
- Complex queries via `@Query`, no raw cursors.
- Full-text search via `TransactionFts` (FTS4).
- Migrations: bump version + provide `Migration` object (with test).

### DI (Hilt)
- ViewModels: `@HiltViewModel`. Repositories: `@Inject constructor`. Modules: `@Module @InstallIn`.
- Hilt code generation via KSP (not kapt).

### Testing
- Unit tests: 348 тестов, 37 файлов (FormatUtils, DateUtils, CSVHelper, BackupManager, `*ViewModel`, DashboardMonthAggregator, Haptics, история, тема, launcher, date-mask, note-buckets, напоминания и др.).
- Instrumented tests: 64 тестов, 9 классов в 10 файлах (`TestDatabase.kt` — хелпер, тестов не содержит): `TransactionDaoTest` (20), `GoalDaoTest` (10), `CategoryDaoTest` (8), `ToggleSemanticsAccessibilityTest` (6), `MigrationTest` (5), `SwipeButtonLayoutAccessibilityTest` (3), `PrivacyHintDialogTest` (7), `ModalHeroTest` (4), `ExampleInstrumentedTest` (1). Гоняются на эмуляторе: `./gradlew connectedDebugAndroidTest`.
- New code should be covered with unit tests (JUnit4 + Kotest assertions, Turbine for Flow, MockK for ViewModel mocking) and instrumented tests for DAOs where feasible.
- Run `./gradlew testDebugUnitTest` before committing.

## Build
```
./gradlew assembleDebug   # сборка APK
./gradlew testDebugUnitTest            # unit-тесты
```

## Git & Commits
- Коммитить после каждой завершённой проверенной правки (не ждать явного запроса) — это базовая точка отката. Один логический коммит = одна цель (см. safe-fix).
- Стиль сообщений: `fix:`/`feat:`/`refactor:`/`docs:`/`test:` + краткое описание.
- Стейджить только свои файлы; не включать чужие/пред-существующие изменения (например `.idea/*`, deploymentTargetSelector).
- Перед коммитом прогонять `./gradlew testDebugUnitTest` (и, где уместно, `compileDebugKotlin`) — см. раздел Testing.

## Banned Practices
- `GlobalScope` — use `viewModelScope` or explicit `CoroutineScope` only.
- UI state must not be stored in DB directly — always go through repository.
- No new libraries without discussion.
- No schema changes without a proper migration.
- One change = one purpose.
- Разрушительные git-команды вне scope задачи (rebase --force, reset --hard, push --force).
- Завершение процессов, не относящихся однозначно к задаче.

## Improvement Proposals & Vulnerability Reporting
Follow the template in `docs/improvement.md` — Context & Problem,
Proposed Solution, Considered Alternatives, Risks, Implementation Plan.
