# Пончик → Лидерборд в `CategoryTransactionsScreen` (v3)

## Контекст и проблема

Пончик v2 (кольцо + чипы, коммиты `d98cac2`–`6012c73`) показал на устройстве недостатки:

1. **Текст не влезает** — чип в `FlowRow` сам определяет ширину (точка + label + сумма), `label` без `weight(1f)` не сжимается; при длинном названии чип уходит за край и обрезается.
2. **Белая подложка чипов** (`backgroundElevated02`, пилюля `RoundedCornerShape(50)`) смотрится лишней.
3. **Кольцо не несёт информации** — читается только лидерборд (кто/что и на сколько); сам вклад пончика декоративный.

Решение: убрать кольцо и чипы, оставить в том же Card-блоке **ранжированный лидерборд** — номер места (1., 2., 3. …), название примечания, сумма справа.

## Утверждённые решения (брифинг)

1. **Формат строки** — ранг (номер места) + название + сумма. Цветные точки и фоны чипов убираются.
2. **Заголовка блока нет** — просто строки между итогом и списком операций.
3. **Card-блок остаётся** (`backgroundElevated01`, `RoundedCornerShape(24.dp)`, `elevationShadow(ElevationLevel.SMALL)`) — согласован с карточками списка; логика маски не меняется.
4. **«Другое»** — последняя строка, **без номера** (остаток, не место; левее — отступ той же ширины), сумма показывается.
5. **Агрегатор** `aggregateNoteBuckets` и `NoteBucket(label, amount, isOther)` (частотная группировка v2) **не меняются**.

## Требования к UI

### Макет строки

```
Row (fillMaxWidth, padding vertical 4.dp, clearAndSetSemantics)
├─ ранг: Text "1" | Spacer(width 24.dp) если rank == null (Другое)
├─ Spacer(width 8.dp)
├─ название: Text (label2, textDefault, maxLines = 1, Ellipsis, Modifier.weight(1f))
├─ Spacer(width 8.dp)
└─ сумма: Text (formatMoney(amount), style = label2_strong, color = textSoft)
```

- Ранг — `label2_strong`, `textSoft`, `maxLines = 1`, **фиксированная ширина 24.dp** для выравнивания (`label2_strong` + ранг «1»/«12»). Отсчёт с 1; «Другое» — `null` (не рендерим текст, отступ сохраняем).
- Название получает `weight(1f)` — **текст физически не может выйти за экран**: сумма фиксирована справа, название занимает остаток с ellipsis.
- «Другое» — last row за счёт порядка в `buckets` (агрегатор его возвращает последним).
- A11y: `clearAndSetSemantics { contentDescription = ... }` на строке. Формат: ранг, если есть — `"$rank, $label, $sum"`; «Другое» — `"$label, $sum"` (сумма через `formatMoney`).
- Между рангом/названием и названием/суммой — отступы `8.dp`.

### Блок

- Заменяется содержимое Card: вместо `DonutChart` + `FlowRow` чипов — столбец `LeaderboardRow` (по одной строке на `NoteBucket`).
- Условие показа (`!masked && buckets.size >= 2`) и скрытие при face-down — **без изменений** (вычисляется на месте вызова).
- Строка не кликабельна.

### Переименования (семантика после удаления кольца)

- `DonutCard` → `LeaderboardCard` (или `BucketsCard`), аргументы те же (`buckets: List<NoteBucket>`, `otherLabel: String`).
- `DonutLegendRowData` → `LeaderboardRowData(rank: Int?, label: String, amount: Double)` (без `color`/`share`).
- `DonutLegendChip` → `LeaderboardRow`.

### Удаление мёртвого кода

- В `screens/CategoryTransactionsScreen.kt`: убрать вызов `DonutChart`, импорты `DonutChart`, `DonutSegmentPalette`, `DonutNeutralColor`, `FlowRow`/`ExperimentalLayoutApi`/`Arrangement` (после удаления чипов), `CircleShape`/`clip`/`background` — если после правки не используются; `totalAbs` и `paletteIndex` больше не нужны. Если после удаления `FlowRow` флаг аннотации нигде не нужен, убрать и `@file:OptIn(ExperimentalLayoutApi::class)` (иначе остаётся предупреждение без ошибки).
- В `ui/components/DonutChart.kt`: удалить `DonutSegmentPalette` и `DonutNeutralColor` (использовались только в `CategoryTransactionsScreen`; на Дашборде палитра не используется — проверено grep). `DonutChart` сам остаётся (использует Дашборд, `Dashboard.kt:219`).

### Строки

- Новых строк нет. Существующие (`donut_other` = «Другое») остаются.

## Реализация (карта изменений)

1. `screens/CategoryTransactionsScreen.kt` — правка блока `DonutCard` (замена содержимого, структура строки, переименования, чистка импортов).
2. `ui/components/DonutChart.kt` — удаление палитры и нейтрального цвета.
3. `Dashboard.kt` — **не трогаем** (компилируется с `DonutChart` как есть; `int`-импорты не упоминают палитру).

## Тесты

- Unit-тесты не меняются: `NoteBuckets`/`aggregateNoteBuckets` не трогаются, новых чистых функций нет. Существующий набор (132 теста) должен остаться зелёным.
- Проверка: `:app:compileDebugKotlin` BUILD SUCCESSFUL + `:app:testDebugUnitTest` зелёный.
- Визуальная проверка (выравнивание ранга, ellipsis длинных названий, «Другое» без номера) — на устройстве пользователя.

## Вне скоупа

- Дашборд (`AllCategoriesPieChart`/`DonutChart`) — остаётся как есть.
- Клики/свайпы по строкам, ссылки на список операций.
- Ранжирование по «Другое» (сознательно без номера).
- Изменения агрегатора и стоп-слов.

## Риски

- **Переименования** строк в экране — компилятор отловит все ссылки (файл один). Мелочь.
- **Удаление палитры из `DonutChart.kt`** — если где-то ещё используются `DonutSegmentPalette`/`DonutNeutralColor` (проверено: только категория) — компиляция упадёт, безопасно.
- **Эллипсис длинного названия** — на широких суммах название может сильно сжиматься; это ожидаемое поведение лидерборда.
- Визуальная проверка на устройстве — пользователем (после сборки).

## Acceptance criteria

- [ ] В категории вместо кольца+чипов — лидерборд: строки «ранг — название — сумма», без точек и фонов.
- [ ] «Другое» последним, без номера, с суммой.
- [ ] Длинное название обрезается ellipsis, сумма всегда видна целиком.
- [ ] `donut_*` агрегатор не менялся; Дашборд не менялся; маска/условие показа без изменений.
- [ ] `DonutSegmentPalette`/`DonutNeutralColor` удалены и нигде не используются.
- [ ] `compileDebugKotlin` + `testDebugUnitTest` зелёные (132 теста).