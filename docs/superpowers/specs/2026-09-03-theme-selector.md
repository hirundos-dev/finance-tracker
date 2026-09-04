# Theme Selector + Dark Theme Enablement + Color System Cleanup (P0–P2)

## Goal

1. Make the app actually switch to the **dark theme** (currently `DarkTheme` is declared but never used — `ThemeLogic.kt` always uses `LightTheme`).
2. Add a **Theme section** in Settings with three modes: **System / Light / Dark**, persisted via **DataStore (Preferences)**.
3. Clean up the color system: **P1** adapt category palette colors to dark theme (+ remove dead code), **P2** fix shadow/elevation inconsistencies.

Chosen storage: **DataStore Preferences** (explicit user decision; deviates from "no new libraries without discussion" — recorded).

## Constraint

**JDK is broken** (Android Studio JBR is an incomplete JRE with no `javac`; separate JDK install deferred by user). Build/visual verification unavailable — edits are statically checked only. P1 (category recolor) carries real visual risk without a running build; propose to gate P1 behind build restoration if it proves risky.

---

## Phase 1 — DataStore dependency

- `gradle/libs.versions.toml`: add `datastore = "1.1.x"` (latest stable), library `androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }`.
- `app/build.gradle.kts`: `implementation(libs.androidx.datastore.preferences)`.

## Phase 2 — Storage & model

- New `ThemeMode` enum: `SYSTEM`, `LIGHT`, `DARK` (sealed/enum in `ui/theme/` or `ui/`).
- DI provider in `AppModule` (or new module):
  ```kotlin
  @Provides @Singleton
  fun provideDataStore(@ApplicationContext ctx: Context): DataStore<Preferences> =
      PreferenceDataStoreFactory.create(
          corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
          produceFile = { ctx.preferencesDataStoreFile("user_settings") }
      )
  ```
- `UserPreferencesRepository` (new file, e.g. `data/UserPreferencesRepository.kt`):
  - `val themeMode: Flow<ThemeMode>` — via `intPreferencesKey("theme_mode")`, default `SYSTEM`.
  - `suspend fun setThemeMode(mode: ThemeMode)`.

## Phase 3 — ViewModel

- `ThemeViewModel` `@HiltViewModel` — injects `UserPreferencesRepository`.
  - `StateFlow<ThemeMode>` (collected from repo).
  - `fun setThemeMode(mode)` → launches `repo.setThemeMode`.
- Matches MVVM+UDF (one VM per feature/screen).

## Phase 4 — Enable dark theme (P0, bug)

- `ui/theme/ThemeLogic.kt` line ~21: currently `val colors = LightTheme` always. Change to select theme per the passed argument:
  ```kotlin
  val colors = if (darkTheme) DarkTheme else LightTheme
  ```
- `DarkTheme` (Theme.kt:267) is already fully populated — just wire it.

## Phase 5 — Reactive theme application

- `MainActivity` / `FinanceTrackerApp`: collect `ThemeViewModel.themeMode`:
  ```kotlin
  val mode by themeViewModel.themeMode.collectAsState()
  val darkTheme = when (mode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT  -> false
      ThemeMode.DARK   -> true
  }
  FinanceTrackerTheme(darkTheme = darkTheme) { ... }
  ```
- Live switch without Activity recreation.

## Phase 6 — Theme section in Settings

- `Screen`: route `Theme("theme")` **outside** `mainRoutes` (bottom bar hidden, like Backup/About).
- `NavGraph`: `composable(Screen.Theme.route) { ThemeScreen(themeViewModel, ...) }` with slide transition (like Backup/About).
- `SettingsScreen`: add ActionCard «Тема» → `navController.navigate(Screen.Theme.route)`.
- `ThemeScreen` (new): 3 options System/Light/Dark (RadioButton group), current from `themeMode`, onSelect → `setThemeMode`.
- `strings.xml`: `settings_theme`, `theme_system`, `theme_light`, `theme_dark`, etc.

## Phase 7 — P1: Category colors in dark theme

- `data/CategoryIcons.kt` `availableColors` (22 Tailwind-500) is theme-agnostic; bright 500 tones over dark surface hurt contrast. Decision to make (confirm at execution):
  - (a) second tone set for dark, or (b) derivative via alpha/copy, or (c) move palette into the theme / `CategoryVisuals`.
- Remove dead `availableColorLongs` (CategoryIcons.kt:91).
- Adapt consumers: `CategoryVisuals.kt`, `GoalsScreen`, `CategoryTransactionsScreen`, color-pick places.

## Phase 8 — P2: Cleanup

- `Theme.kt:128` `ShadowSystem.small()` uses `LightElevations.large` (8.dp) — likely typo; should be a small level (e.g. `xsmall`).
- Light `backgroundElevated01..05` all = `GrayWhite` — no elevation hierarchy; either introduce distinction or document as intentional.

## Phase 9 — Tests

- Unit: `UserPreferencesRepository` (in-memory DataStore), `ThemeViewModel` (MockK/Turbine).
- (FTS migration remains out of scope — blocked on JDK.)

## Phase 10 — Documentation

- `docs/history.md` (safe-fix Phase 4 for each code change).
- `docs/backlog.md` — theme item status (and note DataStore deviation).
- `docs/about.md` — DataStore + theme setting.

## Risks

- 60+ semantic tokens enter dark theme for the first time; without a build, contrast is unverified.
- P1 recolor is high-risk without visual check → gate behind build restoration if needed.
- DataStore adds a dependency (recorded deviation).
- Live theme switch and DataStore persistence can't be runtime-verified until JDK is fixed.
