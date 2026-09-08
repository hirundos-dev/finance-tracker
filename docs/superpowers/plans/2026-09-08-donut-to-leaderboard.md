# Пончик → Лидерборд в категории Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Заменить в `CategoryTransactionsScreen` кольцо-пончик и чипы на ранжированный лидерборд (номер места, название, сумма) и убрать ставшую мёртвой палитру сегментов.

**Architecture:** Чисто UI-правка в одном экране (`CategoryTransactionsScreen.kt`): содержимое блока `DonutCard` → столбец строк `LeaderboardRow` (ранг + label с `weight(1f)` + сумма справа), удаление вызова `DonutChart` и связанных импортов. Вторым шагом удаляются `DonutSegmentPalette`/`DonutNeutralColor` из `ui/components/DonutChart.kt` (используются только экраном категории). Агрегатор `aggregateNoteBuckets`/`NoteBucket` и Дашборд не трогаются.

**Tech Stack:** Kotlin, Jetpack Compose (Row, Text, `clearAndSetSemantics`), JUnit4/Kotest (тесты не меняются).

## Global Constraints

- JDK: `C:\Program Files\Android\Android Studio1\jbr`. Сборка/тесты из репозитория через PowerShell:
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
- `aggregateNoteBuckets` и `NoteBucket(label, amount, isOther)` НЕ меняются. Дашборд и `DonutChart` (как компонент) НЕ меняются по поведению.
- Коммит после каждой задачи (`feat:`/`refactor:`), стейджить только свои файлы; `.idea/*` и файлы `.superpowers/sdd/*`НЕ коммитить (за исключением леджера в Task 2 — см. ниже).
- Строки в `strings.xml` не меняются (новых строк нет, все данные уже строки).
- DonutSegmentPalette/DonutNeutralColor после Task 2 нигде не используются (grep-проверка в задаче).

---

### Task 1: Лидерборд вместо кольца+чипов в `CategoryTransactionsScreen`

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`

**Interfaces:**
- Consumes: `NoteBucket(label, amount, isOther)` (без изменений), `formatMoney(amount)` из `utils/FormatUtils`, `FinanceTheme.colors.*`, `FinanceTypography.*`, `clearAndSetSemantics`.
- Produces: `LeaderboardCard(buckets: List<NoteBucket>, otherLabel: String, modifier)` — приватный composable; строки `LeaderboardRow` с данными `LeaderboardRowData(rank: Int?, label: String, amount: Double)`. «Другое» (`isOther == true`) → `rank = null`.

- [ ] **Step 1: Заменить блок `DonutCard`/`DonutLegendRow`/`DonutLegendRowData`**

В `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\screens\CategoryTransactionsScreen.kt` заменить весь блок от `@Composable\nprivate fun DonutCard(` до конца `private data class DonutLegendRowData(...)` (сейчас ~строки 273–363) на:

```kotlin
@Composable
private fun LeaderboardCard(
    buckets: List<NoteBucket>,
    otherLabel: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
    ) {
        Column(Modifier.padding(16.dp)) {
            val rows = remember(buckets, otherLabel) {
                buckets.mapIndexed { index, bucket ->
                    LeaderboardRowData(
                        rank = if (bucket.isOther) null else index + 1,
                        label = bucket.label,
                        amount = bucket.amount
                    )
                }
            }
            rows.forEach { row ->
                LeaderboardRow(row)
            }
        }
    }
}

@Composable
private fun LeaderboardRow(row: LeaderboardRowData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clearAndSetSemantics {
                contentDescription = buildString {
                    row.rank?.let { append(it).append(", ") }
                    append(row.label).append(", ").append(formatMoney(row.amount))
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (row.rank != null) {
            Text(
                text = row.rank.toString(),
                style = FinanceTypography.label2_strong,
                color = FinanceTheme.colors.textSoft,
                maxLines = 1,
                modifier = Modifier.width(24.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(24.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = row.label,
            style = FinanceTypography.label2,
            color = FinanceTheme.colors.textDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formatMoney(row.amount),
            style = FinanceTypography.label2_strong,
            color = FinanceTheme.colors.textSoft
        )
    }
}

private data class LeaderboardRowData(
    val rank: Int?,
    val label: String,
    val amount: Double
)
```

- [ ] **Step 2: Переименовать вызов в месте показа**

В том же файле (~строка 222) заменить `DonutCard(` на `LeaderboardCard(` (аргументы `buckets`/`otherLabel`/`modifier` те же). Условие `if (!masked && buckets.size >= 2)` не трогать.

- [ ] **Step 3: Убрать ставшие ненужными импорты и аннотацию**

Из `CategoryTransactionsScreen.kt` удалить:
- `import com.example.financetrackercompose.ui.components.DonutChart`
- `import com.example.financetrackercompose.ui.components.DonutSegmentPalette`
- `import com.example.financetrackercompose.ui.components.DonutNeutralColor`
- если после удаления чипов не используются: `import androidx.compose.foundation.background`, `import androidx.compose.foundation.shape.CircleShape`, `import androidx.compose.ui.draw.clip`
- из шапки файла `@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)` убрать `ExperimentalLayoutApi` (FlowRow больше не используется), оставив `@file:OptIn(ExperimentalMaterial3Api::class)`.

Проверка: `git diff` после правки — права на сам макет, без случайных изменений в других функциях экрана.

- [ ] **Step 4: Компиляция и тесты**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный (132 теста; тесты не меняются).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt
git commit -m "feat: лидерборд по примечаниям вместо кольца и чипов в категории"
```

---

### Task 2: Удалить палитру сегментов + документация

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/DonutChart.kt`
- Modify: `docs/history.md`
- Modify: `.superpowers/sdd/progress.md`

**Interfaces:**
- Consumes: Task 1 убрал единственных потребителей `DonutSegmentPalette`/`DonutNeutralColor`. `DonutChart` загвоздка: сигнатура не меняется (slices как `List<Pair<Color, Float>>`), импорт `Color` остаётся.
- Produces: `DonutChart.kt` содержит только `DonutChart`.

- [ ] **Step 1: Удалить палитру из `DonutChart.kt`**

Из `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\ui\components\DonutChart.kt` удалить блок (строки 22–32):

```kotlin
val DonutSegmentPalette = listOf(
    Color(0xFFEF4444),  // Red 500
    Color(0xFF22C55E),  // Green 500
    Color(0xFF0EA5E9),  // Sky 500
    Color(0xFF6366F1),  // Indigo 500
    Color(0xFFF59E0B),  // Amber 500
    Color(0xFFD946EF),  // Fuchsia 500
    Color(0xFF06B6D4)   // Cyan 500
)

val DonutNeutralColor = Color(0xFF9E9E9E)
```

Импорт `androidx.compose.ui.graphics.Color` остаётся (используется в сигнатуре `DonutChart`). Убедиться пустому импорту: `grep -rn "DonutSegmentPalette\|DonutNeutralColor" app/src` — не должно остаться вхождений.

- [ ] **Step 2: Компиляция + suite**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный.

- [ ] **Step 3: docs/history.md**

Добавить в конец файла:

```markdown
## Лидерборд вместо пончика в категории (2026-09-08)

- Кольцо-пончик и чипы убраны; в CategoryTransactionsScreen — лидерборд по примечаниям: номер места + название (ellipsis, weight(1f)) + сумма formatMoney. «Другое» последним, без номера.
- DonutSegmentPalette/DonutNeutralColor удалены (использовались только экраном категории). Дашборд и DonutChart не менялись. Агрегатор v2 не менялся.
- Визуальная проверка (выравнивание ранга, ellipsis, «Другое») — на устройстве пользователя.
```

- [ ] **Step 4: `.superpowers/sdd/progress.md`**

Добавить секцию после `## Plan: donut-v2 (2026-09-08, master)` (не дублируя её):

```markdown
## Plan: donut-to-leaderboard (2026-09-08, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | <sha-task-1> | - |
| 2 | DONE | <sha-task-2> | - |
```

Затем заменить `<sha-task-1>`/`<sha-task-2>` на реальные короткие SHA из `git log` (после обоих коммитов).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/DonutChart.kt docs/history.md .superpowers/sdd/progress.md
git commit -m "refactor: удалить мёртвую палитру пончика; docs: лидерборд"
```