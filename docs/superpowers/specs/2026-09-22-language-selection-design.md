# 2026-09-22 — Language selection EN/RU/SYSTEM (backlog 9.15)

## Context & Problem

Приложение переведено только на русский (`values/strings.xml`, 145 строк), `values-en/`
отсутствует. Нет механизма выбора языка; `DateUtils` захардкожен на `ruLocale` (месяцы,
родительный падеж, «Сегодня/Вчера»). Идея 9.15: переключение языка приложения.

Охват согласован: 2 языка (EN + RU), плюс «Системный»; отдельный экран «Язык» (как тема,
3 карточки), смена языка пересоздаёт Activity (стек сбрасывается — согласовано).
Формат даты `dd.MM.yyyy` сохраняется для обеих локалей (выбор №3).

## Current state (код)

- Паттерн темы: `ThemeMode` enum → DataStore-ключ `theme_mode` → `UserPreferencesRepository`
  → `ThemeViewModel` → `ThemeScreen` (3 карточки). Язык повторяет этот каркас.
- `MainActivity : ComponentActivity`, appcompat в зависимостях НЕТ → `setApplicationLocales`
  недоступен. Механизм: `attachBaseContext` + `recreate()` при смене.
- `FinanceTrackerApplication : Application` пустой, `@HiltAndroidApp`.
- `DateUtils` (utils/DateUtils.kt): `ruLocale` приватный глобал, хардкод `monthNames`,
  `getMonthName/Genitive/Short`, `formatPeriodLabel`, `toHistoryDateLabel`, `formatDateTime`.
- `DateMask` — маска «дд.мм.гггг», не трогаем.

## Proposal

### 1. `LanguageMode` enum (по образцу `ThemeMode`)

`ui/theme/LanguageMode.kt`:

```kotlin
enum class LanguageMode {
    SYSTEM, RU, EN;
    fun toLocale(systemLocale: Locale): Locale = when (this) {
        SYSTEM -> systemLocale
        RU -> Locale.forLanguageTag("ru")
        EN -> Locale.forLanguageTag("en")
    }
}
```

### 2. Repository

`UserPreferencesRepository`: ключ `language_mode` (stringPreferencesKey), поток
`languageMode: Flow<LanguageMode>` (default SYSTEM, парсинг как ThemeMode), `setLanguageMode`.

### 3. `AppLocaleManager` (`utils/AppLocaleManager.kt`, `@Singleton`)

- `@Volatile var cachedLocale: Locale` (заполняется при init).
- `suspend fun initFromPreferences()` — читает `languageMode`, кэширует.
- `fun wrapLocale(base: Context): Context` — `Configuration(base.resources.configuration)
  .setLocale(cachedLocale); base.createConfigurationContext(config)`.
- `fun setLanguageMode(mode: LanguageMode)` (suspend) — persist + `cachedLocale = mode.toLocale()`.

### 4. Применение

- `FinanceTrackerApplication.onCreate` — `runBlocking { localeManager.initFromPreferences() }`
  (одно чтение DataStore, ~1-5 мс; помечаем в рисках).
- `MainActivity.attachBaseContext(newBase)` —
  `super.attachBaseContext((newBase.applicationContext as FinanceTrackerApplication).localeManager.wrapLocale(newBase))`
  — Hilt-поле в `attachBaseContext` ещё не внедрено, берём через Application.

### 5. `LanguageViewModel` + `LanguageScreen`

- VM: `languageMode: StateFlow` + `setLanguageMode(mode)` (паттерн ThemeViewModel).
- `LanguageScreen(themeViewModel-стиль: languageViewModel, navController)` — 3 карточки
  (Системный/Русский/English), RadioButton, CustomNavigationBar BackIcon.
- После выбора: `(LocalContext.current as? ComponentActivity)?.recreate()`.
- Маршрут `Screen.Language` + `ActionCard` в `SettingsScreen` (иконка Language).

### 6. Локализация `DateUtils`

- Все месяцы через `java.time` + `Locale.getDefault()` (который после `Locale.setDefault`
  = app-локаль): `getMonthName` = `LocalDate.of(y, m, 1).format("MMMM")`, генитив =
  `LocalDate.of(y, m, 15).format("d MMMM").substringAfter(" ")`, short = "MMM".
- «Сегодня/Вчера»: словарь по `Locale.getDefault().language` (ru → «Сегодня/Вчера»,
  en → "Today/Yesterday").
- `formatDateTime` использует `Locale.getDefault()`.
- `DateMask` и порядок `dd.MM.yyyy` не меняются.

### 7. Перевод

- `values-en/strings.xml` — все 145 строк, плейсхолдеры/plurals 1:1.

### 8. Manifest

- `android:localeConfig` НЕ добавляем — управление языком только внутри приложения.

## Testing

- `UserPreferencesRepositoryTest` + язык: default SYSTEM, парсинг RU/EN/SYSTEM, set-persist.
- `LanguageViewModelTest` (если паттерн требует) — нет: theme VM не тестируется, контракт тот же.
- `DateUtilsTest` — месяц/генитив/«Сегодня/Вчера» для ru и en, `formatDateTime` обоих locale.
- Прогон: `testDebugUnitTest` (193 + новые), `compileDebugKotlin`, `lintDebug`.

## Blast zone

новые: `LanguageMode.kt`, `AppLocaleManager.kt`, `LanguageScreen.kt`, `LanguageViewModel.kt`,
`values-en/strings.xml`. Модификации: `UserPreferencesRepository`(+test), `FinanceTrackerApplication.kt`,
`MainActivity.kt`, `Screen`(route), `NavGraph.kt`, `SettingsScreen.kt`, `DateUtils.kt`(+test), `strings.xml`
(если потребуется подпись переключателя).

Косвенно: все format-функции (FormatUtils, CSVHelper) при `Locale.setDefault` меняют цифровой
вид (группировка/разделители) — покрыто существующими тестами; behaviour-изменение ожидаемо.

## Risks

- Блокирующий DataStore-рид на старте (`runBlocking`) — однократный, кэш на диске; при
  деградации перенести чтение в поток-не-UI и старт с SYSTEM.
- `Locale.setDefault` глобальный (процессный) — все дочерние потоки видят новую локаль.
- Генитив RU обязан сохранить «Сентября» (тест), EN — без падежей (генитив == именительный).
- `recreate()` сбрасывает навигационный стек — согласовано.
- EN-перевод 145 строк — риск опечаток/пропусков; ревью `values-en` глазами + lint
  (`MissingTranslation`).

## Out of scope

- Другие языки (>2), plural-формы RU (2/10/5) если не используются, системный
  `localeConfig`, кастомизация формата даты в EN (сохранён `dd.MM.yyyy`).