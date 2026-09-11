# AppTextField / AppDateField Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Создать собственные поля ввода `AppTextField` (UNDERLINE/BOX) и `AppDateField` (маска даты + календарь) по спеке Figma и подключить их на экраны транзакций (Add/Edit).

**Architecture:** Два публичных компонента с единой сердцевиной. `AppTextField` — вся отрисовка на `BasicTextField` (единый код-путь для UNDERLINE и BOX): плавающая метка, линия/обводка, состояние ошибки, supportingText, слоты иконок, кнопка очистки. `AppDateField` — тонкая обёртка: маска «дд.ММ.гггг» через чистый `DateMask` + круглая кнопка-календарь (40×40) справа. `DateMask` — чистый объект без Compose, полностью покрыт unit-тестами.

**Tech Stack:** Kotlin, Jetpack Compose (`BasicTextField`, `drawBehind`, `animateDpAsState`), JUnit4 + Kotest assertions, Room/Hilt не затрагиваются.

## Global Constraints

- Цвета — из `FinanceTheme.colors` (`SemanticColors`): `outlineDefault`, `outlineMuted`, `brandDefault`, `errorDefault`, `textDefault`, `textSoft`, `statePropsDisableText`, `backgroundSurface03`. Тёмная/светлая тема — автоматически.
- Типографика — из `FinanceTypography`: значение `body2` (16sp), пустая метка `label2` (16sp), плавающая `caption` (14sp), supportingText `caption`.
- `Radius` из `ui/tokens/Spacing.kt`: `xl = 24.dp`, `full = 999.dp`; `Spacing`: `xs=4, sm=8, ms=12, md=16, lg=24, xl=32`.
- Поле минимальной высоты 64dp; UNDERLINE — строка 1dp внизу (2dp при фокусе), BOX — обводка 1dp radius `Radius.xl`, в readOnly заливка `backgroundSurface03` вместо обводки/линии.
- Курсор всегда `brandDefault`.
- Все строки — в `res/values/strings.xml`, без хардкода в UI.
- Компоненты-превью оборачиваются в `FinanceTrackerTheme { }` (паттерн `ui/components/Button.kt:106-112`).
- Без комментариев в коде (кроме сохранения существующих).
- Не трогать чужие незакоммиченные изменения (`CategoryTransactionsScreen.kt`, `.idea/*`, `.superpowers/sdd/*`).
- Каждый таск завершается проверкой (`./gradlew testDebugUnitTest` и/или `compileDebugKotlin`) и коммитом.

---

### Task 1: DateMask — утилита маски даты (TDD)

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/utils/DateMask.kt`
- Test: `app/src/test/java/com/example/financetrackercompose/utils/DateMaskTest.kt`

**Interfaces:**
- Consumes: nothing.
- Produces (используют Task 3, 5):
  ```kotlin
  object DateMask {
      fun format(digits: String): String
      fun formatMillis(millis: Long): String
      fun isValid(value: String): Boolean
      fun toLocalDateOrNull(value: String): LocalDate?
      fun toEpochMillisOrNull(value: String, baseMillis: Long): Long?
  }
  ```
  Правила маски: `format("1205") == "12.05."`, `format("12052026") == "12.05.2026"`, максимум 8 цифр; `formatMillis` — «дд.ММ.гггг» c нулями (январь → «01»); `toEpochMillisOrNull` сохраняет время суток из `baseMillis`.

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/financetrackercompose/utils/DateMaskTest.kt`:

```kotlin
package com.example.financetrackercompose.utils

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class DateMaskTest {

    @Test
    fun `format empty`() {
        DateMask.format("") shouldBe ""
    }

    @Test
    fun `format partial day`() {
        DateMask.format("1") shouldBe "1"
    }

    @Test
    fun `format day only`() {
        DateMask.format("15") shouldBe "15"
    }

    @Test
    fun `format day and partial month keeps separator`() {
        DateMask.format("150") shouldBe "15.0"
    }

    @Test
    fun `format full day and month`() {
        DateMask.format("1505") shouldBe "15.05."
    }

    @Test
    fun `format day month partial year`() {
        DateMask.format("150520") shouldBe "15.05.20"
    }

    @Test
    fun `format full date`() {
        DateMask.format("15052026") shouldBe "15.05.2026"
    }

    @Test
    fun `format strips extra digits beyond 8`() {
        DateMask.format("15052026123") shouldBe "15.05.2026"
    }

    @Test
    fun `formatMillis padded day month`() {
        val millis = LocalDate.of(2026, 1, 3)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        DateMask.formatMillis(millis) shouldBe "03.01.2026"
    }

    @Test
    fun `isValid full date`() {
        DateMask.isValid("15.05.2026") shouldBe true
    }

    @Test
    fun `isValid rejects partial`() {
        DateMask.isValid("15.05") shouldBe false
    }

    @Test
    fun `isValid rejects bad month`() {
        DateMask.isValid("15.13.2026") shouldBe false
    }

    @Test
    fun `isValid rejects bad day`() {
        DateMask.isValid("31.02.2026") shouldBe false
    }

    @Test
    fun `isValid rejects empty`() {
        DateMask.isValid("") shouldBe false
    }

    @Test
    fun `toLocalDateOrNull parses valid date`() {
        DateMask.toLocalDateOrNull("15.05.2026") shouldBe LocalDate.of(2026, 5, 15)
    }

    @Test
    fun `toLocalDateOrNull invalid returns null`() {
        DateMask.toLocalDateOrNull("31.02.2026") shouldBe null
    }

    @Test
    fun `toEpochMillisOrNull preserves time of day`() {
        val base = LocalDate.of(2026, 5, 15).atTime(14, 30)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val result = DateMask.toEpochMillisOrNull("20.06.2026", base)
        requireNotNull(result)
        val local = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault()).toLocalDateTime()
        local.toLocalDate() shouldBe LocalDate.of(2026, 6, 20)
        local.toLocalTime() shouldBe LocalTime.of(14, 30)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.utils.DateMaskTest"`
Expected: compilation fails — unresolved reference `DateMask`.

- [ ] **Step 3: Write minimal implementation**

Create `app/src/main/java/com/example/financetrackercompose/utils/DateMask.kt`:

```kotlin
package com.example.financetrackercompose.utils

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object DateMask {

    private val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val fullPattern = Regex("\\d{2}\\.\\d{2}\\.\\d{4}")

    fun format(digits: String): String {
        val d = digits.take(8)
        return when {
            d.length <= 2 -> d
            d.length <= 4 -> {
                val s = "${d.take(2)}.${d.drop(2)}"
                if (d.length == 4) "$s." else s
            }
            else -> {
                val s = "${d.take(2)}.${d.drop(2).take(2)}."
                "$s${d.drop(4)}"
            }
        }
    }

    fun formatMillis(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().format(formatter)

    fun isValid(value: String): Boolean =
        fullPattern.matches(value) && toLocalDateOrNull(value) != null

    fun toLocalDateOrNull(value: String): LocalDate? = try {
        LocalDate.parse(value, formatter)
    } catch (e: DateTimeParseException) {
        null
    }

    fun toEpochMillisOrNull(value: String, baseMillis: Long): Long? =
        toLocalDateOrNull(value)?.let { date ->
            val time = Instant.ofEpochMilli(baseMillis).atZone(ZoneId.systemDefault()).toLocalTime()
            date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.utils.DateMaskTest"`
Expected: all tests PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/utils/DateMask.kt app/src/test/java/com/example/financetrackercompose/utils/DateMaskTest.kt
git commit -m "feat: DateMask — маска даты дд.ММ.гггг и парсинг (unit-тесты)"
```

---

### Task 2: AppTextField — базовый компонент

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/AppTextField.kt`
- Modify: `app/src/main/res/values/strings.xml` — добавить `clear_input`

**Interfaces:**
- Consumes: токены `FinanceTheme.colors`, `FinanceTypography`, `Radius`/`Spacing`.
- Produces (использует Task 3, 5):
  ```kotlin
  enum class AppInputVariant { UNDERLINE, BOX }

  @Composable
  fun AppTextField(
      value: String,
      onValueChange: (String) -> Unit,
      label: String,
      modifier: Modifier = Modifier,
      variant: AppInputVariant = AppInputVariant.UNDERLINE,
      placeholder: String? = null,
      isError: Boolean = false,
      supportingText: String? = null,
      enabled: Boolean = true,
      readOnly: Boolean = false,
      isClearable: Boolean = false,
      singleLine: Boolean = true,
      keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
      keyboardActions: KeyboardActions = KeyboardActions.Default,
      leadingIcon: (@Composable () -> Unit)? = null,
      trailingIcon: (@Composable () -> Unit)? = null
  )
  ```
  Поведение: метка плавает (пусто+нефокус → 16sp по центру; иначе → 14sp сверху), анимация 150ms; `placeholder` виден только когда `value` пустое и поле не в фокусе; курсор `brandDefault`; supportingText под полем (цвет `textSoft`, при `isError` — `errorDefault`); само поле при disabled/error не блокирует ввод — блокирует `enabled=false`; X-кнопка очистки только при `isClearable && value.isNotEmpty() && !readOnly && enabled`.

- [ ] **Step 1: Add string resource**

Добавить в конец `app/src/main/res/values/strings.xml` (перед `</resources>`):

```xml
    <!-- Поля ввода -->
    <string name="clear_input">Очистить</string>
```

- [ ] **Step 2: Write the component**

Create `app/src/main/java/com/example/financetrackercompose/ui/components/AppTextField.kt`:

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height

enum class AppInputVariant { UNDERLINE, BOX }

private const val LabelAnimationMs = 150

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    variant: AppInputVariant = AppInputVariant.UNDERLINE,
    placeholder: String? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isClearable: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val colors = FinanceTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val showError = isError && enabled
    val labelFloating = focused || value.isNotEmpty()
    val hasLeadingIcon = leadingIcon != null
    val showClear = isClearable && !readOnly && enabled && value.isNotEmpty()
    val hasTrailingIcon = trailingIcon != null || showClear

    val textTopPadding by animateDpAsState(
        targetValue = if (labelFloating) 26.dp else 20.dp,
        animationSpec = tween(LabelAnimationMs),
        label = "textTopPadding"
    )
    val labelOffsetY by animateDpAsState(
        targetValue = if (labelFloating) 10.dp else 20.dp,
        animationSpec = tween(LabelAnimationMs),
        label = "labelOffsetY"
    )

    val labelColor = when {
        !enabled -> colors.statePropsDisableText
        showError -> colors.errorDefault
        focused -> colors.brandDefault
        else -> colors.textSoft
    }
    val valueColor = if (enabled) colors.textDefault else colors.statePropsDisableText
    val lineColor = when {
        !enabled -> colors.outlineMuted
        showError -> colors.errorDefault
        focused -> colors.brandDefault
        else -> colors.outlineDefault
    }
    val leadingPadding = if (hasLeadingIcon) 48.dp else 16.dp
    val trailingPadding = if (hasTrailingIcon) 48.dp else 16.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .then(
                    if (variant == AppInputVariant.BOX) {
                        Modifier.drawBehind {
                            drawRoundRect(
                                color = if (readOnly && !focused) colors.backgroundSurface03 else lineColor,
                                cornerRadius = CornerRadius(24.dp.toPx()),
                                style = if (readOnly && !focused) {
                                    androidx.compose.ui.graphics.drawscope.Fill
                                } else {
                                    Stroke(width = 1.dp.toPx())
                                }
                            )
                        }
                    } else {
                        Modifier.drawBehind {
                            if (readOnly && !focused) {
                                drawRect(color = colors.backgroundSurface03)
                            }
                            drawLine(
                                color = lineColor,
                                start = Offset(0f, size.height - 1.dp.toPx()),
                                end = Offset(size.width, size.height - 1.dp.toPx()),
                                strokeWidth = if (focused) 2.dp.toPx() else 1.dp.toPx()
                            )
                        }
                    }
                )
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = leadingPadding,
                        top = textTopPadding,
                        end = trailingPadding,
                        bottom = 12.dp
                    ),
                textStyle = TextStyle(
                    color = valueColor,
                    fontSize = FinanceTypography.body2.fontSize,
                    lineHeight = FinanceTypography.body2.lineHeight,
                    fontFamily = FinanceTypography.body2.fontFamily,
                    fontWeight = FinanceTypography.body2.fontWeight
                ),
                cursorBrush = SolidColor(colors.brandDefault),
                enabled = enabled,
                readOnly = readOnly,
                singleLine = singleLine,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interactionSource,
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxSize()) {
                        if (value.isEmpty() && !focused && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = FinanceTypography.body2.copy(color = labelColor),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = leadingPadding, top = textTopPadding)
                            )
                        }
                        innerTextField()
                    }
                }
            )
            Text(
                text = label,
                style = if (labelFloating) {
                    FinanceTypography.caption.copy(color = labelColor)
                } else {
                    FinanceTypography.label2.copy(color = labelColor)
                },
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(y = labelOffsetY)
                    .padding(horizontal = leadingPadding)
                    .semantics { contentDescription = label }
            )
            if (hasLeadingIcon) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp)
                ) {
                    leadingIcon?.invoke()
                }
            }
            if (showClear) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                ) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = stringResource(R.string.clear_input),
                            tint = colors.textSoft
                        )
                    }
                }
            } else if (trailingIcon != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                ) {
                    trailingIcon.invoke()
                }
            }
        }
        if (supportingText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = supportingText,
                style = FinanceTypography.caption.copy(
                    color = if (showError) colors.errorDefault else colors.textSoft
                ),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
```

- [ ] **Step 3: Compile**

Run: `./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Add previews**

Добавить в конец `AppTextField.kt`:

```kotlin
@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun AppTextFieldPreviewEmpty() {
    FinanceTrackerTheme {
        AppTextField(value = "", onValueChange = {}, label = "Сумма")
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun AppTextFieldPreviewFilled() {
    FinanceTrackerTheme {
        AppTextField(value = "1250 продукты", onValueChange = {}, label = "Сумма и описание")
    }
}
```

Добавить импорт: `import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme`

- [ ] **Step 5: Compile again**

Run: `./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/AppTextField.kt app/src/main/res/values/strings.xml
git commit -m "feat: AppTextField — собственное поле ввода UNDERLINE/BOX с плавающей меткой"
```

---

### Task 3: AppDateField — поле даты с маской и календарём

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/AppDateField.kt`
- Modify: `app/src/main/res/values/strings.xml` — добавить `transaction_date_picker`

**Interfaces:**
- Consumes: `AppTextField` (Task 2), `DateMask` (Task 1), `FinanceTheme.colors`, `R.string`.
- Produces (использует Task 5):
  ```kotlin
  @Composable
  fun AppDateField(
      value: String,
      onValueChange: (String) -> Unit,
      label: String,
      modifier: Modifier = Modifier,
      variant: AppInputVariant = AppInputVariant.UNDERLINE,
      isError: Boolean = false,
      supportingText: String? = null,
      enabled: Boolean = true,
      readOnly: Boolean = false,
      onCalendarClick: () -> Unit
  )
  ```
  Значение всегда «дд.ММ.гггг» (пустое — `""`). Ввод фильтруется до цифр и форматируется `DateMask.format`. Иконка календаря скрыта при `!enabled || readOnly`.

- [ ] **Step 1: Add string resource**

Добавить в `app/src/main/res/values/strings.xml` рядом с `clear_input`:

```xml
    <string name="transaction_date_picker">Открыть календарь</string>
```

- [ ] **Step 2: Write the component**

Create `app/src/main/java/com/example/financetrackercompose/ui/components/AppDateField.kt`:

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.utils.DateMask

@Composable
fun AppDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    variant: AppInputVariant = AppInputVariant.UNDERLINE,
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    onCalendarClick: () -> Unit
) {
    AppTextField(
        value = value,
        onValueChange = { input ->
            onValueChange(DateMask.format(input.filter { it.isDigit() }))
        },
        label = label,
        modifier = modifier,
        variant = variant,
        isError = isError,
        supportingText = supportingText,
        enabled = enabled,
        readOnly = readOnly,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = {
            if (enabled && !readOnly) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCalendarClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.DateRange,
                        contentDescription = stringResource(R.string.transaction_date_picker),
                        tint = FinanceTheme.colors.textSoft
                    )
                }
            }
        }
    )
}
```

- [ ] **Step 3: Compile**

Run: `./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Add preview**

Добавить в конец `AppDateField.kt`:

```kotlin
@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun AppDateFieldPreview() {
    FinanceTrackerTheme {
        AppDateField(
            value = "15.05.2026",
            onValueChange = {},
            label = "Дата транзакции",
            onCalendarClick = {}
        )
    }
}
```

Добавить импорт: `import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme`

- [ ] **Step 5: Compile again**

Run: `./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/AppDateField.kt app/src/main/res/values/strings.xml
git commit -m "feat: AppDateField — поле даты с маской дд.ММ.гггг и кнопкой календаря"
```

---

### Task 4: Wiring — экран добавления транзакции

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/AddTransaction.kt`

**Interfaces:**
- Consumes: `AppTextField` (Task 2), существующие строки `transaction_amount_label`, `transaction_amount_placeholder`, `transaction_validation_error`.
- Produces: без новых публичных API; экран использует `AppTextField` вместо `OutlinedTextField`.

- [ ] **Step 1: Replace imports**

В `AddTransaction.kt` заменить импорт:
```kotlin
import androidx.compose.material3.OutlinedTextField
```
на:
```kotlin
import com.example.financetrackercompose.ui.components.AppTextField
```
Удалить импорт `import androidx.compose.ui.unit.sp`, если после замены он нигде не используется (в текущем файле он используется только в ошибке ниже, которая удаляется в Step 3).

- [ ] **Step 2: Replace the amount field**

Заменить блок `OutlinedTextField(...)` (строки 259–279) на:

```kotlin
            AppTextField(
                value = inputText,
                onValueChange = {
                    inputText = it
                    showError = false
                },
                label = stringResource(R.string.transaction_amount_label),
                placeholder = stringResource(R.string.transaction_amount_placeholder),
                supportingText = if (showError) stringResource(R.string.transaction_validation_error) else null,
                isError = showError,
                singleLine = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { keyboardController?.hide() }
                )
            )
```

Замечание: `KeyboardActions` уже импортирован как `androidx.compose.foundation.text.KeyboardActions` — после замены удалить полностью квалифицированное `androidx.compose.foundation.text.KeyboardActions(...)` на `KeyboardActions(...)`.

- [ ] **Step 3: Remove the manual error block**

Удалить блок (строки 302–309):
```kotlin
            if (showError) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.transaction_validation_error),
                    color = FinanceTheme.colors.errorDefault,
                    fontSize = 12.sp
                )
            }
```
(Ошибка теперь показывается через `supportingText` поля. `FinanceTheme` по-прежнему используется в `Scaffold(containerColor = ...)`, импорт не трогаем.)

- [ ] **Step 4: Compile**

Run: `./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/AddTransaction.kt
git commit -m "refactor: AddTransaction — собственное поле суммы AppTextField вместо OutlinedTextField"
```

---

### Task 5: Wiring — экран редактирования транзакции

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/EditTransactionScreen.kt`
- Modify: `app/src/main/res/values/strings.xml` — добавить `transaction_date_invalid`

**Interfaces:**
- Consumes: `AppTextField`, `AppDateField` (Tasks 2–3), `DateMask` (Task 1), существующие строки + новая `transaction_date_invalid`.
- Produces: дата в поле теперь редактируемая маской; `selectedDate` (Long, millis) обновляется через `DateMask.toEpochMillisOrNull` с сохранением времени суток; применяемое переиспользование bottom sheet + DatePicker и логики сохранения времени суток (строки 236–245) без изменений.

- [ ] **Step 1: Add string resource**

Добавить в `app/src/main/res/values/strings.xml` рядом с `transaction_date_picker`:

```xml
    <string name="transaction_date_invalid">Введите дату в формате дд.ММ.гггг</string>
```

- [ ] **Step 2: Replace imports**

В `EditTransactionScreen.kt` удалить:
```kotlin
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.DateRange
import com.example.financetrackercompose.utils.toHistoryDateLabel
```
Добавить:
```kotlin
import androidx.compose.ui.res.stringResource
import com.example.financetrackercompose.ui.components.AppDateField
import com.example.financetrackercompose.ui.components.AppTextField
import com.example.financetrackercompose.utils.DateMask
```
(`stringResource` уже импортирован — строка 16; проверьте и не дублируйте. `androidx.compose.foundation.layout.*` оставьте — `clickable` больше не нужен.)

- [ ] **Step 3: Add dateText/dateError state**

Рядом с существующими состояниями (в `AddTransactionScreen`-блоке `EditTransactionScreen`, после строки `var showDatePicker ...`) добавить:

```kotlin
    var dateText by rememberSaveable { mutableStateOf("") }
    var dateError by rememberSaveable { mutableStateOf(false) }
```

- [ ] **Step 4: Init dateText after load**

В `LaunchedEffect(transactionId)` после строки `selectedDate = t.date` добавить:

```kotlin
            dateText = DateMask.formatMillis(t.date)
```

- [ ] **Step 5: Replace amount field**

Заменить блок `OutlinedTextField(...)` для суммы (строки 142–155) на:

```kotlin
            AppTextField(
                value = amount,
                onValueChange = {
                    if (it.isEmpty() || it.matches(Regex("^[\\d\\s.,]*$"))) {
                        amount = it
                    }
                },
                label = stringResource(R.string.transaction_amount_label),
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                )
            )
```

- [ ] **Step 6: Replace date field**

Заменить блок `Box { OutlinedTextField(readOnly дата) }` (строки 175–193) на:

```kotlin
            AppDateField(
                value = dateText,
                onValueChange = { newValue ->
                    dateText = newValue
                    dateError = false
                    DateMask.toEpochMillisOrNull(newValue, selectedDate)?.let { selectedDate = it }
                },
                label = stringResource(R.string.transaction_date_label),
                isError = dateError,
                supportingText = if (dateError) stringResource(R.string.transaction_date_invalid) else null,
                modifier = Modifier.fillMaxWidth(),
                onCalendarClick = { showDatePicker = true }
            )
```

- [ ] **Step 7: Replace note field**

Заменить блок `OutlinedTextField(...)` для примечания (строки 197–202) на:

```kotlin
            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = stringResource(R.string.transaction_note_label),
                modifier = Modifier.fillMaxWidth()
            )
```

- [ ] **Step 8: Validate date on save**

В обработчике `onClick` кнопки «Сохранить» (строки 98–117) заменить:

```kotlin
                            val amountValue = parseAmountEdit(amount)
                            if (amountValue != null && amountValue > 0 && category.isNotEmpty()) {
```
на:
```kotlin
                            val amountValue = parseAmountEdit(amount)
                            dateError = !DateMask.isValid(dateText)
                            if (amountValue != null && amountValue > 0 && category.isNotEmpty() && DateMask.isValid(dateText)) {
```
Тело `if` не меняется: `transaction` использует `date = selectedDate`, а `selectedDate` уже синхронизирован с `dateText` из Step 6.

- [ ] **Step 9: Compile**

Run: `./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 10: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/EditTransactionScreen.kt app/src/main/res/values/strings.xml
git commit -m "refactor: EditTransaction — AppTextField для суммы/примечания и AppDateField с маской для даты"
```

---

### Task 6: Полная проверка и запись в history

**Files:**
- Modify: `docs/history.md` (запись о фиче, следовать существующему формату)

- [ ] **Step 1: Full verification**

Run: `./gradlew testDebugUnitTest`
Expected: BUILD SUCCESSFUL, all tests pass (DateMaskTest + существующие).

Run: `./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 2: Update docs/history.md**

Добавить запись в `docs/history.md` в формате существующих записей (дата, что сделано, файлы, проверки). Если формат файла неясен — сначала прочитать его начало.

- [ ] **Step 3: Commit**

```bash
git add docs/history.md
git commit -m "docs: history — собственные поля ввода AppTextField/AppDateField на экранах транзакций"
```

---

## Self-Review Results

- **Spec coverage:** DateMask (спека §Архитектура) → Task 1; AppTextField → Task 2; AppDateField → Task 3; AddTransaction wiring (§Экраны) → Task 4; EditTransaction wiring + сохранение времени суток + валидация даты → Task 5; тесты §Testing → Task 1 + Task 6.
- **Skipped by spec:** `isClearable`/`readOnly`/`skeleton`/BOX на экранах транзакций не включаются (дизайн-решение); иконки календаря не кастомизируются. Диапазон дат — вне scope.
- **Placeholder scan:** кода в каждом шаге нет плейсхолдеров; все сигнатуры выписаны.
- **Type consistency:** `AppInputVariant`, `DateMask.format/formatMillis/isValid/toLocalDateOrNull/toEpochMillisOrNull` и сигнатуры `AppTextField`/`AppDateField` согласованы во всех тасках.