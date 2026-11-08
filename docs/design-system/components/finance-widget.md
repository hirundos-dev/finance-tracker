# FinanceWidget

Виджет доступной суммы на главном экране: тёмная карточка с суммой, полосой
доходов/расходов и легендой.

Файл: `feature/overview/.../components/FinanceWidget.kt`
Figma: `financeWidget`, `7081:37381`.

## Анатомия

| Элемент | Размер | Отступы |
|---|---|---|
| Карточка | `fillMaxWidth`, высота по контенту (в макете 154) | padding 16, радиус 20 |
| Подпись режима | 12/16 | — |
| Сумма | 28/32 Bold, tracking −1.12 | — |
| Чип переключения | 24, радиус 16 | тач-таргет 48 в правом верхнем углу |
| Полоса | высота 12, сегменты-«таблетки» | зазор 4, сверху 14 |
| Легенда | две колонки `weight(1f)` | зазор 16, сверху 8 |
| Точка легенды | 8, круг | зазор 4 до подписи |

Порядок: подпись → сумма → полоса → легенда. Сумма и легенда используют
`MaskedAmountText`; при маске сумма размывается на 12 dp, суммы легенды — на 8 dp
(значение по умолчанию компонента).

## Токены

| Роль | Light | Dark |
|---|---|---|
| Фон карточки | `neutralDefault` (`gray/900`) | `neutralDefault` (`gray/500`) |
| Основной текст | `neutralOnDefault` (`gray/100`) | `neutralOnDefault` (`gray/999`) |
| Вторичный текст | `neutralSoft` (`gray/400`) | `neutralSoft` (`gray/700`) |
| Доходы (полоса, точка) | `brandDefault` | `brandDefault` |
| Расходы (полоса, точка) | `extraDefault` | `extraDefault` |
| Пустая полоса, чип | `alphaWhiteMuted` (белый 16%) | `alphaWhiteMuted` |
| Тень | `mediumShadow` (r20) | `mediumShadow` |

Типографика: подпись — `caption`, сумма — `numberXXL_strong`, подписи легенды —
`caption`, суммы легенды — `numberM_strong`.

## Состояния

| Состояние | Поведение |
|---|---|
| Default | Сумма, два сегмента полосы, легенда |
| Нулевые данные | Доли 0 → полоса целиком `alphaWhiteMuted`; суммы «0» |
| Режим «на день» | Подпись меняется на «Доступно на день», сумма — `perDayMinor` |
| Masked | Суммы размыты, семантика `Amount hidden` |
| Pressed | Ripple только на чипе переключения (тач-таргет 48) |
| Disabled | Не предусмотрено |
| Loading | Скелетона нет: до данных показываются нули |

## Долг макета

Тень в Figma (эффект `shadow/medium`) не совпадает с `ElevationTokens` — используется
существующий `mediumShadow`, см. `foundations/elevation.md`.

## Использование

```kotlin
FinanceWidget(
    label = amountLabel,
    amountText = formatMoney(shownAmount, currency = currency),
    incomeText = formatMoney(available.incomeMinor, currency = currency),
    expenseText = formatMoney(available.expenseMinor, currency = currency),
    incomeShare = available.incomeShare,
    expenseShare = available.expenseShare,
    masked = masked,
    onToggleMode = { perDayMode = !perDayMode }
)
```
