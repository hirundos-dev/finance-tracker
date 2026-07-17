# Task 1 Report: NavigationBarWithFab.kt — remove FAB, add center button

## What was implemented

Removed the floating `AnimatedFab` and its `Box` wrapper. Added a center "+" button as a 5th `NavigationBarItem` inserted after index 1 (History) via `forEachIndexed`. Updated the call site in `FinanceTrackerApp.kt` to remove the now-deleted `showFab` parameter.

## Files changed

1. **`components/NavigationBarWithFab.kt`** — full rewrite per task spec
2. **`FinanceTrackerApp.kt:59-66`** — removed `showFab = showFab` argument from `MainNavigationBar` call

## Verification checklist

- [x] `showFab: Boolean` param removed from `MainNavigationBar` signature
- [x] `Box(Modifier.fillMaxWidth())` wrapper removed
- [x] `AnimatedFab` composable deleted entirely
- [x] Center button inserted after index 1 (History) — order: Overview, History, Center(+), Goals, Settings
- [x] Added imports: `background`, `RoundedCornerShape`, `clip`, `Color`
- [x] No stale imports to remove (FAB types were via `material3.*` wildcard, not explicit)
- [x] `FinanceTrackerApp.kt` call site updated — no compile breakage

## Concerns

None. The center button is unconditionally visible (no `showFab` toggle). If conditional visibility is later needed, add a parameter back.
