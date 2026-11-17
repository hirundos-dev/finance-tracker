# Кнопки `button`, `fsu.buttonGroup` и `buttonBar` по Figma

Дата: 2026-11-17

## Context & Problem

В Figma `Palka UI` (`BTkfAm8ZYJXQIAGYTnWWsQ`, страница `Example app`) выделены
три связанных компонента:

- `button` — COMPONENT_SET `6074:10027` (варианты `pending`, `disabled`,
  `skeleton`);
- `ℹ️ fsu.buttonGroup` — COMPONENT_SET `6966:25174` (вариант `vertical=no/yes`);
- `buttonBar` — COMPONENT `6966:25389` (группа + полоса системной навигации).

В коде им соответствует пара `Button` (`core/ui/.../Button.kt`) и `ButtonBar`
(`core/ui/.../ButtonBar.kt`). Сверка выявила расхождения:

1. `Button` держит горизонтальный отступ 24 (`Spacing.lg`), в макете — 16.
2. Зазор между иконкой и подписью — 4 (`Spacing.xs`), в макете — 8.
3. Подпись — `label1_strong` (16/24 **Medium**), в макете **SemiBold** 16/24
   (`h5`).
4. Вторичная кнопка красит текст и иконку в `brandDefault` (лайм на сером), а
   макет — `elements/default` (`#1c1b20` / `#fafafa`).
5. `ButtonBar` в вертикальном режиме даёт 24 по горизонтали вместо 16, а в
   горизонтальном — вообще без горизонтального отступа (кнопки к краям экрана).
6. В горизонтальной группе `ButtonBar` основная кнопка стоит слева, в макете —
   справа (слева вторичная).
7. Лоадер загрузки — круг `height * 0.12` (≈ 6.7 dp), в макете — 24 dp.
8. В горизонтальных шторках (`History` — период, `EditTransactionScreen` — дата)
   кнопки вызывались с `ButtonSize.M` (48 dp), тогда как `button` — 56 dp.

## Что зафиксировано в Figma

### `button` (`6074:10027`)

| Свойство | Значение |
|---|---|
| Размер | 114×56 (в группе тянется по `FILL`) |
| Радиус | 20 (`borderRadius/100`) |
| Padding | `0,16,0,16` |
| Подпись | SemiBold 16/24, `letterSpacing` 0 |
| Иконка | 24, зазор до подписи 8 (`wrapLabel` pad `0,8,0,8`) |
| Заливка | `brand/default` `#c9f938` |
| Текст и иконка | `brand/on-brand` `#111014` |
| `disabled=yes` | `stateProps/disable-bg` `#f5f5f5` + `stateProps/disable-text` `#cdcdcd` |
| `skeleton=yes` | `#f5f5f5`, подписи нет |
| `pending=yes` | заливка и позиции те же, подпись и иконка с `opacity 0`, сверху `loader` 24×24 |
| Тень | `DROP_SHADOW` с `alpha 0` — визуально её нет |

Варианта «вторичная» в самом компоненте нет: в `fsu.buttonGroup` это тот же
`button` с переопределённой заливкой — `neutral/muted` (`#e5e5e5` / `#1c1b20`),
подпись и иконка — `elements/default` (`#1c1b20` / `#fafafa`).

### `fsu.buttonGroup` (`6966:25174`)

- `vertical=no`: 358×56, HORIZONTAL, зазор 8, обе кнопки `FILL` (по 175);
  слева вторичная, справа основная.
- `vertical=yes`: 358×120, VERTICAL, зазор 8, кнопки `FILL` по ширине; сверху
  основная, снизу вторичная.
- Контейнер группы без padding: 16 по горизонтали появляется только в инстансе
  внутри `buttonBar`.

### `buttonBar` (`6966:25389`)

- 390×88 = `wrapperContent` 390×72 (padding `8,0,8,0`) + `navigation-bar` 390×16
  (полоса системного жеста: `indicator` 72×2, r1.5).
- Внутри `wrapperContent` — инстанс `fsu.buttonGroup` с padding `0,16,0,16` и
  зазором 8.
- Собственной заливки нет — бар прозрачный.

## Proposed Solution

### `Button`

- `ButtonSize.M`/`L` — типографика `FinanceTypography.h5` (16/24 SemiBold).
  `S` (40 dp) остаётся `label2_strong`: в компоненте такого размера нет.
- Padding содержимого — `Spacing.md` (16) по горизонтали.
- Зазор «иконка → подпись» — `Spacing.sm` (8).
- `ButtonVariant.SECONDARY` — `contentColor = textDefault` вместо
  `brandDefault`; фон уже `neutralMuted`, `disabled`/`skeleton` уже берут
  `statePropsDisableBg/Text`, `PRIMARY` — `brandDefault` + `brandOnDefault`.
- `isLoading` — `CircularProgressIndicator` 24×24 (было `height * 0.12`),
  `strokeWidth` 2 dp остаётся: в макете это статичный круг 21 dp без толщины
  обводки.
- Радиус (`Radius.btn` = 20), высота `L` = 56, отсутствие тени — уже совпадали.

### `ButtonBar`

- Вертикальный режим: `padding(horizontal = Spacing.md, vertical = Spacing.sm)`
  (было 24 по горизонтали), зазор 8 — без изменений.
- Горизонтальный режим: добавлен `horizontal = Spacing.md`; порядок — вторичная
  слева, основная справа (как `vertical=no`).
- `BarBackground`, `BarOrientation` и сигнатура не менялись.

### Вызовы

`History.kt` (шторка периода) и `EditTransactionScreen.kt` (шторка даты):
`ButtonSize.M` → `ButtonSize.L`, чтобы кнопки в горизонтальном баре были 56 dp
как в `buttonBar`.

## Отклонения от макета

| Что | Figma | Код | Причина |
|---|---|---|---|
| Полоса `navigation-bar` 16 dp | часть `buttonBar` | нет | системный жест, а не контент — backlog 16.2 |
| Заливка бара | прозрачная | `BarBackground.SEMI_TRANSPARENT` по умолчанию в экранах | полупрозрачный бар над скроллом — backlog 16.1 |
| Размеры `S` 40 / `M` 48 | только 56 | 40 / 48 / 56 | вне `buttonBar` остались кнопки 48 — backlog 16.3 |
| `pending` (лоадер) | круг 21 dp, толщина не задана | 24 dp, обводка 2 dp | backlog 16.4 |
| `skeleton` | статичный `#f5f5f5` | `#f5f5f5` + `shimmer()` | анимация из прежней реализации — backlog 16.4 |

## Проверка

- `:core:ui:compileDebugKotlin`, `:feature:transactions:compileDebugKotlin`,
  `:app:compileDebugKotlin` — BUILD SUCCESSFUL.
- `testDebugUnitTest checkModuleBoundaries -x :core:ui:testDebugUnitTest` —
  **587/0** (55 suite), границы модулей — успешно.
- Визуального прогона нет (эмулятора нет): кнопки в барах стали 56 dp и 16 по
  горизонтали, вторичная — с тёмным текстом, подпись — SemiBold, иконка в 8 dp
  от подписи.
