# NavigationBar + Top-Bar Unification Implementation Plan

**Goal:** Replace FAB with center brand button in NavigationBar, unify top-bar style across all 4 tabs, fix contentWindowInsets

**Architecture:** Single `NavigationBar` with 5 items (Overview, History, [+], Goals, Settings). Each tab screen owns its own `Scaffold` + `CustomNavigationBar`. Outer `FinanceTrackerApp.Scaffold` provides only bottom bar padding.

**Tech Stack:** Kotlin, Jetpack Compose, Material3 NavigationBar, CustomNavigationBar component

## Global Constraints
- `contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)` on all inner Scaffolds
- Center button: `selected = false`, `indicatorColor = Transparent`, `label = null`
- All user-visible strings in `strings.xml`
- No emoji in code
- Center button icon: `Box(48dp, RoundedCornerShape(12dp), background=brandDefault)`, `Icon(Add, brandOnDefault, 28dp)`
- Center button appears on ALL main screens (not hidden on Settings)

---

### Task 1: NavigationBarWithFab.kt — remove FAB, add center button

**Files:** Modify `components/NavigationBarWithFab.kt`

**Interfaces:**
- Produces: `MainNavigationBar(navController: NavController, onAddClick: () -> Unit)` — no `showFab` param

**Changes:**
1. Remove `showFab: Boolean` parameter
2. Remove `Box` wrapper and `FloatingActionButton`
3. Replace flat `forEach` with `forEachIndexed` — insert center `NavigationBarItem` after index 1 (History)
4. Center button: `selected = false`, `indicatorColor = Transparent`, `label = null`
5. Center button icon: `Box(48dp, RoundedCornerShape(12dp), brandDefault)` with `Icon(Add, brandOnDefault, 28dp)`
6. Keep existing item rendering for left (index 0-1) and right (index 2-3) items unchanged

---

### Task 2: FinanceTrackerApp.kt — remove fabRoutes/showFab

**Files:** Modify `FinanceTrackerApp.kt`

**Changes:**
1. Remove `val fabRoutes` block
2. Remove `val showFab` line
3. Update `MainNavigationBar` call: remove `showFab = showFab`

---

### Task 3: GoalsScreen.kt — Scaffold + CustomNavigationBar

**Files:** Modify `screens/GoalsScreen.kt`

**Changes:**
1. Replace `Box(Modifier.fillMaxSize().padding(16.dp))` with `Scaffold(containerColor = backgroundSurface02, topBar = { CustomNavigationBar(title = stringResource(R.string.goals_title)) }, contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top))`
2. Add imports: `CustomNavigationBar`, `WindowInsets`, `WindowInsetsSides`, `only`, `systemBars`
3. Add `@OptIn(ExperimentalMaterial3Api::class)`

---

### Task 4: SettingsScreen.kt — Scaffold + CustomNavigationBar, remove h2

**Files:** Modify `screens/SettingsScreen.kt`

**Changes:**
1. Replace `Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(...))` with `Scaffold(containerColor = backgroundSurface02, topBar = { CustomNavigationBar(title = stringResource(R.string.nav_settings)) }, contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)) { paddingValues -> Column(Modifier.fillMaxSize().padding(paddingValues).padding(16.dp).verticalScroll(...))`
2. Remove inline `Text(stringResource(R.string.nav_settings), style = h2, ...)` block
3. Add imports: `CustomNavigationBar`, `WindowInsets`, `WindowInsetsSides`, `only`, `systemBars`

---

### Task 5: Dashboard.kt — add contentWindowInsets

**Files:** Modify `screens/Dashboard.kt`

**Changes:**
1. Add `contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)` to existing `Scaffold`

---

### Task 6: History.kt — add contentWindowInsets

**Files:** Modify `screens/History.kt`

**Changes:**
1. Add `contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)` to existing `Scaffold`

---

### Task 7: docs/history.md — record changes

**Files:** Modify `docs/history.md`

**Changes:**
1. Append change log entry documenting FAB→center button, unified top-bar, contentWindowInsets fix
