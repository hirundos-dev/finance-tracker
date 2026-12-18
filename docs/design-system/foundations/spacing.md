# Шкалы размеров (`numbers`)

> **Внимание.** Суффикс в имени токена — это **индекс, а не значение**.
> `spacing/120` = 24 dp, а не 120. Шкала построена как `индекс ÷ 5 = dp`
> (для прозрачности — `индекс ÷ 5 = процент`). Единственное исключение —
> `borderRadius/110` = 24. Не генерируй Kotlin-константы из имён.

Коллекция `numbers`, 75 переменных в пяти группах. В Kotlin — `Spacing` и `Radius`
(`core/designsystem/.../tokens/Spacing.kt`), плюс при необходимости `Dp` из палитры
напрямую из `spacing`.

## Что из этого есть в Kotlin

`Spacing` и `Radius` — не полная копия шкал, а t-shirt-подмножество:

```kotlin
Spacing.xs = 4   // spacing/20
Spacing.sm = 8   // spacing/40
Spacing.ms = 12  // spacing/60
Spacing.md = 16  // spacing/80
Spacing.lg = 24  // spacing/120
Spacing.xl = 32  // spacing/160

Radius.xs = 4    // borderRadius/20
Radius.sm = 8    // borderRadius/40
Radius.md = 12   // borderRadius/60
Radius.lg = 16   // borderRadius/80
Radius.btn = 20  // borderRadius/100 (алиас buttons)
Radius.xl = 24   // borderRadius/110
Radius.full = 999 // borderRadius/round
```

Остальные значения (`28`, `40`, `48`, `56`, `64`, `80`, `96`, `128`…) в коде
пишутся как `N.dp` на месте. Новые t-shirt-константы добавляются только когда
значение повторяется минимум в трёх местах, иначе это преждевременная абстракция.


## spacing

| Токен | dp | Токен | dp |
|---|---|---|---|
| `spacing/none` | 0 | `spacing/120` | 24 |
| `spacing/10` | 2 | `spacing/140` | 28 |
| `spacing/20` | 4 | `spacing/160` | 32 |
| `spacing/40` | 8 | `spacing/180` | 36 |
| `spacing/50` | 10 | `spacing/200` | 40 |
| `spacing/60` | 12 | `spacing/240` | 48 |
| `spacing/80` | 16 | `spacing/280` | 56 |
| `spacing/100` | 20 | `spacing/320` | 64 |
| `spacing/400` | 80 | `spacing/480` | 96 |
| `spacing/640` | 128 | `spacing/negative40` | −8 |
| `spacing/negative120` | −24 | | |

## borderRadius

| Токен | dp | |
|---|---|---|
| `borderRadius/none` | 0 | |
| `borderRadius/20` | 4 | |
| `borderRadius/40` | 8 | |
| `borderRadius/60` | 12 | |
| `borderRadius/80` | 16 | |
| `borderRadius/100` | 20 | |
| `borderRadius/110` | 24 | **аномалия**: по шкале было бы 22 |
| `borderRadius/160` | 32 | |
| `borderRadius/round` | 999 | «таблетка» |
| `borderRadius/buttons` | 20 | алиас на `borderRadius/100` |

## borderWidth

| Токен | dp |
|---|---|
| `borderWidth/none` | 0 |
| `borderWidth/5` | 1 |
| `borderWidth/10` | 2 |
| `borderWidth/15` | 3 |
| `borderWidth/buttons` | 1 (алиас на `borderWidth/5`) |

## opacity

| Токен | % | Токен | % |
|---|---|---|---|
| `opacity/none` | 0 | `opacity/150` | 30 |
| `opacity/20` | 4 | `opacity/200` | 40 |
| `opacity/40` | 8 | `opacity/250` | 50 |
| `opacity/50` | 10 | `opacity/300` | 60 |
| `opacity/60` | 12 | `opacity/350` | 70 |
| `opacity/80` | 16 | `opacity/400` | 80 |
| `opacity/100` | 20 | `opacity/450` | 90 |
| `opacity/500` | 100 | | |

## size

Размеры иконок, аватаров, иллюстраций — не отступы.

| Токен | dp | Токен | dp | Токен | dp |
|---|---|---|---|---|---|
| `size/5` | 1 | `size/160` | 32 | `size/320` | 64 |
| `size/10` | 2 | `size/180` | 36 | `size/340` | 68 |
| `size/20` | 4 | `size/200` | 40 | `size/360` | 72 |
| `size/40` | 8 | `size/220` | 44 | `size/380` | 76 |
| `size/80` | 16 | `size/240` | 48 | `size/400` | 80 |
| `size/100` | 20 | `size/260` | 52 | `size/480` | 96 |
| `size/120` | 24 | `size/280` | 56 | `size/600` | 120 |
| `size/140` | 28 | `size/300` | 60 | `size/640` | 128 |
| | | | | `size/2560` | 512 |

## Долг макета

- `borderRadius/110` = 24 ломает правило «÷5». Если значение нужно в коде — брать 24,
  а не 22, и не считать шкалу линейной.
- В `numbers` нет вертикальных ритмов/высот строк — line-height живёт в типографике.
