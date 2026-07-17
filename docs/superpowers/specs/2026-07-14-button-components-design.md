# Button Components Design

## Overview

Two new Compose components: `Button` (action button) and `ButtonBar` (vertical container for 1-2 buttons).
Plus a `ShimmerEffect` utility for skeleton loading animation.

## `Button` (`components/button.kt`)

### Enums

```kotlin
enum class ButtonSize { S, M, L }
enum class ButtonVariant { PRIMARY, SECONDARY }
```

### Sizes

| Token | S | M | L |
|-------|---|---|---|
| Height | 40dp | 48dp | 56dp |
| Padding H | 16dp | 16dp | 16dp |
| Typography | `label2` (16sp) | `label1` (18sp) | `label1` (18sp) |
| Rounded shape | 16dp | 16dp | 16dp |

### Colors

| State | PRIMARY | SECONDARY |
|-------|---------|-----------|
| Default bg | `brandDefault` | `neutralMuted` |
| Default content | `brandOnDefault` | `neutralOnDefault` |
| Tap | alpha layer (via `MutableInteractionSource`) | same |
| Disabled bg | `statePropsDisableBg` | `statePropsDisableBg` |
| Disabled content | `statePropsDisableText` | `statePropsDisableText` |
| Pending | spinner replaces content | same |

### API

```kotlin
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.M,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    showSkeleton: Boolean = false,
    icon: @Composable (() -> Unit)? = null,
    content: @Composable (() -> Unit)
)
```

### States

| State | Trigger | Visual |
|-------|---------|--------|
| Default | — | Solid fill, text |
| Tap | User presses | Alpha overlay via `MutableInteractionSource.collectIsPressedAsState` |
| Disabled | `enabled = false` | `statePropsDisableBg`, `statePropsDisableText` |
| Pending | `isLoading = true` | `CircularProgressIndicator` (12% of height), content hidden |
| Skeleton | `showSkeleton = true` | Shimmer animation (pulsing gradient), content hidden |

### Layout

```
Box(shape = RoundedCornerShape(16.dp), background = variant color) {
    Row(horizontalArrangement = center, verticalAlignment = center) {
        if (icon != null) icon
        Spacer(4.dp) // only if icon present
        content
    }
}
```

## `ShimmerEffect` (`utils/ShimmerEffect.kt`)

A `Modifier.shimmer()` extension that applies a linear-gradient animation:

- `Brush.linearGradient` cycling through transparent → white(alpha=0.3) → transparent
- `InfiniteRepeatableSpec` animation
- Used by `Button.showSkeleton = true`

```kotlin
fun Modifier.shimmer(): Modifier
```

## `ButtonBar` (`components/ButtonBar.kt`)

### Enum

```kotlin
enum class BarBackground {
    TRANSPARENT,
    SEMI_TRANSPARENT,
    OPAQUE
}
```

### Mapped colors

| Value | Color |
|-------|-------|
| `TRANSPARENT` | `Color.Transparent` |
| `SEMI_TRANSPARENT` | `FinanceTheme.colors.alphaBlackSoft` |
| `OPAQUE` | `FinanceTheme.colors.backgroundSurface01` |

### API

```kotlin
@Composable
fun ButtonBar(
    modifier: Modifier = Modifier,
    background: BarBackground = BarBackground.TRANSPARENT,
    primaryButton: @Composable () -> Unit,
    secondaryButton: @Composable (() -> Unit)? = null
)
```

### Layout

```
Column(verticalArrangement = spacedBy(8.dp), padding = 16.dp h, 8.dp v) {
    primaryButton()          // always visible
    if (secondaryButton != null) secondaryButton()
}
```

## Migration

Replace all `Button()`, `OutlinedButton()`, and action `TextButton()` with new `Button` + `ButtonBar`:

| File | Replace | With |
|------|---------|------|
| `EditTransactionScreen.kt` | `Button` + `OutlinedButton` | `ButtonBar` + `Button`(P,L) + `Button`(S,L) |
| `EditCategoryScreen.kt` | `Button` + `TextButton` | `ButtonBar` + `Button`(P,M) + `Button`(S,M) |
| `CategoriesScreen.kt` | `Button` | `Button`(P,L, icon=Plus) |
| `AddTransaction.kt` | `Button` | `Button`(P,L) |
| `AddCategoryScreen.kt` | `Button` | `Button`(P,L) |
| `SettingsScreen.kt` | 3× `Button` | 3× `Button`(P,M) |
| `History.kt` | `Button` | `Button`(P,M) |
| `EmptyState.kt` | `Button` | `Button`(P,M) |

IconButton, FAB, FilterChip, DatePickerDialog TextButton — не заменяются.

## File Summary

| File | Content | New/Edit |
|------|---------|----------|
| `docs/superpowers/specs/2026-07-14-button-components-design.md` | This spec | New |
| `components/button.kt` | `Button`, `ButtonSize`, `ButtonVariant` | New |
| `components/ButtonBar.kt` | `ButtonBar`, `BarBackground` | New |
| `utils/ShimmerEffect.kt` | `Modifier.shimmer()` | New |
| `screens/EditTransactionScreen.kt` | Migrate buttons | Edit |
| `screens/EditCategoryScreen.kt` | Migrate buttons | Edit |
| `screens/CategoriesScreen.kt` | Migrate+icon import | Edit |
| `screens/AddTransaction.kt` | Migrate | Edit |
| `screens/AddCategoryScreen.kt` | Migrate | Edit |
| `screens/SettingsScreen.kt` | Migrate | Edit |
| `screens/History.kt` | Migrate | Edit |
| `components/EmptyState.kt` | Migrate | Edit |
