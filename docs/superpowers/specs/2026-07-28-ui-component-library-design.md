# UI Component Library Design

## Overview
Custom design system for FinanceTrackerCompose. 17 components in 4 phases. Fully custom (not Material3-based), slot-based API, stateless composables.

## Structure
```
app/src/main/java/.../ui/
├── components/    ← 17 composables
├── theme/         ← existing (Primitives, Type, Theme, ThemeLogic)
└── tokens/        ← Spacing.kt (new)
```

## Principles
1. All components accept `modifier: Modifier = Modifier` as last param
2. All use `FinanceTheme.colors.*` and `FinanceTypography.*`
3. Slot-based API: `@Composable` lambdas for content
4. Stateless: state lifted to caller
5. `@Preview` on every component

## Tokens
```kotlin
object Spacing { xs=4.dp, sm=8.dp, md=16.dp, lg=24.dp, xl=32.dp }
object Radius { sm=8.dp, md=12.dp, lg=16.dp, xl=24.dp, full=999.dp }
```

## Phase 1: Basic Controls (5 components)
- Checkbox(selected, onToggle, label?, enabled)
- RadioButton(selected, onSelect, label?, enabled)
- Switch(checked, onToggle, label?, enabled)
- Icon(imageVector, size, tint, modifier)
- ProgressBar(progress, modifier, color)

## Phase 2: Layout (2 components)
- Bar(modifier, scrollBehavior, content) — horizontal scroll group
- BarCloud(modifier, content) — flow/wrap layout

## Phase 3: Feedback (6 components)
- ErrorBlock(title?, message?, onRetry?, modifier)
- Informer(title, message, type, modifier)
- LoadingBlock(modifier, message?)
- ModalCard(isVisible, onDismiss, title, content)
- Tag(text, selected, onClick, onReset?, modifier)
- PullToRefresh(isRefreshing, onRefresh, content)

## Phase 4: Refactor Existing
- Button — unify API
- EmptyState — add icon slot
- SegmentedControl — fix dead animation
- Snackbar — unify with new components
