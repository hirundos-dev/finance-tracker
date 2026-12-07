# Темы и роли

Две коллекции переменных, по 165 в каждой: `🔆 color-light` (режим `light`) и
`🌑 color-dark` (режим `dark`). Состав одинаковый — 72 примитива `simple/*`,
59 семантических `semantic/*` и 34 дополнительных `additional/*`. Переключение
темы = переключение режима, значения берутся из соответствующей коллекции.

В Kotlin: `LightTheme` / `DarkTheme` (два экземпляра `SemanticColors`), доступ через
`FinanceTheme.colors`. Примитивы и `additional/*` живут отдельно
(`ColorPrimitives` / `AdditionalPalette`) и складываются в семантику и
`categoryPalette`.

## Роли

| Группа | Для чего | Пример |
|---|---|---|
| `elements/*` | цвет контента: текст, иконки | `default` — основной текст, `soft` — второстепенный, `muted` — незначительный |
| `elements/inverted` | контент на инвертированной поверхности | текст на `neutral/default` |
| `neutral/*` | инвертированная поверхность (тёмная карточка в светлой теме и наоборот) | виджет баланса |
| `background/*` | поверхности | `none` — фон экрана, `surface/01..03` — секции, `elevated/01..03` — карточки |
| `outline/*` | границы и разделители | `default`, `soft`, `muted` по убыванию контраста |
| `brand/*` | акцент, кнопки, полоса доходов | `default` — заливка, `hard` — текст/иконка на светлом, `on-brand` — контент на `default` |
| `support/*` | статусы и вторая серия данных | `error`, `success`, `info`, `warning`, `extra` (расходы) |
| `additional/*` | окрашивание сущностей без семантической роли | 17 оттенков × `soft`/`mute`: категории, иконки кэшбэка |
| `state-props/*` | выключенные контролы | `disable-bg`, `disable-сontent` |
| `overlay/*` | полупрозрачные слои | `brand` — акцент 16%, `static-light/*` — белый 90/50/16%, `static-dark/*` — `#111014` 90/50/16% |
| `static/*` | цвета, не зависящие от темы | `light` = `#ffffff`, `dark` = `#1c1b20` |

Правило `elements`: `default` — основной текст, `soft` — второстепенный,
`muted` — незначительный (подписи, плейсхолдеры).

## on-цвета

Не «белый по умолчанию»:

| Токен | light | dark |
|---|---|---|
| `brand/on-brand` | `#111014` | `#111014` |
| `support/error/on-error` | `#1c1b20` | `#1c1b20` |
| `support/success/on-success` | `#1c1b20` | `#1c1b20` |
| `support/warning/on-warning` | `#1c1b20` | `#1c1b20` |
| `support/info/on-info` | `#fafafa` | `#fafafa` |
| `support/extra/on-extra` | `#fafafa` | `#fafafa` |
| `neutral/on-neutral` | `#f5f5f5` | `#111014` |

Контент на `brand/default`, `error/default` и `warning/default` — тёмный, а не белый;
на `info/default` и `extra/default` — светлый. Это уже так в `LightTheme`/`DarkTheme`.

## static vs элементы

`static/light` и `static/dark` не меняются темой. Нужны там, где фон фиксирован:
например, карточка на `neutral/default` (в светлой теме тёмная, в тёмной — серая),
контент на ней берётся из `neutral/on-neutral`, а не из `static/light`.

Если поверхность привязана к семантике (`neutral/*`, `brand/default`), то и контент
на ней — к соответствующему `on-*`. `static/*` — только когда поверхность тоже
статичная.

## Инверсия

`neutral/default` — это пара «поверхность ↔ контент»: светлая тема `#1c1b20` /
`#8e8e8e`, контент на ней `#f5f5f5` / `#111014`. Поэтому виджет баланса не нужно
делать «всегда тёмным» вручную: он инвертируется вместе с темой.
