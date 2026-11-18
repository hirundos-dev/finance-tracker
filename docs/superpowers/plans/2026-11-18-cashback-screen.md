# Cashback Screen Rewrite Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Переписать `CashbackScreen` по видимым слоям Figma `6890:78936`: карточки категорий с пилюлями банков вместо стопки аватаров и строки «Банк 5%, …».

**Architecture:** Правило группировки банков по проценту — чистая функция в `:core:presentation` рядом с `sortGroupsByBestPercent`, покрытая юнит-тестами. Composable пилюли остаётся приватным в экране: второго потребителя нет. Shared-компоненты `SegmentedControl`, `BankAvatar`, `AppHeaderH1` переиспользуются без изменений.

**Tech Stack:** Kotlin, Jetpack Compose, JUnit4 + Kotest, Hilt (без изменений), Gradle.

**Spec:** `docs/superpowers/specs/2026-11-18-cashback-screen-design.md`

## Global Constraints

- Только видимые узлы `6890:78936`; скрытые `6890:78946` и третий сегмент не трогать.
- Все UI-строки — через `stringResource`; новых строк не добавлять.
- Новые библиотеки не добавлять.
- Схема БД и ViewModel не меняются.
- Каждое изменение: Root Cause → минимальный fix → self-check → запись в `docs/history.md` → коммит.
- Проверки: `:core:presentation:testDebugUnitTest`, `:feature:cashback:compileDebugKotlin`, `:app:compileDebugKotlin`, `checkModuleBoundaries`, `testDebugUnitTest -x :core:ui:testDebugUnitTest`.

## Review Focus

- Одинаковый процент у нескольких банков → одна пилюля со всеми аватарами и одним процентом: тест `build bank pills merges banks with equal percent` в Task 1.
- Разные проценты → по пилюле на каждый процент в порядке убывания: тест `build bank pills keeps different percents as separate pills in desc order` в Task 1.
- Пустой список банков → пустой список пилюль, карточка остаётся с названием: тест `build bank pills returns empty list for empty banks` в Task 1; рендер карточки проверяется компиляцией и чтением кода (живого рендера нет).
- Длинное название категории → две строки, высота карточки 80, пилюли прижаты вправо: без Compose-тестов, сверка по numbers из Figma и ручная проверка при появлении эмулятора; в коде `maxLines = 2` и `heightIn(min = 66.dp)`.
- Процент в пилюле локализован: используется существующий `formatPercent`, уже покрытый тестом `format percent uses the locale separator and drops the trailing fraction`.

---

### Task 1: Группировка банков по проценту

**Files:**
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/utils/CashbackCalc.kt`
- Test: `core/presentation/src/test/java/com/example/marle/utils/CashbackCalcTest.kt`

**Interfaces:**
- Consumes: `BankPercent(bank: Bank, percent: Double)` из `CashbackCalc.kt`.
- Produces: `data class CashbackBankPill(val percent: Double, val banks: List<Bank>)` и `fun buildBankPills(banks: List<BankPercent>): List<CashbackBankPill>`.

- [ ] **Step 1: Write the failing tests**

В `CashbackCalcTest.kt` добавить три теста:

```kotlin
@Test
fun `build bank pills merges banks with equal percent`() {
    val banks = buildCashbackGroups(
        listOf(row("ВТБ", "Продукты", 5.0), row("Т-Банк", "Продукты", 5.0))
    )[0].banks

    val pills = buildBankPills(banks)

    pills shouldHaveSize 1
    pills[0].percent shouldBe 5.0
    pills[0].banks.map { it.name } shouldBe listOf("ВТБ", "Т-Банк")
}

@Test
fun `build bank pills keeps different percents as separate pills in desc order`() {
    val banks = buildCashbackGroups(
        listOf(
            row("ВТБ", "Продукты", 2.0),
            row("Сбербанк", "Продукты", 5.0),
            row("Т-Банк", "Продукты", 2.0)
        )
    )[0].banks

    val pills = buildBankPills(banks)

    pills.map { it.percent } shouldBe listOf(5.0, 2.0)
    pills[0].banks.map { it.name } shouldBe listOf("Сбербанк")
    pills[1].banks.map { it.name } shouldBe listOf("ВТБ", "Т-Банк")
}

@Test
fun `build bank pills returns empty list for empty banks`() {
    buildBankPills(emptyList()) shouldBe emptyList()
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :core:presentation:testDebugUnitTest --tests com.example.marle.utils.CashbackCalcTest`
Expected: FAIL — `Unresolved reference: buildBankPills`.

- [ ] **Step 3: Implement grouping in `CashbackCalc.kt`**

Объявить `CashbackBankPill` и `buildBankPills(banks: List<BankPercent>): List<CashbackBankPill>`. Группировать по `percent`, сохраняя порядок первых появлений (`LinkedHashMap` через `groupBy`), внутри группы брать `bank` в исходном порядке. Пустой вход даёт пустой список. `buildCashbackGroups` уже сортирует банки по убыванию процента.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :core:presentation:testDebugUnitTest --tests com.example.marle.utils.CashbackCalcTest`
Expected: PASS, 0 failures.

- [ ] **Step 5: Commit**

```bash
git add core/presentation/src/main/java/com/example/marle/core/presentation/utils/CashbackCalc.kt core/presentation/src/test/java/com/example/marle/utils/CashbackCalcTest.kt
git commit -m "feat: group cashback banks into pills by equal percent"
```

---

### Task 2: Переписать экран кешбэка

**Files:**
- Modify: `feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackScreen.kt`
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: `buildBankPills(group.banks)` → `List<CashbackBankPill>`, `formatPercent(Double)`, `BankAvatar(bank, size)`, `cashbackCategoryLabel`, `sortGroupsByBestPercent`, токены `Spacing`/`Radius`, `FinanceTheme.colors`/`FinanceTypography`.
- Produces: приватные `CashbackBankPillRow` и `CashbackBankPill` composable внутри `CashbackScreen.kt`; публичная сигнатура `CashbackScreen` не меняется.

- [ ] **Step 1: Rewrite `CashbackScreen.kt`**

Сохранить `Scaffold`, `CustomNavigationBar`, `AppHeaderH1` и `SegmentedControl` как есть. В `CashbackGroupList`: `contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.lg)`, `verticalArrangement = Arrangement.spacedBy(Spacing.sm)`. В `CashbackCategoryCard`: `defaultMinSize(minHeight = 66.dp)`, `padding(Spacing.md)`, `horizontalArrangement = Arrangement.spacedBy(Spacing.md)`; слева один `Text` с `cashbackCategoryLabel(group.category)`, `FinanceTypography.h5`, `maxLines = 2`, `TextOverflow.Ellipsis`, `Modifier.weight(1f)`; убрать второстепенную строку и `BankAvatarStack`. Справа вызвать приватный `CashbackBankPillRow(pills = buildBankPills(group.banks))`.

Приватный `CashbackBankPillRow`: `Row` с `horizontalArrangement = Arrangement.spacedBy(Spacing.xs)`, `wrapContentWidth()`, для каждого `CashbackBankPill` — `CashbackBankPill(pill)`.

Приватный `CashbackBankPill`: `Row` высотой 34.dp, `clip(RoundedCornerShape(Radius.full))`, `background(FinanceTheme.colors.backgroundSurface02)`, `border(width = 1.dp, color = FinanceTheme.colors.alphaWhiteSoft)`, `padding(horizontal = Spacing.xs + 2.dp, vertical = Spacing.xs)`, `verticalAlignment = Alignment.CenterVertically`, `horizontalArrangement = Arrangement.spacedBy(Spacing.xs)`. Внутри: аватары 24.dp (`BankAvatar`) в `Row` с отрицательным `padding(start = (-8).dp)` у всех кроме первого, затем `Text(formatPercent(pill.percent), style = FinanceTypography.h6)`.

- [ ] **Step 2: Verify compilation and tests**

Run: `./gradlew :feature:cashback:compileDebugKotlin :app:compileDebugKotlin checkModuleBoundaries testDebugUnitTest -x :core:ui:testDebugUnitTest`
Expected: BUILD SUCCESSFUL, 0 test failures.

- [ ] **Step 3: Record protocol in `docs/history.md`**

Добавить запись с 🔍 Root Cause, 🔧 Fix, 📡 Blast Zone Check, ⚠️ Risks, ✅ How to Verify по формату соседних записей. Явно отметить, что скрытые слои Figma не implementing, и что живого рендера нет.

- [ ] **Step 4: Commit**

```bash
git add feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackScreen.kt docs/history.md docs/superpowers/specs/2026-11-18-cashback-screen-design.md docs/superpowers/plans/2026-11-18-cashback-screen.md
git commit -m "feat: rewrite cashback screen cards with bank pills"
```
