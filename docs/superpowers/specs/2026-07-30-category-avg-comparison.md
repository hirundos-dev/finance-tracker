# Category Monthly Spending vs 3-Month Average

## Goal

On CategoryTransactionsScreen, show a tag comparing the current month's expense
for that category vs the average monthly expense over the 3 preceding months.

## Requirements

1. Only EXPENSE transactions.
2. 3 preceding months = 3 full calendar months before the current viewed month.
3. Show absolute difference in rubles: `+15 000 ₽`. Red if overspend, green if
   underspend. If `diff == 0` or `avgExpense == 0` (no data) — hide the tag.
4. Tag appears below the total amount, before the transaction list.
5. Calculation is static (suspend, not Flow) — computed once via LaunchedEffect.

## Architecture

### DAO

```sql
SELECT COALESCE(SUM(amount), 0) / 3.0
FROM transactions
WHERE category = :category AND type = 'EXPENSE'
  AND date BETWEEN :startDate AND :endDate
```

### Dates

Current month bounds via `startOfMonth(month, year)` / `endOfMonth(month, year)`.
3 preceding months: subtract 1, 2, 3 from month with year wrap.

### UI

Conditional row below total:
```kotlin
if (avgExpense > 0) {
    val diff = currentExpense - avgExpense
    if (diff != 0.0) {
        val sign = if (diff > 0) "+" else ""
        val color = if (diff > 0) errorDefault else successDefault
        Text("$sign${formatMoney(diff)} vs сред. за 3 мес.", color = color)
    }
}
```

### Files

| File | Change |
|------|--------|
| `TransactionDao.kt` | + `getAverageMonthlyExpense` |
| `TransactionRepository.kt` | + method |
| `TransactionRepositoryImpl.kt` | + implementation |
| `CategoryTransactionsScreen.kt` | + LaunchedEffect + UI tag |
