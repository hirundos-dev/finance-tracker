# sasha Review: Russian UI Microcopy Fixes

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Fix sasha review findings in `strings.xml`, extract hardcoded constants from `.kt` files, and move user-visible strings from `DateUtils.kt`/`FormatUtils.kt` to `strings.xml`.

**Skill reference:** sasha — UX writing for Russian interface microcopy.

---

## Task 1: Fix strings.xml text issues (sasha lint)

**Files:**
- Modify: `app/src/main/res/values/strings.xml`

**Changes (10 strings):**

| Key | Было | Стало | Почему |
|-----|------|-------|--------|
| `category_empty_hint` | «Нажмите кнопку ниже чтобы добавить» | «Добавьте первую категорию» | Убираем инструкцию по механике, паттерн как `add_first_transaction` |
| `empty_search_prompt` | «Введите запрос для поиска» | «Поиск по категориям, заметкам…» | Убираем «Введите», используем подсказку |
| `empty_advise` | «Попробуйте изменить свой запрос» | «Измените фильтр или запрос» | Убираем «Попробуйте» + «свой» |
| `transaction_validation_error` | «Введите корректную сумму и выберите категорию» | «Заполните сумму и категорию» | Короче, без «корректную» |
| `settings_csv_format` | «Формат: CSV (; разделитель, UTF-8). JSON (полный бэкап)» | «CSV и JSON» | Формат виден в кнопках, технические детали лишние |
| `settings_save_location` | «Файлы сохраняются в: Downloads/FinanceTracker/» | «В папке Downloads/FinanceTracker» | Убираем «Файлы сохраняются в:» |
| `category_new` | «Новая категория расходов» | «Новая категория» | «расходов» избыточно, тип из контекста |
| `category_no_categories` | «Нет категорий расходов» | «Нет категорий» | Аналогично |
| `copyright` | «© 2024» | «© 2025» | Год устарел |
| `goals_placeholder` | «Цели и долги — скоро» | «Цели и долги» | Убираем обещание «скоро» |

- [ ] **Step 1:** Edit `strings.xml` — apply 10 text fixes
- [ ] **Step 2:** Verify no compilation errors (strings referenced by key, not value)

---

## Task 2: Extract hardcoded constants from FormatUtils.kt

**Files:**
- Modify: `app/src/main/java/.../utils/FormatUtils.kt`

**Change:** `formatCount()` default parameter `"опер."` → named constant.

```kotlin
// Before
fun formatCount(count: Int, unit: String = "опер."): String {

// After
const val DEFAULT_UNIT = "опер."

fun formatCount(count: Int, unit: String = DEFAULT_UNIT): String {
```

**Why:** Hardcoded Russian string in function signature. Named constant makes it visible and changeable. Moving to `strings.xml` would require `Context` parameter — disproportionate for a unit suffix.

- [ ] **Step 1:** Add `const val DEFAULT_UNIT = "опер."` at top of `FormatUtils.kt`
- [ ] **Step 2:** Update `formatCount()` default parameter

---

## Task 3: Extract hardcoded constants from TransactionDao.kt

**Files:**
- Modify: `app/src/main/java/.../data/TransactionDao.kt`

**Change:** Extract `"Без категории"` from SQL `@Query` to a named constant.

```kotlin
// Before
@Query("UPDATE transactions SET category = 'Без категории' WHERE category = :categoryName")
suspend fun clearCategoryName(categoryName: String)

// After — move to companion or top-level
const val UNCATEGORIZED_CATEGORY = "Без категории"

@Query("UPDATE transactions SET category = '$UNCATEGORIZED_CATEGORY' WHERE category = :categoryName")
suspend fun clearCategoryName(categoryName: String)
```

**Problem:** Room `@Query` annotations require compile-time string literals. A `const val` concatenated into the string won't work — Room validates the SQL at compile time.

**Alternative:** Keep the SQL literal, but add the constant for reference/documentation:

```kotlin
companion object {
    /** Default category name for uncategorized transactions. Must match SQL in clearCategoryName(). */
    const val UNCATEGORIZED_CATEGORY = "Без категории"
}
```

- [ ] **Step 1:** Add `UNCATEGORIZED_CATEGORY` constant to `TransactionDao` companion
- [ ] **Step 2:** Add comment linking constant to SQL literal

---

## Task 4: Extract hardcoded constants from FinanceDatabase.kt

**Files:**
- Modify: `app/src/main/java/.../data/FinanceDatabase.kt`

**Change:** Extract `"Доход"` from migration SQL to a named constant.

```kotlin
// Before — in MIGRATION_7_8 and seedDefaultCategory
VALUES('Доход', '', 'INCOME', 1, 'TrendingUp', 0)

// After
const val DEFAULT_INCOME_CATEGORY = "Доход"

// In migration:
VALUES('$DEFAULT_INCOME_CATEGORY', '', 'INCOME', 1, 'TrendingUp', 0)
```

**Same Room limitation:** `@Query` requires string literals, but `db.execSQL()` in migrations accepts runtime strings. String interpolation in `execSQL()` works because it's a regular Kotlin string, not a Room annotation.

- [ ] **Step 1:** Add `const val DEFAULT_INCOME_CATEGORY = "Доход"` to `FinanceDatabase.companion`
- [ ] **Step 2:** Update `MIGRATION_7_8` to use constant
- [ ] **Step 3:** Update `seedDefaultCategory` callback to use constant

---

## Task 5: Keep DateUtils.kt month names as-is (no change)

**Decision:** Do NOT move month names to `strings.xml`.

**Reasoning:**
- `monthNames` is a locale-specific logic array (nominative case for month summaries)
- `DateTimeFormatter` with `Locale("ru")` gives genitive case (`января`), which is different
- The array is used in `getMonthName()` which is called from `FinanceViewModel` for month labels
- Moving to `strings.xml` would require `<string-array>` + context parameter in all callers
- This is **internal formatting logic**, not UI microcopy — it doesn't fit sasha's scope

**Status:** No action needed.

---

## Task 6: Screen.kt navigation titles — keep as-is (no change)

**Decision:** Do NOT move navigation titles to `strings.xml` via resource IDs.

**Reasoning:**
- `Screen.title` is a `String` property on sealed class objects
- Changing to `titleResId: Int` would require `stringResource()` in `NavigationBarWithFab.kt`
- But `NavigationBarWithFab` receives `Screen` objects, not composable context — `stringResource()` can't be called in the `Screen` class itself
- The current pattern (hardcoded strings in sealed class) is standard for Compose Navigation
- These are 6 navigation labels — low risk, high churn for minimal gain

**Status:** No action needed.

---

## Task 7: Verify + Commit

- [ ] **Step 1:** `./gradlew assembleDebug` — compilation
- [ ] **Step 2:** `./gradlew testDebugUnitTest` — unit tests (FormatUtilsTest uses `formatCount`)
- [ ] **Step 3:** Visually verify:导航栏, 日期标签, 空状态 — текст не изменился визуально
- [ ] **Step 4:** `git add -A && git commit -m "fix: sasha review — UI text improvements + constants extraction"`

---

## Summary

| Task | Action | Risk |
|------|--------|------|
| 1 | 10 strings.xml text fixes | None — values only, keys preserved |
| 2 | FormatUtils `DEFAULT_UNIT` constant | Minimal — default param value unchanged |
| 3 | TransactionDao `UNCATEGORIZED_CATEGORY` constant | None — documentation only, SQL unchanged |
| 4 | FinanceDatabase `DEFAULT_INCOME_CATEGORY` constant | Low — string interpolation in `execSQL()` works |
| 5 | DateUtils — no change | N/A |
| 6 | Screen.kt — no change | N/A |
| 7 | Verify + commit | — |

**Total files changed:** 4 (`strings.xml`, `FormatUtils.kt`, `TransactionDao.kt`, `FinanceDatabase.kt`)
