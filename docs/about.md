# marle — Project Documentation

Личное приложение учёта финансов (доходы/расходы) для Android, полностью офлайн.
Стек: Kotlin, Jetpack Compose, Room, Coroutines, Flow, Hilt.

> См. также: `adr/` (архитектурные решения), `docs/safe-fix.md` (протокол правок),
> `docs/history.md` (лог изменений), `docs/backlog.md` (открытые пункты),
> `docs/figma-mcp.md` (макеты/спеки из Figma через MCP).

## App Overview

| Parameter | Value |
|-----------|-------|
| Package / applicationId | `com.example.marle` |
| Platform | Android |
| compileSdk / targetSdk | 37 / 37 |
| minSdk | 26 (Android 8.0) |
| Database | Room, схема **v12** |
| Версии библиотек | см. `gradle/libs.versions.toml` (AGP, Kotlin, Compose BOM, Room, Hilt, DataStore, WorkManager, тестовые) |

## Architecture

MVVM + unidirectional data flow, Repository + Room, Hilt DI. Обоснование и
границы решения — в `adr/0001-architecture-mvvm-udf.md`. Прикладные детали:

- **ViewModel:** 8 классов (`viewmodels/`) на 20 экранов; мульти-`StateFlow`,
  класса `UiState` нет. Плюс 3 вспомогательных файла без ViewModel:
  `DashboardDecorator.kt`, `DashboardMonthAggregator.kt`, `SafeLaunch.kt`
  (всего 11 файлов в папке).
- **События UI:** `UiEvent` (sealed interface) → `EventHelper`
  (`utils/EventHelper.kt`, `Channel`) → `AppSnackbarHost` (`ui/components/Snackbar.kt`).
- **Навигация:** Compose Navigation, маршруты в sealed class `Screen`.
- **Бизнес-логика** — прямо в ViewModel, слоя use-cases нет.

```
Screen (Compose) -> ViewModel (StateFlow) -> Repository -> Room (Flow)
     ^                          |
     +---- UiEvent -> EventHelper -> AppSnackbarHost ---+
```

### Data Layer

- **Repository pattern** — на каждый домен интерфейс + реализация
  (`TransactionRepository`, `CategoryRepository`, `GoalRepository`, backup/restore).
- **Room** — единый источник истины; DAO возвращают `Flow<List<Entity>>` или `suspend`.
- **Сети нет** — полностью офлайн, без Retrofit/OkHttp.
- **DataStore Preferences** — настройки (`UserPreferencesRepository`, файл
  `user_settings`): тема, язык, валюта, напоминания, приватность, служебные таймстемпы.
- **Coroutines + Flow** — Room → Repository → ViewModel → UI.

### DI (Hilt)

- ViewModel: `@HiltViewModel`; репозитории: `@Inject constructor`; модули:
  `@Module @InstallIn`. Кодогенерация через KSP (не kapt). Модуль — `di/AppModule.kt`.

### Неочевидные детали реализации

- **Сбор состояния:** в экранах — `collectAsStateWithLifecycle()` (lifecycle-aware),
  не `collectAsState()`.
- **Ошибки БД:** репозитории отдают `SharedFlow<Unit>`-сигнал `onError`; ViewModel
  показывает generic `R.string.error_load` через Flow-расширение `catchDbErrors`.
- **Мутации:** `CoroutineScope.safeLaunch(eventHelper, errorMsg, onFinally?)`
  (`viewmodels/SafeLaunch.kt`) — try/catch + автоматический error-snackbar.
- **Снэкбары:** `SnackbarType` определён рядом с `ShowSnackbar` в `utils/UiEvent.kt`;
  `AppSnackbarHost` собирает `UiEvent` напрямую, без `SnackbarManager`.
- **Обзор:** агрегация на стороне SQL (без фильтрации в памяти); карусель —
  `HorizontalPager` (peek + scale + alpha) + `Column`.
- **Месяцы:** родительный падеж через `DateUtils.getMonthNameGenitive`
  (`java.time.DateTimeFormatter`); `SimpleDateFormat`/`Date` не используются — только `java.time`.
- **Категории:** дефолтная «Доход» сеется в БД (`isDefault = true`, миграция 7→8);
  визуал (иконка/цвет) — lookup в `CategoriesViewModel` по `availableIconsByName`/`availableColors`.
- **AddTransaction:** чип авто-подсвечивает распознанную категорию после паузы ~500 мс;
  ручной выбор чипа отключает автоподбор (флаг `userPickedCategory`).
- **DRY-хелперы:** `catchDbErrors` (Flow), `safeLaunch` (корутины),
  `rememberCategoryVisuals` (composable), `SwipeTransactionRow`,
  `buildMonthSummaries` (чистая функция, unit-тест).
- **Производительность:** число транзакций — ленивый `getCount(): Int` (без полного
  скана); сумма периода — один запрос `PeriodSummaryDto` (не два).
- **Elevation:** токены `FinanceTheme.elevations` вместо хардкода `dp`
  (`NavigationBarWithFab`, `cellTable`).

## Navigation

20 маршрутов в sealed class `Screen` (`navigation/Screen.kt`), граф —
`navigation/NavGraph.kt`.

| Screen (файл) | ViewModel | Route |
|---------------|-----------|-------|
| Dashboard.kt | FinanceViewModel | `overview` |
| History.kt | FinanceViewModel | `history` |
| GoalsScreen.kt | GoalsViewModel | `goals` |
| AddTransaction.kt | FinanceViewModel | `add_transaction` |
| CategoriesScreen.kt | CategoriesViewModel | `categories` |
| SettingsScreen.kt | SettingsViewModel | `settings` |
| BackupScreen.kt | BackupViewModel | `backup` |
| AboutScreen.kt | — (статичный) | `about` |
| ThemeScreen.kt | ThemeViewModel | `theme` |
| LanguageScreen.kt | LanguageViewModel | `language` |
| CurrencyScreen.kt | SettingsViewModel | `currency` |
| RemindersScreen.kt | RemindersViewModel | `reminders` |
| OverviewBetaScreen.kt | FinanceViewModel + SettingsViewModel | `overview_beta` |
| CategoryTransactionsScreen.kt | FinanceViewModel | `category_transactions/{name}/{year}/{month}` |
| EditTransactionScreen.kt | FinanceViewModel | `edit_transaction/{id}` |
| EditCategoryScreen.kt | CategoriesViewModel | `edit_category/{id}` |
| AddCategoryScreen.kt | CategoriesViewModel | `add_category` |
| AddGoalScreen.kt | GoalsViewModel | `add_goal` |
| EditGoalScreen.kt | GoalsViewModel | `edit_goal/{id}` |
| GoalTransactionsScreen.kt | GoalsViewModel + FinanceViewModel | `goal_transactions/{goalId}` |

Bottom bar: Overview / History / Goals / Settings + FAB (AddTransaction).
Backup / About / Theme / Language / Currency / Reminders / OverviewBeta — под-экраны Настроек
(bottom bar скрыт). Утилита вкладок — `ui/components/TabIndexForRouteTest`-логика.

## UI Components

42 переиспользуемых компонента в `ui/components/`. Slot-based API, stateless.

### Layout
`Bar` (horizontal scrollable row) · `BarCloud` (flow/wrap) · `PanelHeader`

### Controls
`Button` · `ButtonBar` · `Checkbox` · `RadioButton` · `Switch` · `SegmentedControl` ·
`AccordionItem` · `ActionCard` · `ShimmerEffect` · `MaskedAmountText` ·
`AppTextField` · `AppDateField` · `AppSearchField` · `ProgressBar` · `DonutChart`

### Feedback
`ErrorBlock` · `LoadingBlock` · `LoaderDots` · `ModalCard` · `ModalHero` ·
`Snackbar` (глобальная шина сообщений, `AppSnackbarHost`) · `SplashScreen`

### Data / Display
`Chip` · `Tag` · `AppIcon` · `GoalProgressCell`

### Navigation
`CustomNavigationBar` · `FloatingTabBar`

### Cards
`UniversalCell` · `Avatar` · `AppImage` · `SettingsGroupCard`

### Gestures
`SwipeButtonLayoutBase` · `SwipeTransactionRow` · `BottomSheet` · `PullToRefresh`

### Containers / Прочее
`EmptyState` · `PrivacyHintDialog` · `FaceDownSensor`

## Design System

### Theme
- `FinanceTheme` — кастомная тема; `SemanticColors` — семантические токены,
  `LightTheme` / `DarkTheme`.
- Выбор темы: Настройки → Тема → Системная/Светлая/Тёмная (DataStore, enum `ThemeMode`).

### Typography
- `FinanceTypography` — Title/Body/Subtitle/Caption; шрифт Onest.

### Tokens
- Spacing и Radius — `ui/tokens/`. Shadow — через системные токены темы.

### Currency
- Символ валюты отображения (`Currency` enum, `utils/Currency.kt`): RUB/USD/EUR/KZT/BYN/GBP/JPY.
  **Только отображение, без конвертации** — суммы в БД и в экспорте не меняются.
  Выбор: Настройки → Валюта (DataStore). Легаси-значение `UAH` читается как `BYN`.

### Critical Conventions
- Нет `Radius.xs` — только sm/md/lg/xl/full.
- Нет `textSecondary` — использовать `textSoft` / `textMuted`.
- `Button` по умолчанию `Modifier.fillMaxWidth()`.

## Database (Room)

Current version: **12**. 11 миграций (v1 → v12).

### Entities
| Entity | Table | Description |
|--------|-------|-------------|
| Transaction | transactions | Income/expense records |
| Category | categories | Transaction categories |
| Goal | goals | Financial goals |
| TransactionFts | transactions_fts | FTS4 full-text search (category, note) |

### Migrations
| Version | Change |
|---------|--------|
| 1 → 2 | Categories table |
| 2 → 3 | Indexes: transactions(date), transactions(type), transactions(category) |
| 3 → 4 | keywords column (conditional) |
| 4 → 5 | Empty fix |
| 5 → 6 | iconName + colorIndex columns |
| 6 → 7 | FTS4 `transactions_fts` + триггеры синхронизации |
| 7 → 8 | Seed default category |
| 8 → 9 | Unique index `transactions(date, amount, category, note)` + дедуп |
| 9 → 10 | Goals table |
| 10 → 11 | Дедуп категорий + unique index `categories(name)` |
| 11 → 12 | `goals.initialAmount` column |

Схема и миграции — `data/FinanceDatabase.kt`. FTS — `data/TransactionFts.kt`.

## Coding Conventions

### Kotlin
- Официальные Kotlin Coding Conventions.
- `data class` для состояния, `sealed interface` для событий.
- Идентификаторы — автоинкрементный `Long` из Room.
- Расширения — в отдельных файлах (например `Modifier.elevationShadow` в `ui/theme/Theme.kt`).
- Все пользовательские строки — в `res/values/strings.xml`, без хардкода.
- Дата/время — `java.time.*` или обёртки в `DateUtils`.

### Jetpack Compose
- Экранные composable — stateless; состояние поднято в ViewModel.
- Состояние форм: `remember { mutableStateOf() }` только в composable-обёртках;
  `MutableStateFlow` — в ViewModel.
- У каждого экрана и переиспользуемого компонента — `@Preview` (на stateless-функции
  с sample data, без ViewModel); превью должны компилироваться.
- Тема — через `FinanceTheme.colors`.
- Навигация — Compose Navigation, маршруты в `sealed class Screen`.
- Анимации — минимальные, без избыточных эффектов.

### Database (Room)
- DAO возвращают `Flow<List<Entity>>` или `suspend`-функции.
- Сложные запросы — через `@Query`, без сырых курсоров.
- Полнотекстовый поиск — `TransactionFts` (FTS4).
- Миграции: поднять версию + добавить `Migration` (с тестом).

### DI (Hilt)
- ViewModel: `@HiltViewModel`. Репозитории: `@Inject constructor`.
- Модули: `@Module @InstallIn`. Кодогенерация — KSP (не kapt).

### Testing
- **Unit:** 383 теста, 42 файла в `app/src/test/` (`ExampleUnitTest.kt` — заглушка,
  `XlsxTestFixtures.kt` — фикстуры). Покрытие: FormatUtils, DateUtils, DateMask,
  CSVHelper, ExcelDate, XlsxWriter/Reader, BackupManager, EventHelper, Haptics,
  история, тема, launcher, note-buckets, напоминания, `*ViewModel`,
  DashboardDecorator/MonthAggregator, UserPreferencesRepository и др.
- **Instrumented:** 64 теста, 9 классов в 10 файлах (`TestDatabase.kt` — хелпер,
  тестов не содержит): `TransactionDaoTest` (20), `GoalDaoTest` (10),
  `CategoryDaoTest` (8), `PrivacyHintDialogTest` (7), `ToggleSemanticsAccessibilityTest` (6),
  `MigrationTest` (5), `ModalHeroTest` (4), `SwipeButtonLayoutAccessibilityTest` (3),
  `ExampleInstrumentedTest` (1). Запуск: `./gradlew connectedDebugAndroidTest`.
- Стек: JUnit4 + Kotest assertions, Turbine для Flow, MockK для ViewModel.
- Новый код покрывать unit-тестами и (где выполнимо) instrumented-тестами DAO.
- Перед коммитом: `./gradlew testDebugUnitTest`.

## Build

```bash
./gradlew assembleDebug          # Build APK
./gradlew testDebugUnitTest      # Unit tests
./gradlew connectedDebugAndroidTest   # Instrumented tests (эмулятор)
```

## File Structure

```
app/src/main/java/com/example/marle/
+-- data/            # Room DAOs, entities, Repository, Converters, UserPreferencesRepository
+-- di/              # Hilt DI (AppModule.kt)
+-- navigation/      # Screen.kt (routes), NavGraph.kt
+-- notifications/   # NotificationController, ReminderPolicy, ReminderScheduler, ReminderWorker
+-- screens/         # 20 Compose-экранов
+-- ui/
|   +-- components/  # 42 переиспользуемых компонента
|   +-- theme/       # Theme, Primitives, Typography, ColorContrast
|   +-- tokens/      # Spacing, Radius
+-- utils/           # DateUtils, DateMask, FormatUtils, CSVHelper, Xlsx*, BackupManager,
|                    # EventHelper, UiEvent, Currency, Haptics, HistoryGroups, NoteBuckets, ...
+-- viewmodels/      # 8 ViewModel + 3 вспомогательных файла
+-- ComponentPreview.kt
+-- MainActivity.kt
+-- MarleApp.kt
+-- MarleApplication.kt
```

## Known Issues

| Status | Issue |
|--------|-------|
| Blocked | AGP 9 + Hilt (kapt запрещён, KSP несовместим) |
| Blocked | Kotlin 2.4+ + KSP 2.3.x (проблемы байткода) |
| Blocked | Room 2.7+ + AGP 9 (нужен новый формат KSP) |

Формы переживают rotation (`rememberSaveable` — backlog 5.1 done). Полный список
открытых пунктов — в `docs/backlog.md`; протокол правок — `docs/safe-fix.md`.