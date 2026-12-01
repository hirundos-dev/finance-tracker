# Тени

В Figma это effect styles. Геометрия одна на все уровни: смещение **y = 8**,
spread 0, цвет `#393939`; отличаются только blur и alpha. В тёмной теме те же стили
существуют, но с alpha = 0 — тень выключена.

| Стиль (light) | Стиль (dark) | y | blur | alpha | Когда |
|---|---|---|---|---|---|
| `light/none` | `dark/none` | 0 | 0 | 0 | плоскости, без подъёма |
| `light/shadow-1` | `dark/shadow-1` | 8 | 32 | 5% | карточки на плоскости (виджет баланса) |
| `light/shadow-2` | `dark/shadow-2` | 8 | 40 | 10% | поднятые панели, поповеры |
| `light/shadow-3` | `dark/shadow-3` | 8 | 50 | 15% | модалки, нижние шторки |

## В Kotlin

`ElevationTokens` в `Theme.kt` — это Material-высоты в dp (`small` 2, `medium` 4 …),
они **не** соответствуют этим стилям: у Figma фиксированные dy/blur/alpha. Для экранов
дизайн-системы нужен `Modifier.shadow` с параметрами из таблицы, для тёмной темы — no-op
(сейчас так и сделано в `smallShadow`).

Считать «shadow-1 = elevation 4 dp» нельзя: blur 32 и dy 8 Material сам не соберёт.

Стили перенесены в enum `FigmaShadowStyle` (`Theme.kt`):

```kotlin
enum class FigmaShadowStyle(val radius: Dp, val offsetY: Dp, val alpha: Float) {
    NONE(0.dp, 0.dp, 0f),
    SHADOW_1(32.dp, 8.dp, 0.05f),
    SHADOW_2(40.dp, 8.dp, 0.10f),
    SHADOW_3(50.dp, 8.dp, 0.15f),
}

Modifier.figmaShadow(shape = shape, style = FigmaShadowStyle.SHADOW_1)
```

Модификатор ставится **перед** `clip`/`background`, иначе тень обрежется. В тёмной теме
и при `NONE` он возвращает модификатор без изменений. Токены проверяет
`FigmaShadowStyleTest` в `:core:designsystem`.

Карточки в светлой теме: `backgroundElevated01` (`#FFFFFF`) + `SHADOW_1` — так в макете
сделаны «Настройки», «Уведомления», «Кешбэк» и итоговая настройка кешбэка.

## Долг макета

- В коллекциях **нет** токенов цвета тени: `#393939` лежит в стиле напрямую, не привязан
  к переменной. При смене палитры тень сама не обновится.
