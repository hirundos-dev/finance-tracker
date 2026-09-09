# Аккордеоны лидерборда — отдельная карточка на бакет

Дата: 2026-09-09
Статус: approved
Связанные спецификации: `docs/superpowers/specs/2026-09-09-universal-accordion-item-design.md`

## Context & Problem

Лидерборд экрана категории (заголовок + суммы + шеврон) рендерится как **один** `Card`,
внутри которого `Column(16.dp)` раскладывает все бакеты (`item(key = "leaderboard")` →
`buckets.forEach { AccordionItem(...) }`). Каждый бакет хочет выглядеть самостоятельной
карточкой: каждая группа — отдельный `Card` на свою высоту, с зазором между ними.

## Goal / Solution

Каждый бакет — отдельная карточка как самостоятельный `LazyColumn`-item, визуально с тем же
стилем, что и текущая единая карточка.

## Structure

```
LazyColumn(
    modifier = ...fillMaxWidth().weight(1f),
    contentPadding = PaddingValues(vertical = 8.dp)   // края экрана — как сейчас
    verticalArrangement = Arrangement.spacedBy(12.dp) // зазор между карточками 12dp
) {
    items(buckets, key = { if (it.isOther) "other:$otherLabel" else it.label }) { bucket ->
        LeaderboardCard(bucket = bucket, catVisuals = catVisuals, masked = masked,
            onEdit = onEdit, onDelete = onDelete, modifier = Modifier.fillMaxWidth())
    }
}
```

- `item(key = "leaderboard")` заменяется на `items(buckets, key = ...)`.
- Ключ item совпадает с текущим ключом бакета (`"other:$otherLabel"` для `isOther`, иначе `label`)
  — уникален внутри периода, стабилен для LazyColumn.
- `LeaderboardCard` принимает **один** `bucket` и рендерит ровно один `AccordionItem`.

### LeaderboardCard (сигнатура)

```kotlin
@Composable
private fun LeaderboardCard(
    bucket: NoteBucket,
    catVisuals: CategoryVisuals,
    masked: Boolean,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier
)
```

Тело:
- `Card(shape = RoundedCornerShape(24.dp), colors = backgroundElevated01, elevationShadow SMALL)`
- `Column(Modifier.padding(16.dp))`
  - `var expanded by rememberSaveable { mutableStateOf(false) }`
  - `AccordionItem(title = bucket.label, value = formatMoney(bucket.amount), masked = masked,
    expanded = expanded, onToggle = { expanded = !expanded },
    expandDesc = stringResource(R.string.leaderboard_expand),
    collapseDesc = stringResource(R.string.leaderboard_collapse))`
    - контент: `bucket.transactions.forEach { SwipeTransactionRow(... showIcon = false,
      horizontalPadding = 0.dp, categoryVisuals = catVisuals, swipeState = swipeState, ...) }`

### Состояние

- **Удаляется** общий `expandedKeys` (`SnapshotStateList`) c `listSaver` и параметр `otherLabel`
  у `LeaderboardCard`: на карточку — один `Boolean expanded`, `rememberSaveable`, переживает
  ротацию. Несколько карточек могут быть раскрыты одновременно.
- `swipeState` (эксклюзивный свайп — открытие строки закрывает другие) **поднимается на уровень
  экрана** (`val swipeState = rememberSwipeState()` в `CategoryTransactionsScreen`) и передаётся
  в каждую `LeaderboardCard` параметром — поведение эксклюзивного свайпа сохраняется.
  `swipeState` — единственный на весь экран; не создавать отдельный `swipeState` внутри
  каждой карточки (это сломало бы эксклюзивность свайпа между карточками).

## Blast Zone / Constraints

- Единственный изменяемый файл: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`.
- Не трогаем: `AccordionItem`, `SwipeTransactionRow`, `UniversalCell`, `NoteBuckets`,
  Search/Goal/History экраны, строки `res`.
- Свайп-строки остаются в `Column` внутри карточки, **без `verticalScroll`** — LazyColumn как
  единственный скролл-контейнер (ранее в этом экране уже чинили мёртвый скролл; строки живут
  в LazyColumn-items — здесь ими являются сами карточки).
- Конвенция: композаблы юнит-тестами не покрываются; проверка — `compileDebugKotlin` +
  `testDebugUnitTest` (136/136).

## Risky Assumptions

- Ключи бакетов уникальны внутри периода (агрегация `aggregateNoteBuckets` гарантирует: labels
  уникальны, `other` — единственный). При совпадении ключей LazyColumn бросит исключение на
  дубликат ключа — это не регрессия: раньше ключ использовался в `expandedKeys` так же.
- `rememberSwipeState()` можно вызывать на уровне экрана и передавать в item-композаблы — да,
  это обычное hoisting; его логика не завязана на позицию карточки.

## Acceptance Criteria

1. Каждый бакет лидерборда — отдельная карточка; зазоры 12dp между карточками, отступы краёв 8dp.
2. Раскрытые карточки независимы, несколько открыты одновременно, состояние переживает ротацию.
3. Эксклюзивный свайп работает по-прежнему (вторая открытая строка закрывает первую).
4. Стиль карточки не изменился (24dp, `backgroundElevated01`, SMALL, 16dp внутренний паддинг).
5. Внутри аккордеонов строки без иконок (`showIcon = false`) с `horizontalPadding = 0.dp`.
6. `compileDebugKotlin` OK, `testDebugUnitTest` — 136/136.
7. Визуальная проверка на устройстве (пользователь, backlog 9.19) — не является критерием завершения
   реализации, а подтверждающим шагом перед релизом.