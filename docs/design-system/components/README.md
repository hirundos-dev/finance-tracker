# Каталог компонентов

Документируем только то, что используется на главном экране. Остальные компоненты
`:core:ui` — отдельной задачей.

Код: `feature/overview/src/main/java/com/example/marle/feature/overview/`.
Токены и правила — в `foundations/`.

| Компонент | Файл | Figma | Статус |
|---|---|---|---|
| [`OverviewScreen`](overview-screen.md) | `OverviewScreen.kt` | `7081:37377` | готов |
| [`OverviewTopBar`](overview-top-bar.md) | `components/OverviewTopBar.kt` | `7087:37739` | готов |
| [`FinanceWidget`](finance-widget.md) | `components/FinanceWidget.kt` | `7081:37381` | готов |
| [`CashbackCard`](cashback-card.md) | `components/CashbackCard.kt` | `7081:37412` | готов |
| [`MetricTile`](metric-tile.md) | `components/MetricTile.kt` | плитки 160×128 | готов |
| [`ActionCard`](action-card.md) | `components/ActionCard.kt` | строка 328×76 | готов |
| [`TransactionRow`](recent-transactions.md) | `components/TransactionRow.kt` | ячейка 72, r20 | готов |
| [`RecentTransactionsCard`](recent-transactions.md) | `components/RecentTransactionsCard.kt` | карточка 328×348 | готов |
| [`CategoryChipRow`](category-chip-row.md) | `components/CategoryChipRow.kt` | чипы 40, r16, «+N» | готов |

`CategoryChip` и `CounterBadge` — приватные composable внутри `CategoryChipRow.kt`,
отдельного файла и отдельной записи в каталоге нет.

## Формат файла компонента

Назначение → анатомия (размеры, отступы, радиусы) → токены → **все состояния**
(default / pressed / disabled / selected / empty / loading) → Figma node →
использование. Если состояние не реализовано — это написано явно, а не пропущено.
