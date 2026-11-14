# Дизайн: SegmentedControl — приведение к спеке bs.segmentedControl

Дата: 2026-09-11
Статус: утверждён (brainstorming)

> Геометрия обновлена спекой `2026-11-14-selection-header-design.md`: обойма r16,
> активный сегмент r12, текст `h6` (14/20 SemiBold) в обоих состояниях.

## Контекст и проблема

В приложении есть собственный `SegmentedControl` (`ui/components/SegmentedControl.kt`),
используемый только в Dashboard (`Dashboard.kt:233`, переключатель «Месяцы/Годы»).
Дизайн-система (Figma) содержит спеку компонента `bs.segmentedControl`
(и вложенного `fig.segment`). Текущая реализация не соответствует спеке по
геометрии: высота обёртки авто (~46dp вместо 48dp), внутренний padding
сегмента вертикальный вместо горизонтального, нет обрезки текста в одну строку,
нет ограничения на число сегментов.

Цель: привести существующий компонент в соответствие со спекой по геометрии
и поведению (иконка в сегменте, disabled), сохранив текущие цвета и типографику
(токены проекта), скользящий индикатор и клиентский API-стиль.

## Референс из Figma — ключевые правила

### bs.segmentedControl (обёртка, 9:6456–9:6477)
- Размер 358×48 в демо; высота фиксированная (48dp), ширина до 100% родителя.
- Заливка #E9EBEC (не используем — цвета свои), cornerRadius 9999 (`Radius.full`).
- Padding 4 / 4 / 4 / 4, layout HORIZONTAL, itemSpacing 0.
- Варианты: skeleton=on/off, iconOnly=on/off.

### fig.segment (сегмент, 9:6483–9:6521)
- Размер 64×40 в демо (ширина динамическая по fill, min — size-300, высота
  фиксированная — size-250 → 40dp).
- cornerRadius 9999, padding left/right 8, top/bottom 0, itemSpacing 0.
- Выбранный сегмент — заливка #35373B (не используем — цвета свои),
  невыбранный/disabled — #FFFFFF.
- Доступна 1 строка текста; переполнение — многоточие (ellipsis).
- Комбинация selected=on + disabled=on в Figma отсутствует.

### Пропсы компонента (из спеки)
- Количество сегментов: min 2, max 3. Ширина сегментов задаётся по fill.
- Интерактивный элемент в компоненте — `fig.segment` (в состоянии deselected).
- Компонент может занимать до 100% ширины экрана.
- Badge в текущий объём НЕ входит (отложено, при необходимости — отдельная итерация).

## Решения (утверждены в brainstorming)

- Только геометрия/структура/поведение приводятся к спеке; **цвета и типографика
  остаются текущими** (токены `FinanceTheme.colors`, `FinanceTypography`),
  тёмная/светлая тема работают автоматически.
- Скользящий индикатор (текущая spring-анимация через `animateDpAsState`)
  сохраняется как способ отображения выбранного сегмента.
- API — единый список `data class Segment` (универсальный контракт данных,
  не привязанный к конкретному кейсу). Badge не включаем.
- Внутренние изменения: фикс. высота сегмента 40dp, padding L/R 8,
  `maxLines = 1` + Ellipsis, `require` числа сегментов 2..3.

## Архитектура компонентов

### ui/components/SegmentedControl.kt (переработка)

```kotlin
data class Segment(
    val label: String? = null,   // null => iconOnly (только иконка)
    val icon: ImageVector? = null,
    val enabled: Boolean = true
) {
    init { require(label != null || icon != null) }   // сегмент не может быть пустым
}

@Composable
fun SegmentedControl(
    segments: List<Segment>,     // require(size in 2..3) — правило спеки
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp
)
```

Внутреннее устройство:
- Обёртка: `Box` → `clip(Radius.full)` → `background(backgroundSurface03)` →
  `padding(Spacing.xs)` (4dp) → `onSizeChanged`.
- Индикатор: плавающая пилюля `neutralDefault`, `Radius.full`, offset по
  `segmentWidth * selectedIndex` — как сейчас (без изменений).
- Ряд сегментов: `Row` + `weight(1f)` на каждый сегмент.
- Сегмент: `Box` высотой 40dp (`height(40.dp)`), контент по центру:
  - `label != null` → `Row { icon? + Text }`, паддинг L/R 8dp;
  - иконка → обёртка `Icon(imageVector, size = iconSize, tint)` из `Icon.kt`;
  - текст → `label2_strong`/`label2` (по выбору), `maxLines = 1`, `overflow = Ellipsis`,
    цвета `neutralOnDefault`/`textSoft` — без изменений.
- Disabled-сегмент:
  - клик игнорируется (`if (enabled) onSelect(index)`);
  - текст/иконка — `statePropsDisableText`;
  - индикатор на него не переезжает (см. контракт ниже).
- Семантика: `role = Role.Tab`, добавление `selected`/`disabled` —
  `semantics { if (index == selectedIndex) selected() ... }`.
- `MutableInteractionSource` + `indication = null` — как сейчас.

## Контракты и edge-cases

- `require(segments.size in 2..3)` — деление ширины на число сегментов
  (`width / segments.size`) валидно только при непустом списке.
- `require(selectedIndex in segments.indices)` — аналог текущего контракта.
- Выбранный сегмент не может быть disabled: если `selectedIndex` указывает
  на `enabled=false`, индикатор скрывается (не рисуем), текст — disabled-стиль.
  Комбинация selected+disabled в Figma не существует — нарушение контракта,
  а не сценарий.
- `label == null && icon == null` — `init`-проверка в `Segment` выбрасывает
  `IllegalArgumentException`.
- Одна строка текста: `maxLines = 1`, `overflow = TextOverflow.Ellipsis`.
- `iconOnly` (label=null): только иконка по центру, ширины/высоты те же.

## Экраны (wiring)

- **Dashboard.kt:233**: `options = listOf(...)` → `segments = listOf(Segment(label = ...), Segment(label = ...))`;
  `selectedIndex`/`onSelect` без изменений.
- `SegmentedControlPreview` в компоненте — обновить под новый API
  (2–3 сегмента, один с иконкой, один disabled для наглядности).

## Стилизация — маппинг на токены (без изменений)

| Элемент | Токен |
|---|---|
| Обёртка | `backgroundSurface03`, `Radius.full`, padding `Spacing.xs` |
| Индикатор | `neutralDefault`, `Radius.full` |
| Текст выбранного | `label2_strong`, `neutralOnDefault` |
| Текст невыбранного | `label2`, `textSoft` |
| Disabled текст/иконка | `statePropsDisableText` |

Геометрия: сегмент 40dp (фикс.), padding L/R 8dp; иконка `iconSize` (18dp по умолчанию).

## Тестирование

- UI-компонент: unit-тестов на Compose-отрисовку в проекте нет — ограничимся
  сборкой и прогоном существующих тестов.
- Обязательные проверки перед коммитом: `./gradlew testDebugUnitTest`
  и `:app:compileDebugKotlin`.

## Не входит в объём

- Badge в сегментах (отложено).
- Skeleton-вариант обёртки (в приложении нет экранов с загрузкой, где он нужен).
- Цвета и типографику по спеке (#E9EBEC/#35373B, шрифты FIG).
- Замена cтруктуры состояния (данные сегментов передаёт клиент + `selectedIndex`,
  как сейчас).