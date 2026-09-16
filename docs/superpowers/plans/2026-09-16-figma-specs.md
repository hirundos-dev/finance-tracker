# 6 Figma-спек → Код (design-system sync) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Привести 6 существующих/новых UI-компонентов (`checkbox`, `radiobutton`, `switch`, `tag`, `modalCard`, `panelHeader`+`bottomSheet`) в соответствие с дизайн-спецификациями из Figma (передача: «Все спеки сразу», по одному компоненту за раз).

**Architecture:** Геометрия/поведение берутся из Figma-спек строго по значениям; цвета НЕ переносятся хексами — мапятся на существующие семантические токены приложения (`FinanceTheme.colors.*`), т.к. спека помечает цвета как product-configurable. Каждый компонент — отдельный независимый коммит с проверкой `compileDebugKotlin` + `testDebugUnitTest`.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Room-не затрагивается, чистые функции для цветов Tag покрываются JUnit4 + Kotest.

## Global Constraints

- Геометрия и поведение переносятся из спек дословно (таблица дельт ниже). Поведение, не объявленное в спеке, не менять.
- Цвета спек → семантические токены: `brandDefault`, `neutralDefault/Soft/Muted/OnDefault`, `successDefault/Soft/OnDefault`, `error*`, `warning*`, `info*` (обе темы). Бренд приложения (Carbon #8A3FFC) остаётся — хексы #0361EA/#7747FF из Figma не импортировать (спека: цвета product-configurable).
- Все тексты для UI — в `res/values/strings.xml`; в новых компонентах пользовательских строк нет (только содержимое/контент от вызывающего кода).
- Компоненты сохраняют прежние сигнатуры где это возможно (см. интерфейсы задач); ломающие изменения API допустимы только для компонентов без зовущего кода (`Checkbox` вызовов не имеет).
- Gate перед коммитом: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat compileDebugKotlin --console=plain` и `.\gradlew.bat testDebugUnitTest --console=plain` (baseline 180/0 зелёных). После каждого таска — запись в `docs/history.md`, при необходимости `docs/backlog.md`, коммит одной целью.
- Типографика: label 14 Regular = `FinanceTypography.caption` (14sp/18, Normal). Названия состояний/скейлов не переименовывать вне задачи.
- Новые значения шкалы (Radius 4dp) добавляются ТОЛЬКО в `ui/tokens/Spacing.kt` (объект `Radius`) — не хардкодить в компонентах.

## Spec → компонент (карта и дельты)

| Спек | Нода | Куда | Дельты |
|---|---|---|---|
| checkbox | 20:2050 | `Checkbox.kt` | cornerRadius 6→**4**, border 1.5→**2dp**, unselected фон **прозрачный** (было surface01), слот 16×16 ✓ |
| radiobutton | 20:2328 | `RadioButton.kt` | dot 8→**12dp**, border 1.5→**2dp**, unselected фон **прозрачный**, alignment центр ✓ |
| switch | 20:2576 | `Switch.kt` | track 44→**40**, thumb 18→**20**, offset 4/22→**2/18**, unselected `neutralMuted` ✓ |
| tag | 20:2821 | **новый `Tag.kt`** + делегирование `CellTag` | pill 24dp, radius капсульный, label 14 Regular, icon 16×16, Style noAccent/accent/custom, ColorScheme success/error/warning/info/base (light+dark), skeleton (shimmer), не кликабелен, эллипсис |
| modalCard | 20:3304 | `ModalCard.kt` | ширина до 390dp, radius xl=24 ✓, padding 16/24, overlay чёрный 0.2/0.5, close 48×48 radius full, behavior homeIndicator (underlay) |
| panelHeader+bottomSheet | 13:11825 | **новый `PanelHeader.kt`** + `BottomSheet.kt` | header 56dp + полоса handle 16dp, close 48×48; bottomSheet states collapsed/expanded уже есть (Material3 partial expand) |

Проверенные числовые факты из temp-файлов спек (см. резюме сессии, пути в `docs/…`):
- switch: трек `Rectangle 40×24` (x=509/463) — подтверждено из файла; thumb 20, offsets 2/18 — из предыдущей выгрузки.
- checkbox: боевая плашка 24×24.
- panelHeader: `fig.panelHeader` 390×56, поверх `fig.handle` 390×16 (полоса драг-хэндла), close `Rectangle 40377` 48×48.
- tag: `bs.tag` высота 24, варианты Style (`noAccent`/`accent`/`custom`) и ColorScheme (`success`/`error`/`warning`/`info`/`base`), секции Skeleton (`Frame 1321315208`), фикс высоты 24.
- bottomSheet: `bs.bottomSheet` 390×356+ (коллапс/экспандер), `bs.divider` 1dp, секции состояний и информации.

---

## Task 1: Checkbox — геометрия по спеку

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/tokens/Spacing.kt:14-21` (добавить `Radius.xs = 4.dp`)
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/Checkbox.kt` (полная замена ниже)

**Interfaces:**
- Consumes: `FinanceTheme.colors.brandDefault/neutralMuted/outlineDefault/brandOnDefault/backgroundSurface01`, `FinanceTypography.body2`, токен `Radius.xs`.
- Produces: неизменный публичный API `fun Checkbox(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, label: String? = null, enabled: Boolean = true)`. Зовущего кода нет (только превью) — сигнатура сохранена на будущее.

- [ ] **Step 1: Добавить токен радиуса 4dp**

В `Spacing.kt` внутри `object Radius` первой строкой добавить:

```kotlin
    val xs = 4.dp
```

- [ ] **Step 2: Заменить `Checkbox.kt` (полный файл)**

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius

private val CheckboxBoxSize = 24.dp
private val CheckboxBorderWidth = 2.dp
private val CheckboxIconSize = 16.dp

@Composable
fun Checkbox(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true
) {
    val backgroundColor by animateColorAsState(
        targetValue = when {
            !enabled -> FinanceTheme.colors.neutralMuted
            selected -> FinanceTheme.colors.brandDefault
            else -> Color.Transparent
        },
        label = "checkboxBg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> FinanceTheme.colors.neutralMuted
            selected -> FinanceTheme.colors.brandDefault
            else -> FinanceTheme.colors.outlineDefault
        },
        label = "checkboxBorder"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.xs))
            .toggleable(
                value = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onClick() }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(CheckboxBoxSize)
                .clip(RoundedCornerShape(Radius.xs))
                .background(backgroundColor)
                .border(CheckboxBorderWidth, borderColor, RoundedCornerShape(Radius.xs)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(CheckboxIconSize),
                    tint = FinanceTheme.colors.brandOnDefault
                )
            }
        }

        if (label != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = FinanceTypography.body2,
                color = if (enabled) FinanceTheme.colors.textDefault else FinanceTheme.colors.textMuted
            )
        }
    }
}

@Preview
@Composable
private fun CheckboxPreview_Checked() {
    FinanceTrackerTheme {
        Checkbox(selected = true, onClick = {}, label = "Выбрано")
    }
}

@Preview
@Composable
private fun CheckboxPreview_Unchecked() {
    FinanceTrackerTheme {
        Checkbox(selected = false, onClick = {}, label = "Не выбрано")
    }
}
```

- [ ] **Step 3: Сборка + тесты**

```bash
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'
.\gradlew.bat compileDebugKotlin --console=plain
.\gradlew.bat testDebugUnitTest --console=plain
```
Expected: BUILD SUCCESSFUL; unit-тесты 180/0 зелёных (провалов нет).

- [ ] **Step 4: Запись в docs/history.md + коммит**

В `docs/history.md` — новая запись: checkbox размер/радиус/бордер/фон по Figma-спеку 20:2050 (геометрия: 24×24, radius 4, border 2, слот 16, unselected transparent), добавлен токен `Radius.xs`. Коммит:

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/tokens/Spacing.kt app/src/main/java/com/example/financetrackercompose/ui/components/Checkbox.kt docs/history.md
git commit -m "refactor: checkbox по Figma-, радиус 4, бордер 2, прозрачный unselected (11.x)"
```

---

## Task 2: RadioButton — геометрия по спеку

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/RadioButton.kt` (полная замена ниже)

**Interfaces:**
- Consumes: `FinanceTheme.colors.*`, `FinanceTypography.body2`, `Radius.full`.
- Produces: неизменный API `fun RadioButton(selected, onClick, modifier = Modifier, label = null, enabled = true)`. Вызывается в `History.kt:480,504`, `ThemeScreen.kt:119` — сигнатура сохраняется, вызовов менять не нужно.

- [ ] **Step 1: Заменить `RadioButton.kt` (полный файл)**

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

private val RadioBoxSize = 24.dp
private val RadioDotSize = 12.dp
private val RadioBorderWidth = 2.dp

@Composable
fun RadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> FinanceTheme.colors.neutralMuted
            selected -> FinanceTheme.colors.brandDefault
            else -> FinanceTheme.colors.outlineDefault
        },
        label = "radioBorder"
    )

    val dotSize by animateDpAsState(
        targetValue = if (selected) RadioDotSize else 0.dp,
        label = "dotSize"
    )

    Row(
        modifier = modifier
            .clip(CircleShape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = { onClick() }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(RadioBoxSize)
                .clip(CircleShape)
                .background(if (selected && enabled) FinanceTheme.colors.brandDefault else Color.Transparent)
                .border(RadioBorderWidth, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(FinanceTheme.colors.brandOnDefault)
            )
        }

        if (label != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = FinanceTypography.body2,
                color = if (enabled) FinanceTheme.colors.textDefault else FinanceTheme.colors.textMuted
            )
        }
    }
}

@Preview
@Composable
private fun RadioButtonPreview_Selected() {
    FinanceTrackerTheme {
        RadioButton(selected = true, onClick = {}, label = "Выбрано")
    }
}

@Preview
@Composable
private fun RadioButtonPreview_Unselected() {
    FinanceTrackerTheme {
        RadioButton(selected = false, onClick = {}, label = "Не выбрано")
    }
}
```

Изменения по спеку 20:2328: контейнер 24×24 (без изменений), бордер 1.5→2dp, точка 8→12dp, unselected фон прозрачный (`Color.Transparent`), alignment центр (уже был). Анимация появления точки — тот же `animateDpAsState`, что и в текущей версии.

- [ ] **Step 2: Сборка + тесты**

```bash
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'
.\gradlew.bat compileDebugKotlin --console=plain
.\gradlew.bat testDebugUnitTest --console=plain
```
Expected: BUILD SUCCESSFUL; тесты зелёные.

- [ ] **Step 3: Запись в docs/history.md + коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/RadioButton.kt docs/history.md
git commit -m "refactor: radiobutton по Figma-, точка 12, бордер 2, прозрачный unselected (11.x)"
```

---

## Task 3: Switch — геометрия по спеку

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/Switch.kt` (только константы, строки 29-33)

**Interfaces:**
- Consumes: `FinanceTheme.colors.brandDefault/neutralMuted/backgroundSurface01`, `FinanceTypography.body2`.
- Produces: неизменный API `fun Switch(checked, onClick, modifier = Modifier, label = null, enabled = true)`. Вызывается в `SettingsScreen.kt:140` — изменений нет.

- [ ] **Step 1: Правка констант**

```kotlin
private val SwitchThumbSize = 20.dp
private val SwitchTrackWidth = 40.dp
private val SwitchTrackHeight = 24.dp
private val SwitchThumbCheckedOffset = 18.dp
private val SwitchThumbUncheckedOffset = 2.dp
```

Остальной код `Switch.kt` не меняется: радиус трека 12.dp (pill для высоты 24) корректен, цвета checked=brandDefault / unchecked/disabled=neutralMuted уже соответствуют спеку.

- [ ] **Step 2: Сборка + тесты**

```bash
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'
.\gradlew.bat compileDebugKotlin --console=plain
.\gradlew.bat testDebugUnitTest --console=plain
```
Expected: BUILD SUCCESSFUL; тесты зелёные.

- [ ] **Step 3: Запись в docs/history.md + коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/Switch.kt docs/history.md
git commit -m "refactor: switch по Figma-, трек 40, thumb 20, offset 2/18 (11.x)"
```

---

## Task 4: Tag — новый компонент по спеку (Style/ColorScheme/Skeleton)

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/Tag.kt`
- Create: `app/src/test/java/com/example/financetrackercompose/ui/components/TagColorsTest.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/UniversalCell.kt:146-168` (тело `CellTag` — делегирование в `Tag`)

**Interfaces:**
- Consumes: `Modifier.shimmer()` (`ui/components/shimmer` — уже используется в `Button.kt`), `FinanceTheme.colors.*`, `FinanceTypography.caption`, `Radius.full`, `Spacing`.
- Produces:
  - `enum class TagStyle { NO_ACCENT, ACCENT, CUSTOM }`
  - `enum class TagColorScheme { SUCCESS, ERROR, WARNING, INFO, BASE }`
  - `fun Tag(text: String, modifier: Modifier = Modifier, style: TagStyle = TagStyle.NO_ACCENT, scheme: TagColorScheme = TagColorScheme.BASE, customColor: Color = FinanceTheme.colors.brandDefault, icon: (@Composable () -> Unit)? = null, showSkeleton: Boolean = false, maxWidth: Dp = Dp.Unspecified)`
  - `fun resolveTagColors(style: TagStyle, customColor: Color, colors: TagThemeColors): TagColors` — чистая функция (scheme-агностик), покрывается тестами.
  - `@Composable fun schemePalette(scheme: TagColorScheme): TagThemeColors` — маппинг scheme → семантических токенов `FinanceTheme.colors.*` (success*/error*/warning*/info*/neutral*).
  - `data class TagColors(val containerColor: Color, val labelColor: Color)`
  - `data class TagThemeColors(val default: Color, val soft: Color, val onDefault: Color)` — сборка из `FinanceTheme.colors` в композабле.
  - `CellTag(text, color, modifier)` — сигнатура сохраняется (зовут `CategoryTransactionsScreen.kt:194`, `UniversalCell.kt:125`), тело делегирует в `Tag(style = CUSTOM, customColor = color)`.

- [ ] **Step 1: Написать падающий тест** — `TagColorsTest.kt`

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.ui.graphics.Color
import io.kotest.matchers.shouldBe
import org.junit.Test

class TagColorsTest {

    private val theme = TagThemeColors(
        default = Color(0xFF3A3A3A),
        soft = Color(0xFFE9E9E9),
        onDefault = Color(0xFFFFFFFF)
    )

    @Test
    fun `no accent uses soft container and default label`() {
        val r = resolveTagColors(TagStyle.NO_ACCENT, Color.Magenta, theme)
        r.containerColor shouldBe theme.soft
        r.labelColor shouldBe theme.default
    }

    @Test
    fun `accent uses default container and on-default label`() {
        val r = resolveTagColors(TagStyle.ACCENT, Color.Magenta, theme)
        r.containerColor shouldBe theme.default
        r.labelColor shouldBe theme.onDefault
    }

    @Test
    fun `custom uses provided color for label and translucent container`() {
        val custom = Color(0xFF00642E)
        val r = resolveTagColors(TagStyle.CUSTOM, custom, theme)
        r.labelColor shouldBe custom
        r.containerColor.alpha shouldBe 0.15f
        r.containerColor.red shouldBe custom.red
        r.containerColor.green shouldBe custom.green
        r.containerColor.blue shouldBe custom.blue
    }

    @Test
    fun `resolver respects the palette it is given`() {
        val neutral = TagThemeColors(
            default = Color(0xFF4A4A4A),
            soft = Color(0xFFE9E9E9),
            onDefault = Color(0xFFFFFFFF)
        )
        val r = resolveTagColors(TagStyle.NO_ACCENT, Color.Magenta, neutral)
        r.containerColor shouldBe neutral.soft
        r.labelColor shouldBe neutral.default
    }
}
```

- [ ] **Step 2: Убедиться, что тест падает** (файла `Tag.kt` ещё нет)

```bash
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'
.\gradlew.bat testDebugUnitTest --console=plain --tests "com.example.financetrackercompose.ui.components.TagColorsTest"
```
Expected: FAIL — `unresolved reference: TagThemeColors`.

- [ ] **Step 3: Создать `Tag.kt` (полный файл)**

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.compositeOver
import com.example.financetrackercompose.ui.theme.ensureTextContrast
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

enum class TagStyle { NO_ACCENT, ACCENT, CUSTOM }

enum class TagColorScheme { SUCCESS, ERROR, WARNING, INFO, BASE }

data class TagThemeColors(val default: Color, val soft: Color, val onDefault: Color)

data class TagColors(val containerColor: Color, val labelColor: Color)

fun resolveTagColors(
    style: TagStyle,
    customColor: Color,
    colors: TagThemeColors
): TagColors = when (style) {
    TagStyle.NO_ACCENT -> TagColors(colors.soft, colors.default)
    TagStyle.ACCENT -> TagColors(colors.default, colors.onDefault)
    TagStyle.CUSTOM -> TagColors(customColor.copy(alpha = 0.15f), customColor)
}

@Composable
fun schemePalette(scheme: TagColorScheme): TagThemeColors {
    val c = FinanceTheme.colors
    return when (scheme) {
        TagColorScheme.SUCCESS -> TagThemeColors(c.successDefault, c.successSoft, c.successOnDefault)
        TagColorScheme.ERROR -> TagThemeColors(c.errorDefault, c.errorSoft, c.errorOnDefault)
        TagColorScheme.WARNING -> TagThemeColors(c.warningDefault, c.warningSoft, c.warningOnDefault)
        TagColorScheme.INFO -> TagThemeColors(c.infoDefault, c.infoSoft, c.infoOnDefault)
        TagColorScheme.BASE -> TagThemeColors(c.neutralDefault, c.neutralSoft, c.neutralOnDefault)
    }
}

@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    style: TagStyle = TagStyle.NO_ACCENT,
    scheme: TagColorScheme = TagColorScheme.BASE,
    customColor: Color = FinanceTheme.colors.brandDefault,
    icon: (@Composable () -> Unit)? = null,
    showSkeleton: Boolean = false,
    maxWidth: Dp = Dp.Unspecified
) {
    val palette = schemePalette(scheme)
    val resolved = resolveTagColors(style, customColor, palette)
    val container = compositeOver(resolved.containerColor, MaterialTheme.colorScheme.surface)
    val labelColor = ensureTextContrast(resolved.labelColor, container)

    val modifierWithWidth =
        if (maxWidth != Dp.Unspecified) modifier.widthIn(max = maxWidth) else modifier

    Box(
        modifier = modifierWithWidth
            .height(24.dp)
            .clip(RoundedCornerShape(Radius.full))
            .then(
                if (showSkeleton) Modifier.shimmer()
                else Modifier.background(container)
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Spacing.sm)
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(Spacing.xs))
            }
            if (!showSkeleton) {
                Text(
                    text = text,
                    style = FinanceTypography.caption,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CellTag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Tag(
        text = text,
        style = TagStyle.CUSTOM,
        customColor = color,
        modifier = modifier
    )
}

@Preview
@Composable
private fun TagPreview_AccentSuccess() {
    FinanceTrackerTheme {
        Tag(text = "Доход", style = TagStyle.ACCENT, scheme = TagColorScheme.SUCCESS)
    }
}

@Preview
@Composable
private fun TagPreview_NoAccentInfo() {
    FinanceTrackerTheme {
        Tag(text = "Инфо", style = TagStyle.NO_ACCENT, scheme = TagColorScheme.INFO)
    }
}

@Preview
@Composable
private fun TagPreview_Skeleton() {
    FinanceTrackerTheme {
        Tag(text = "Ожидание", showSkeleton = true)
    }
}
```

- [ ] **Step 4: Собрать + прогнать тесты**

```bash
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'
.\gradlew.bat compileDebugKotlin --console=plain
.\gradlew.bat testDebugUnitTest --console=plain --tests "com.example.financetrackercompose.ui.components.TagColorsTest"
.\gradlew.bat testDebugUnitTest --console=plain
```
Expected: TagColorsTest 4/4 PASS; полный прогон 184+ зелёных.

- [ ] **Step 5: Запись в docs/history.md + коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/Tag.kt app/src/main/java/com/example/financetrackercompose/ui/components/UniversalCell.kt app/src/test/java/com/example/financetrackercompose/ui/components/TagColorsTest.kt docs/history.md
git commit -m "feat: tag по Figma-, style/colorscheme/skeleton, CellTag делегирует (11.x)"
```

---

## Task 5: ModalCard — геометрия по спеку

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/ModalCard.kt` (полная замена ниже)

**Interfaces:**
- Consumes: `FinanceTheme.colors.backgroundElevated01/backgroundSurface01/textDefault`, `FinanceTypography.h5`, `Radius.xl/full`, `Spacing`; `Icons.Default.Close`, `BackIcon`-паттерн не требуется.
- Produces: расширенный API с дефолтами, совместимый с прошлым вызовом:
  `fun ModalCard(isVisible: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, title: String? = null, scrimAlpha: Float = 0.5f, showCloseButton: Boolean = true, content: @Composable () -> Unit)`. Зовущего кода нет (проверено — только превью), поэтому добавление под-параметров с дефолтами безопасно.

- [ ] **Step 1: Заменить `ModalCard.kt` (полный файл)**

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

@Composable
fun ModalCard(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    scrimAlpha: Float = 0.5f,
    showCloseButton: Boolean = true,
    content: @Composable () -> Unit
) {
    if (isVisible) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .widthIn(max = 390.dp)
                        .clip(RoundedCornerShape(Radius.xl))
                        .background(FinanceTheme.colors.backgroundElevated01)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* absorb clicks */ }
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (title != null || showCloseButton) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (title != null) {
                                Text(
                                    text = title,
                                    style = FinanceTypography.h5,
                                    color = FinanceTheme.colors.textDefault,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                            }
                            if (showCloseButton) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = null,
                                        tint = FinanceTheme.colors.textMuted
                                    )
                                }
                            }
                        }
                    }
                    content()
                }
            }
        }
    }
}
```

Дельта от спека: body 390×448 → `widthIn(max = 390.dp)` + контент-определяемая высота (спека задаёт максимальный кейс); scrim 0.5 (default) / 0.2 (informer-кейс через тот же параметр); close 48×48; padding горизонталь 24 / вертикаль 16; radius 24. behavior homeIndicator — нативный инсет уже обрабатывается системным Gesture/insets в вызывающих экранах, не дублируется в компоненте.

- [ ] **Step 2: Сборка + тесты**

```bash
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'
.\gradlew.bat compileDebugKotlin --console=plain
.\gradlew.bat testDebugUnitTest --console=plain
```
Expected: BUILD SUCCESSFUL; тесты зелёные.

- [ ] **Step 3: Запись в docs/history.md + коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/ModalCard.kt docs/history.md
git commit -m "refactor: modalCard по Figma-, width 390, scrim 0.5/0.2, close 48 (11.x)"
```

---

## Task 6: PanelHeader (3 состояния) + UniversalBottomSheet

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/PanelHeader.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/BottomSheet.kt` (вставка `PanelHeader` как header-дефолта; строки 31-57 зоны)

**Interfaces:**
- Consumes: `FinanceTheme.colors.*`, `FinanceTypography.label1_strong/h5`, `Radius.full`, `Spacing`, `Icons` для чеврона.
- Produces:
  - `enum class PanelHeaderState { DEFAULT, DRAG, DOWN_POINT }`
  - `@Composable fun PanelHeader(state: PanelHeaderState = PanelHeaderState.DEFAULT, title: (@Composable () -> Unit)? = null, onClose: (() -> Unit)? = null, modifier: Modifier = Modifier)` — 56dp, полоса драг-хэндла 16dp сверху, close 48×48 справа.
  - Универсальность: `UniversalBottomSheet` получает `header: (@Composable () -> Unit)? = null` (уже есть) — add `usePanelHeader: Boolean = true` вместо dragHandle по умолчанию.

- [ ] **Step 1: Достать недостающие размеры 3 состояний из спека (если DRAG/DOWN_POINT визуально важны)**

```bash
# Из tool_0a54658f4001vDXJOfgKvjzHkf: узлы 'fig.panelHeader' 390×56 и 390×120 (состояния), 'fig.handle' 390×16.
# См. раздел «Spec → компонент» выше; конкрементные пиксельные дельты состояний зафиксировать в history.md.
```
Expected: размеры подтверждают: header 56dp, handle-полоса 16dp, close 48×48.

- [ ] **Step 2: Создать `PanelHeader.kt` (полный файл) с принятыми допущениями по состояниям**

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing

enum class PanelHeaderState { DEFAULT, DRAG, DOWN_POINT }

@Composable
fun PanelHeader(
    state: PanelHeaderState = PanelHeaderState.DEFAULT,
    title: (@Composable () -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FinanceTheme.colors.backgroundElevated01)
    ) {
        // Полоса драг-хэндла: 16dp, центральный пил по центру (Material-стандарт)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(
                        when (state) {
                            PanelHeaderState.DRAG -> FinanceTheme.colors.brandDefault
                            else -> FinanceTheme.colors.outlineSoft
                        }
                    )
            )
        }

        // Сам header 56dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = Spacing.lg, end = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (title != null) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    title()
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            when (state) {
                PanelHeaderState.DOWN_POINT -> Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textMuted,
                    modifier = Modifier.size(24.dp)
                )
                else -> Unit
            }

            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = FinanceTheme.colors.textMuted
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PanelHeaderPreview_Default() {
    FinanceTrackerTheme {
        PanelHeader(title = { Text("Заголовок", style = FinanceTypography.label1_strong) }, onClose = {})
    }
}
```

Допущение (фиксируется в history.md): DRAG = пил подсвечен brandDefault (состояние зажатия), DOWN_POINT = индикатор-стрелка вниз (сворачивание). Если дизайн требует иной визуал — уточнить на ревью; геометрия каркаса (16+56dp, close 48×48) взята из спека точно.

- [ ] **Step 3: Подключить panelHeader к `UniversalBottomSheet`**

Проект использует Compose BOM `2024.11.00` → material3 1.3.x, где `ModalBottomSheet` имеет слоты `dragHandle` и `header` (ExperimentalMaterial3Api). Заменить блок dragHandle + вручную рисуемый header (строки 41-57) на штатные слоты:

```kotlin
        ModalBottomSheet(
            onDismissRequest = {
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    if (!sheetState.isVisible) {
                        onDismiss()
                    }
                }
            },
            sheetState = sheetState,
            containerColor = FinanceTheme.colors.backgroundElevated01,
            dragHandle = { /* hidden — panelHeader предоставляет свой драг-хэндл */ },
            header = {
                Column(Modifier.fillMaxWidth()) {
                    PanelHeader(
                        state = if (isScrollable) PanelHeaderState.DEFAULT else PanelHeaderState.DRAG,
                        onClose = {
                            scope.launch { sheetState.hide() }.invokeOnCompletion {
                                if (!sheetState.isVisible) onDismiss()
                            }
                        }
                    )
                    if (header != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.lg)
                                .padding(bottom = Spacing.sm)
                        ) { header() }
                    }
                }
            },
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                val contentModifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
                    .padding(horizontal = Spacing.lg)
                    .padding(bottom = Spacing.lg)

                if (isScrollable) {
                    Column(
                        modifier = contentModifier
                            .verticalScroll(rememberScrollState())
                    ) {
                        content()
                    }
                } else {
                    Column(modifier = contentModifier) {
                        content()
                    }
                }
            }
        }
```

Изменение: стандартный ручка-хэндл Material3 заменяется на `PanelHeader` (полоса 16dp + 56dp, close 48×48); параметр `header` экранов рендерится под ним. Сигнатура `UniversalBottomSheet` не меняется — вызовы в экранах не требуют правок.

- [ ] **Step 4: Сборка + тесты**

```bash
$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'
.\gradlew.bat compileDebugKotlin --console=plain
.\gradlew.bat testDebugUnitTest --console=plain
```
Expected: BUILD SUCCESSFUL; тесты зелёные. Вызывающие bottom sheet экраны не меняются (сигнатура `UniversalBottomSheet` сохранена).

- [ ] **Step 5: Запись в docs/history.md + коммит**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/PanelHeader.kt app/src/main/java/com/example/financetrackercompose/ui/components/BottomSheet.kt docs/history.md
git commit -m "feat: panelHeader 3 состояния + подключение к bottomSheet по Figma- (11.x)"
```

---

## Post-Plan Verification (сквозная)

- [ ] `.\gradlew.bat compileDebugKotlin --console=plain` — зелёно.
- [ ] `.\gradlew.bat testDebugUnitTest --console=plain` — 184+ тестов зелёные (baseline 180 + 4 TagColors).
- [ ] Ручная проверка: Preview'хи каждого компонента в Android Studio (Checkbox, RadioButton, Switch, Tag, ModalCard, PanelHeader) в обеих темах.
- [ ] `docs/history.md` и `docs/backlog.md` — актуализированы по каждому таску.

## Known Risks / Assumptions

- **Tag ColorScheme хексы**: в спеке есть палитры для светлой/тёмной темы; приложение маппит их на `success*/error*/warning*/info*/neutral*` семантику — точное совпадение пикселей не гарантируется, это намеренно (product-configurable).
- **PanelHeader DRAG/DOWN_POINT**: конкретный визуал 3 состояний в извлечённых данных не раскрыт (INSTANCE-ноды), приняты разумные дефолты; геометрия каркаса из спека точная. Подлежит ревью.
- **UniversalBottomSheet snapPoints**: Material3 `ModalBottomSheet` не даёт произвольных якорей без кастомной реализации; сохраняется стандартное поведение Hidden/PartiallyExpanded/Expanded. Если прод-требование требует точных фракций — отдельная задача.
- **ModalCard высота**: спека 448px для типового кейса; компонент растёт по контенту (не фиксирован), т.к. фикс-высота ломает адаптивность на средних экранах.