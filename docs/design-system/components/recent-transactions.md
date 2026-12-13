# TransactionRow и RecentTransactionsCard

Строка операции и карточка «Недавние операции» на главном экране.

Файлы:
- `feature/overview/.../components/TransactionRow.kt`
- `feature/overview/.../components/RecentTransactionsCard.kt`

Figma: ячейка `bs.cellTable` 296×72 и карточка 328×348 внутри `Frame 215`
(`7081:37409`).

## Анатомия

### TransactionRow

| Элемент | Размер | Отступы |
|---|---|---|
| Строка | `fillMaxWidth`, высота 72, радиус 20 | без внутреннего padding |
| Плашка иконки | 48, радиус 16, фон `neutralMuted` | — |
| Иконка категории | 24 | — |
| Текстовая колонка | `weight(1f)` | зазор 12 от плашки |
| Заголовок | 16/24 | — |
| Подпись | 14/20 | — |
| Сумма | 16/24 Medium | зазор 8 от колонки |

Заголовок — заметка или категория, подпись — категория. Обе строки обрезаются
многоточием. Сумма форматируется с знаком: доход `+`, расход `−`.

### RecentTransactionsCard

| Элемент | Размер | Отступы |
|---|---|---|
| Карточка | `fillMaxWidth`, радиус 24, фон `backgroundElevated01` | padding 16 |
| Заголовок | 20/28 SemiBold | — |
| Строки | по 72 | сверху 12 от заголовка |
| Кнопка «Все» | высота 48, радиус 16, фон `neutralMuted` | сверху 12 |

Высота при трёх строках — 348: 16 + 28 + 12 + 3×72 + 12 + 48 + 16.

## Токены

| Роль | Токен |
|---|---|
| Фон карточки | `backgroundElevated01` |
| Фон плашки и кнопки «Все» | `neutralMuted` |
| Заголовок строки, сумма, текст кнопки | `textDefault` |
| Подпись строки | `textSoft` |
| Иконка | `textDefault` |
| Заголовок карточки | `FinanceTypography.h4` |
| Заголовок строки | `FinanceTypography.label1` |
| Подпись строки | `FinanceTypography.body2` |
| Сумма | `FinanceTypography.numberL_strong` |
| Кнопка «Все» | `FinanceTypography.h5` |

## Состояния

| Состояние | Поведение |
|---|---|
| Default | Иконка, две строки текста, сумма |
| Pressed | Ripple по строке; на кнопке «Все» — по всей высоте 48 |
| Masked | Сумма размыта (`blurRadius = 8.dp`), семантика `Amount hidden` |
| Длинный текст | Заголовок и подпись обрезаются многоточием |
| Пустой список | `RecentTransactionsCard` не рисуется; решение принимает `OverviewScreen` |
| Одна-две строки | Карточка сжимается по контенту |
| Loading | Скелетона нет |
| Disabled / Selected | Не предусмотрено |

## Использование

Строку отдельно можно переиспользовать, но на главном экране она всегда идёт
внутри карточки:

```kotlin
RecentTransactionsCard(
    transactions = recent,
    masked = masked,
    categoryVisuals = categoryVisuals,
    onSeeAll = { navController.navigate(Screen.History.route) },
    onTransactionClick = { navController.navigate(Screen.EditTransaction(it.id).route) }
)
```
