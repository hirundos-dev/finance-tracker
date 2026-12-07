# OverviewScreen — главный экран

Композиция главного экрана (Figma «Главный экран», `7081:37377`). Сам экран
не рисует примитивы, а собирает компоненты [каталога](../../design-system/components/README.md)
в порядке макета.

Файл: `feature/overview/src/main/java/com/example/marle/feature/overview/OverviewScreen.kt`

## Порядок и отступы

`Scaffold` с `containerColor = backgroundSurface02` и нулевыми `contentWindowInsets`
(статус-бар добавляет только верхняя панель). Контент — `Column` с вертикальным
скроллом и горизонтальным padding 16.

| Блок | Отступ сверху | Компонент |
|---|---|---|
| Верхняя панель | — | `OverviewTopBar` (48 + статус-бар) |
| Виджет баланса | 12 | `FinanceWidget` |
| Кешбэк | 16 | `CashbackCard` |
| Плитки «Финансы» / «Умные траты» | 8 | две `MetricTile`, `weight(1f)`, зазор 8 |
| «Активные задачи» | 8 | `ActionCard` |
| «Недавние операции» | 8, только при непустом списке | `RecentTransactionsCard` |
| «Ближайшие события» | 8 | `ActionCard` |
| Низ | 24 | — |

## Данные и производные значения

| Что на экране | Источник | Правило |
|---|---|---|
| Сумма виджета | `FinanceViewModel.allMonthsData` → `computeAvailableCard` | Текущий месяц; при `null` — нули |
| Режим «на день» | `rememberSaveable` | Тап по чипу в `FinanceWidget`; сумма = `perDayMinor` |
| Доходы/расходы и доли | `AvailableCardData` | Доли полосы — `incomeShare` / `expenseShare` |
| Счётчик целей | `GoalsViewModel.goalsWithProgress` | Плюрал `overview_goals_count`; пусто — `overview_goals_empty` |
| Кешбэк | `CashbackViewModel.currentGroups` | `null` трактуется как пустой список |
| Недавние операции | `FinanceViewModel.recentTransactions` | `null` или пусто — карточка не рисуется |
| Месяц в подписях | `MonthNames` + `LocalDate.now()` | Предложный падеж для суммы, именительный — для событий |

## Состояния

| Состояние | Поведение |
|---|---|
| Загрузка | Скелетона нет: до прихода данных виджет показывает нули, кешбэк — пустое состояние, «Недавние операции» скрыты |
| Пустые данные | Блоки «Умные траты», «Активные задачи», «Ближайшие события» остаются с подписями-заглушками и не нажимаются |
| Маскировка | `masked = privacyHideEnabled && privacyHidden`; передаётся в виджет и строки операций |
| Тёмная тема | Виджет инвертируется через `neutralDefault` / `neutralOnDefault`, карточки — `backgroundElevated01` |

## Навигация

| Элемент | Куда ведёт |
|---|---|
| Аватар | `Screen.Settings` |
| Уведомления | `Screen.Reminders` |
| Карточка кешбэка | `Screen.Cashback` |
| Плитка «Финансы» | `Screen.Goals` |
| «Умные траты», задачи, события | Никуда: данных ещё нет |
| Строка операции | `Screen.EditTransaction(id)` |
| «Все» | `Screen.History` |

Все переходы — `launchSingleTop = true`.

## Figma

`7081:37377` (экран) → `7081:37379` (шапка) + `7081:37409` (контент);
`navBar` — `7087:37739`, виджет — `7081:37381`, карточка кешбэка — `7081:37412`.
