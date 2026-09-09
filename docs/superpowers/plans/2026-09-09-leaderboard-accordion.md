# Аккордеон-строки лидерборда категории Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Каждая строка лидерборда на экране категории становится независимым аккордеоном: свёрнутая строка = иконка категории + название группы + сумма + шеврон; по тапу раскрывается список транзакций группы через `SwipeTransactionRow`.

**Architecture:** `NoteBucket` получает поле `transactions: List<Transaction>` и `aggregateNoteBuckets` наполняет состав каждой группы (включая «Другое»: пустые примечания + хвост за топ-5). UI: `LeaderboardCard` держит состояние развёрнутости (`rememberSaveable` со списком ключей), строка-заголовок `AccordionRow` анимирует раскрытие `animateContentSize()` и поворот шеврона; внутри — тот же `SwipeTransactionRow`, что в основном списке.

**Tech Stack:** Kotlin, Jetpack Compose (Material3, `savedinstancestate` для `rememberSaveable`), JUnit4 + Kotest `shouldBe` для агрегатора.

## Global Constraints

- JDK: `C:\Program Files\Android\Android Studio1\jbr`. Сборка/тесты из репозитория через PowerShell:
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
- `NoteBucket(label: String, amount: Double, isOther: Boolean = false)` сохраняет прежние три поля/порядок; добавляется только `transactions: List<Transaction> = emptyList()`.
- Топ-5 + «Другое», сортировка по `|сумме|`, метки, обработка пустых примечаний — **не меняются** (поведение агрегатора для label/amount/isOther байт-в-байт прежнее).
- Строки развёрнутости: ключ = `"other:" + otherLabel` для «Другое», иначе `label` группы. Коллизия «примечание с текстом „Другое"» исключена префиксом.
- Раскрывать можно много строк одновременно; по умолчанию всё свёрнуто.
- Ранг и счётчик операций НЕ показываются.
- Все user-visible строки — в `app/src/main/res/values/strings.xml` (никаких захардкоженных).
- Анимации минимальные: `animateContentSize()` + поворот шеврона; без `AnimatedVisibility` на исключённых элементах.
- Коммит после каждой проверенной задачи; стейджить только свои файлы; `.idea/*` и `.superpowers/sdd/*report.md`/`*brief.md`/`*.diff` **не коммитить**. Стиль: `feat:`/`docs:`.
- Тесты зелёные на каждом коммите.

---

### Task 1: Агрегатор возвращает транзакции групп

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt`
- Test: `app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt`

**Interfaces:**
- Consumes: `Transaction(amount, category, type, date, note)`; `parseKeywords(raw: String): List<String>` (уже существуют).
- Produces: `NoteBucket(label: String, amount: Double, isOther: Boolean = false, transactions: List<Transaction> = emptyList())`; `aggregateNoteBuckets(transactions: List<Transaction>, keywords: String, top: Int = 5, otherLabel: String = "Другое"): List<NoteBucket>` — сигнатура без изменений, но наполняет `transactions` каждой группы. Task 2 полагается на `bucket.transactions` для раскрытия групп.

- [ ] **Step 1: Добавить тесты (RED)**

В конец `app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt` (после теста `parseKeywords drops empties`) добавить:

```kotlin
    @Test
    fun `groups carry their own transactions in original order`() {
        val t1 = tx("рынок суббота", 1000.0)
        val t2 = tx("рынок", 500.0)
        val t3 = tx("такси", 300.0)
        val buckets = aggregateNoteBuckets(
            listOf(t1, t2, t3),
            keywords = "рынок"
        )

        buckets.size shouldBe 2
        buckets[0].label shouldBe "рынок"
        buckets[0].transactions shouldBe listOf(t1, t2)
        buckets[1].label shouldBe "такси"
        buckets[1].transactions shouldBe listOf(t3)
    }

    @Test
    fun `other bucket carries blank notes and top five tail transactions`() {
        val list = listOf(
            tx("Магнит", 1000.0),
            tx("Пятёрочка", 300.0),
            tx("АЗС", 150.0),
            tx("Интернет", 100.0),
            tx("Кино", 90.0),
            tx("Такси", 80.0),
            tx("Кофе", 30.0),
            tx("", 200.0)
        )
        val buckets = aggregateNoteBuckets(list, keywords = "")

        buckets.last().isOther shouldBe true
        buckets.last().transactions shouldBe listOf(tx("", 200.0), tx("Такси", 80.0), tx("Кофе", 30.0))
    }

    @Test
    fun `note bucket transactions default to empty list`() {
        NoteBucket("x", 1.0).transactions shouldBe emptyList<Transaction>()
    }
```

Примечание к порядку в «Другое»: сначала пустые примечания (порядок исходного списка), затем группы хвоста за топ-5 (в порядке сортировки по `|сумме|`).

- [ ] **Step 2: Запустить тесты — убедиться, что падает**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"`
Expected: FAIL — `NoteBucket` не имеет свойства `transactions` (ошибка компиляции). Это RED шаг TDD.

- [ ] **Step 3: Переписать `NoteBuckets.kt`**

Полностью заменить `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\utils\NoteBuckets.kt` на:

```kotlin
package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import java.util.Locale
import kotlin.math.abs

data class NoteBucket(
    val label: String,
    val amount: Double,
    val isOther: Boolean = false,
    val transactions: List<Transaction> = emptyList()
)

fun parseKeywords(raw: String): List<String> =
    raw.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }

fun aggregateNoteBuckets(
    transactions: List<Transaction>,
    keywords: String,
    top: Int = 5,
    otherLabel: String = "Другое"
): List<NoteBucket> {
    if (transactions.isEmpty()) return emptyList()

    val keywordPairs = parseKeywords(keywords).map { raw -> raw to raw.lowercase(Locale.ROOT) }

    val amounts = linkedMapOf<String, Double>()
    val labels = linkedMapOf<String, String>()
    val groupedTx = linkedMapOf<String, MutableList<Transaction>>()
    val otherTx = mutableListOf<Transaction>()

    for (tx in transactions) {
        val noteLower = tx.note.trim().lowercase(Locale.ROOT)
        val match = keywordPairs.firstOrNull { noteLower.contains(it.second) }
        when {
            match != null -> {
                amounts[match.second] = (amounts[match.second] ?: 0.0) + tx.amount
                labels.putIfAbsent(match.second, match.first)
                groupedTx.getOrPut(match.second) { mutableListOf() }.add(tx)
            }
            noteLower.isNotEmpty() -> {
                amounts[noteLower] = (amounts[noteLower] ?: 0.0) + tx.amount
                labels.putIfAbsent(noteLower, tx.note.trim())
                groupedTx.getOrPut(noteLower) { mutableListOf() }.add(tx)
            }
            else -> otherTx.add(tx)
        }
    }

    val ordered = amounts.entries.sortedByDescending { abs(it.value) }
    val topEntries = ordered.take(top)
    val buckets = topEntries.map { (key, amount) ->
        NoteBucket(labels.getValue(key), amount, transactions = groupedTx.getValue(key))
    }.toMutableList()

    val tailEntries = ordered.drop(top)
    val tailTx = tailEntries.flatMap { (key, _) -> groupedTx.getValue(key) }
    val tailAmount = tailEntries.sumOf { it.value }
    val otherTotal = otherTx.sumOf { it.amount } + tailAmount
    if (otherTotal != 0.0) {
        buckets += NoteBucket(otherLabel, otherTotal, isOther = true, transactions = otherTx + tailTx)
    }
    return buckets
}
```

Поведение label/amount/isOther прежнее (для «Другое» `otherTotal == otherAmount + tailAmount` — то же число, что и раньше; единственное новое — `transactions`).

- [ ] **Step 4: Зелёный прогон — NoteBucketsTest, затем весь suite**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"`
Expected: PASS, 17/17 (14 старых + 3 новых).

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный (136 тестов — NoteBucketsTest вырос с 14 до 17).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt
git commit -m "feat: лидерборд хранит транзакции каждой группы"
```

---

### Task 2: Аккордеон в `LeaderboardCard` + строки a11y

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`

**Interfaces:**
- Consumes: `NoteBucket.transactions: List<Transaction>` из Task 1; `SwipeTransactionRow(transaction, swipeState, categoryVisuals, subtitle, valueColorOverride, contentDescription, masked, onEdit, onDelete)` (существует); `rememberSwipeState(): SwipeState` (существует).
- Produces: приватная `LeaderboardCard(buckets, catIcon, catColor, catVisuals, otherLabel, onEdit, onDelete, modifier)` и приватная `AccordionRow(...)` — используются только этим экраном. Строки `R.string.leaderboard_expand` / `R.string.leaderboard_collapse`.

- [ ] **Step 1: Добавить строки в `strings.xml`**

В `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\res\values\strings.xml` сразу после строки `    <string name="donut_other">Другое</string>` (строка 91) добавить:

```xml
    <string name="leaderboard_expand">Развернуть</string>
    <string name="leaderboard_collapse">Свернуть</string>
```

- [ ] **Step 2: Обновить импорты экрана**

В `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\screens\CategoryTransactionsScreen.kt` добавить импорты (в соответствующие алфавитные группы):

```kotlin
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.financetrackercompose.ui.CategoryVisuals
import com.example.financetrackercompose.ui.components.SwipeState
import com.example.financetrackercompose.ui.tokens.Radius
```

И удалить ставший неиспользуемым:
```kotlin
import androidx.compose.ui.semantics.clearAndSetSemantics
```

- [ ] **Step 3: Обновить вызов `LeaderboardCard`**

В `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`, строки 217–226, заменить:

```kotlin
                if (!masked && buckets.size >= 2) {
                    LeaderboardCard(
                        buckets = buckets,
                        otherLabel = otherLabel,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                val swipeState = rememberSwipeState()
```

на:

```kotlin
                if (!masked && buckets.size >= 2) {
                    LeaderboardCard(
                        buckets = buckets,
                        catIcon = catIcon,
                        catColor = catColor,
                        catVisuals = catVisuals,
                        otherLabel = otherLabel,
                        onEdit = { id ->
                            navController.navigate(Screen.EditTransaction(id).route) { launchSingleTop = true }
                        },
                        onDelete = { transaction -> viewModel.deleteTransaction(transaction) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                val swipeState = rememberSwipeState()
```

`catIcon` (`ImageVector`) и `catColor` (`Color`) уже объявлены выше (строки 84–92); `catVisuals` — строки 94–100.

- [ ] **Step 4: Заменить `LeaderboardCard`, `LeaderboardRow`, удалить `LeaderboardRowData`**

В том же файле полностью заменить блок от `@Composable\nprivate fun LeaderboardCard(` (строка 267) до конца файла (удалив старые `LeaderboardRow`, `LeaderboardRowData`) на:

```kotlin
@Composable
private fun LeaderboardCard(
    buckets: List<NoteBucket>,
    catIcon: ImageVector,
    catColor: Color,
    catVisuals: CategoryVisuals,
    otherLabel: String,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val expandDesc = stringResource(R.string.leaderboard_expand)
    val collapseDesc = stringResource(R.string.leaderboard_collapse)
    val expandedKeys = rememberSaveable { mutableStateListOf<String>() }
    val swipeState = rememberSwipeState()

    Card(
        modifier = modifier.elevationShadow(ElevationLevel.SMALL, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FinanceTheme.colors.backgroundElevated01)
    ) {
        Column(Modifier.padding(16.dp)) {
            buckets.forEach { bucket ->
                val key = if (bucket.isOther) "other:$otherLabel" else bucket.label
                val expanded = key in expandedKeys
                AccordionRow(
                    bucket = bucket,
                    catIcon = catIcon,
                    catColor = catColor,
                    catVisuals = catVisuals,
                    expanded = expanded,
                    onToggle = {
                        if (expanded) expandedKeys.remove(key) else expandedKeys.add(key)
                    },
                    expandDesc = expandDesc,
                    collapseDesc = collapseDesc,
                    swipeState = swipeState,
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun AccordionRow(
    bucket: NoteBucket,
    catIcon: ImageVector,
    catColor: Color,
    catVisuals: CategoryVisuals,
    expanded: Boolean,
    onToggle: () -> Unit,
    expandDesc: String,
    collapseDesc: String,
    swipeState: SwipeState,
    onEdit: (Long) -> Unit,
    onDelete: (Transaction) -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "leaderboardChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.lg))
                .toggleable(
                    value = expanded,
                    role = Role.Button,
                    onValueChange = { onToggle() }
                )
                .semantics {
                    contentDescription = buildString {
                        append(bucket.label).append(", ").append(formatMoney(bucket.amount))
                    }
                    stateDescription = if (expanded) collapseDesc else expandDesc
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radius.lg))
                    .background(catColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = catIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = bucket.label,
                style = FinanceTypography.label2,
                color = FinanceTheme.colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatMoney(bucket.amount),
                style = FinanceTypography.label2_strong,
                color = FinanceTheme.colors.textSoft
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier.rotate(chevronRotation),
                tint = FinanceTheme.colors.textSoft
            )
        }

        if (expanded) {
            Column(
                modifier = Modifier.padding(start = 56.dp, top = 4.dp, bottom = 4.dp)
            ) {
                bucket.transactions.forEach { transaction ->
                    SwipeTransactionRow(
                        transaction = transaction,
                        swipeState = swipeState,
                        categoryVisuals = catVisuals,
                        subtitle = formatDateTime(transaction.date),
                        valueColorOverride = FinanceTheme.colors.textDefault,
                        contentDescription = null,
                        masked = false,
                        onEdit = { onEdit(transaction.id) },
                        onDelete = { onDelete(transaction) }
                    )
                }
            }
        }
    }
}
```

Удаляемые типы: `private fun LeaderboardRow(row: LeaderboardRowData)` и `private data class LeaderboardRowData`. Внутри раскрытой группы транзакции идут в исходном порядке (состав из `bucket.transactions`).

Проверить после замены: `rememberSaveable { mutableStateListOf<String>() }` — расширение `mutableStateListOf(String)` из `androidx.compose.runtime` (уже покрыто `import androidx.compose.runtime.*`); `mutableStateListOf` нужен, потому что `Set` не сериализуется AutoSaver, а список — сериализуется.

**Correction (2026-09-09, устройство):** это допущение неверно — `SnapshotStateList` НЕ сохраняется дефолтным `SaveableStateRegistry` (краш `SnapshotStateList cannot be saved` при первом составе экрана). Рабочая форма: `rememberSaveable(saver = listSaver<SnapshotStateList<String>, String>(save = { it.toList() }, restore = { it.toMutableStateList() })) { mutableStateListOf() }` + `import androidx.compose.runtime.snapshots.SnapshotStateList`. Детали — `docs/history.md` (2026-09-09) и backlog 10.2.

- [ ] **Step 5: Скомпилировать и прогнать suite**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL (если ошибка — обычно неиспользуемый импорт или тип; проверьте, что все добавленные импорты используются, а `clearAndSetSemantics` действительно больше нигде не нужен).

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный (136 тестов).

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt app/src/main/res/values/strings.xml
git commit -m "feat: аккордеон-строки лидерборда категории"
```

---

### Task 3: История изменений

**Files:**
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: фактические результаты Task 1–2 (коммиты).
- Produces: запись в `docs/history.md`; леджер SDD обновляет контроллер после ревью (в этот коммит не входит).

- [ ] **Step 1: Дописать запись в конец `docs/history.md`**

```markdown
## Лидерборд категории: аккордеон-строки (2026-09-09)

- Каждая строка лидерборда — независимый аккордеон: строка = иконка категории + название группы + сумма + шеврон; тап раскрывает транзакции группы через SwipeTransactionRow (дата + примечание + сумма, swipe редактировать/удалить). Ранг и счётчик не показываются.
- `NoteBucket.transactions` — состав каждой группы (порядок исходного списка); «Другое» раскрывает пустые примечания + хвост за топ-5. Агрегация label/amount/isOther (топ-5 по |сумме|) не менялась.
- Состояние раскрытости — `rememberSaveable` (переживает ротацию), несколько строк одновременно, по умолчанию свёрнуто. A11y: роль кнопки + «Развернуть»/«Свернуть». Визуальная проверка на устройстве — пользователем (backlog 9.19).
```

- [ ] **Step 2: Commit**

```bash
git add docs/history.md
git commit -m "docs: аккордеон-строки лидерборда категории"
```