# ActionCard

Широкая карточка-строка для блоков «Активные задачи» и «Ближайшие события».
Пока статична: данных для этих блоков нет, нажатие ничего не делает.

Файл: `feature/overview/.../components/ActionCard.kt`
Figma: строка 328×76 внутри `Frame 215` (`7081:37409`).

## Анатомия

| Элемент | Размер | Отступы |
|---|---|---|
| Карточка | `fillMaxWidth`, высота 76, радиус 20 | горизонтальный padding 16 |
| Круг иконки | 40, `CircleShape` | — |
| Иконка | 24 | — |
| Текстовая колонка | `weight` не задан | зазор 12 от круга |
| Заголовок | 16/24 SemiBold | — |
| Подпись | 14/20 | сразу под заголовком |

Обе строки — `maxLines = 1` с `TextOverflow.Ellipsis`.

## Токены

| Роль | Токен |
|---|---|
| Фон карточки | `backgroundElevated01` |
| Фон круга | `neutralMuted` |
| Иконка | `textDefault` |
| Заголовок | `textDefault`, `FinanceTypography.h5` |
| Подпись | `textSoft`, `FinanceTypography.body2` |
| Радиус | `Radius.btn` = 20 |

## Состояния

| Состояние | Поведение |
|---|---|
| Default | Иконка + заголовок + подпись |
| Pressed | Нет: карточка не кликабельна |
| Disabled | Не применимо (нет действия) |
| Selected | Не применимо |
| Empty | Подпись-заглушка: «Пока нет задач» / «План на {месяц}» |
| Loading | Скелетона нет |

Когда у блоков появятся данные и переходы, добавится параметр `onClick`
по образцу `MetricTile` — отдельной задачей, вместе с содержимым.

## Использование

```kotlin
ActionCard(
    title = stringResource(R.string.overview_active_tasks),
    subtitle = stringResource(R.string.overview_active_tasks_empty),
    icon = Icons.Rounded.TaskAlt
)
```
