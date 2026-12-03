# 0001 — Архитектура: MVVM + UDF, Data Layer, DI

- **Status:** Accepted
- **Date:** 2026-10-07

## Context

Личное приложение учёта финансов: полностью офлайновое, с локальной базой и
несколькими десятками экранов. Нужен единообразный, предсказуемый способ
доставки данных в UI и понятное место для бизнес-логики, без лишних слоёв и без
сетевой сложности.

## Decision

### UI: MVVM + unidirectional data flow

- Экраны Compose статичны; состояние поднято в ViewModel.
- ViewModel отдаёт один или несколько `StateFlow`; UI собирает их через
  `collectAsStateWithLifecycle()` (2 исключения: `MainActivity`, `ThemeScreen` —
  `collectAsState()`). Класса `UiState` нет — это осознанное решение.
- Бизнес-логика живёт в ViewModel напрямую, слоя use-cases нет.

### События UI

- `UiEvent` (sealed interface) проходит через синглтон `EventHelper`
  (`utils/EventHelper.kt`, `Channel<UiEvent>`) и собирается в
  `ui/components/Snackbar.kt` (`AppSnackbarHost`, `collectLatest`).
- Общего `BaseViewModel` и отдельной шины событий нет.

### Data Layer

- Паттерн Repository: на каждый домен интерфейс + реализация
  (`TransactionRepository`, `CategoryRepository`, `GoalRepository`, backup/restore).
- Room — единый источник истины для локальных данных; DAO возвращают
  `Flow<List<Entity>>` либо `suspend`-функции.
- Сети нет вообще: приложение полностью офлайн, без Retrofit/OkHttp.
- Пользовательские настройки — DataStore Preferences
  (`UserPreferencesRepository`, файл `user_settings`; ключи вида `theme_mode`,
  `currency`).
- Поток данных: Room → Repository → ViewModel → UI на Coroutines + Flow.

### DI

- Hilt: ViewModel — `@HiltViewModel`, репозитории — `@Inject constructor`,
  модули — `@Module @InstallIn`. Кодогенерация через KSP (не kapt).

### Навигация

- Compose Navigation; маршруты — sealed class `Screen` (`navigation/Screen.kt`),
  граф — `navigation/NavGraph.kt`. Актуальный список — `docs/architecture.md`.

## Consequences

**Плюсы:** единообразный односторонний поток данных; ViewModel легко тестируются;
полный офлайн без сетевых абстракций; минимум слоёв и зависимостей.

**Минусы и ограничения:** логика в ViewModel утолщает их; мульти-`StateFlow`
требует дисциплины при комбинировании; отсутствие слоя use-cases затрудняет
переиспользование логики вне ViewModel (осознанный размен, см. backlog 2.1).