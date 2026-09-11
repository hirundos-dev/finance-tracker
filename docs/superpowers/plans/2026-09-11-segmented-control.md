# SegmentedControl — Speс-Alignment Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Привести `SegmentedControl` в соответствие со спекой `bs.segmentedControl` (геометрия/поведение, не цвета): фикс. высота сегмента 40dp, padding L/R 8dp, 1 строка + ellipsis, ограничение 2–3 сегмента, поддержка иконки и disabled, сохранение скользящего индикатора, API `List<Segment>`.

**Architecture:** Один файл компонента `ui/components/SegmentedControl.kt` (data class `Segment` + composable) + wiring в `screens/Dashboard.kt:233`. Цвета/типографика — текущие токены `FinanceTheme.colors`/`FinanceTypography`. Индикатор — существующая spring-анимация `animateDpAsState`.

**Tech Stack:** Kotlin, Jetpack Compose, Material3 `Role.Tab`/`clickable`/`semantics`, `Icon.kt`-обёртка.

## Global Constraints

- Цвета и типографика НЕ меняются: `backgroundSurface03`, `neutralDefault`, `neutralOnDefault`, `textSoft`, `statePropsDisableText`, `label2`/`label2_strong`, `Radius.full`, `Spacing.xs`/`sm`.
- Сегменты: фикс. высота 40dp, padding L/R 8dp (`Spacing.sm`), 1 строка текста + `TextOverflow.Ellipsis`.
- `SegmentedControl` принимает 2–3 сегмента (`require(size in 2..3)`); контракт `selectedIndex` на enabled-сегмент.
- Badge, skeleton, цвета/шрифты из Figma — вне объёма.
- Внутренний `MutableInteractionSource` + `indication = null` сохраняется.
- Перед каждым коммитом: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --console=plain -q` (build должен быть SUCCESSFUL).

---

### Task 1: API и компонент `SegmentedControl` по спеке

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/SegmentedControl.kt` (весь файл)

**Interfaces:**
- Produces: `data class Segment(label: String? = null, icon: ImageVector? = null, enabled: Boolean = true)` (init: `require(label != null || icon != null)`); `fun SegmentedControl(segments: List<Segment>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, iconSize: Dp = 18.dp)`.

- [ ] **Step 1: Переписать `SegmentedControl.kt` на новый API**

Полное содержимое файла:

```kotlin
@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.financetrackercompose.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

data class Segment(
    val label: String? = null,
    val icon: ImageVector? = null,
    val enabled: Boolean = true
) {
    init {
        require(label != null || icon != null) { "Segment must have a label or an icon" }
    }
}

@Composable
fun SegmentedControl(
    segments: List<Segment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp
) {
    require(segments.size in 2..3) { "SegmentedControl supports 2..3 segments" }
    require(selectedIndex in segments.indices) { "selectedIndex out of bounds" }

    val selectedEnabled = segments[selectedIndex].enabled
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    val segmentWidthPx = if (size.width > 0 && selectedEnabled) size.width / segments.size else 0
    val segmentHeightPx = size.height

    val indicatorOffset by animateDpAsState(
        targetValue = with(density) { (segmentWidthPx * selectedIndex).toDp() },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "indicatorOffset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.full))
            .background(FinanceTheme.colors.backgroundSurface03)
            .padding(Spacing.xs)
            .onSizeChanged { size = it }
    ) {
        if (segmentWidthPx > 0) {
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .size(
                        width = with(density) { segmentWidthPx.toDp() },
                        height = with(density) { segmentHeightPx.toDp() }
                    )
                    .clip(RoundedCornerShape(Radius.full))
                    .background(FinanceTheme.colors.neutralDefault)
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            segments.forEachIndexed { index, segment ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .semantics {
                            role = Role.Tab
                            if (isSelected) selected()
                            if (!segment.enabled) disabled()
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = segment.enabled
                        ) { onSelect(index) }
                        .padding(horizontal = Spacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        segment.icon?.let { icon ->
                            Icon(
                                imageVector = icon,
                                size = iconSize,
                                tint = if (segment.enabled) FinanceTheme.colors.textDefault
                                       else FinanceTheme.colors.statePropsDisableText
                            )
                        }
                        if (segment.label != null) {
                            Text(
                                text = segment.label,
                                style = if (isSelected) FinanceTypography.label2_strong
                                        else FinanceTypography.label2,
                                color = if (!segment.enabled) FinanceTheme.colors.statePropsDisableText
                                        else if (isSelected) FinanceTheme.colors.neutralOnDefault
                                        else FinanceTheme.colors.textSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun SegmentedControlPreview() {
    FinanceTrackerTheme {
        SegmentedControl(
            segments = listOf(
                Segment(label = "День"),
                Segment(label = "Неделя", icon = Icons.Default.Star),
                Segment(label = "Месяц", enabled = false)
            ),
            selectedIndex = 0,
            onSelect = {}
        )
    }
}
```

- [ ] **Step 2: Собрать и прогнать unit-тесты**

Run:
```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --console=plain -q
```
Expected: `BUILD SUCCESSFUL` (151 unit-тестов, 0 failures). Compose-UI-тестов в проекте нет — валидация сборкой.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/SegmentedControl.kt
git commit -m "feat: SegmentedControl spec-aligned API (Segment, icons, disabled)"
```

---

### Task 2: Wiring Dashboard под новый API

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/Dashboard.kt:31` (импорт) и `:233-237` (вызов)

**Interfaces:**
- Consumes: `Segment(label: String? = null, ...)`; `SegmentedControl(segments, selectedIndex, onSelect, ...)` из Task 1.

- [ ] **Step 1: Добавить импорт `Segment`**

After import of `SegmentedControl` (line 31), add:
```kotlin
import com.example.financetrackercompose.ui.components.Segment
```

- [ ] **Step 2: Заменить вызов `SegmentedControl` в Dashboard**

Replace:
```kotlin
SegmentedControl(
    options = listOf(stringResource(R.string.tab_months), stringResource(R.string.tab_years)),
    selectedIndex = selectedTab,
    onSelect = { selectedTab = it }
)
```
with:
```kotlin
SegmentedControl(
    segments = listOf(
        Segment(label = stringResource(R.string.tab_months)),
        Segment(label = stringResource(R.string.tab_years))
    ),
    selectedIndex = selectedTab,
    onSelect = { selectedTab = it }
)
```

- [ ] **Step 3: Собрать и прогнать unit-тесты**

Run:
```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --console=plain -q
```
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/Dashboard.kt
git commit -m "feat: wire SegmentedControl new API in Dashboard"
```

---

### Task 3: Документация — history.md и закрытие backlog 11.11

**Files:**
- Modify: `docs/history.md` (новая запись)
- Modify: `docs/backlog.md` (11.11 → done)

- [ ] **Step 1: Обновить `docs/history.md`**

Добавить запись в формате проекта, например:

```markdown
## 2026-09-11 — SegmentedControl: приведение к спеке bs.segmentedControl
- API: `data class Segment(label, icon, enabled)`; `SegmentedControl(segments, selectedIndex, onSelect, modifier, iconSize)`.
- Геометрия по спеке: сегмент 40dp, padding L/R 8dp, 1 строка + ellipsis, 2–3 сегмента (`require`).
- Иконка (iconOnly и label+icon), disabled-состояние (клик игнорируется, индикатор скрывается на disabled).
- Цвета/типографика без изменений; скользящий индикатор сохранён.
- Закрыт backlog 11.11 (selected-semantics: `semantics { role = Tab; if (selected) selected(); }`).
- Dashboard: `options=List<String>` → `segments=List<Segment>` (2 сегмента, без изменений поведения).
- Проверка: compileDebugKotlin + testDebugUnitTest — BUILD SUCCESSFUL (151 тест).
```

- [ ] **Step 2: Обновить `docs/backlog.md`** — 11.11: `**Status:** open` → `**Status:** done`

- [ ] **Step 3: Commit**

```bash
git add docs/history.md docs/backlog.md
git commit -m "docs: SegmentedControl spec-alignment, close backlog 11.11"
```