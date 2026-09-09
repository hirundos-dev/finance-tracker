# Универсальный аккордеон `AccordionItem` — дизайн

Дата: 2026-09-09. Статус: предложен (brainstorming), требует подтверждения.

## Context & Problem

Строка-заголовок аккордеона лидерборда категории (`AccordionRow` внутри
`LeaderboardCard` в `CategoryTransactionsScreen.kt`) несёт иконку категории,
которая не добавляет информации: вся группа — операции одной категории, а иконка
в заголовке занимает место. Строки раскрытой группы (`SwipeTransactionRow`) тоже
рисуют иконку категории и собственные боковые отступы 16dp — повтор обоих, раз
группа уже находится в контейнере `Card`.

Дополнительно назревает переиспользование: аккордеон «заголовок + цена + шеврон +
раскрываемый контент» — общий паттерн, который сейчас зашит приватно в экран
категории. Нужен отдельный универсальный компонент.

## Scope

- Только экран категории (лидерборд). Поиск, цель, история — без изменений.
- Новый компонент в `ui/components/` с generic API.
- `SwipeTransactionRow` получает опциональные параметры для скрытия иконки и отступов.
- Агрегация `NoteBuckets` не меняется.

## Проектные решения

1. **Stateless компонент** `ui/components/AccordionItem.kt`. Состояние раскрытости
   вынесено наружу (state hoisting, UDF): несколько групп могут быть раскрыты
   одновременно, раскрытость переживает ротацию (`expandedKeys` через
   `listSaver` в `LeaderboardCard` — существующий механизм сохраняется).
2. **Иконка в заголовке убирается полностью** (`catIcon`/`catColor` из
   `AccordionRow` исчезают — в экране категории они больше не нужны).
3. **Строки внутри аккордеона** — без иконки и без боковых отступов: контейнер
   `Card` уже даёт 16dp по краям. Достигается новыми параметрами `SwipeTransactionRow`
   с дефолтами, сохраняющими текущий вид в поиске/цели/истории.
4. **Маска приватности** — ответственность компонента: сумма заголовка рендерится
   через `MaskedAmountText`; при `masked = true` TalkBack-описание суммы
   подменяется `privacy_amount_placeholder`.
5. **Мгновенное раскрытие**: без анимаций, замена иконки `ExpandMore`/`ExpandLess`.

## API компонента

```
@Composable
fun AccordionItem(
    title: String,
    value: String,                  // уже отформатированная сумма
    masked: Boolean = false,
    expanded: Boolean,
    onToggle: () -> Unit,
    expandDesc: String,
    collapseDesc: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
)
```

Заголовок — `Row` с `toggleable(value = expanded, role = Button, onValueChange =
onToggle)`:

- `Column(Modifier.weight(1f))`:
  - `Text(title, style = h4, color = textDefault, maxLines = 1, ellipsis)`
  - `MaskedAmountText(value, masked, style = h3, color = textDefault)`
- Шеврон справа: `ExpandLess` если раскрыт, иначе `ExpandMore`, tint = `textSoft`.

A11y заголовка: `contentDescription = "$title, ${value или placeholder при маске}"`,
`stateDescription = Свернуть/Развернуть`.

Под заголовком при `expanded = true` выводится `content()` (паддинги внутри
задают сами строки).

## Изменения в `SwipeTransactionRow`

Два опциональных параметра (дефолты сохраняют текущее поведение):

- `showIcon: Boolean = true` — при `false` иконка категории не рисуется;
- `horizontalPadding: Dp = 16.dp` — заменяет зашитые `startPadding/endPadding`
  в `UniversalCell` (механика `UniversalCell` не меняется, просто проброс значения).

Внутри аккордеона: `showIcon = false`, `horizontalPadding = 0.dp`.
Поиск/цель/история вызывают как раньше.

## Изменения в `CategoryTransactionsScreen.kt`

- Удалить приватный `AccordionRow` (+ параметры `catIcon`, `catColor` из вызова —
  в экране больше не нужны). `categoryVisuals` в вызове `SwipeTransactionRow`
  остаётся: при `showIcon = false` иконка не рисуется, но параметр требуется
  API (менять его на `nullable` не будем — минимальность).
- `LeaderboardCard`: `buckets.forEach` → `AccordionItem(title = bucket.label,
  value = formatMoney(bucket.amount), masked, expanded = key in expandedKeys,
  onToggle = { … })` с `content = { bucket.transactions.forEach {
  SwipeTransactionRow(…, showIcon = false, horizontalPadding = 0.dp) } }`.
- Логика `expandedKeys` (`rememberSaveable` + `listSaver`) сохраняется без изменений.
- Свайп-действия Edit/Delete (`SwipeButtonLayoutBase`) сохраняются.

## Edge cases

- Пустые группы: гвард `buckets.isNotEmpty()` остаётся на месте.
- Одна группа / маска активна: аккордеон показывается (как в v2).
- Длинный заголовок: ellipsis.
- Несколько раскрытых одновременно: поддерживается.
- Ротация: раскрытость восстанавливается из `listSaver`.

## Тестирование

- Чистые композаблы юнит-тестами не покрываются (конвенция проекта).
- Проверка: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (ожидаем те же
  136 зелёных — логика не меняется).
- Визуальная проверка на устройстве — чек-лист backlog 9.19.

## Компромиссы и риски

- Универсальность ограничена «заголовок + цена + контент» (без иконки в API;
  иконка остаётся возможностью `content`-слота, если понадобится позже).
- Исчезает цветовая опора категории в аккордеоне (иконка с цветным фоном).
  При необходимости вернуть — маленькая отдельная задача.
- Не тестируется на эмуляторе (нет в среде) — только на устройстве.