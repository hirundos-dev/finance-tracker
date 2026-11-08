# MetricTile

Плитка-метрика главного экрана: иконка в круге, заголовок и подпись.
Ширину задаёт вызывающий экран (`Modifier.weight(1f)` в ряду из двух плиток).

Файл: `feature/overview/.../components/MetricTile.kt`
Figma: плитки 160×128 внутри `Frame 215` (`7081:37409`).

## Анатомия

| Элемент | Размер | Отступы |
|---|---|---|
| Плитка | высота 128, радиус 24, фон `backgroundElevated01` | padding 16 |
| Круг иконки | 56, `CircleShape` | — |
| Иконка | 28 | — |
| Заголовок | 16/24 SemiBold | сразу под кругом |
| Подпись | 12/16 | сразу под заголовком |

Высота сходится точно: 16 + 56 + 24 + 16 + 16 = 128. Обе строки — `maxLines = 1`
с `TextOverflow.Ellipsis`.

## Токены

| Роль | Токен |
|---|---|
| Фон плитки | `backgroundElevated01` |
| Фон круга | `neutralMuted` |
| Иконка | `textDefault` |
| Заголовок | `textDefault`, `FinanceTypography.h5` |
| Подпись | `textMuted`, `FinanceTypography.caption` |
| Радиус | `Radius.xl` = 24 |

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

## Использование

```kotlin
MetricTile(
    title = stringResource(R.string.overview_tile_finance),
    subtitle = goalsSubtitle,
    icon = Icons.Rounded.AccountBalanceWallet,
    modifier = Modifier.weight(1f),
    onClick = { navController.navigate(Screen.Goals.route) }
)
```
