# `checkbox` и `switch` по Figma

Дата: 2026-11-17

## Context & Problem

В Figma `Palka UI` (`BTkfAm8ZYJXQIAGYTnWWsQ`, страница `Example app`) выделены
COMPONENT_SET `checkbox` (`6992:33933`), его инстанс `6992:33940` и COMPONENT_SET
`switch` (`7121:37238`) с инстансом `7121:37242`. В коде им соответствуют
`Checkbox` и `Switch` (`core/ui/.../components/`).

Расхождения:

1. `Checkbox` рисует рамку 2 dp по боксу 24, из-за чего поле выглядит крупнее и
   тоньше макета: в Figma внутри 24 есть паддинг 2 и поле 20×20, рамка идёт по
   полю.
2. `Checkbox` в `disabled` берёт `neutralMuted` (`#e5e5e5`) для фона и рамки, а
   макет — `state-props/disable-bg` (`#f5f5f5`) и `outline/default`; галочка при
   `disabled` остаётся `brand/on-brand` вместо `state-props/disable-сontent`.
3. `Switch` в `disabled` красит трек `neutralMuted` вместо `state-props/disable-bg`,
   а кружок остаётся `background/surface/01`: в светлой теме он почти сливается с
   `#f5f5f5`, в тёмной — `#111014` на `#1c1b20`, то есть кружка практически не видно.
   В макете кружок — `semantic/static/light` (белый в обеих темах), у disabled —
   `state-props/disable-сontent` (`#cdcdcd`).

## Что зафиксировано в Figma

### `checkbox` (`6992:33933`)

| Вариант | Поле 20×20 | Галочка 16 |
|---|---|---|
| `selected=no, disabled=no, error=no` | рамка 2 dp `semantic/outline/default` `#e5e5e5`, без заливки | — |
| `selected=yes, disabled=no` | заливка `semantic/brand/default` `#c9f938`, рамка `semantic/background/none` (alpha 0) | `semantic/brand/on-brand` `#111014` |
| `selected=yes, disabled=yes` | заливка `semantic/state-props/disable-bg` `#f5f5f5`, рамка alpha 0 | `semantic/state-props/disable-сontent` `#cdcdcd` |
| `selected=no, disabled=yes` | заливка `#f5f5f5`, рамка `semantic/outline/default` | — |
| `selected=no, disabled=no, error=yes` | рамка 2 dp `semantic/support/error/hard` `#da2017` | — |

- Внешний бокс 24×24, `core` с паддингом 2, поле `wrapper` 20×20, радиус 4,
  рамка 2 dp `INSIDE`.
- Галочка — иконка 16 (глиф 12×9).
- Комбинации `error=yes` с `selected=yes` или `disabled=yes` в наборе нет.

### `switch` (`7121:37238`)

| Вариант | Трек 40×24 | Кружок 20×20 |
|---|---|---|
| `selected=no, disabled=no` | `semantic/neutral/muted` `#e5e5e5` | `semantic/static/light` `#ffffff`, x = +2 |
| `selected=yes, disabled=no` | `semantic/brand/default` `#c9f938` | `#ffffff`, x = +18 |
| `selected=no, disabled=yes` | `semantic/state-props/disable-bg` `#f5f5f5` | `semantic/state-props/disable-сontent` `#cdcdcd`, x = +2 |
| `selected=yes, disabled=yes` | `#f5f5f5` | `#cdcdcd`, x = +18 |

- Паддинг трека 2, радиус 999, теней нет.

## Proposed Solution

### `Checkbox`

- Внешний `Box` 24 dp остаётся областью касания и размером; декоративная плашка —
  вложенный `Box` 20 dp (`CheckboxFieldSize`), на ней заливка, клип r4 и рамка 2 dp.
- Фон: `statePropsDisableBg` (disabled) → `brandDefault` (selected) →
  `Color.Transparent`.
- Рамка: `outlineDefault` (disabled и пустой) → `brandDefault` (selected).
- Галочка: `brandOnDefault`, у `disabled` — `statePropsDisableText`.
- Сигнатура `Checkbox(selected, onClick, modifier, label, enabled)` не менялась.

### `Switch`

- Трек: `statePropsDisableBg` (disabled) → `brandDefault` (on) → `neutralMuted` (off).
- Кружок: `staticLight` в обычном состоянии, `statePropsDisableText` в `disabled`;
  цвет анимируется вместе с треком.
- Размеры (40×24, кружок 20, отступы 2/18), радиус и гаптика уже совпадали.

## Отклонения от макета

| Что | Figma | Код | Причина |
|---|---|---|---|
| `error=yes` у чекбокса | рамка `support/error/hard` | нет состояния | ни один экран не валидирует чекбокс — backlog 17.1 |
| Рамка выбранного чекбокса | `background/none` (alpha 0) | `brandDefault` 2 dp | тот же цвет, что заливка, — не видно; анимация цвета остаётся |
| Рамка `selected=yes, disabled=yes` | alpha 0 | `outlineDefault` | `#e5e5e5` на `#f5f5f5` — едва заметно — backlog 17.2 |
| Область касания чекбокса | 24 | 24 | меньше рекомендованных 48, как в макете |

## Проверка

- `:core:ui:compileDebugKotlin`, `:app:compileDebugKotlin`,
  `:core:ui:compileDebugAndroidTestKotlin` — BUILD SUCCESSFUL;
  `checkModuleBoundaries` — успешно.
- `ToggleSemanticsAccessibilityTest` (androidTest) не прогонялся: нужен эмулятор.
  Он проверяет роль и `checked`-состояние, которые не менялись.
- Визуального прогона нет (эмулятора нет): чекбокс стал на 2 dp меньше по
  внешнему контуру плашки (24 → поле 20 внутри 24), у disabled — светлее фон и
  серая галочка; кружок свитча теперь белый в обеих темах и серый у disabled.
