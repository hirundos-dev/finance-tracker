# Financial Goals Feature — Design Spec

## Context

FinanceTracker has a placeholder "Финансы" screen (GoalsScreen) with no functionality. The user wants to add financial goals where each goal has a keyword, and transactions with matching keywords contribute to the goal's progress.

**Core concept:** An expense with note containing "кубышка" means money was saved toward the goal. An income with the same keyword means money was withdrawn from the goal.

## Goal Model

### Room Entity: Goal

| Field | Type | Description |
|-------|------|-------------|
| id | Long (PK, auto) | Auto-generated identifier |
| name | String | Display name ("Кубышка") |
| keyword | String | Keyword for matching in transaction note |
| targetAmount | Double | Target savings amount |
| iconName | String | Icon name from availableIconsByName |
| colorIndex | Int | Color index from availableColors |

### GoalProgress (computed, not stored)

| Field | Computation |
|-------|-------------|
| currentAmount | SUM(EXPENSE amounts where note LIKE '%keyword%') - SUM(INCOME amounts where note LIKE '%keyword%') |
| progress | (currentAmount / targetAmount).coerceIn(0.0, 1.0) |

### Matching Logic

- Substring match: note LIKE '%' || keyword || '%'
- EXPENSE + match = +amount (saving toward goal)
- INCOME + match = -amount (withdrawing from goal)
- Both types of transactions affect progress

### DAO Query for Progress

```sql
SELECT COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0)
     - COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) AS current
FROM transactions
WHERE note LIKE '%' || :keyword || '%'
```

## Architecture

### Approach: Compute in ViewModel (selected)

Goal stores only metadata. Progress is computed on-read via SQL query. Room + Flow auto-updates UI on any transaction insert/delete.

### Components

| Component | File | Responsibility |
|-----------|------|----------------|
| Goal entity | data/Goal.kt | Room table definition |
| GoalDao | data/GoalDao.kt | CRUD + progress query |
| GoalRepository | data/GoalRepository.kt | Interface |
| GoalRepositoryImpl | data/GoalRepositoryImpl.kt | DAO delegate + error handling |
| GoalsViewModel | viewmodels/GoalsViewModel.kt | StateFlow + business logic |
| GoalProgressCell | components/GoalProgressCell.kt | UI cell with progress bar |
| GoalsScreen | screens/GoalsScreen.kt | List of goals + FAB |
| AddGoalScreen | screens/AddGoalScreen.kt | Create goal form |

### GoalProgressCell Layout

- Left: Box icon (48dp, RoundedCornerShape(16.dp), colored background)
- Title: goal name
- Subtitle: keyword
- Above progress bar: current amount (left) + target amount (right)
- Linear progress bar: LinearProgressIndicator with FinanceTheme.colors.successDefault
- Swipe-to-delete via SwipeButtonLayoutBase

### AddGoalScreen

Pattern: identical to AddCategoryScreen
- Fields: Name, Keyword, Target Amount, Icon selection, Color selection
- Save button calls GoalsViewModel.addGoal(...)

### Navigation

GoalsScreen -> LazyColumn of GoalProgressCells
- swipe delete
- FAB "+" -> navigate(AddGoalRoute)
AddGoalScreen -> GoalsViewModel.addGoal(...)

### DI (Hilt)

- GoalRepository -> GoalRepositoryImpl as @Singleton
- GoalsViewModel -> @HiltViewModel with @Inject constructor

## Database Migration

### Migration 9 to 10

```sql
CREATE TABLE goals (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    name TEXT NOT NULL,
    keyword TEXT NOT NULL,
    targetAmount REAL NOT NULL,
    iconName TEXT NOT NULL DEFAULT '',
    colorIndex INTEGER NOT NULL DEFAULT 0
);
```

## Files Changed

### New Files

| File | Description |
|------|-------------|
| data/Goal.kt | Room entity |
| data/GoalDao.kt | DAO interface |
| data/GoalRepository.kt | Repository interface |
| data/GoalRepositoryImpl.kt | Repository implementation |
| viewmodels/GoalsViewModel.kt | ViewModel |
| screens/AddGoalScreen.kt | Create goal screen |
| components/GoalProgressCell.kt | Progress cell component |

### Modified Files

| File | Change |
|------|--------|
| data/FinanceDatabase.kt | +Goal::class, version 9->10, migration |
| di/AppModule.kt | +GoalRepository provider |
| navigation/NavGraph.kt | +AddGoal route, GoalsScreen with ViewModel |
| navigation/Screen.kt | +object AddGoal : Screen("add_goal") |
| screens/GoalsScreen.kt | Replace placeholder with real UI |
| res/values/strings.xml | +goal-related strings |

## Strings (Russian)

| Key | Value |
|-----|-------|
| goals_title | Финансы |
| goal_new | Новая цель |
| goal_name_label | Название |
| goal_keyword_label | Ключевое слово |
| goal_keyword_placeholder | кубышка, отпуск, автомобиль |
| goal_target_amount_label | Целевая сумма |
| goal_add_button | Добавить цель |
| goal_delete_confirm | Удалить цель? |
| goal_progress_format | %1$,.0f / %2$,.0f |

## Scope

This spec covers:
- Goal CRUD (create, read, delete)
- Progress computation from transaction keywords
- UI: list, cell, add screen
- Database migration

This spec does NOT cover:
- Goal editing (can be added later)
- Goal completion celebration
- Goal history/contributions log
- Multiple keywords per goal
- Deadline/date support

## Verification

After implementation:
1. Create a goal "Кубышка" with keyword "кубышка" and target 10000
2. Add expense transaction with note "кубышка на отпуск" for 5000 -> progress shows 5000/10000 (50%)
3. Add income transaction with note "кубышка" for 2000 -> progress shows 3000/10000 (30%)
4. Swipe to delete goal -> goal removed from list
5. App compiles without errors
