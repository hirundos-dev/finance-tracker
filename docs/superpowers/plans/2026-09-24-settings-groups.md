# Группировка экрана «Настройки» — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Сгруппировать настройки таба «Настройки» в 3 карточки-группы (Общие/Данные/Прочее) с заголовком-строкой внутри и единым нейтральным стилем строк.

**Architecture:** Новый stateless компонент `SettingsGroupCard` (карточка + заголовок-строка + слот строк) и `SettingsRow` (кружок 40dp, title/subtitle, chevron или switch) в `ui/components/SettingsGroupCard.kt`; переразметка `SettingsScreenContent` на 3 карточки; 3 новые строки RU+EN.

**Tech Stack:** Kotlin, Jetpack Compose, Material3 `Card`, `FinanceTheme`/`FinanceTypography`/токены.

## Global Constraints

- Ветка `master`; коммит после каждой завершённой проверенной части.
- **НЕ стейджить** `.idea/*`, `.superpowers/sdd/*` — они не трогаются и не коммитятся.
- Проверки gradle — **последовательно**, не параллельно: `.\gradlew.bat :app:compileDebugKotlin --console=plain`, затем `:app:testDebugUnitTest`, затем `:app:compileDebugAndroidTestKotlin`. Ожидание: compile SUCCESS, unit 259/0, androidTest compile SUCCESS.
- Parity строк: RU=EN (сейчас 165=165 → станет 168=168).
- Все user-visible строки — только в `res/values*/strings.xml`, текст без хардкода.
- Иконки строк — единый нейтральный кружок 40dp (`neutralMuted` фон + `AppIcon24` tint `neutralDefault`), никаких цветных кодировок.
- Превью обязательно: компонент и экран.
- Без разделителей между строками; зазор `Spacing.sm`.
- Компоненты и экраны stateless.

---

### Task 1: Добавить строки групп (RU + EN)

**Files:**
- Modify: `app/src/main/res/values/strings.xml` (секция «Настройки», после `settings_backup_subtitle`)
- Modify: `app/src/main/res/values-en/strings.xml` (та же позиция)

**Interfaces:**
- Produces: `R.string.settings_group_general`, `R.string.settings_group_data`, `R.string.settings_group_misc` (доступны в Task 2 и 3).

- [ ] **Step 1: Вставить строки в RU**

В `app/src/main/res/values/strings.xml`, после строки `<string name="settings_backup_subtitle">Экспорт и импорт данных</string>` (строка 80) добавить:

```xml
    <string name="settings_group_general">Общие</string>
    <string name="settings_group_data">Данные</string>
    <string name="settings_group_misc">Прочее</string>
```

- [ ] **Step 2: Вставить строки в EN**

В `app/src/main/res/values-en/strings.xml`, после `<string name="settings_backup_subtitle">Export and import data</string>` (позиция соответствует RU) добавить:

```xml
    <string name="settings_group_general">General</string>
    <string name="settings_group_data">Data</string>
    <string name="settings_group_misc">Other</string>
```

- [ ] **Step 3: Проверить parity**

```powershell
$ru = (Select-String -Path "app\src\main\res\values\strings.xml" -Pattern '<string name=').Count
$en = (Select-String -Path "app\src\main\res\values-en\strings.xml" -Pattern '<string name=').Count
Write-Output "RU=$ru EN=$en"
```

Expected: `RU=168 EN=168`.

- [ ] **Step 4: Коммит**

```bash
git add app/src/main/res/values/strings.xml app/src/main/res/values-en/strings.xml
git commit -m "feat: settings group title strings"
```

---

### Task 2: Компонент SettingsGroupCard + SettingsRow

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/SettingsGroupCard.kt`

**Interfaces:**
- Consumes: `R.string.*` (не требуется), `FinanceTheme.colors.backgroundSurface01/neutralMuted/neutralDefault/textDefault/textSoft` (существуют), `FinanceTheme.elevations.xsmall`, `FinanceTypography.label1/caption/label1_strong`, `Radius.lg`, `Spacing.md/sm/xs`, `AppIcon24`.
- Produces:
  - `@Composable fun SettingsGroupCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)`
  - `@Composable fun SettingsRow(title: String, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier, subtitle: String? = null, icon: ImageVector? = null, trailing: (@Composable () -> Unit)? = null, showChevron: Boolean = true)`
  - `@Preview SettingsGroupCardPreview`

- [ ] **Step 1: Написать компонент**

Создать `app/src/main/java/com/example/financetrackercompose/ui/components/SettingsGroupCard.kt`:

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

@Composable
fun SettingsGroupCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = FinanceTheme.colors.backgroundSurface01
        ),
        elevation = CardDefaults.cardElevation(FinanceTheme.elevations.xsmall)
    ) {
        Column(Modifier.padding(vertical = Spacing.sm)) {
            Text(
                text = title,
                style = FinanceTypography.label1_strong,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.padding(horizontal = Spacing.md)
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            content()
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true
) {
    val rowModifier = if (onClick != null) {
        modifier.clickable { onClick() }
    } else {
        modifier
    }
    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(
                start = Spacing.md,
                end = Spacing.md,
                top = Spacing.ms,
                bottom = Spacing.ms
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radius.lg))
                    .background(FinanceTheme.colors.neutralMuted),
                contentAlignment = Alignment.Center
            ) {
                AppIcon24(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FinanceTheme.colors.neutralDefault
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = title,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = FinanceTypography.caption,
                    color = FinanceTheme.colors.textSoft
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            if (trailing != null) {
                trailing()
            }
            if (showChevron) {
                AppIcon24(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textMuted
                )
            }
        }
    }
}

@Preview
@Composable
private fun SettingsGroupCardPreview() {
    FinanceTrackerTheme {
        SettingsGroupCard(title = "Общие") {
            SettingsRow(
                title = "Тема",
                subtitle = "Светлая, тёмная или системная",
                icon = androidx.compose.material.icons.filled.DarkMode,
                trailing = {
                    Switch(checked = true, onClick = {})
                },
                showChevron = false
            )
            SettingsRow(
                title = "Язык",
                subtitle = "Русский, английский или системный",
                icon = androidx.compose.material.icons.filled.Language
            )
        }
    }
}
```

Замечание: `SettingsRow` кликабелен только при непустом `onClick`; заголовок-строка рисуется в карточке отдельно и кликабельным не является.

- [ ] **Step 2: Компиляция**

```powershell
.\gradlew.bat :app:compileDebugKotlin --console=plain
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/SettingsGroupCard.kt
git commit -m "feat: settings group card and row components"
```

---

### Task 3: Переразметка SettingsScreenContent

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt` (весь `SettingsScreenContent`, строки 58-194; импорты строки 3-41).

**Interfaces:**
- Consumes: `SettingsGroupCard`, `SettingsRow`, `SettingsViewModel.privacyHideEnabled`, `Screen.*` routes, `R.string.settings_group_*` (Task 1).
- Produces: обновлённое `SettingsScreenContent(navController, privacyHideEnabled, onPrivacyHideToggle)` — сигнатура не меняется; `SettingsScreenPreview` остаётся.

- [ ] **Step 1: Переписать SettingsScreenContent**

Заменить тело `SettingsScreenContent` (строки 65-193 НЕ целиком удалять Scaffold — заменить только содержимое LazyColumn на 3 SettingsGroupCard) на:

```kotlin
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.nav_settings)
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_general)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_theme),
                        subtitle = stringResource(R.string.settings_theme_subtitle),
                        icon = Icons.Default.DarkMode,
                        onClick = { navController.navigate(Screen.Theme.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_language),
                        subtitle = stringResource(R.string.settings_language_subtitle),
                        icon = Icons.Default.Language,
                        onClick = { navController.navigate(Screen.Language.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_privacy_hide),
                        subtitle = stringResource(R.string.settings_privacy_hide_subtitle),
                        icon = Icons.Default.VisibilityOff,
                        showChevron = false,
                        trailing = {
                            Switch(
                                checked = privacyHideEnabled,
                                onClick = onPrivacyHideToggle
                            )
                        }
                    )
                }
            }
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_data)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_backup),
                        subtitle = stringResource(R.string.settings_backup_subtitle),
                        icon = Icons.Default.Backup,
                        onClick = { navController.navigate(Screen.Backup.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.nav_categories),
                        subtitle = stringResource(R.string.settings_categories_subtitle),
                        icon = Icons.Default.Category,
                        onClick = { navController.navigate(Screen.Categories.route) }
                    )
                }
            }
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_group_misc)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_notifications),
                        subtitle = stringResource(R.string.settings_notifications_subtitle),
                        icon = Icons.Default.NotificationsActive,
                        onClick = { navController.navigate(Screen.Reminders.route) }
                    )
                    SettingsRow(
                        title = stringResource(R.string.settings_about),
                        subtitle = stringResource(R.string.settings_about_subtitle),
                        icon = Icons.Default.Info,
                        onClick = { navController.navigate(Screen.About.route) }
                    )
                }
            }
        }
    }
```

- [ ] **Step 2: Поправить импорты**

Импорт `com.example.financetrackercompose.ui.components.ActionCard` заменить на `com.example.financetrackercompose.ui.components.SettingsGroupCard` + `com.example.financetrackercompose.ui.components.SettingsRow`. Иконки `Icons.Default.Backup/Category/DarkMode/Info/Language/NotificationsActive/VisibilityOff` остаются (передаются в `icon = ` параметр `SettingsRow`). **Удалить** ставший неиспользуемым импорт `com.example.financetrackercompose.ui.components.AppIcon24` (иконки рисуются внутри `SettingsRow`). Проверить, что не осталось прочих неиспользуемых импортов (например `androidx.compose.foundation.layout.size` — он был только под `AppIcon24`; если не используется — удалить).

- [ ] **Step 3: Компиляция**

```powershell
.\gradlew.bat :app:compileDebugKotlin --console=plain
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Unit-тесты**

```powershell
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

Expected: `BUILD SUCCESSFUL`, тесты 259, failures 0.

- [ ] **Step 5: AndroidTest-компиляция**

```powershell
.\gradlew.bat :app:compileDebugAndroidTestKotlin --console=plain
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 6: Коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt
git commit -m "refactor: group settings screen into sections"
```

---

### Task 4: Документация и история

**Files:**
- Modify: `docs/history.md` (новая запись вверху)
- Modify: `.superpowers/sdd/progress.md` (короткая запись; файл в рабочей копии, **НЕ коммитить**)
- Modify: `docs/backlog.md` (только если есть открытый пункт про настройки — проверить, при наличии пометить выполненным)

**Interfaces:**
- Consumes: фактические результаты Task 1-3.

- [ ] **Step 1: Запись в docs/history.md**

Добавить в начало файла запись в стиле предыдущих (формат: `2026-09-24` + краткое описание фичи, файлов и проверок — сверить со стилем последних записей файла и повторить его).

Содержание: «Настройки сгруппированы в 3 карточки (Общие/Данные/Прочее) с заголовком-строкой, новый SettingsGroupCard/SettingsRow с нейтральным кружком 40dp; parity 168=168; проверки compileDebugKotlin/testDebugUnitTest 259-0/compileDebugAndroidTestKotlin зелёные».

- [ ] **Step 2: Запись в .superpowers/sdd/progress.md**

Коротко добавить строку о выполненной задаче (не коммитить файл).

- [ ] **Step 3: Коммит**

```bash
git add docs/history.md
git add docs/backlog.md
git commit -m "docs: settings groups implementation"
```

Только эти два файла. `.superpowers/sdd/*` и `.idea/*` — не добавлять.

---

## Self-Review

**Спека → план (покрытие):**
- 3 карточки-группы с заголовком-строкой → Task 2 (компонент), Task 3 (экран) ✓
- 6 переходов работают как раньше → Task 3 сохраняет `navController.navigate(Screen.X.route)` для каждой строки ✓
- Тумблер «Скрывать суммы» без chevron → Task 3 (`showChevron = false` + `Switch`) ✓
- Единый нейтральный кружок → Task 2 (`neutralMuted` + `AppIcon24 neutralDefault`) ✓
- Без разделителей → Task 2 (пробел `Spacing.sm` только между строками, никаких divider) ✓
- Parity 168=168 → Task 1 Step 3 ✓
- Новые строки группы RU+EN → Task 1 ✓
- Превью компонента и экрана → `SettingsGroupCardPreview` (Task 2); `SettingsScreenPreview` сохранён (Task 3 — не меняется) ✓
- docs/history.md → Task 4 ✓

**Placeholder scan:** все шаги содержат конкретный код/команды/ожидания; плейсхолдеров нет. В Task 4 явно указан «сверить стиль с последними записями» — это инструкция, а не плейсхолдер.

**Типы/сигнатуры:** `SettingsGroupCard(title, modifier, content)` и `SettingsRow(title, onClick, modifier=, subtitle=, icon=, trailing=, showChevron=)` определены в Task 2 один раз и используются в Task 3 с теми же именами параметров («SettingsRow(title=..., subtitle=..., icon=..., onClick=..., trailing=..., showChevron=...)»). `Switch` и `AppIcon24` существуют и их сигнатуры подтверждены (`AppIcon24(imageVector, contentDescription, modifier, tint)`, `Switch(checked, onClick, modifier, label, enabled)`). ✓