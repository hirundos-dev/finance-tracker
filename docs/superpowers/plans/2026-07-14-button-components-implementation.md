# Button Components Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build `Button`, `ButtonBar`, and `ShimmerEffect` components and migrate 8 existing screens.

**Architecture:** 3 new files (button.kt, ButtonBar.kt, ShimmerEffect.kt) + edits to 8 screen/component files. `Button` is a stateless composable wrapping Material3 `Surface` with press/animation/loading states. `ButtonBar` is a simple Column container. Migration replaces all raw `Button()`/`OutlinedButton()`/`TextButton()` calls.

**Tech Stack:** Kotlin, Jetpack Compose, Material3

## Global Constraints

- All colors via `FinanceTheme.colors.*`
- No hardcoded strings — use `stringResource(R.string.*)`
- `Modifier` as last parameter, default `Modifier = Modifier`
- No new libraries

---

### Task 1: ShimmerEffect modifier

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/utils/ShimmerEffect.kt`

- [ ] **Write `ShimmerEffect.kt`**

```kotlin
package com.example.financetrackercompose.utils

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

fun Modifier.shimmer(): Modifier {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = 0.3f),
            Color.Transparent
        ),
        start = Offset(translateAnim - 200f, 0f),
        end = Offset(translateAnim + 200f, 0f)
    )
    return this.then(Modifier.background(brush))
}
```

Note: `rememberInfiniteTransition` is a composable function — this modifier must be called from a composable context. The `Modifier.shimmer()` extension is composable (used in a composition chain).

- [ ] **Verify compilation**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; cd C:\Users\User\Desktop\FinanceTrackerCompose; ./gradlew assembleDebug 2>&1`
Expected: BUILD SUCCESSFUL

---

### Task 2: Button component

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/components/button.kt`

- [ ] **Write `button.kt`**

File contents:

```kotlin
package com.example.financetrackercompose.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.utils.shimmer

enum class ButtonSize(val height: Dp, val typography: androidx.compose.ui.text.TextStyle) {
    S(40.dp, FinanceTypography.label2),
    M(48.dp, FinanceTypography.label1),
    L(56.dp, FinanceTypography.label1)
}

enum class ButtonVariant { PRIMARY, SECONDARY }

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
) {
    val shape: Shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val containerColor = when {
        showSkeleton || !enabled -> FinanceTheme.colors.statePropsDisableBg
        variant == ButtonVariant.PRIMARY -> FinanceTheme.colors.brandDefault
        else -> FinanceTheme.colors.neutralMuted
    }
    val contentColor = when {
        showSkeleton || !enabled -> FinanceTheme.colors.statePropsDisableText
        variant == ButtonVariant.PRIMARY -> FinanceTheme.colors.brandOnDefault
        else -> FinanceTheme.colors.neutralOnDefault
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(size.height)
            .then(
                if (showSkeleton) Modifier.shimmer() else Modifier
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        enabled = enabled && !showSkeleton,
        interactionSource = interactionSource
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(size.height * 0.12f),
                    color = contentColor,
                    strokeWidth = 2.dp
                )
            } else if (!showSkeleton) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (icon != null) {
                        icon()
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    content()
                }
            }
        }
    }
}
```

- [ ] **Verify compilation**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; cd C:\Users\User\Desktop\FinanceTrackerCompose; ./gradlew assembleDebug 2>&1`
Expected: BUILD SUCCESSFUL

---

### Task 3: ButtonBar component

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/components/ButtonBar.kt`

- [ ] **Write `ButtonBar.kt`**

```kotlin
package com.example.financetrackercompose.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme

enum class BarBackground {
    TRANSPARENT,
    SEMI_TRANSPARENT,
    OPAQUE
}

@Composable
fun ButtonBar(
    modifier: Modifier = Modifier,
    background: BarBackground = BarBackground.TRANSPARENT,
    primaryButton: @Composable () -> Unit,
    secondaryButton: @Composable (() -> Unit)? = null
) {
    val bgColor: Color = when (background) {
        BarBackground.TRANSPARENT -> Color.Transparent
        BarBackground.SEMI_TRANSPARENT -> FinanceTheme.colors.alphaBlackSoft
        BarBackground.OPAQUE -> FinanceTheme.colors.backgroundSurface01
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (bgColor != Color.Transparent) Modifier.background(bgColor) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        primaryButton()
        if (secondaryButton != null) {
            secondaryButton()
        }
    }
}
```

Note: need to add `import androidx.compose.foundation.background` at top.

- [ ] **Verify compilation**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; cd C:\Users\User\Desktop\FinanceTrackerCompose; ./gradlew assembleDebug 2>&1`
Expected: BUILD SUCCESSFUL

---

### Task 4: Migrate EditTransactionScreen — ButtonBar + Button

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/EditTransactionScreen.kt`

**Changes:**
1. Replace bottom buttons: remove `OutlinedButton`(Cancel) + `Button`(Save) inside `Row`
2. Add `Scaffold.bottomBar` with `ButtonBar(SEMI_TRANSPARENT)`
3. Primary: `Button(PRIMARY, L)` Save
4. Secondary: `Button(SECONDARY, L)` Cancel
5. Remove unused imports

Search the current file for the bottom Row (lines ~90-100) and replace:

```
// Remove:
Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.End
) {
    TextButton(onClick = { navController.popBackStack() }) {
        Text(stringResource(R.string.cancel))
    }
    Spacer(modifier = Modifier.width(8.dp))
    Button(onClick = { ... }) {
        Text(stringResource(R.string.save))
    }
}

// Add to Scaffold.bottomBar:
bottomBar = {
    ButtonBar(background = BarBackground.SEMI_TRANSPARENT) {
        primaryButton = {
            Button(
                onClick = { /* save logic */ },
                size = ButtonSize.L,
                variant = ButtonVariant.PRIMARY
            ) { Text(stringResource(R.string.save)) }
        }
        secondaryButton = {
            Button(
                onClick = { navController.popBackStack() },
                size = ButtonSize.L,
                variant = ButtonVariant.SECONDARY
            ) { Text(stringResource(R.string.cancel)) }
        }
    }
}
```

Also add imports:
- `import com.example.financetrackercompose.components.Button`
- `import com.example.financetrackercompose.components.ButtonBar`
- `import com.example.financetrackercompose.components.BarBackground`
- `import com.example.financetrackercompose.components.ButtonSize`
- `import com.example.financetrackercompose.components.ButtonVariant`

- [ ] **Apply changes to EditTransactionScreen.kt**

- [ ] **Verify compilation**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 5: Migrate EditCategoryScreen — ButtonBar + Button

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/EditCategoryScreen.kt`

Similar to Task 4: replace `TextButton`(Cancel) + `Button`(Save) with `ButtonBar(SEMI_TRANSPARENT)` + `Button(variant=PRIMARY, size=M)` + `Button(variant=SECONDARY, size=M)`.

- [ ] **Apply changes to EditCategoryScreen.kt**

- [ ] **Verify compilation**

---

### Task 6: Migrate CategoriesScreen — Add Category button

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoriesScreen.kt`

Replace standalone `Button(onClick = { navController.navigate(Screen.AddCategory.route) })` with `Button(variant=PRIMARY, size=L, icon = { Icon(Icons.Default.Add, contentDescription = null) })`.

Remove the explicit `Modifier.fillMaxWidth().padding(16.dp).height(56.dp)` — component handles sizing.

Add import: `import androidx.compose.material.icons.filled.Add`

- [ ] **Apply changes to CategoriesScreen.kt**

- [ ] **Verify compilation**

---

### Task 7: Migrate AddTransaction — Save button

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/AddTransaction.kt`

Replace `Button(onClick = { ... }, modifier = Modifier.fillMaxWidth().height(56.dp))` with `Button(variant=PRIMARY, size=L, onClick = { ... })`.

- [ ] **Apply changes to AddTransaction.kt**

- [ ] **Verify compilation**

---

### Task 8: Migrate AddCategoryScreen — Save button

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/AddCategoryScreen.kt`

Replace `Button(onClick = { ... }, modifier = Modifier.fillMaxWidth().height(56.dp))` with `Button(variant=PRIMARY, size=L, onClick = { ... })`.

- [ ] **Apply changes to AddCategoryScreen.kt**

- [ ] **Verify compilation**

---

### Task 9: Migrate SettingsScreen — 3 buttons

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt`

Replace 3 `Button(onClick = { ... })` with `Button(variant=PRIMARY, size=M, onClick = { ... })`.

- [ ] **Apply changes to SettingsScreen.kt**

- [ ] **Verify compilation**

---

### Task 10: Migrate History — Confirm period button

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/History.kt`

Replace `Button(onClick = { ... })` inside the period picker BottomSheet with `Button(variant=PRIMARY, size=M)`.

- [ ] **Apply changes to History.kt**

- [ ] **Verify compilation**

---

### Task 11: Migrate EmptyState — CTA button

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/components/EmptyState.kt`

Replace `Button(onClick = onButtonClick)` with `Button(variant=PRIMARY, size=M, onClick = onButtonClick)`.

- [ ] **Apply changes to EmptyState.kt**

- [ ] **Verify compilation**

---

### Task 12: Final full build

- [ ] **Full build check**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; cd C:\Users\User\Desktop\FinanceTrackerCompose; ./gradlew assembleDebug 2>&1`
Expected: BUILD SUCCESSFUL — no warnings about import ambiguity between our `Button` and Material3's `Button` (explicit imports resolve)
