# Разделение Chip на Chip (простой) и ChipSelect (фильтр со шторкой)

Дата: 2026-09-24

## Context & Problem

`ui/components/Chip.kt` содержит один компонент `Chip(text, selected, onClick, modifier, onReset, showResetIcon)`, который у невыбранных чипов всегда рисует стрелку вниз (`KeyboardArrowDown`) как «индикатор можно выбрать» (введено в `f16f8ed`). Из-за этого стрелка появилась на всех чипах, где никакой шторки выбора нет:

- категории на `AddTransaction`/`EditTransactionScreen` (`ChipFlow`),
- пресеты периода Today/Week/Month/Half-year внутри шторки периода (`History`),
- демо-чипы в `ComponentPreview` ("Filter Chips").

Пользователь хочет два компонента:

1. **Chip** — простой чип для выбора одного из нескольких (например категории на экране добавления операции). Без стрелки, без крестика сброса.
2. **ChipSelect** — чип-фильтр, который по нажатию открывает шторку с выбором. Стрелка вниз — только у невыбранного (решение пользователя), крестик сброса — у выбранного с `onReset`.

## Current Behavior

`Chip.kt:29-92`:

- `resetAction = onReset?.takeIf { selected && showResetIcon }`
- если `resetAction != null` — крестик `AppIcon16(Close)` в боксе 24dp (`neutralOnDefault 0.7`);
- `else if (isUnselected)` — стрелка `AppIcon16(KeyboardArrowDown)` (`textSoft`).

Call-sites:

| Файл:строка | Чип | Нужный компонент |
|---|---|---|
| `History.kt:166` | период (фильтр, открывает шторку) | ChipSelect |
| `History.kt:185` | тип (фильтр, открывает шторку) | ChipSelect |
| `History.kt:382,392,402,412` | пресеты периода в шторке | Chip |
| `AddTransaction.kt:322` | категории через `ChipFlow` | Chip (flow) |
| `EditTransactionScreen.kt:197` | категории через `ChipFlow` | Chip (flow) |
| `ComponentPreview.kt:107-121` | демо "Filter Chips" | Chip |
| `ToggleSemanticsAccessibilityTest.kt:73` | Chip(selected, onClick) | Chip |
| `ToggleSemanticsAccessibilityTest.kt:83` | Chip(..., onReset) | ChipSelect |

`ChipFlow.allowReset` нигде не передаётся (все вызовы — default `false`) — параметр мёртвый.

## Proposed Solution

Разделить на два компонента в том же файле `ui/components/Chip.kt`:

### Chip — простой

```kotlin
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
)
```

Внешний вид прежний: капсула `Radius.full`, фон `neutralDefault` (selected) / `backgroundSurface03` (unselected), `caption`, текст `neutralOnDefault` / `textDefault`, `height(40.dp)`, `padding(horizontal = Spacing.ms)`. **Без trailing-иконок** (ни стрелки, ни крестика). Семантика `toggleable(Role.Checkbox)` сохранена.

Ведущая иконка `leadingIcon` — опциональная (`AppIcon24`, тинт `neutralOnDefault` / `textDefault` по состоянию).

### ChipSelect — фильтр со шторкой

```kotlin
@Composable
fun ChipSelect(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    showResetIcon: Boolean = true,
    selectedCount: Int? = null,
    leadingIcon: ImageVector? = null
)
```

Логика trailing-иконок:

- `resetAction = onReset?.takeIf { selected && showResetIcon }` — если не null, крестик `AppIcon16(Close)` в боксе 24dp (`neutralOnDefault.copy(alpha = 0.7f)`), как сейчас;
- `else if (!selected)` — стрелка `AppIcon16(KeyboardArrowDown)` (`textSoft`), как сейчас;
- у выбранного без `resetAction` — ничего.

Бейдж количества (решение пользователя + макет `bs.chipSelect.svg`):

- показывается только когда `selected && (selectedCount ?: 0) > 1` (один вариант → текстом имени чипа без бейджа);
- белая пилюля (`neutralOnDefault` фон, `Radius.full`, высота 20dp, горизонтальный `Spacing.xs`), внутри цифра `selectedCount.toString()` стилем `caption` цветом `neutralDefault`;
- расположение по макету: между текстом и trailing-иконкой.

Ведущая иконка `leadingIcon` — опциональная (`AppIcon24`, тинт `neutralOnDefault` / `textDefault` по состоянию).

Семантика `toggleable(Role.Checkbox)` сохранена.

### ChipFlow

`allowReset` и `onReset` из сигнатуры удаляются (мёртвые). Внутри — простой `Chip`.

```kotlin
@Composable
fun <T> ChipFlow(
    items: List<T>,
    selectedItem: T?,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    textMapper: (T) -> String = { it.toString() }
)
```

### Previews

Обновить `@Preview` в `Chip.kt`:

- `Chip` selected / unselected (без стрелки);
- `ChipSelect` unselected (со стрелкой) и selected с `onReset` (с крестиком);
- `ChipSelect` selected с `selectedCount = 3` (с бейджем);
- `ChipFlow` (простой).

## Considered Alternatives

- **B. Один Chip с флагом `showChevron`** — меньше кода, но сохраняет риск «стрелка вылезла не там» и требует разбирать все 9 вызовов. Отклонено: пользователь явно просил два компонента.
- **C. Chip + ChipSelect, сохранить `allowReset/onReset` в ChipFlow** — сохраняет мёртвые параметры. Отклонено.

## Risks

- `ToggleSemanticsAccessibilityTest.kt:83` (reset-таргет ≥24dp) переводится на `ChipSelect` — необходимо поправить тест; имя теста не меняем, проверяемое поведение сохраняется.
- Нет визуальных изменений ни у одного пользовательского чипа: фильтры История получают тот же вид, что и раньше (та же логика иконок была в Chip); простые чипы теряют стрелку — это и есть цель.
- `ComponentPreview` "Filter Chips" (Все/Доходы/Расходы) переводится на простой Chip: стрелки пропадают.

## Implementation Plan

1. Переписать `ui/components/Chip.kt`: `Chip`, `ChipSelect`, `ChipFlow`, превью.
2. Обновить call-sites (`History.kt`, `AddTransaction.kt`, `EditTransactionScreen.kt`, `ComponentPreview.kt`).
3. Обновить `ToggleSemanticsAccessibilityTest.kt:83` → `ChipSelect`.
4. Прогнать `compileDebugKotlin`, `testDebugUnitTest`, `compileDebugAndroidTestKotlin`.
5. Обновить `docs/history.md` и закоммитить (спека отдельным коммитом `docs:`, реализация — `refactor:`).

## Acceptance Criteria

- У простых чипов (категории, пресеты периода, демо) нет стрелки и крестика.
- У фильтр-чипов История: невыбранный — стрелка, выбранный с `onReset` — крестик.
- У `ChipSelect` с `selectedCount > 1` — белый бейдж с количеством (по макету `bs.chipSelect.svg`).
- `leadingIcon` опционально рисуется у обоих компонентов через `AppIcon24`.
- `testDebugUnitTest` зелёный (259/0); androidTest компилируется.
- Parity строк 165=165 (строки не меняются).