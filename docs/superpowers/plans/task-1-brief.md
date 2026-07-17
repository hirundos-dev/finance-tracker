# Task 1: NavigationBarWithFab.kt — remove FAB, add center button

## Requirements

1. Remove `showFab: Boolean` parameter from `MainNavigationBar`
2. Remove `Box` wrapper (line 27 `Box(Modifier.fillMaxWidth())` and its closing `}`)
3. Remove `FloatingActionButton` (lines 54-59 `if (showFab) { AnimatedFab(...) }`)
4. Remove `AnimatedFab` composable function (lines 63-78, unused after FAB removal)
5. Replace flat `forEach` with `forEachIndexed` — insert center button after index 1
6. Remove unused imports: `Alignment`, `FloatingActionButton`, `FloatingActionButtonDefaults`

## Center button spec

```kotlin
NavigationBarItem(
    icon = {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(FinanceTheme.colors.brandDefault),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = stringResource(R.string.add),
                tint = FinanceTheme.colors.brandOnDefault,
                modifier = Modifier.size(28.dp)
            )
        }
    },
    selected = false,
    onClick = onAddClick,
    colors = NavigationBarItemDefaults.colors(
        indicatorColor = Color.Transparent
    ),
    label = null
)
```

## File: `components/NavigationBarWithFab.kt`

New signature: `fun MainNavigationBar(navController: NavController, onAddClick: () -> Unit)`

Keep existing NavigationBarItem rendering for left (index 0-1: Overview, History) and right items unchanged. Insert center button after History (index == 1).

## Added imports needed
- `import androidx.compose.foundation.shape.RoundedCornerShape`
- `import androidx.compose.foundation.background`

Remove unused imports:
- `import androidx.compose.ui.Alignment` (only if it was only used by Box alignment — keep if still needed for center button Box)
- `import androidx.compose.material3.FloatingActionButton` (if explicit)
- `import androidx.compose.material3.FloatingActionButtonDefaults` (if explicit)
