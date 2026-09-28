# Плавающая капсульная нижняя навигация — Implementation Plan

> **Устарело в части состава табов (2026-09-28).** План описывает 4 навигационных
> таба. Каркас (`FloatingTabBar`, `TabItem`, `tabIndexForRoute`, круглое «+»)
> реализован и действует, но таббар сейчас на 2 пункта — «Финансы» (Обзор) и
> «Настройки»; «История» и «Цели» открываются иконками в шапке Обзора.
> Пункты этого плана про четыре таба выполнять не нужно. См. `docs/history.md`.

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Заменить Material `NavigationBar` на плавающую капсулу 60дп по спеке `bs.tabBar.svg`: 4 навигационных таба + круглый «+» с брендовой заливкой по центру.

**Architecture:** Новый stateless композит `FloatingTabBar` в `ui/components/FloatingTabBar.kt` (плюс `TabItem` и чистая функция `tabIndexForRoute`). Обёртка `MainNavigationBar(navController, onAddClick)` сохраняет прежнюю сигнатуру — `FinanceTrackerApp.kt` и гейтинг `isMainScreen` не меняются. `NavigationBarWithFab.kt` удаляется.

**Tech Stack:** Kotlin, Jetpack Compose (Foundation/Material3), Navigation; тесты: JUnit4 + Kotest assertions.

## Global Constraints

- Токены темы: `FinanceTheme.colors.{backgroundSurface01, backgroundSurface03, outlineSoft, neutralDefault, textDefault, textMuted, brandDefault, brandOnDefault}`; тень — `elevationShadow(ElevationLevel.LARGE, shape)`; скругления — `RoundedCornerShape(percent = 50)`; отступы — `Spacing.md = 16.dp`.
- Тень в тёмной теме штатно отключена в `Theme.kt` (`largeShadow` → no-op) — ничего не менять.
- Капсула: фон `backgroundSurface03` в тёмной теме, `backgroundSurface01` в светлой (детект тёмной темы — `MaterialTheme.colorScheme.surface.luminance() < 0.5f`, как в `Theme.kt`).
- Слоты — 5 равных (`weight(1f)`, `fillMaxHeight`); порядок: Обзор, История, [+], Цели, Настройки.
- Таб: иконка 20дп; пилюля `neutralDefault.copy(alpha = 0.08f)`, вертикальная врезка 6дп; подпись — `FinanceTypography.caption`.
- «+»: круг 48дп `brandDefault`, иконка `Icons.Default.Add` 24дп `brandOnDefault`, `contentDescription = stringResource(R.string.add)`.
- Иконки табов — из `Screen`: Overview=`Home`, History=`List` (Automirrored), Goals=`AccountBalance`, Settings=`Settings`.
- Подписи табов — существующие строки: `tab_overview`, `tab_history`, `goals_title`, `nav_settings`. НОВЫХ строк не добавлять (parity RU/EN 165=165 сохраняется).
- Подписи БЕЗ hardcoding в Main-коде: резолв через `stringResource` (как в текущем `navigationTitle`).
- Компонент stateless; все `@Preview` на статичных данных, без ViewModel/NavController.
- Навигация при выборе таба: `navController.navigate(route) { popUpTo(start, saveState=true); launchSingleTop=true; restoreState=true }`.
- Java/JVM: JAVA_HOME=`C:\Program Files\Android\Android Studio1\jbr`; сборка и тесты из корня репо: `.\gradlew.bat :app:compileDebugKotlin --console=plain`, `.\gradlew.bat :app:testDebugUnitTest --console=plain`.
- Git: коммит после каждой проверенной части; стейджить только свои файлы (не `.idea/*`, не `.superpowers/sdd/*`). Стиль: `test:`, `feat:`, `refactor:`.

---

### Task 1: Чистая функция `tabIndexForRoute` (TDD)

**Files:**
- Create: `app/src/test/java/com/example/financetrackercompose/ui/components/TabIndexForRouteTest.kt`
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/FloatingTabBar.kt` (только функция на этом шаге; компонент добавится в Task 2)

**Interfaces:**
- Consumes: `Screen` (sealed class с `route: String`) из `navigation.Screen`.
- Produces: `fun tabIndexForRoute(currentRoute: String?, screens: List<Screen>): Int` — индекс экрана с `route == currentRoute`, иначе `-1`.

- [ ] **Step 1: Write the failing test**

`app/src/test/java/com/example/financetrackercompose/ui/components/TabIndexForRouteTest.kt`:

```kotlin
package com.example.financetrackercompose.ui.components

import com.example.financetrackercompose.navigation.Screen
import io.kotest.matchers.shouldBe
import org.junit.Test

class TabIndexForRouteTest {

    private val tabs = listOf(Screen.Overview, Screen.History, Screen.Goals, Screen.Settings)

    @Test
    fun `exact route match returns its index`() {
        tabIndexForRoute("overview", tabs) shouldBe 0
        tabIndexForRoute("history", tabs) shouldBe 1
        tabIndexForRoute("goals", tabs) shouldBe 2
        tabIndexForRoute("settings", tabs) shouldBe 3
    }

    @Test
    fun `null route returns minus one`() {
        tabIndexForRoute(null, tabs) shouldBe -1
    }

    @Test
    fun `unmatched route returns minus one`() {
        tabIndexForRoute("add_transaction", tabs) shouldBe -1
        tabIndexForRoute("edit_goal/{id}", tabs) shouldBe -1
    }

    @Test
    fun `empty tab list returns minus one`() {
        tabIndexForRoute("overview", emptyList()) shouldBe -1
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat :app:testDebugUnitTest --console=plain`
Expected: FAIL — `e: unresolved reference: tabIndexForRoute` (компиляция теста).

- [ ] **Step 3: Write minimal implementation**

В `app/src/main/java/com/example/financetrackercompose/ui/components/FloatingTabBar.kt`:

```kotlin
package com.example.financetrackercompose.ui.components

import com.example.financetrackercompose.navigation.Screen

fun tabIndexForRoute(currentRoute: String?, screens: List<Screen>): Int {
    if (currentRoute == null) return -1
    return screens.indexOfFirst { it.route == currentRoute }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat :app:testDebugUnitTest --console=plain`
Expected: PASS — `TabIndexForRouteTest` зелёный (4/4).

- [ ] **Step 5: Commit**

```bash
git add app/src/test/java/com/example/financetrackercompose/ui/components/TabIndexForRouteTest.kt app/src/main/java/com/example/financetrackercompose/ui/components/FloatingTabBar.kt
git commit -m "test: tabIndexForRoute — чистая функция выбора таба по роуту (TDD)"
```

---

### Task 2: Stateless-компонент `FloatingTabBar` + previews

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/FloatingTabBar.kt`

**Interfaces:**
- Consumes: `TabItem` (определён ниже), `tabIndexForRoute` (Task 1), токены `FinanceTheme.colors`, `FinanceTypography.caption`, `ElevationLevel`, `Spacing`, `AppIcon24`, `Icons.Default.Add`, `R.string.add`.
- Produces:
  - `data class TabItem(val label: String, val icon: ImageVector)`
  - `@Composable fun FloatingTabBar(items: List<TabItem>, selectedIndex: Int, onSelect: (Int) -> Unit, onAddClick: () -> Unit, modifier: Modifier = Modifier)`
  - (используется в Task 3)

- [ ] **Step 1: Add `TabItem` + `FloatingTabBar` + internal `TabSlot`/`AddSlot`**

Полное содержимое `FloatingTabBar.kt` (функция `tabIndexForRoute` из Task 1 остаётся в этом же файле):

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.navigation.Screen
import com.example.financetrackercompose.ui.theme.ElevationLevel
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Spacing

data class TabItem(
    val label: String,
    val icon: ImageVector
)

fun tabIndexForRoute(currentRoute: String?, screens: List<Screen>): Int {
    if (currentRoute == null) return -1
    return screens.indexOfFirst { it.route == currentRoute }
}

@Composable
fun FloatingTabBar(
    items: List<TabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceTheme.colors
    val capsuleShape = RoundedCornerShape(percent = 50)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val capsuleBackground =
        if (isDark) colors.backgroundSurface03 else colors.backgroundSurface01

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md)
            .height(60.dp)
            .clip(capsuleShape)
            .background(capsuleBackground)
            .border(1.dp, colors.outlineSoft, capsuleShape)
            .elevationShadow(ElevationLevel.LARGE, capsuleShape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            TabSlot(
                item = item,
                selected = index == selectedIndex,
                onClick = { onSelect(index) }
            )
            if (index == 1) {
                AddSlot(onAddClick = onAddClick)
            }
        }
    }
}

@Composable
private fun RowScope.TabSlot(
    item: TabItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = FinanceTheme.colors
    val contentColor = if (selected) colors.textDefault else colors.textMuted
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (selected) colors.neutralDefault.copy(alpha = 0.08f) else Color.Transparent
            )
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            modifier = Modifier.size(20.dp),
            tint = contentColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.label,
            style = FinanceTypography.caption,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun RowScope.AddSlot(onAddClick: () -> Unit) {
    val colors = FinanceTheme.colors
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.brandDefault)
                .clickable(onClick = onAddClick),
            contentAlignment = Alignment.Center
        ) {
            AppIcon24(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.add),
                tint = colors.brandOnDefault
            )
        }
    }
}
```

- [ ] **Step 2: Add `@Preview` light + dark (в том же файле)**

```kotlin
private val previewItems = listOf(
    TabItem("Обзор", Icons.Default.Home),
    TabItem("История", Icons.AutoMirrored.Filled.List),
    TabItem("Финансы", Icons.Default.AccountBalance),
    TabItem("Настройки", Icons.Default.Settings)
)

@Preview
@Composable
private fun FloatingTabBarPreviewLight() {
    FinanceTrackerTheme {
        FloatingTabBar(
            items = previewItems,
            selectedIndex = 0,
            onSelect = {},
            onAddClick = {}
        )
    }
}

@Preview
@Composable
private fun FloatingTabBarPreviewDark() {
    FinanceTrackerTheme(darkTheme = true) {
        FloatingTabBar(
            items = previewItems,
            selectedIndex = 1,
            onSelect = {},
            onAddClick = {}
        )
    }
}
```

Добавить импорты: `androidx.compose.material.icons.Icons`, `androidx.compose.material.icons.automirrored.filled.List`, `androidx.compose.material.icons.filled.AccountBalance`, `androidx.compose.material.icons.filled.Home`, `androidx.compose.material.icons.filled.Settings` (учти, что `Icons` и `Icons.Default.Add` уже импортированы выше — не дублировать).

- [ ] **Step 3: Run compile + tests**

Run: `.\gradlew.bat :app:compileDebugKotlin --console=plain`
Expected: BUILD SUCCESSFUL.

Run: `.\gradlew.bat :app:testDebugUnitTest --console=plain`
Expected: PASS — все unit-тесты (большинство + новый `TabIndexForRouteTest`).

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/FloatingTabBar.kt
git commit -m "feat: FloatingTabBar — плавающая капсула с 4 табами и круглым плюсом"
```

---

### Task 3: Интеграция `MainNavigationBar` + удаление `NavigationBarWithFab.kt`

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/FloatingTabBar.kt` (добавить wrapper + `navigationTitle`)
- Delete: `app/src/main/java/com/example/financetrackercompose/ui/components/NavigationBarWithFab.kt`
- (не трогаем `FinanceTrackerApp.kt` — вызов `MainNavigationBar(navController, onAddClick)` и гейтинг `isMainScreen` остаются)

**Interfaces:**
- Consumes: `FloatingTabBar`, `TabItem` (Task 2), иконки/роуты `Screen` (Overview/History/Goals/Settings), строки `tab_overview`, `tab_history`, `goals_title`, `nav_settings`, `NavController`.
- Produces: `@Composable fun MainNavigationBar(navController: NavController, onAddClick: () -> Unit)` — та же сигнатура, что у старого (единственный вызов — `FinanceTrackerApp.kt:61`).

- [ ] **Step 1: Grep — убедиться, что Material `NavigationBar` больше нигде не нужен**

Проверить: `NavigationBar`/`NavigationBarItem` встречаются только в `NavigationBarWithFab.kt` (компонент `CustomNavigationBar` в `CustomNavigationBar.kt` — это верхний бар экранов, НЕ трогаем; `Theme.kt:386` — только комментарий).

- [ ] **Step 2: Добавить `MainNavigationBar` + `navigationTitle` в конец `FloatingTabBar.kt`**

```kotlin
private val bottomNavItems = listOf(
    Screen.Overview,
    Screen.History,
    Screen.Goals,
    Screen.Settings
)

@Composable
fun MainNavigationBar(
    navController: NavController,
    onAddClick: () -> Unit
) {
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val selectedIndex = tabIndexForRoute(currentRoute, bottomNavItems)
    val items = bottomNavItems.map { screen ->
        TabItem(label = navigationTitle(screen), icon = screen.icon ?: Icons.Default.Add)
    }
    FloatingTabBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = { index ->
            val screen = bottomNavItems[index]
            navController.navigate(screen.route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        onAddClick = onAddClick
    )
}

@Composable
private fun navigationTitle(screen: Screen): String = when (screen) {
    Screen.Overview -> stringResource(R.string.tab_overview)
    Screen.History -> stringResource(R.string.tab_history)
    Screen.Goals -> stringResource(R.string.goals_title)
    Screen.Settings -> stringResource(R.string.nav_settings)
    else -> ""
}
```

Добавить импорты: `androidx.navigation.NavController`, `androidx.navigation.compose.currentBackStackEntryAsState`.

- [ ] **Step 3: Удалить `NavigationBarWithFab.kt`**

Удалить файл `app/src/main/java/com/example/financetrackercompose/ui/components/NavigationBarWithFab.kt` (в нём оставались неиспользуемые импорты Material `NavigationBar`).

- [ ] **Step 4: Full verification**

Run: `.\gradlew.bat :app:compileDebugKotlin --console=plain`
Expected: BUILD SUCCESSFUL.

Run: `.\gradlew.bat :app:testDebugUnitTest --console=plain`
Expected: PASS — все unit-тесты.

Проверить parity строк: ни одна из strings.xml (`values/` и `values-en/`) не менялась → RU/EN 165=165.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/FloatingTabBar.kt
git rm app/src/main/java/com/example/financetrackercompose/ui/components/NavigationBarWithFab.kt
git commit -m "refactor: MainNavigationBar на FloatingTabBar; удалён NavigationBarWithFab.kt"
```

---

## Финал — документация (после Task 3)

После Task 3 (обязательно по AGENTS.md):

- [ ] Обновить `docs/history.md` (запись о фиче: spec/plan reference, что изменилось, проверки, коммиты).
- [ ] Update `.superpowers/sdd/progress.md` (ledger).

Commit:

```bash
git add docs/history.md
git commit -m "docs: история плавающей нижней навигации"
```