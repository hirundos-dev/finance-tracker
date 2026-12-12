# Архитектура

Короткая карта проекта: слои, границы, инварианты. Всё, что перечисляет экраны,
маршруты, компоненты или тесты поимённо, здесь намеренно не дублируется — источник
истины это код (`settings.gradle.kts`, `Screen.kt`, `NavGraph.kt`) и
`docs/design-system/`. Обоснования решений — в `adr/`.

## Что это

Личное Android-приложение учёта финансов: доходы/расходы, категории, цели, кешбэк,
задачи, напоминания, бэкап. Полностью офлайн, без сети. Стек: Kotlin, Jetpack Compose,
Room, Coroutines/Flow, Hilt (KSP).

## Слои

```
Screen (Compose) -> ViewModel (StateFlow) -> Repository -> Room (Flow)
     ^                          |
     +---- UiEvent -> EventHelper -> AppSnackbarHost ---+
```

- **MVVM + unidirectional data flow** без слоя use-cases: бизнес-логика в ViewModel.
- **Repository + Room**: единственный источник истины, DAO отдают `Flow` или `suspend`.
- **DataStore Preferences** — настройки (тема, язык, валюта, напоминания, приватность).
- **Навигация** — Compose Navigation, маршруты в `sealed class Screen`, граф в `:app`.
- **DI** — Hilt, `@Module @InstallIn`, кодогенерация KSP (не kapt).

## Модули и границы

`:app` — тонкая точка входа (Application, MainActivity, MarleApp, NavGraph, Splash).
`:core:*` — инфраструктура снизу вверх: `common`, `designsystem`, `ui`, `data`,
`presentation`. `:feature:*` — экраны по доменам. Список модулей — `settings.gradle.kts`.

Правила: `feature → core`; `core` не зависит от `feature`; `feature` не зависит от
`feature`; `core:data` не зависит от UI. Полные правила и порядок добавления модулей —
`docs/architecture/module-boundaries.md`, проверка — `./gradlew checkModuleBoundaries`.

## Инварианты

- **Нет сети.** Никаких Retrofit/OkHttp; вся работа локальная.
- **4 activity-scoped ViewModel** (`Finance`, `Categories`, `Goals`, `Cashback`) живут в
  `:core:presentation`; экранные ViewModel фич — в своих `:feature:*`. Класса `UiState`
  нет, состояние — несколько `StateFlow`.
- **Деньги — `Long` в копейках** (`amountMinor`, `targetAmountMinor`,
  `initialAmountMinor`, `progressMinor`). Конвертация только на границах через
  `core/common/Money.kt` (`formatMoney`, `parseMoneyEdit`, `toMinorUnits` HALF_UP).
  `Double` — только для не-денежных величин (проценты кешбэка, выражения в поле ввода).
- **Ошибки БД** — репозитории отдают `SharedFlow<Unit>` (`onError`), ViewModel показывает
  generic `error_load` через Flow-расширение `catchDbErrors`.
- **Мутации** — `CoroutineScope.safeLaunch(eventHelper, errorMsg, onFinally?)`:
  try/catch + автоматический error-snackbar. `GlobalScope` запрещён.
- **Снэкбары** — `UiEvent` (sealed interface) → `EventHelper` (Channel) →
  `AppSnackbarHost`; отдельного менеджера нет.
- **Схема БД** — версия и миграции в `core/data/.../FinanceDatabase.kt`, экспортированные
  схемы в `core/data/schemas/`. Любая правка схемы = новая миграция + тест.
- **Строки** — только в `res/values/strings.xml` своего модуля; общая строка живёт в
  `:core:ui` (`import ...core.ui.R as CoreUiR`, `nonTransitiveRClass=true`).
- **Дата/время** — только `java.time` и обёртки `DateUtils` (`:core:presentation`),
  без `SimpleDateFormat`/`Date`.

## Лёгкие ловушки

- Нет `Radius.xs` — только `sm/md/lg/xl/full`.
- Нет `textSecondary` — `textSoft` / `textMuted`.
- `Button` по умолчанию растягивается (`fillMaxWidth()`).
- Экраны stateless, состояние поднято в ViewModel; у экранов и компонентов есть
  `@Preview` на stateless-функции.

## Тесты

`testDebugUnitTest` — JUnit4 + Kotest assertions, Turbine (Flow), MockK (ViewModel).
`connectedDebugAndroidTest` — Compose UI test и DAO/миграции на устройстве; тесты живут
в модуле-владельце. Компиляция без эмулятора — `./gradlew assembleDebugAndroidTest`.
Перед коммитом обязателен `./gradlew testDebugUnitTest`.

Экраны feature-модулей тестируются на `*Content`-composable: он `internal`, принимает
данные и колбэки, а не ViewModel, поэтому собирается без Hilt и БД. Навигация
подменяется `rememberNavController()` внутри `setContent`.

Инструментальные тесты гоняются на образе **API 36**: на образе API 37 Espresso 3.7.0
падает на всех тестах с `NoSuchMethodException: android.hardware.input.InputManager.getInstance`
(метод убрали из платформы, библиотека ещё reflect-ит его). Это ограничение стенда,
а не приложения. AVD: `Api36Test` (копия `Pixel_10` с `image.sysdir.1` →
`system-images\android-36\google_apis_playstore\x86_64\`). Отдельный тест можно
прогнать фильтром: `-Pandroid.testInstrumentationRunnerArguments.class=<FQCN>`.

Полный набор — 165 тестов в 8 модулях; шесть модулей без `src/androidTest`
(`core:common`, `feature:settings/backup/reminders/transactions/tasks`) пропускаются
ожидаемо. Сборка androidTest dex-ит все модули параллельно в демоне Gradle, поэтому
`org.gradle.jvmargs` держит 4 ГБ: при 2 ГБ `mergeExtDexDebugAndroidTest` падает с
`OutOfMemoryError: Java heap space`. Если эмулятор не нужен, dexing проверяется
через `./gradlew assembleDebugAndroidTest`.

`assembleRelease` (R8 + `shrinkResources`) собирается: APK ≈ 3 МБ, `mapping.txt` в
`app/build/outputs/mapping/release/`. Подписи в конфиге нет — APK unsigned.

`lintDebug` — Android Lint без baseline. Ошибка валит сборку, поэтому в CI это
обязательный шаг; предупреждения не блокируют, но новые стоит чинить сразу.
Отчёт: `build/reports/lint-results-debug.html`. Lint полезен и как анализатор
Compose: именно он нашёл `NonObservableLocale` в `GoalContributionCalculator`
(чтение `Locale.getDefault()` в composable не перерисовывается при смене языка).

## CI

`.github/workflows/ci.yml` на каждый push и PR в `master`: `testDebugUnitTest`,
`checkModuleBoundaries`, `lintDebug`. При падении прикладывает отчёты тестов и
lint как артефакт. `concurrency` с `cancel-in-progress`: новый push отменяет
предыдущий прогон, поэтому результат всегда относится к последнему коммиту в ветке.
Инструментальные тесты в CI не гоняются — для них нужен образ и эмулятор.

## Куда смотреть

| Вопрос | Где |
|---|---|
| Почему так решили | `adr/` |
| Что строим и зачем | `docs/prd/` |
| Как выглядит UI | `docs/design-system/` |
| Что болит / что дальше | `docs/backlog.md` |
| Что менялось | `docs/history.md` + `docs/archive/` |
