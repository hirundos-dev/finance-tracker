# Каталог компонентов

Документируем только то, что используется на главном экране. Остальные компоненты
`core/ui` — отдельной задачей.

| Компонент | Файл | Figma | Статус |
|---|---|---|---|
| `FinanceWidget` | `feature/overview/.../components/FinanceWidget.kt` | `7081:37381` | не начат |
| `MetricTile` | `.../components/MetricTile.kt` | плитки 160×128 | не начат |
| `ActionCard` | `.../components/ActionCard.kt` | карточка задачи | не начат |
| `TransactionRow` | `.../components/TransactionRow.kt` | ячейка 72, r20 | не начат |
| `SectionHeader` | `.../components/SectionHeader.kt` | заголовок секции + действие | не начат |
| `CategoryChip` | `.../components/CategoryChip.kt` | 40, r16, `+5` | не начат |
| `CounterBadge` | `.../components/CounterBadge.kt` | бейдж на иконке | не начат |
| `OverviewTopBar` | `.../components/OverviewTopBar.kt` | аватар 40 + профиль + иконки | не начат |

Формат файла компонента: назначение → анатомия (размеры, отступы, радиусы) →
токены → **все состояния** (default / pressed / disabled / selected / empty / loading) →
Figma node → где используется.
