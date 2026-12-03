# Экраны целей

Раздел описывает реализованный контур фичи «Цели»: четыре экрана, карточку
цели, плашки статусов, калькулятор взноса, быстрые взносы, формы и список
операций. Описание снято с кода и с рабочих записей редизайна по 22 макетам
«Palka UI». Это рабочая спека текущего поведения, а не план будущих изменений.

| Документ | Что описывает |
|---|---|
| [Список целей](goals-list.md) |
| [Экран цели и калькулятор](goal-detail.md) |
| [Формы создания и редактирования](goal-form.md) |
| [Список операций цели](goal-transactions.md) |
| [Логика, данные и бэкапы](logic-and-data.md) |
| [Соответствие макету Figma](figma-mapping.md) |

## Карта экранов

| Экран | Маршрут | Код | Описание |
|---|---|---|---|
| Цели | `goals` | `feature/goals/.../GoalsScreen.kt` | [goals-list.md](goals-list.md) |
| Цель | `goal_detail/{goalId}` | `feature/goals/.../GoalDetailScreen.kt` | [goal-detail.md](goal-detail.md) |
| Новая цель | `add_goal` | `feature/goals/.../AddGoalScreen.kt` | [goal-form.md](goal-form.md) |
| Редактирование | `edit_goal/{id}` | `feature/goals/.../EditGoalScreen.kt` | [goal-form.md](goal-form.md) |
| Операции цели | `goal_transactions/{goalId}` | `feature/goals/.../GoalTransactionsScreen.kt` | [goal-transactions.md](goal-transactions.md) |

Маршруты объявлены в `core/ui/.../navigation/Screen.kt`, ветки навигации — в
`app/.../navigation/NavGraph.kt`. Все переходы используют `launchSingleTop`.

## Слои

| Слой | Что живёт здесь |
|---|---|
| `feature/goals` | Четыре экрана и их состояние |
| `core/ui/components` | `GoalProgressCell`, `GoalStatusBanner`, `GoalContributionCalculator`, `MaskedAmountText`, `SwipeTransactionRow` |
| `core/presentation` | `GoalsViewModel`, `GoalWithProgress`, потоки взносов и быстрых сумм |
| `core/common` | Чистые функции статусов, калькулятора и популярных сумм |
| `core/data` | `Goal`, `GoalDao`, миграция 20→21 |
| `feature/backup` | JSON/CSV/XLSX-сериализация срока цели |

## Что намеренно не рисуем

Скрытые слои макетов `Frame 214` (блок «Доходы/Расходы»), `Subheading` и
плейсхолдер `500 ₽` в интерфейсе не показываются. Параметр `showPlaceholder`
у `GoalContributionCalculator` оставлен в сигнатуре для совместимости с планом,
но не используется.

## Источники

- Макеты: [Palka UI, фрейм `7305:87086`](https://www.figma.com/design/BTkfAm8ZYJXQIAGYTnWWsQ/Palka-UI?node-id=7305-87086&t=LhMTXGzUAQ4lPXI4-4).
- Дизайн и принятые решения до реализации: спека `2026-11-21-goals-redesign-design` (архив процесса, `.superpowers/archive/`, вне git).
- План задач: `2026-11-21-goals-redesign` (там же).
- Итог проверки: `docs/history.md`, записи 2026-11-21 и 2026-11-22.
- Рабочие записи ревью и рулингов — [`docs/archive/goals-decisions-and-risks-2026-11.md`](../../../archive/goals-decisions-and-risks-2026-11.md)
  (исторический артефакт, не поддерживается).
