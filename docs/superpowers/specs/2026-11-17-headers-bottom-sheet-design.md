# Заголовки `header-h*` и шторка `bottomSheet` по Figma

Дата: 2026-11-17

## Context & Problem

Сверка `:core:ui` с файлом Figma `Palka UI` (`BTkfAm8ZYJXQIAGYTnWWsQ`, страница
`Example app`) показала два расхождения:

1. В дизайн-системе четыре уровня заголовков — COMPONENT_SET `header-h1`
   (`7121:36796`), `header-h2` (`7121:36824`), `header-h3` (`7121:36839`),
   `header-h4` (`7121:36854`), — а в коде был только `AppHeaderH1` с подписью и
   иконкой. Остальные экраны рисовали заголовки «руками» через
   `FinanceTypography.h1..h4` и сами выбирали цвет, зазор до подписи и выравнивание.
2. `UniversalBottomSheet` использовал два токена вне палитры
   (`ColorPrimitives.SheetBody` `#F7F7F7`, `SheetHandle` `#E9EBEC`) и не
   воспроизводил анатомию `bottomSheet` (`6966:25529`): обводку 1 dp, зону
   хэндла 20 dp, скругление полоски, цвет заголовка и отступы `panelHeader`.

## Что зафиксировано в Figma

### `header-h1`…`header-h4`

Общая анатомия (вариант `skeleton=no`): вертикальный блок `title` + опциональная
подпись, справа опциональный слот `rightElement` (INSTANCE_SWAP).

| Уровень | Название | Подпись | Зазор до подписи | Сдвиг иконки сверху |
|---|---|---|---|---|
| `h1` | SemiBold 28/32 | Regular 16/24 (`label1`) | 4 | 6 |
| `h2` | SemiBold 24/32 | Regular 16/24 (`label1`) | 4 | 6 |
| `h3` | SemiBold 20/28 | Regular 14/20 (`body2`) | 2 | 4 |
| `h4` | SemiBold 18/24 | Regular 14/20 (`body2`) | 2 | 0 |

- Название — `semantic/elements/default`, подпись — `semantic/elements/soft`.
- Иконка — 24, кнопка в обёртке `wrapRight` шириной 36 (иконка 24 + правый
  отступ 12), то есть правый край иконки совпадает с правым краем компонента.
  Инстансы шириной 328 в Figma выходят за пределы фрейма 360 — это дефект
  инстансов, а не эталон; в коде иконка стоит flush-right.
- Сдвиг иконки сверху выравнивает её по строке названия, а не по всему блоку с
  подписью.

### `bottomSheet` (`6966:25529`)

Свойства: SLOT `↳ slot`, BOOLEAN `overlay` (по умолчанию false), BOOLEAN
`footer` (по умолчанию true).

- Тело `bottomSheetBody`: скругление сверху 24, снизу 0, фон
  `semantic/background/surface/01` (light `#fafafa`, dark `#111014`), обводка
  1 dp `semantic/overlay/static-light/mute` (white 16%), `strokeAlign=INSIDE`.
- Хэндл: зона 20 dp, полоска 32×4 с радиусом 999 на `semantic/neutral/muted`
  (light `#e5e5e5`, dark `#1c1b20`).
- `panelHeader`: padding `0,4,0,16` (верх 0, право 4, низ 0, лево 16); `wrapperLeft`
  padding `8,0,16,0` — текст начинается с x = 16 и с y = 8, то есть заголовок не
  прижат к низу, как казалось по сумме отступов; заголовок `h2` 24/32 SemiBold;
  кнопка закрытия 48×48 прижата к верху (y = 0) и к правому краю с отступом 4,
  padding 12, внутри круг 24 на `semantic/neutral/muted` с крестиком 11×11
  `semantic/elements/default`. Итоговая высота строки — 56.
- Content: горизонтальные и нижний отступы 16.
- `overlay` — затемнение на весь экран, `footer` — кнопки внизу.

## Proposed Solution

### Заголовки

`core/ui/.../components/AppHeader.kt` (переименован из `AppHeaderH1.kt`):

- приватный `AppHeader(title, headingStyle, subheadingStyle, contentGap,
  modifier, subtitle, trailingIcon, onTrailingClick)` — вертикальный `Column`
  с `Arrangement.spacedBy(contentGap)`, внутри `Row` (`Alignment.Top`,
  `SpaceBetween`), заголовок `weight(1f)` цвета `textDefault`, справа
  `IconButton` 24 с готовой иконкой, под ним подпись цвета `textSoft`;
- публичные `AppHeaderH1`…`AppHeaderH4` с одинаковой сигнатурой
  (`title`, `modifier`, `subtitle`, `trailingIcon`, `onTrailingClick`), которые
  задают типографику, зазор и уровень.

Иконка передаётся готовой (`@Composable () -> Unit`), чтобы вызывающий сам
задавал `contentDescription`; это сохраняет сигнатуру прежнего `AppHeaderH1`.

Сдвиг иконки сверху не воспроизводится: `IconButton` Material3 держит область
касания 48 dp и игнорирует `size(24)`, поэтому иконка всё равно встаёт ниже
строки названия. Точное выравнивание — backlog 15.4.

### Шторка

- `SemanticColors` теряет `backgroundSheetBody` / `backgroundSheetHandle`;
  `ColorPrimitives` — `SheetBody` / `SheetHandle`. Тело красится
  `backgroundSurface01`, хэндл и подложка крестика — `neutralMuted`.
- `UniversalBottomSheet`: `sheetShape` вынесен в переменную, обводка 1 dp
  `alphaWhiteMuted` по той же форме, зона хэндла 20 dp, полоска 32×4 с
  `Radius.full`.
- `PanelHeader` больше не красит фон (его задаёт тело шторки), отступ строки —
  `start 16`, `end 4`, `top 0`, `bottom 8` (`Spacing.md/xs/0/sm`), высота 56;
  крестик — на `neutralMuted`.
- Заголовок рисуется `FinanceTypography.h2` и остаётся `textDefault`: Figma
  привязывает его к `brand/on-brand` (`#111014` в обеих темах), что в тёмной
  теме невидимо на `#111014` — это ошибка макета, backlog 15.1.
- `footer` и `overlay` не добавляются в API: в приложении футер — это
  `ButtonBar` внутри content (геометрия совпадает с макетом), `overlay` —
  scrim `ModalBottomSheet` (backlog 15.2).
- Content bottom остаётся 16; с футером `ButtonBar` (8) сумма даёт 24 как в
  макете, без футера расходится на 8 (backlog 15.3).

### Миграция

На `AppHeader*` переведены: `History.kt` («История», h2), `Dashboard.kt`
(«Категории», h3), `RecentTransactionsCard.kt` (заголовок, h3),
`CashbackCard.kt` (заголовок + сводка/пустое описание, h4),
`BackupScreen.kt` («Управление данными», h4), `AddTransaction.kt` и
`EditTransactionScreen.kt` («Категория», h4), `WizardSectionTitle`
(`CashbackWizardUi.kt`, h4), `AddCashbackScreen.kt` (счётчик выбранных, h4).

Не мигрированы: `Dashboard.kt` «Недавние операции» (справа текстовая ссылка
«Показать все», а не иконка) и `GoalTransactionsScreen.kt` (имя цели внутри
строки с аватаром) — backlog 15.5.

## Отклонения от макета

| Что | Figma | Код | Причина |
|---|---|---|---|
| Заливка тела шторки | `background/surface/01` | `backgroundSurface01` | совпадает |
| Заголовок шторки | `brand/on-brand` `#111014` | `textDefault` | в тёмной теме невидим — backlog 15.1 |
| Сдвиг иконки в заголовке | 6 / 6 / 4 / 0 | 0 | 48 dp touch target `IconButton` — backlog 15.4 |
| Футер шторки | свойство `footer` | `ButtonBar` в content | геометрия совпадает — backlog 15.2 |
| Content bottom без футера | 24 | 16 | backlog 15.3 |
| Ссылка «Показать все» | слот `rightElement` | не мигрировано | нужен текстовый слот — backlog 15.5 |

## Проверка

- `:core:designsystem:compileDebugKotlin`, `:core:ui:compileDebugKotlin`,
  `:app:compileDebugKotlin` — BUILD SUCCESSFUL.
- `testDebugUnitTest` — **587/0** (61 suite) без `:core:ui`; отдельно
  `:core:ui:testDebugUnitTest` (пользовательский `CropGeometryTest.kt` временно
  убран) — **17/0** (4 suite).
- `checkModuleBoundaries` — успешно.
- JDK: `C:\Program Files\Android\Android Studio1\jbr` (21.0.10); `JAVA_HOME` и
  PATH в системе не заданы, прежний JBR по основному пути битый (нет
  `lib\jvm.cfg`).
- Визуальный прогон не делался: нет эмулятора. После его появления — экраны
  «История», «Дашборд», карточки «Недавние операции» и «Кешбэк», визард
  кешбэка, «Управление данными», формы транзакции и все три шторки (период,
  тип, дата).
