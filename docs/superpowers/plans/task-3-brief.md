# Task 3: GoalsScreen.kt — Scaffold + CustomNavigationBar

## Requirements

Replace the current `Box(Modifier.fillMaxSize().padding(16.dp))` with a `Scaffold` that has a `CustomNavigationBar` top bar.

## Current code

```kotlin
@Composable
fun GoalsScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.goals_title),
                style = FinanceTypography.h2,
                color = FinanceTheme.colors.textDefault
            )
            Text(
                text = stringResource(R.string.goals_placeholder),
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textSoft,
                textAlign = TextAlign.Center
            )
        }
    }
}
```

## New code

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen() {
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.goals_title)
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.goals_title),
                    style = FinanceTypography.h2,
                    color = FinanceTheme.colors.textDefault
                )
                Text(
                    text = stringResource(R.string.goals_placeholder),
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textSoft,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
```

## Imports to add/verify
- `import com.example.financetrackercompose.components.CustomNavigationBar`
- `import androidx.compose.foundation.layout.WindowInsets`
- `import androidx.compose.foundation.layout.WindowInsetsSides`
- `import androidx.compose.foundation.layout.only`
- `import androidx.compose.foundation.layout.systemBars`
- `import androidx.compose.material3.ExperimentalMaterial3Api`
- `import androidx.compose.material3.Scaffold` (already covered by `material3.*`)

## File: `screens/GoalsScreen.kt`

Exact path: `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\screens\GoalsScreen.kt`
