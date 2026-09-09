# Универсальный аккордеон AccordionItem — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Вынести аккордеон лидерборда категории в универсальный stateless компонент `AccordionItem` (заголовок + цена + шеврон + контент) и убрать из него иконку, а в строках операций внутри аккордеона скрыть иконку и боковые отступы.

**Architecture:** Новый generic-компонент `ui/components/AccordionItem.kt` (state hoisting — раскрытость передаётся параметром). Старый приватный `AccordionRow` в экране категории удаляется. `SwipeTransactionRow` получает опциональные `showIcon`/`horizontalPadding`. Экраны поиска/цели/истории не меняются (дефолты сохраняют текущий вид).

**Tech Stack:** Kotlin, Jetpack Compose, Material3, MatchParentSize. Юнит-тесты для чистых композаблов не пишутся (конвенция проекта) — проверка через `compileDebugKotlin`, `testDebugUnitTest` (136 зелёных) и визуал на устройстве.

## Global Constraints

- Пакет: `com.example.financetrackercompose`.
- Все пользовательские строки — из `res/values/strings.xml`, никакого хардкода.
- UI state поднят (UDF); раскрытость — снаружи компонента.
- `NoteBuckets.kt` / агрегация — НЕ трогать.
- Анимации — нет, раскрытие мгновенное.
- JDK: `C:\Program Files\Android\Android Studio1\jbr`; команды из PowerShell: `$env:JAVA_HOME=...; .\gradlew.bat :app:compileDebugKotlin --console=plain -q` и `.\gradlew.bat :app:testDebugUnitTest --console=plain -q`.
- Коммитить после каждой проверенной задачи; стиль `feat:`/`refactor:`/`docs:` + краткое описание; стейджить только свои файлы (не `.idea/*`, не `.superpowers/sdd/*`).

---

### Task 1: `SwipeTransactionRow` — параметры `showIcon` и `horizontalPadding`

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/SwipeTransactionRow.kt:20-80`
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/UniversalCell.kt:86`

**Interfaces:**
- Consumes: существующий `UniversalCell(icon, iconBackground, title, subtitle, value, valueColor, valueContent, modifier, startPadding, endPadding, verticalPadding)`.
- Produces: `SwipeTransactionRow` с новыми параметрами `showIcon: Boolean = true`, `horizontalPadding: Dp = 16.dp`. `SwipeTransactionRow` сохраняет все прежние параметры (совместимость с Search/Goal/History).

Причина правки `UniversalCell:86`: при `icon = null` колонка заголовка теряет `weight(1f)`, и значение прижимается к заголовку вместо правого края. Это мешает скрытию иконки.

- [ ] **Step 1: Изменить UniversalCell — колонка заголовка всегда занимает остаток ширины**

В `app/src/main/java/com/example/financetrackercompose/ui/components/UniversalCell.kt:86` заменить:

```kotlin
                modifier = if (icon != null) Modifier.weight(1f) else Modifier,
```

на:

```kotlin
                modifier = Modifier.weight(1f),
```

- [ ] **Step 2: Добавить параметры в SwipeTransactionRow**

В `SwipeTransactionRow.kt` расширить сигнатуру. Был:

```kotlin
    iconSize: Dp = 24.dp,
    subtitle: String? = null,
    valueColorOverride: Color? = null,
    contentDescription: String? = null,
    masked: Boolean = false
```

Стало:

```kotlin
    iconSize: Dp = 24.dp,
    subtitle: String? = null,
    valueColorOverride: Color? = null,
    contentDescription: String? = null,
    masked: Boolean = false,
    showIcon: Boolean = true,
    horizontalPadding: Dp = 16.dp
```

- [ ] **Step 3: Пробросить флаги в UniversalCell**

В `SwipeTransactionRow.kt` заменить блок вызова `UniversalCell`. Был:

```kotlin
        UniversalCell(
            icon = {
                Icon(
                    imageVector = categoryVisuals.iconMap[transaction.category]
                        ?: com.example.financetrackercompose.data.getCategoryIcon(transaction.category),
                    contentDescription = cellContentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(iconSize)
                )
            },
            iconBackground = categoryVisuals.colorMap[transaction.category]
                ?: FinanceTheme.colors.brandMuted,
```

Стало:

```kotlin
        UniversalCell(
            icon = if (showIcon) {
                {
                    Icon(
                        imageVector = categoryVisuals.iconMap[transaction.category]
                            ?: com.example.financetrackercompose.data.getCategoryIcon(transaction.category),
                        contentDescription = cellContentDescription,
                        tint = Color.White,
                        modifier = Modifier.size(iconSize)
                    )
                }
            } else null,
            iconBackground = categoryVisuals.colorMap[transaction.category]
                ?: FinanceTheme.colors.brandMuted,
```

и в конце вызова заменить:

```kotlin
            startPadding = 16.dp,
            endPadding = 16.dp
```

на:

```kotlin
            startPadding = horizontalPadding,
            endPadding = horizontalPadding
```

- [ ] **Step 4: Собрать и прогнать тесты**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin --console=plain -q`
Expected: BUILD SUCCESSFUL (без вывода при `-q`).

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --console=plain -q`
Expected: BUILD SUCCESSFUL; JUnit-сумма (app/build/test-results/testDebugUnitTest/*.xml) = tests=136 failures=0.

- [ ] **Step 5: Коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/SwipeTransactionRow.kt app/src/main/java/com/example/financetrackercompose/ui/components/UniversalCell.kt
git commit -m "feat: SwipeTransactionRow — опциональные иконка (showIcon) и боковые отступы (horizontalPadding)"
```

---

### Task 2: Компонент `AccordionItem`

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/AccordionItem.kt`

**Interfaces:**
- Consumes: `MaskedAmountText` (тот же пакет `ui.components`), строки `R.string.privacy_amount_placeholder`, токены `FinanceTheme.colors`, `FinanceTypography`, `Radius.lg`.
- Produces: `@Composable fun AccordionItem(title: String, value: String, masked: Boolean, expanded: Boolean, onToggle: () -> Unit, expandDesc: String, collapseDesc: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit)`.

- [ ] **Step 1: Написать компонент**

Создать `app/src/main/java/com/example/financetrackercompose/ui/components/AccordionItem.kt` с полным содержимым:

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius

@Composable
fun AccordionItem(
    title: String,
    value: String,
    masked: Boolean = false,
    expanded: Boolean,
    onToggle: () -> Unit,
    expandDesc: String,
    collapseDesc: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val maskedPlaceholder = stringResource(R.string.privacy_amount_placeholder)
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.lg))
                .toggleable(
                    value = expanded,
                    role = Role.Button,
                    onValueChange = { onToggle() }
                )
                .semantics {
                    contentDescription = buildString {
                        append(title).append(", ")
                        append(if (masked) maskedPlaceholder else value)
                    }
                    stateDescription = if (expanded) collapseDesc else expandDesc
                }
                .padding(vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = title,
                        style = FinanceTypography.h4,
                        color = FinanceTheme.colors.textDefault,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    MaskedAmountText(
                        text = value,
                        masked = masked,
                        style = FinanceTypography.h3,
                        color = FinanceTheme.colors.textDefault
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textSoft
                )
            }
        }
        if (expanded) {
            content()
        }
    }
}
```

Требования к коду: `Modifier.weight(1f)` требует записи внутри RowScope и импортируется через `Row`; `MaskedAmountText` в том же пакете — импорт не нужен. `stateDescription`/`contentDescription` `semantics`-блок дефолтно mergeDescendants=true — суммарное описание содержит и заголовок, и значение (маску).

- [ ] **Step 2: Собрать**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin --console=plain -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Прогнать тесты**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --console=plain -q`
Expected: tests=136 failures=0.

- [ ] **Step 4: Коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/AccordionItem.kt
git commit -m "feat: универсальный stateless аккордеон AccordionItem (заголовок + цена + шеврон)"
```

---

### Task 3: Интеграция — лидерборд на `AccordionItem`, удаление `AccordionRow`

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`

**Interfaces:**
- Consumes: `AccordionItem` (Task 2), `SwipeTransactionRow(..., showIcon, horizontalPadding)` (Task 1).
- Produces: обновлённый `LeaderboardCard(buckets, catVisuals, otherLabel, masked, onEdit, onDelete, modifier)` — без `catIcon`/`catColor`.

Примечание: `catIcon`/`catColor`/`catVisuals` локальные вычисления в `CategoryTransactionsScreen` (строки 96-112) НЕ удаляем — `catVisuals` всё ещё нужен как обязательный параметр `SwipeTransactionRow`. Из сигнатуры `LeaderboardCard` уходят только `catIcon` и `catColor`.

- [ ] **Step 1: Добавить импорт AccordionItem и убрать AccordionRow**

В `CategoryTransactionsScreen.kt` в блок импортов `com.example.financetrackercompose.ui.components.*` добавить:

```kotlin
import com.example.financetrackercompose.ui.components.AccordionItem
```

Затем удалить приватную функцию `AccordionRow` (весь блок от `@Composable\nprivate fun AccordionRow(` до конца файла — в текущем файле строки 310-410 до последней `}`).

- [ ] **Step 2: Обновить сигнатуру LeaderboardCard и тело**

Заменить сигнатуру `LeaderboardCard`:

```kotlin
private fun LeaderboardCard(
    buckets: List<NoteBucket>,
    catIcon: ImageVector,
    catColor: Color,
    catVisuals: CategoryVisuals,
    otherLabel: String,
    masked: Boolean,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
```

на:

```kotlin
private fun LeaderboardCard(
    buckets: List<NoteBucket>,
    catVisuals: CategoryVisuals,
    otherLabel: String,
    masked: Boolean,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
```

В теле `Column(Modifier.padding(16.dp))` (строки 285-306) заменить блок `AccordionRow` на `AccordionItem`. Был:

```kotlin
            buckets.forEach { bucket ->
                val key = if (bucket.isOther) "other:$otherLabel" else bucket.label
                val expanded = key in expandedKeys
                AccordionRow(
                    bucket = bucket,
                    catIcon = catIcon,
                    catColor = catColor,
                    catVisuals = catVisuals,
                    expanded = expanded,
                    masked = masked,
                    onToggle = {
                        if (expanded) expandedKeys.remove(key) else expandedKeys.add(key)
                    },
                    expandDesc = expandDesc,
                    collapseDesc = collapseDesc,
                    swipeState = swipeState,
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
```

Стало:

```kotlin
            buckets.forEach { bucket ->
                val key = if (bucket.isOther) "other:$otherLabel" else bucket.label
                val expanded = key in expandedKeys
                AccordionItem(
                    title = bucket.label,
                    value = formatMoney(bucket.amount),
                    masked = masked,
                    expanded = expanded,
                    onToggle = {
                        if (expanded) expandedKeys.remove(key) else expandedKeys.add(key)
                    },
                    expandDesc = expandDesc,
                    collapseDesc = collapseDesc
                ) {
                    bucket.transactions.forEach { transaction ->
                        SwipeTransactionRow(
                            transaction = transaction,
                            swipeState = swipeState,
                            categoryVisuals = catVisuals,
                            subtitle = formatDateTime(transaction.date),
                            valueColorOverride = FinanceTheme.colors.textDefault,
                            contentDescription = null,
                            masked = masked,
                            showIcon = false,
                            horizontalPadding = 0.dp,
                            onEdit = { onEdit(transaction.id) },
                            onDelete = { onDelete(transaction) }
                        )
                    }
                }
            }
```

- [ ] **Step 3: Убрать аргументы catIcon/catColor из вызова LeaderboardCard**

В вызове (строки 237-249) удалить строки:

```kotlin
                                catIcon = catIcon,
                                catColor = catColor,
```

оставив `catVisuals = catVisuals,`.

- [ ] **Step 4: Удалить ставшие мёртвыми импорты (если компилятор не возмущён)**

`import androidx.compose.material.icons.filled.*` ещё используется (иконки доступны через `Icons.Default.*`; `availableIconsByName`, `Color` — нужны для `catVisuals`). После удаления `AccordionRow` признаков мёртвого кода для `ImageVector`/`Color` ожидать не стоит (задействованы локально). Если `compileDebugKotlin` укажет неиспользуемый импорт — удалить только его.

- [ ] **Step 5: Собрать и прогнать тесты**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin --console=plain -q`
Expected: BUILD SUCCESSFUL.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --console=plain -q`
Expected: tests=136 failures=0.

- [ ] **Step 6: Коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt
git commit -m "refactor: лидерборд на AccordionItem, иконка заголовка и отступы строк убраны"
```

---

### Task 4: Документация

**Files:**
- Modify: `docs/history.md`

- [ ] **Step 1: Запись в history.md**

В конец `docs/history.md` добавить блок:

```markdown
## Лидерборд: универсальный аккордеон AccordionItem (2026-09-09)

- Приватный `AccordionRow` заменён на generic stateless `ui/components/AccordionItem.kt`: заголовок (title h4 + сумма h3 через MaskedAmountText, маска приватности) + шеврон, контент — через слот. Состояние раскрытости — по-прежнему `expandedKeys` + `listSaver` в `LeaderboardCard` (несколько раскрытых одновременно, переживают ротацию).
- Иконка категории убрана из заголовка (`catIcon`/`catColor` из `LeaderboardCard`), т.к. вся группа — одна категория. В строках операций внутри аккордеона иконка и боковые отступы скрыты (`SwipeTransactionRow` получил `showIcon`/`horizontalPadding`); поиск/цель/история — без изменений (дефолты). `UniversalCell`: колонка заголовка всегда `weight(1f)` — значение при скрытой иконке остаётся в правом крае.
- Дизайн: docs/superpowers/specs/2026-09-09-universal-accordion-item-design.md. Проверено: compileDebugKotlin OK, 136/136 unit-тестов. Визуальная проверка на устройстве — пользователем (backlog 9.19).
```

- [ ] **Step 2: Коммит**

```bash
git add docs/history.md
git commit -m "docs: универсальный аккордеон AccordionItem в history"
```

---

## Self-Review

**Spec coverage:**
- Component API (title/value/masked/expanded/onToggle/descs/content) → Task 2.
- Иконка убрана из заголовка, catIcon/catColor из LeaderboardCard → Task 3 (Steps 2-3).
- Строки без иконки и отступов → Task 1 + Task 3 (Step 2, `showIcon=false, horizontalPadding=0.dp`).
- Маска приватности (MaskedAmountText внутри) → Task 2.
- Мгновенное раскрытие, expandedKeys/listSaver, свайпы → Task 2 + Task 3 (сохранены).
- Остальные экраны не меняются → Task 1 (дефолты).
- docs → Task 4.

**Type consistency:** `AccordionItem` сигнатура в Task 2 = вызовы в Task 3. `SwipeTransactionRow` новые параметры в Task 1 = использование в Task 3. Имена `showIcon`, `horizontalPadding`, `expandedKeys`, `swipeState`, `catVisuals` совпадают во всех задачах.

**Порядок:** Task 1 и Task 2 независимы, Task 3 зависит от обеих, Task 4 закрывает.