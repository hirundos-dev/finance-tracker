# marle — Project Documentation

Личное приложение учёта финансов (доходы/расходы) для Android, полностью офлайн.
Стек: Kotlin, Jetpack Compose, Room, Coroutines, Flow, Hilt.

> См. также: `adr/` (архитектурные решения), `docs/safe-fix.md` (протокол правок),
> `docs/history.md` (лог изменений), `docs/backlog.md` (открытые пункты),
> `docs/figma-mcp.md` (макеты/спеки из Figma через MCP).
>
> Актуально на 2026-11-21.

## App Overview

| Parameter | Value |
|-----------|-------|
| Package / applicationId | `com.example.marle` |
| Platform | Android |
| compileSdk / targetSdk | 37 / 37 |
| minSdk | 26 (Android 8.0) |
| Database | Room, схема **v21** |
| Версии библиотек | см. `gradle/libs.versions.toml` (AGP, Kotlin, Compose BOM, Room, Hilt, DataStore, WorkManager, тестовые) |

## Architecture

MVVM + unidirectional data flow, Repository + Room, Hilt DI. Обоснование и
границы решения — в `adr/0001-architecture-mvvm-udf.md`. Прикладные детали:

- **Модули:** `:app` — тонкая точка входа (Application/MainActivity/MarleApp/NavGraph);
  `:core:*` — общая инфраструктура снизу вверх; `:feature:*` — экраны по доменам.
  Зависимости: `feature → core`, `core` не зависит от `feature`, `feature` не зависит
  от `feature`. Список модулей — `settings.gradle.kts`.
- **ViewModel:** 4 activity-scoped ViewModel (`Finance`, `Categories`, `Goals`, `Cashback`)
  в `:core:presentation`; экранные ViewModel фич (`Settings`, `Theme`, `Language`,
  `Backup`, `Reminders`) — в своих `:feature:*`. Мульти-`StateFlow`, класса `UiState` нет.
  Плюс вспомогательные файлы без ViewModel: `DashboardDecorator.kt`,
  `DashboardMonthAggregator.kt` (в `:core:presentation`), `SafeLaunch.kt` (в `:core:common`).
- **События UI:** `UiEvent` (sealed interface) → `EventHelper`
  (`:core:common/.../EventHelper.kt`, `Channel`) → `AppSnackbarHost`
  (`:core:ui/.../components/Snackbar.kt`).
- **Навигация:** Compose Navigation, маршруты в sealed class `Screen`
  (`:core:ui/.../navigation/Screen.kt`), граф — в `:app`.
- **Бизнес-логика** — прямо в ViewModel, слоя use-cases нет.

```
Screen (Compose) -> ViewModel (StateFlow) -> Repository -> Room (Flow)
     ^                          |
     +---- UiEvent -> EventHelper -> AppSnackbarHost ---+
```

### Module map

| Модуль | Содержимое |
|--------|-----------|
| `:app` | `MarleApplication`, `MainActivity`, `MarleApp`, `NavGraph`, `ComponentPreview`, `SplashScreen`, строки `app_name`/`loading` |
| `:core:common` | `EventHelper`, `UiEvent`, `SafeLaunch`, `FormatUtils`, `Currency`, `DateMask`, `AvailableCardCalc`, `FaceDownSensor`, `LauncherIcon*`, `ThemeMode`/`LanguageMode`, `AndroidLogger` |
| `:core:designsystem` | `FinanceTheme`, палитры, типографика, токены `Spacing` |
| `:core:ui` | 43 общих компонента, общие строки/дроуаблы (в т.ч. `logo_*.png`), `Screen`, визуалы категорий/кешбэка, `LocalCurrency`, `Haptics` |
| `:core:data` | Room (БД, DAO, миграции, схемы в `core/data/schemas`), репозитории, `UserPreferencesRepository`, `NoteBuckets`, Hilt `AppModule` |
| `:core:presentation` | 4 activity-scoped ViewModel, `DashboardDecorator`/`DashboardMonthAggregator`, `DateUtils`/`MonthNames`/`CashbackCalc` (пакет `com.example.marle.utils`) |
| `:feature:settings` | `SettingsScreen`, `ThemeScreen`, `LanguageScreen`, `CurrencyScreen`, `AboutScreen` + ViewModel'и |
| `:feature:backup` | `BackupScreen`, `BackupViewModel`, CSV/XLSX-хелперы, `BackupManager` |
| `:feature:reminders` | `RemindersScreen`, `RemindersViewModel`, `NotificationController`, `ReminderPolicy`, `ReminderScheduler`, `ReminderWorker` |
| `:feature:transactions` | `History`, `AddTransaction`, `EditTransactionScreen`, `HistoryGroups` |
| `:feature:categories` | `CategoriesScreen`, `AddCategoryScreen`, `EditCategoryScreen`, `CategoryTransactionsScreen` |
| `:feature:goals` | `GoalsScreen`, `AddGoalScreen`, `EditGoalScreen`, `GoalDetailScreen`, `GoalTransactionsScreen` |
| `:feature:cashback` | `CashbackScreen`, `AddCashbackScreen` |
| `:feature:overview` | `OverviewScreen` (route `overview`), `Dashboard` (route `overview_beta`, бета) |

### Data Layer

- **Repository pattern** — на каждый домен интерфейс + реализация в `:core:data`
  (`TransactionRepository`, `CategoryRepository`, `GoalRepository`, backup/restore).
- **Room** — единый источник истины; DAO возвращают `Flow<List<Entity>>` или `suspend`.
- **Сети нет** — полностью офлайн, без Retrofit/OkHttp.
- **DataStore Preferences** — настройки (`UserPreferencesRepository`, файл
  `user_settings`): тема, язык, валюта, напоминания, приватность, служебные таймстемпы.
- **Coroutines + Flow** — Room → Repository → ViewModel → UI.

### DI (Hilt)

- ViewModel: `@HiltViewModel`; репозитории: `@Inject constructor`; модули:
  `@Module @InstallIn`. Кодогенерация через KSP (не kapt). Модуль —
  `core/data/src/main/java/com/example/marle/di/AppModule.kt`.


### Неочевидные детали реализации

- **Сбор состояния:** в экранах — `collectAsStateWithLifecycle()` (lifecycle-aware),
  не `collectAsState()`. Экраны фич не знают про `SettingsViewModel`: флаги приватности
  (`privacyHideEnabled`/`privacyHidden`) собираются в `NavGraph` и приходят параметрами.
- **Ошибки БД:** репозитории отдают `SharedFlow<Unit>`-сигнал `onError`; ViewModel
  показывает generic `CoreUiR.string.error_load` через Flow-расширение `catchDbErrors`.
- **Мутации:** `CoroutineScope.safeLaunch(eventHelper, errorMsg, onFinally?)`
  (`:core:common/.../SafeLaunch.kt`) — try/catch + автоматический error-snackbar.
- **Снэкбары:** `SnackbarType` определён рядом с `ShowSnackbar` в `:core:common/.../UiEvent.kt`;
  `AppSnackbarHost` собирает `UiEvent` напрямую, без `SnackbarManager`.
- **Главный экран:** `OverviewScreen` собирается из компонентов `feature/overview/.../components/`;
  сумма — `computeAvailableCard`, счётчик целей — `GoalsViewModel`, кешбэк — `CashbackViewModel`.
  Блоки без данных остаются пустыми и не нажимаются.
- **Обзор (бета):** `Dashboard` на маршруте `overview_beta`; агрегация на стороне SQL
  (без фильтрации в памяти); карусель — `HorizontalPager` (peek + scale + alpha) + `Column`.
- **Месяцы:** родительный падеж через `DateUtils.getMonthNameGenitive`
  (`:core:presentation/.../utils/DateUtils.kt`); `SimpleDateFormat`/`Date` не используются — только `java.time`.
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

22 маршрута в sealed class `Screen` (`core/ui/src/main/java/com/example/marle/core/ui/navigation/Screen.kt`),
граф — `app/src/main/java/com/example/marle/navigation/NavGraph.kt`. Экраны живут
в `:feature:*`; `NavGraph` только склеивает маршруты, ViewModel'и и флаги приватности.

| Screen (файл) | Модуль | ViewModel | Route |
|---------------|--------|-----------|-------|
| OverviewScreen.kt | `:feature:overview` | FinanceViewModel + GoalsViewModel + CashbackViewModel | `overview` |
| History.kt | `:feature:transactions` | FinanceViewModel | `history` |
| GoalsScreen.kt | `:feature:goals` | GoalsViewModel | `goals` |
| AddTransaction.kt | `:feature:transactions` | FinanceViewModel | `add_transaction` |
| CategoriesScreen.kt | `:feature:categories` | CategoriesViewModel | `categories` |
| SettingsScreen.kt | `:feature:settings` | SettingsViewModel | `settings` |
| BackupScreen.kt | `:feature:backup` | BackupViewModel | `backup` |
| AboutScreen.kt | `:feature:settings` | — (статичный) | `about` |
| ThemeScreen.kt | `:feature:settings` | ThemeViewModel | `theme` |
| LanguageScreen.kt | `:feature:settings` | LanguageViewModel | `language` |
| CurrencyScreen.kt | `:feature:settings` | SettingsViewModel | `currency` |
| RemindersScreen.kt | `:feature:reminders` | RemindersViewModel | `reminders` |
| Dashboard.kt | `:feature:overview` | FinanceViewModel | `overview_beta` |
| CategoryTransactionsScreen.kt | `:feature:categories` | FinanceViewModel | `category_transactions/{name}/{year}/{month}` |
| EditTransactionScreen.kt | `:feature:transactions` | FinanceViewModel | `edit_transaction/{id}` |
| EditCategoryScreen.kt | `:feature:categories` | CategoriesViewModel | `edit_category/{id}` |
| AddCategoryScreen.kt | `:feature:categories` | CategoriesViewModel | `add_category` |
| AddGoalScreen.kt | `:feature:goals` | GoalsViewModel | `add_goal` |
| EditGoalScreen.kt | `:feature:goals` | GoalsViewModel | `edit_goal/{id}` |
| GoalTransactionsScreen.kt | `:feature:goals` | GoalsViewModel + FinanceViewModel | `goal_transactions/{goalId}` |
| GoalDetailScreen.kt | `:feature:goals` | GoalsViewModel | `goal_detail/{goalId}` |

Рабочая спека экранов, компонентов и логики фичи — `docs/design-system/screens/goals/README.md`.

Bottom bar: Overview / History / Goals / Settings + FAB (AddTransaction).
Backup / About / Theme / Language / Currency / Reminders / Дашборд (бета, `overview_beta`) —
под-экраны Настроек (bottom bar скрыт). Утилита вкладок — `TabIndexForRoute`-логика (`core/ui`).

## UI Components

47 переиспользуемых компонентов в `:core:ui` (`com.example.marle.core.ui.components`).
Slot-based API, stateless.

### Layout
`AppHeaderH1`…`AppHeaderH4` (заголовки экранов и секций по Figma `header-h*`) ·
`ChipsBar` (строка/перенос чипов, зазор 4) · `Bar` (horizontal scrollable row) ·
`BarCloud` (flow/wrap) · `PanelHeader`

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
- Spacing и Radius — `core/designsystem/.../tokens/`. Shadow — через системные токены темы.

### Currency
- Символ валюты отображения (`Currency` enum, `utils/Currency.kt`): RUB/USD/EUR/KZT/BYN/GBP/JPY.
  **Только отображение, без конвертации** — суммы в БД и в экспорте не меняются.
  Выбор: Настройки → Валюта (DataStore). Легаси-значение `UAH` читается как `BYN`.

### Critical Conventions
- Нет `Radius.xs` — только sm/md/lg/xl/full.
- Нет `textSecondary` — использовать `textSoft` / `textMuted`.
- `Button` по умолчанию `Modifier.fillMaxWidth()`.

## Database (Room)

Current version: **29**. 28 миграций (v1 → v29).

### Entities
| Entity | Table | Description |
|--------|-------|-------------|
| Transaction | transactions | Income/expense records |
| Category | categories | Transaction categories |
| Goal | goals | Financial goals (optional deadline) |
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
| 12 → 13 | Кешбэк: `banks`, `cashback_categories`, `cashback_entries` + засев |
| 13 → 14 | Набор банков 10 → 46 (только засев, схема не меняется) |
| 14 → 15 | `cashback_categories.iconName` (преднастройки) + `colorIndex` |
| 15 → 16 | Деньги в копейках: `transactions.amountMinor`, `goals.targetAmountMinor`/`initialAmountMinor`; таблицы пересозданы, FTS и триггеры пересобраны, дедуп после округления, индекс `(date, amountMinor, category, note)` |
| 16 → 17 | `imagePath` в `categories`, `cashback_categories`, `banks` |
| 17 → 18 | `banks.iconName` |
| 18 → 19 | повтор засева кешбэка после исправления NOT NULL |
| 19 → 20 | таблица `merchants` + уникальный индекс по имени |
| 20 → 21 | у цели `deadlineEpochDay`, удалены `iconName`/`colorIndex`; таблица пересоздана, срок существующих целей = NULL |

Схема и миграции — `data/FinanceDatabase.kt`. FTS — `data/TransactionFts.kt`.

### Money

Деньги везде — `Long` в **копейках** (`amountMinor`, `targetAmountMinor`,
`initialAmountMinor`, `progressMinor`, `incomeMinor`/`expenseMinor`). Шкала
`MINOR_UNITS_PER_UNIT = 100` общая для всех валют (валюта — только символ).
Конвертация — только на границах (`core/common/Money.kt`):
`formatMoney(Long)`, `formatMoneyEdit`/`parseMoneyEdit`, `minorToDecimal`,
`BigDecimal.toMinorUnits()`/`Double.toMinorUnits()` (HALF_UP), `divideRounding`.
`Double` допустим лишь для не-денежных величин: выражений в поле ввода и процентов кешбэка.

## Coding Conventions

### Kotlin
- Официальные Kotlin Coding Conventions.
- `data class` для состояния, `sealed interface` для событий.
- Идентификаторы — автоинкрементный `Long` из Room.
- Расширения — в отдельных файлах (например `Modifier.elevationShadow` в `:core:designsystem/.../theme/Theme.kt`).
- Все пользовательские строки — в `res/values/strings.xml` **своего модуля**, без хардкода.
  Строка, нужная более чем одному модулю, живёт в `:core:ui` и подключается как
  `import com.example.marle.core.ui.R as CoreUiR` (из-за `android.nonTransitiveRClass=true`).
- Дата/время — `java.time.*` или обёртки в `DateUtils` (`:core:presentation`).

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
- **Unit:** 685 тестов в 10 модулях (`testDebugUnitTest`): app 13, `:core:common` 125,
  `:core:designsystem` 9, `:core:ui` 30, `:core:data` 101, `:core:presentation` 161,
  `:feature:settings` 18, `:feature:backup` 146, `:feature:reminders` 40,
  `:feature:transactions` 42; `:feature:categories`, `:feature:goals`,
  `:feature:cashback`, `:feature:overview` пока без собственных тестов (экраны
  покрыты androidTest и тестами ViewModel'ей в core). Покрытие: FormatUtils, DateUtils,
  DateMask, Money, CSVHelper, ExcelDate, XlsxWriter/Reader, BackupManager, EventHelper, Haptics,
  история, тема, launcher, note-buckets, напоминания, `*ViewModel`,
  DashboardDecorator/MonthAggregator, UserPreferencesRepository и др.
- **Instrumented:** 116 тестов, 18 классов — тесты живут в модуле, который они проверяют
  (`connectedDebugAndroidTest`): `:core:data` 73 (`TransactionDaoTest` 22, `GoalDaoTest` 12,
  `CashbackDaoTest` 12, `MigrationTest` 19 — включая v20→v21, `CategoryDaoTest` 8;
  `TestDatabase.kt` — хелпер без тестов),
  `:core:ui` 27 (`PrivacyHintDialogTest` 7, `ToggleSemanticsAccessibilityTest` 6, `ModalHeroTest` 4,
  `SwipeButtonLayoutAccessibilityTest` 3, `FloatingTabBarHapticsTest` 2, `SwipeButtonLayoutHapticsTest` 2,
  `ClearFocusOnOutsideTapTest` 2, `AppTextFieldBoundsTest` 1),
  `:app` 10 (`MarleNavGraphTest` 9 — контракт маршрутов, `ExampleInstrumentedTest` 1),
  `:core:presentation` 3 (`MonthNamesResourcesTest`), `:core:designsystem` 2
  (`CashbackWidgetTextOverflowTest`), `:feature:cashback` 1 (`CashbackPillTest`). Схемы Room для `MigrationTest` —
  androidTest-assets `:core:data` (`core/data/schemas`), раннер `androidx.test:runner`
  подключён в каждом модуле с instrumented-тестами. Полный `connectedDebugAndroidTest` —
  одна команда: модули без `src/androidTest` пропускают connected-задачу (корневой
  `build.gradle.kts`, backlog 13.8).
  Компиляция без эмулятора: `./gradlew assembleDebugAndroidTest`.
- Стек: JUnit4 + Kotest assertions, Turbine для Flow, MockK для ViewModel, Compose UI test на устройстве.
- Новый код покрывать unit-тестами и (где выполнимо) instrumented-тестами DAO — в модуле-владельце.
- Перед коммитом: `./gradlew testDebugUnitTest`.

## Build

```bash
./gradlew assembleDebug          # Build APK
./gradlew testDebugUnitTest      # Unit tests
./gradlew connectedDebugAndroidTest   # Instrumented tests (эмулятор)
./gradlew checkModuleBoundaries  # Границы модулей (входит в `:app:check`)
```

Задача `checkModuleBoundaries` (корневой `build.gradle.kts`) разбирает `project(":...")`
в build-файлах и валит сборку при нарушении правил из
`openspec/specs/module-boundaries/spec.md`: `:core:*` не зависит от `:feature:*`,
`:feature:*` не зависит от другой `:feature:*`, `:core:data` — от `:core:ui`/`:core:designsystem`,
`:core:presentation` — от `:core:designsystem`.

## File Structure

```
:app/  (com.example.marle)
+-- MarleApplication.kt   # Application + Hilt
+-- MainActivity.kt       # activity-scope ViewModel'и, Backup/Notification
+-- MarleApp.kt           # каркас: bottom bar, FAB, навигация
+-- navigation/NavGraph.kt
+-- ui/components/SplashScreen.kt
+-- ComponentPreview.kt

:core/common/       # EventHelper, UiEvent, SafeLaunch, FormatUtils, Currency,
                    # DateMask, AvailableCardCalc, FaceDownSensor, LauncherIcon*, ...
:core/designsystem/ # Theme, Primitives, Typography, Spacing, палитры
:core/ui/           # components/ (43), navigation/Screen.kt, визуалы категорий/кешбэка,
                    # LocalCurrency, Haptics, общие строки и logo_*.png
:core/data/         # Room (БД, DAO, миграции, schemas/), репозитории, DataStore,
                    # NoteBuckets, di/AppModule.kt
:core/presentation/ # 4 activity-scoped ViewModel, DashboardDecorator/MonthAggregator,
                    # utils/ (DateUtils, MonthNames, CashbackCalc)

:feature/settings/     # Settings, Theme, Language, Currency, About
:feature/backup/       # BackupScreen + CSV/XLSX + BackupManager
:feature/reminders/    # RemindersScreen + Notification/WorkManager
:feature/transactions/ # History, AddTransaction, EditTransactionScreen
:feature/categories/   # Categories + форма + транзакции категории
:feature/goals/        # Goals + форма + транзакции цели
:feature/cashback/     # CashbackScreen, AddCashbackScreen
:feature/overview/     # OverviewScreen, Dashboard (бета)
```

Каждый `:core:*`/`:feature:*` — отдельный Gradle-модуль (`build.gradle.kts`),
исходники в `com.example.marle.core.*` / `com.example.marle.feature.*`
(кроме `:core:data` — пакет `com.example.marle.data` сохранён ради схемы Room и
`com.example.marle.di`).

## Known Issues

| Status | Issue |
|--------|-------|
| Blocked | AGP 9 + Hilt (kapt запрещён, KSP несовместим) |
| Blocked | Kotlin 2.4+ + KSP 2.3.x (проблемы байткода) |
| Blocked | Room 2.7+ + AGP 9 (нужен новый формат KSP) |

Формы переживают rotation (`rememberSaveable` — backlog 5.1 done). Полный список
открытых пунктов — в `docs/backlog.md`; протокол правок — `docs/safe-fix.md`.