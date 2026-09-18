# FinanceTrackerCompose — Project Documentation

Personal finance tracking app (income/expenses) for Android.
Stack: Kotlin, Jetpack Compose, Room, Coroutines, Flow, Hilt.

> См. также: `docs/backlog.md` (открытые пункты), `docs/history.md` (лог изменений),
> `docs/figma-mcp.md` (как показывать макеты/спеки из Figma через MCP), `docs/safe-fix.md`.

## App Overview

| Parameter | Value |
|-----------|-------|
| Platform | Android |
| Language | Kotlin 2.0.20 |
| UI | Jetpack Compose (BOM 2024.11) |
| Database | Room 2.6.1 |
| DI | Hilt 2.52 (KSP) |
| Build | AGP 8.13.2, Gradle 8.11.1 |
| compileSdk | 36 |
| minSdk | 26 (Android 8.0) |
| targetSdk | 36 |

## Architecture

MVVM with unidirectional data flow (UDF). Состав: 6 ViewModels на 17 экранов (класса `UiState` нет).

```
Screen (Compose) -> ViewModel (StateFlow) -> Repository -> Room (Flow)
     ^                          |
     +---- UiEvent -> EventHelper -> AppSnackbarHost ---+
```

- **ViewModel** exposes one or more `StateFlow`, collected via `collectAsStateWithLifecycle()` (2 исключения: `MainActivity.kt`, `ThemeScreen.kt` — `collectAsState()`)
- **UI events** via sealed interface `UiEvent`, singleton `EventHelper` (`utils/EventHelper.kt`, `Channel`), коллект в `ui/components/Snackbar.kt` (`AppSnackbarHost`)
- **Navigation** via Compose Navigation, routes in sealed class Screen
- **Business logic** lives in ViewModels directly (no use cases layer)

### Data Layer

- **Repository pattern** — each domain has interface + implementation
- **Room** — single source of truth. DAOs return Flow or suspend functions
- **No network layer** — fully offline app
- **Coroutines + Flow** — async operations, reactive data propagation
- **DataStore Preferences** — user settings (theme mode) via `UserPreferencesRepository` (`user_settings` file, key `theme_mode`)

### DI (Hilt)

- ViewModels: @HiltViewModel
- Repositories: @Inject constructor
- Modules: @Module @InstallIn
- Code generation via KSP (not kapt)

## Navigation

17 routes in sealed class Screen, 17 screen composables (файлы в `screens/`).

| Screen | ViewModel | Route |
|--------|-----------|-------|
| DashboardScreen | FinanceViewModel | overview |
| HistoryScreen | FinanceViewModel | history |
| SearchScreen | FinanceViewModel | search |
| CategoriesScreen | CategoriesViewModel | categories |
| CategoryTransactionsScreen | FinanceViewModel | category_transactions/{name}/{year}/{month} |
| GoalsScreen | GoalsViewModel | goals |
| AddTransactionScreen | FinanceViewModel | add_transaction |
| EditTransactionScreen | FinanceViewModel | edit_transaction/{transactionId} |
| AddCategoryScreen | CategoriesViewModel | add_category |
| EditCategoryScreen | CategoriesViewModel | edit_category/{categoryId} |
| AddGoalScreen | GoalsViewModel | add_goal |
| EditGoalScreen | GoalsViewModel | edit_goal/{goalId} |
| GoalTransactionsScreen | FinanceViewModel | goal_transactions/{goalId} |
| SettingsScreen | SettingsViewModel | settings |
| BackupScreen | BackupViewModel | backup |
| AboutScreen | — (статичный) | about |
| ThemeScreen | ThemeViewModel | theme |

Navigation bar: Overview / History / Goals / Settings + FAB (AddTransaction).
Backup / About / Theme — под-экраны Настроек (bottom bar скрыт).

## UI Components

35 reusable components in ui/components/ (все файлы фолдера). Slot-based API. Stateless composables.

### Layout
| Component | Description |
|-----------|-------------|
| Bar | Horizontal scrollable row |
| BarCloud | Flow/wrap layout |

### Controls
| Component | Description |
|-----------|-------------|
| Button | Slot-based, fillMaxWidth() default |
| ButtonBar | Horizontal button group |
| Checkbox | With semantics role |
| RadioButton | With semantics role |
| Switch | With semantics role |
| SegmentedControl | Tab-like selection |
| AccordionItem | Generic accordion (title + value + chevron, content slot) |
| ShimmerEffect | Loading shimmer modifier |
| MaskedAmountText | Сумма со скрытием (blur/•••) для private mode |
| ActionCard | Настройка-карточка с иконкой/trailing (SettingsScreen) |
| DonutChart | Кольцевая диаграмма |

### Feedback
| Component | Description |
|-----------|-------------|
| ErrorBlock | Error message + retry button |
| Informer | Info/warning message block *(мёртвый — удаляется, backlog 11.21)* |
| LoadingBlock | Loading spinner |
| ModalCard | Bottom-sheet modal card |
| Snackbar | Global message bus (AppSnackbarHost) |

### Data
| Component | Description |
|-----------|-------------|
| Chip | Единый чип-фильтр (текст + анимированный крестик сброса); ChipFlow — набор чипов |
| Icon | Icon wrapper *(мёртвый — удаляется, backlog 11.20)* |
| ProgressBar | Linear progress indicator |

### Navigation
| Component | Description |
|-----------|-------------|
| CustomNavigationBar | Custom bottom bar |
| NavBarSearch | Search bar in nav |
| NavigationBarWithFab | MainNavigationBar with FAB |

### Cards
| Component | Description |
|-----------|-------------|
| UniversalCell | Generic list cell |
| GoalProgressCell | Goal progress display |
| Avatar | User avatar |
| AppImage | Image wrapper |

### Gestures
| Component | Description |
|-----------|-------------|
| SwipeButtonLayoutBase | Swipe-to-action |
| SwipeTransactionRow | Готовая строка транзакции со свайпом |
| BottomSheet | Bottom sheet |
| PullToRefresh | Pull-to-refresh |

### Containers
| Component | Description |
|-----------|-------------|
| EmptyState | Empty list placeholder |

### Прочее
| Component | Description |
|-----------|-------------|
| PrivacyHintDialog | Диалог-подсказка приватности face-down |
| FaceDownSensor | Детектор переворота (face-down) |

## Design System

### Theme
- FinanceTheme — custom composable theme
- SemanticColors — 65 semantic color tokens
- Light/Dark themes via LightTheme / DarkTheme
- User selection: Settings → Тема → Системная/Светлая/Тёмная (stored in DataStore via `ThemeMode` enum)

### Typography
- FinanceTypography — Title/Body/Subtitle/Caption families
- Font: Onest (regular, semibold, bold)

### Tokens
**Spacing:** xs / sm / ms / md / lg / xl
**Radius:** sm / md / lg / btn / xl / full
**Shadow:** small / medium / large via ShadowSystem

### Critical Conventions
- No Radius.xs — only sm/md/lg/xl/full
- No textSecondary — use textSoft / textMuted
- Button default: Modifier.fillMaxWidth() (30+ call sites)
- RadioButton in History.kt needs explicit import

## Database

Current version: **10**. 9 migrations (v1 to v10).

### Entities
| Entity | Table | Description |
|--------|-------|-------------|
| Transaction | transactions | Income/expense records |
| Category | categories | Transaction categories |
| Goal | goals | Financial goals |
| TransactionFts | transactions_fts | FTS4 full-text search |

### Migrations
| Version | Change |
|---------|--------|
| v1 to v2 | Categories table |
| v2 to v3 | Indexes (date, type, category) |
| v3 to v4 | Keywords column |
| v4 to v5 | Empty (fix) |
| v5 to v6 | iconName + colorIndex columns |
| v6 to v7 | FTS4 virtual table + triggers |
| v7 to v8 | Seed category |
| v8 to v9 | Unique index (dedup) |
| v9 to v10 | Goals table |

## Testing

| Type | Count | Framework |
|------|-------|-----------|
| Unit | 136 (16 файлов) | JUnit4 + Kotest + Turbine + MockK |
| Instrumented | 37 (6 файлов) | Room DAO tests, MigrationTest |

Run: ./gradlew testDebugUnitTest

## Build

```bash
./gradlew assembleDebug          # Build APK
./gradlew testDebugUnitTest      # Unit tests
```

## Known Issues

| Status | Issue |
|--------|-------|
| Blocked | AGP 9 + Hilt (kapt banned, KSP incompatible) |
| Blocked | Kotlin 2.4+ + KSP 2.3.x (bytecode issues) |
| Blocked | Room 2.7+ + AGP 9 (requires new KSP format) |

Формы переживают rotation (`rememberSaveable` — backlog 5.1 done). Полный список открытых
пунктов — в `docs/backlog.md`.

## File Structure

```
app/src/main/java/.../
+-- data/              # Room DAOs, Repository, entities, converters
+-- di/                # Hilt DI modules
+-- navigation/        # Screen routes, NavGraph
+-- screens/           # 17 screen composables
+-- ui/
|   +-- components/    # 35 reusable components
|   +-- tokens/        # Spacing, Radius
+-- ui/theme/          # Theme, Primitives, Typography
+-- utils/             # FormatUtils, DateUtils, CSVHelper, etc.
+-- viewmodels/        # FinanceVM, CategoriesVM, GoalsVM, BackupVM, SettingsVM, ThemeVM
+-- FinanceTrackerApp.kt
+-- FinanceTrackerApplication.kt
+-- MainActivity.kt
+-- ComponentPreview.kt
```
