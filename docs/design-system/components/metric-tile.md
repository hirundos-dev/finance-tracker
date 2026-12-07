# MetricTile

Компактная плитка-метрика главного экрана: круглый визуал слева, заголовок и
подпись справа. Ширину задаёт вызывающий экран (`Modifier.weight(1f)` в ряду из
двух плиток).

Файл: `feature/overview/.../components/MetricTile.kt`
Figma: плитки 160×72 в ряду `7081:37434` (`7231:85656` — цель, `7081:37442` — умные траты).

## Анатомия

| Элемент | Размер | Отступы |
|---|---|---|
| Плитка | высота 72, радиус 24, фон `backgroundElevated01` | padding 16 |
| Круглый визуал | 40, `CircleShape` (иконка) или кольцо прогресса | зазор 8 до текста |
| Иконка (режим `icon`) | 24 | — |
| Кольцо (режим `progress`) | 40, трек `successMuted`, заполнение `successDefault`, штрих 8 | — |
| Заголовок | 16/24 SemiBold | справа от визуала |
| Подпись | 12/16 | под заголовком |

Обе строки — `maxLines = 1` с `TextOverflow.Ellipsis`.

## Токены

| Роль | Токен |
|---|---|
| Фон плитки | `backgroundElevated01` |
| Фон круга (иконка) | `neutralMuted` |
| Иконка | `textDefault` |
| Кольцо: трек / заполнение | `successMuted` / `successDefault` |
| Заголовок | `textDefault`, `FinanceTypography.h5` |
| Подпись | `textMuted`, `FinanceTypography.caption` |
| Радиус | `Radius.xl` = 24 |
| Тень | `figmaShadow(radius = 32.dp, offsetY = 8.dp, alpha = 0.05f)` |

## Состояния

| Состояние | Поведение |
|---|---|
| Default (есть `onClick`) | Нажимается, ripple по всей плитке |
| Без действия (`onClick = null`) | Плитка статична, ripple нет (блок без данных) |
| Pressed | Ripple только при наличии `onClick` |
| Disabled | Не предусмотрено |
| Selected | Не применимо |
| Empty | Подпись задаёт экран: «Нет целей», «Пока нет операций» |
| Loading | Скелетона нет |
| `progress != null` | Визуал — кольцо общего прогресса по всем целям, `icon` игнорируется |

## Использование

Плитка цели с кольцом общего прогресса:

```kotlin
MetricTile(
    title = stringResource(R.string.overview_tile_goal),
    subtitle = goalsSubtitle,
    progress = overallGoalsProgressValue,
    modifier = Modifier.weight(1f),
    onClick = { navController.navigate(Screen.Goals.route) }
)
```

Плитка без данных с иконкой:

```kotlin
MetricTile(
    title = stringResource(R.string.overview_tile_smart_spending),
    subtitle = stringResource(R.string.overview_tile_smart_spending_empty),
    icon = Icons.Rounded.AutoAwesome,
    modifier = Modifier.weight(1f)
)
```
