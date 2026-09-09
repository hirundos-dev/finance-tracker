# Аккордеоны лидерборда — отдельная карточка на бакет. Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Каждый бакет лидерборда экрана категории — отдельная карточка (самостоятельный LazyColumn-item), с зазором 12dp и упрощённым состоянием раскрытия.

**Architecture:** В `CategoryTransactionsScreen.kt` общий `item(key = "leaderboard")` с `Card`-колонкой всех бакетов заменяется на `items(buckets, key = ...)`, где каждый бакет рендерит одну `LeaderboardCard` (тот же стиль карточки). Состояние: общий `expandedKeys` (listSaver) заменяется на один `expanded: Boolean` на карточку; `swipeState` поднимается на уровень экрана, чтобы эксклюзивный свайп работал между карточками.

**Tech Stack:** Kotlin, Jetpack Compose, LazyColumn, rememberSaveable.

## Global Constraints

- Единственный изменяемый файл кода: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`.
- Не трогать: `AccordionItem`, `SwipeTransactionRow`, `UniversalCell`, `NoteBuckets.kt`, Search/Goal/History экраны, `res/strings.xml`.
- Стиль карточки не меняется: `RoundedCornerShape(24.dp)`, `backgroundElevated01`, тень `SMALL`, внутренний паддинг `16.dp`.
- Зазор между карточками: `Arrangement.spacedBy(12.dp)`; отступы краёв `contentPadding = PaddingValues(vertical = 8.dp)` — как сейчас.
- Строки внутри карточки остаются в `Column` **без `verticalScroll`** — LazyColumn единственный скролл-контейнер (регрессия мёртвого скролла запрещена).
- Композаблы юнит-тестами не покрываются (конвенция проекта). Проверка: `compileDebugKotlin` + `testDebugUnitTest` (136/136).
- Windows/PowerShell: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin --console=plain -q` и так же `:app:testDebugUnitTest` (успех = нет вывода с `-q`; суммарно по `app/build/test-results/testDebugUnitTest/*.xml`: tests=136, failures=0).
- Стейджить только файлы своей задачи; чужие правки в рабочем дереве (например `.idea/deploymentTargetSelector.xml`, `.superpowers/*`) не трогать и не коммитить.

---

### Task 1: Карточка на бакет в CategoryTransactionsScreen.kt

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`

**Interfaces:**
- Consumes: существующий `AccordionItem(title, value, masked, expanded, onToggle, expandDesc, collapseDesc) { ColumnScope.() }`, `SwipeTransactionRow(...)` с `showIcon`/`horizontalPadding`, `rememberSwipeState(): SwipeState` (все из `ui/components`), `aggregateNoteBuckets` → `List<NoteBucket>`.
- Produces: `private fun LeaderboardCard(bucket: NoteBucket, catVisuals: CategoryVisuals, masked: Boolean, swipeState: SwipeState, onEdit: (Long) -> Unit, onDelete: (Transaction) -> Unit, modifier: Modifier = Modifier)`; LazyColumn `items(buckets, key = { if (it.isOther) "other:$otherLabel" else it.label })`.

- [ ] **Step 1: Прочитать текущее состояние файла**

Прочитать `CategoryTransactionsScreen.kt` целиком. Обратить внимание на блок `LazyColumn` (строки ~223–244), `LeaderboardCard` (~250–309), локальное `val otherLabel` (~129) и импорты (строки 1–47). Сохранить несвязанные правки пользователя в рабочем дереве.

- [ ] **Step 2: Поднять `swipeState` на уровень экрана**

После строки `val otherLabel = stringResource(R.string.donut_other)` (строка ~129) добавить:

```kotlin
    val swipeState = rememberSwipeState()
```

Импорт `com.example.financetrackercompose.ui.components.rememberSwipeState` уже есть (строка 32).

- [ ] **Step 3: Заменить `item` на `items` со spacedBy в LazyColumn**

Блок `if (buckets.isNotEmpty()) { LazyColumn(...) { item(key = "leaderboard") { LeaderboardCard(...) } } }` заменить на:

```kotlin
                if (buckets.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = buckets,
                            key = { if (it.isOther) "other:$otherLabel" else it.label }
                        ) { bucket ->
                            LeaderboardCard(
                                bucket = bucket,
                                catVisuals = catVisuals,
                                masked = masked,
                                swipeState = swipeState,
                                onEdit = { id ->
                                    navController.navigate(Screen.EditTransaction(id).route) { launchSingleTop = true }
                                },
                                onDelete = { transaction -> viewModel.deleteTransaction(transaction) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
```

Добавить импорт `androidx.compose.foundation.lazy.items` (рядом с `LazyColumn`, строка 7). `Arrangement` доступен через `import androidx.compose.foundation.layout.*` (строка 6).

- [ ] **Step 4: Переписать `LeaderboardCard` под один бакет**

Всю функцию `LeaderboardCard` (сигнатура + тело) заменить на:

```kotlin
@Composable
private fun LeaderboardCard(
    bucket: NoteBucket,
    catVisuals: CategoryVisuals,
    masked: Boolean,
    swipeState: SwipeState,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val expandDesc = stringResource(R.string.leaderboard_expand)
    val collapseDesc = stringResource(R.string.leaderboard_collapse)
    var expanded by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = modifier.elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
    ) {
        Column(Modifier.padding(16.dp)) {
            AccordionItem(
                title = bucket.label,
                value = formatMoney(bucket.amount),
                masked = masked,
                expanded = expanded,
                onToggle = { expanded = !expanded },
                expandDesc = expandDesc,
                collapseDesc = collapseDesc
            ) {
                bucket.transactions.forEach { transaction ->
                    SwipeTransactionRow(
                        transaction = transaction,
                        swipeState = swipeState,
                        categoryVisuals = catVisuals,
                        subtitle = formatDateTime(transaction.date),
                        valueColorOverride = FinanceTheme.colors.textDefault,
                        contentDescription = null,
                        masked = masked,
                        showIcon = false,
                        horizontalPadding = 0.dp,
                        onEdit = { onEdit(transaction.id) },
                        onDelete = { onDelete(transaction) }
                    )
                }
            }
        }
    }
}
```

`var expanded by rememberSaveable { mutableStateOf(false) }` — делегация работает через `import androidx.compose.runtime.*` (строка 11).

- [ ] **Step 5: Удалить мёртвые импорты**

После шагов 3–4 в `CategoryTransactionsScreen.kt` более не используются:
- `import androidx.compose.runtime.saveable.listSaver` (строка 12) — `expandedKeys`/`listSaver` удалены
- `import androidx.compose.runtime.snapshots.SnapshotStateList` (строка 14) — только в `expandedKeys`

Проверить (grep) и удалить оба. Импорт `com.example.financetrackercompose.ui.components.SwipeState` (строка 36) теперь нужен как тип параметра `swipeState: SwipeState` — оставить. Больше импортов не удалять.

- [ ] **Step 6: Проверить компиляцию**

Run:
```
$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin --console=plain -q
```
Expected: без ошибок. При ошибке — посмотреть файл и исправить.

- [ ] **Step 7: Прогнать unit-тесты**

Run:
```
$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --console=plain -q
```
Expected: без вывода (`-q`) = успех. Подтвердить по `app/build/test-results/testDebugUnitTest/*.xml`: tests=136, failures=0.

- [ ] **Step 8: Self-review (пройти путь исполнения)**

Мысленно пройти: экран категории с 3 бакетами → LazyColumn → 3 `item` (ключи «Кино», «Продукты», «other:Прочее»), между ними 12dp → каждая `LeaderboardCard` независимо сворачивается/разворачивается → свайп строки в карточке A, затем в карточке B — A закрывается (общий `swipeState`). Проверить `git diff` только по этому файлу; убедиться, что `AccordionItem`/`SwipeTransactionRow`/остальные экраны не изменены.

- [ ] **Step 9: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt
git commit -m "feat: лидерборд — отдельная карточка на бакет (items + spacedBy 12dp, expanded на карточку, swipeState на экран)"
```

---

### Task 2: Документация в docs/history.md

**Files:**
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: состояние master после Task 1 (см. историю коммитов), спека `docs/superpowers/specs/2026-09-09-accordion-per-card-design.md`.
- Produces: запись в `docs/history.md` о фиче.

- [ ] **Step 1: Прочитать верх history.md**

Прочитать первую секцию `docs/history.md` — там располагается запись `### 2026-09-09 — Лидерборд: универсальный аккордеон AccordionItem`. Новая запись встаёт **выше** неё.

- [ ] **Step 2: Добавить запись**

Вставить в самое начало `docs/history.md` (после строки `# Change History` и пустой строки):

```markdown
### 2026-09-09 — Лидерборд: каждый бакет — отдельная карточка

- Общий `item("leaderboard")` с единым `Card` заменён на `items(buckets, key = label|other:otherLabel)`: каждый бакет — самостоятельная карточка `LeaderboardCard` (тот же стиль: 24dp, backgroundElevated01, тень SMALL, паддинг 16dp); зазор между карточками `Arrangement.spacedBy(12.dp)`.
- Состояние раскрытия упрощено: вместо общего `expandedKeys` (listSaver) — один `expanded: Boolean` на карточку (rememberSaveable); несколько карточек раскрыты одновременно. `swipeState` поднят на уровень экрана и передаётся в каждую карточку — эксклюзивный свайп сохранён (вторая открытая строка закрывает первую).
- Дизайн: docs/superpowers/specs/2026-09-09-accordion-per-card-design.md. Проверено: compileDebugKotlin OK, 136/136 unit-тестов. Визуальная проверка на устройстве — пользователем (backlog 9.19).
```

- [ ] **Step 3: Проверить структуру файла**

Прочитать верх `docs/history.md` — запись корректно стоит в начале, синтаксис markdown не поломан.

- [ ] **Step 4: Commit**

```bash
git add docs/history.md
git commit -m "docs: history — каждый бакет лидерборда на отдельной карточке"
```

---