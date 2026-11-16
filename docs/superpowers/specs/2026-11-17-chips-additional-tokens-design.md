# Чипы, `chipsBar` и палитра `additional/*` по Figma

Дата: 2026-11-17

## Context & Problem

Сверка `:core:designsystem` и `:core:ui` с файлом Figma `Palka UI`
(`BTkfAm8ZYJXQIAGYTnWWsQ`, страница `Example app`) показала три расхождения:

1. В цветовых коллекциях появилась третья группа `additional/*`: 17 оттенков
   (`ruby`…`cerise`) по 2 ступени (`soft`, `mute`) в двух темах — 34 переменные
   на коллекцию, 68 всего. Итого по 165 переменных, а в документации и коде
   учтено только 131 (72 `simple/*` + 59 `semantic/*`).
2. Цвета категорий лежали в `CategoryPalette.kt` сырыми hex со ссылкой на
   несуществующий frame `palettes` (`71:649`). Светлая тема брала фон `soft`,
   иконку — сырой почти белый; Figma в `widgetCashback` использует фон `mute`
   и иконку `soft` в обеих темах.
3. `Chip`/`ChipSelect` рисовались капсулой 48 dp (`Radius.full`, `caption`,
   `neutralDefault`/`backgroundSurface03`), а в Figma `chip` (`6814:36772`) —
   прямоугольник 40 dp, r12, `h6`. Контейнера `chipsBar` (`6814:37321`) в коде
   не было: `Bar` и `BarCloud` имели зазор 8 вместо 4.

## Что зафиксировано в Figma

### `chip` — 6 вариантов (`seleted` × `iconOnly` × `disabled`)

- Геометрия: высота 40 (`size/200`), радиус 12 (`borderRadius/60`), padding 8,
  зазор 0, подпись в обёртке с горизонтальным padding 4.
- Подпись: `h6` 14/20 SemiBold.
- Выбран: фон `semantic/brand/default`, контент `semantic/elements/default`.
- Не выбран: фон `semantic/neutral/muted`, контент `semantic/elements/default`.
- Disabled: фон `state-props/disable-bg`, контент `state-props/disable-сontent`.
- Ведущая иконка 24.
- Бейдж: контейнер 20 (padding 2), внутри круг 16 (`minWidth` 16, padding 4),
  фон `semantic/neutral/default`, текст 12/16 SemiBold
  `semantic/neutral/on-neutral`.
- Правый слот: 26×24 с правым padding 2; у выбранного — крестик
  (`elements/default`), у невыбранного — шеврон вниз (`elements/default`).
- `iconOnly=yes` — квадрат 40×40 без подписи (в этой правке не реализуется).

### `chipsBar` — 2 варианта

- Зазор 4 (`spacing/40`), без собственных padding, фона и обводки.
- `is Scrollable=true` — одна строка с горизонтальным скроллом.
- `is Scrollable=false` — перенос строк с тем же зазором 4.

### `additional/*`

`soft` — насыщенная ступень, `mute` — пастельная. Значения (light `soft`/`mute`
→ dark `soft`/`mute`), 17 оттенков: ruby `#fbbecf`/`#fee6ec` → `#772e49`/`#381521`;
carmine `#febfc1`/`#ffe6e7` → `#7a2e37`/`#3a1519`; vermilion `#fdc1b3`/`#ffe7e1` →
`#7a3121`/`#3a170f`; copper `#f8c5a5`/`#fde9dc` → `#753800`/`#371a04`; saffron
`#eccc9c`/`#f8ebd9` → `#654400`/`#301f00`; lichen `#dcd39c`/`#f1eed9` →
`#564c00`/`#292300`; moss `#cbd9a4`/`#eaf0db` → `#455200`/`#1f2602`; fern
`#b9deb1`/`#e4f2e0` → `#27581c`/`#12290d`; viridian `#abe0be`/`#dff3e5` →
`#005b33`/`#032b16`; jade `#9ee2d0`/`#daf4ec` → `#00594a`/`#002a22`; lagoon
`#98e1e3`/`#d8f3f4` → `#005759`/`#00292a`; glacier `#9bdef1`/`#d9f2fa` →
`#005566`/`#002831`; cobalt `#a9d8fe`/`#def0ff` → `#004f7e`/`#04253c`; iris
`#bed1ff`/`#e6edff` → `#334784`/`#17213e`; violet `#d2cafe`/`#edeaff` →
`#4d3e7f`/`#241d3c`; orchid `#e6c3f1`/`#f5e7fa` → `#633670`/`#2e1934`; cerise
`#f4bfdf`/`#fbe6f2` → `#70305b`/`#35162a`.

## Proposed Solution

### Токены

Новый `AdditionalPalette.kt` в `core/designsystem/.../theme/`:

```kotlin
@Immutable
data class AdditionalColors(
    val lightSoft: Color, val lightMute: Color,
    val darkSoft: Color, val darkMute: Color
)

object AdditionalPalette {
    val ruby = AdditionalColors(...)
    // ... 17 оттенков
    val all: List<AdditionalColors> = listOf(...)
}
```

`CategoryPalette.kt` пересобирается из `AdditionalPalette.all`:

```kotlin
CategoryColors(
    lightBackground = it.lightMute, lightForeground = it.lightSoft,
    darkBackground = it.darkMute, darkForeground = it.darkSoft
)
```

Публичный API `CategoryColors` / `categoryPalette` не меняется.

### `Chip` / `ChipSelect`

Сигнатуры сохраняются, добавляется `enabled: Boolean = true`:

- контейнер: `clip(RoundedCornerShape(Radius.md))`, `heightIn(min = 40.dp)`,
  `padding(Spacing.sm)`, зазор 0;
- подпись `FinanceTypography.h6` с `padding(horizontal = Spacing.xs)`;
- цвета: `brandDefault` / `neutralMuted` / `statePropsDisableBg`, контент
  `textDefault` / `statePropsDisableText`;
- бейдж: 16×16 (`widthIn(min = 16.dp)`), `neutralDefault` фон,
  `neutralOnDefault` текст `caption_strong`;
- правый слот: `Box(26.dp × 24.dp, padding end 2)` с `AppIcon16`; крестик при
  выбранном с `onReset`, шеврон при невыбранном; при `enabled = false` сброс
  неактивен;
- `toggleable(Role.Checkbox)` с `enabled`.

### `ChipsBar`

Новый `core/ui/.../components/ChipsBar.kt`:

```kotlin
@Composable
fun ChipsBar(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(Spacing.xs),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Spacing.xs),
    content: @Composable () -> Unit
)
```

`scrollable = true` — `Row` + `horizontalScroll`; `false` — `FlowRow`.

### Вызовы

- `ChipFlow` → `ChipsBar(scrollable = false)`; API не меняется.
- `History.kt`: фильтры → `ChipsBar(scrollable = false)`, пресеты периода в
  шторке → `ChipsBar()`.
- `BarCloud` остаётся для `AddCashbackScreen`/`WizardChip`; `Bar` остаётся без
  вызовов до отдельной чистки (backlog 14.5).

## Considered Alternatives

- **Оставить `Bar`/`BarCloud` как есть** — зазор 8 у всех чипов расходится с
  `chipsBar` и ломает единообразие. Отклонено.
- **Переписать `Chip` на капсулу при r12** — Figma задаёт прямоугольник со
  скруглением 12; капсула 48 dp была прежним прочтением. Отклонено.
- **Ступени `additional/*` по индексам палитры** — узла `palettes` в файле
  больше нет, а `soft`/`mute` — единственные используемые ступени. Отклонено.
- **Сохранить старую светлую пару (контраст)** — решение пользователя:
  «как в Figma». Контраст — отдельный пункт backlog 14.3.

## Risks

- Цвета категорий станут светлее/мягче во всех списках и аватарах в обеих
  темах; иконки в светлой теме могут читаться хуже (backlog 14.3).
- Высота чипов 48 → 40 и radius → 12: экраны, где ряд чипов был единственным
  контентом, станут ниже; переполнение текста теперь режется `Ellipsis` в
  пределах 40.
- Крестик сброса — 26×24 вместо прежних 48×48 (по макету). Instrumented-тест
  `ToggleSemanticsAccessibilityTest` проверяет только роль/состояние, размер
  сброса не проверяет.
- Сборка, unit- и instrumented-тесты не прогонялись: в окружении нет рабочего
  JDK/эмулятора.

## Implementation Plan

1. `AdditionalPalette.kt`, пересборка `CategoryPalette.kt`.
2. Переписать `Chip.kt` (`enabled`, новая геометрия/цвета/бейдж/правый слот).
3. Добавить `ChipsBar.kt`; перевести `ChipFlow` и `History.kt`.
4. Обновить `colors.md`, `theming.md`, `about.md`, `history.md`, `backlog.md`.
5. Собрать и прогнать тесты — когда появится JDK; закоммитить с пометкой о
   непроверенной сборке.

## Acceptance Criteria

- `additional/*` заведены как `AdditionalColors` (17×4), `categoryPalette`
  собирается из них; сырых hex в `CategoryPalette.kt` нет.
- Выбранный чип — `brandDefault` / r12 / 40 dp / `h6`; невыбранный —
  `neutralMuted`; disabled — `disable-bg`/`disable-content`.
- `ChipSelect` показывает бейдж и правый слот по состояниям; сброс неактивен в
  disabled.
- `ChipsBar` даёт зазор 4 в обоих режимах; `ChipFlow` и `History` используют его.
- Документация: 165 переменных на коллекцию, таблица `additional/*`, состав
  палитры в `theming.md`.
- Публичные API `Chip`, `ChipSelect`, `ChipFlow`, `CategoryColors` совместимы.
