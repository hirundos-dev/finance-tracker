# Пончик v2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Группировка примечаний пончика по частотному слову (со стоп-словами) и легенда-чипы с суммами вместо процентов.

**Architecture:** `aggregateNoteBuckets` в `utils/NoteBuckets.kt` переписывается на корпусный частотный ключ (токенизация + стоп-слова + тай-брейк), `NoteBucket` теряет поле `percent`. Task 1 фиксирует ломающее изменение API вместе с минимальным апдейтом единственного потребителя (легенда показывает `formatMoney` в существующих строках). Task 2 — чисто визуальная замена строк на чипы `FlowRow`. `DonutChart` не меняется.

**Tech Stack:** Kotlin, JUnit4 + Kotest, Compose Foundation (`FlowRow`, `ExperimentalLayoutApi`), Hilt/Room не затрагиваются.

## Global Constraints

- JDK: `C:\Program Files\Android\Android Studio1\jbr`. Сборка из PowerShell: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest` и `... .\gradlew.bat :app:compileDebugKotlin`.
- Все user-visible строки — в `res/values/strings.xml` (для v2 новых не требуется; удаляется `donut_percent`).
- `NoteBucket(label: String, amount: Double, isOther: Boolean = false)` — `percent` удалён. Единственный потребитель — `CategoryTransactionsScreen.kt`.
- Сигнатура `aggregateNoteBuckets(transactions: List<Transaction>, top: Int = 5, otherLabel: String = "Другое"): List<NoteBucket>` сохраняется.
- Никаких новых библиотек; `FlowRow` из Foundation (уже в зависимостях).
- Стоп-слова и токенизация — только `Locale.ROOT`.
- Коммит после каждой задачи (стиль `feat:`/`refactor:`/`docs:`), стейджить только свои файлы (не `.idea/*`).
- Токены в stop-list: предлоги/союзы/частицы (`в`, `на`, `за`, `и`, `с`, `по`, `из`, `о`, `не`) + слова операций (`оплата`, `оплаты`, `покупка`, `покупки`, `перевод`, `переводы`, `заказ`, `заказы`, `касса`, `чек`, `товар`, `товары`).

---

### Task 1: Частотный агрегатор + обновление потребителя (percent → formatMoney)

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt` (полностью)
- Modify: `app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt` (полностью)
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt` (только строки с `percent`: `private data class DonutLegendRowData`, конструктор `DonutLegendRowData(...)`, текст справа в `DonutLegendRow`)
- Modify: `app/src/main/res/values/strings.xml` (удалить `donut_percent`, строка 92)

**Interfaces:**
- Produces: `NoteBucket(label: String, amount: Double, isOther: Boolean = false)`; `aggregateNoteBuckets(...)`; легенда на этом этапе — вертикальные строки, справа `formatMoney(amount)`.
- Consumes: ничего из других задач.

**Детали алгоритма (совпадают со спекой v2):**
- Токенизация: `split(Regex("[^\\p{L}\\p{N}]+"))` + отсев пустых; сравнение по `lowercase(Locale.ROOT)`.
- Частоты — по всему корпусу, только для не-стоп токенов.
- Ключ примечания: не-стоп токены, максимум частоты; ничья — первый по порядку в примечании.
- Нет кандидатов (пусто/стоп-only) → «Другое».
- Метка сегмента: ключ в оригинальном регистре из первой операции, где токен встречается (порядок входного списка).

- [ ] **Step 1: Переписать тестовый набор падающими тестами**

Полностью заменить `app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt`:

```kotlin
package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import com.example.financetrackercompose.data.TransactionType
import io.kotest.matchers.shouldBe
import org.junit.Test

class NoteBucketsTest {

    private fun tx(note: String, amount: Double) = Transaction(
        amount = amount,
        category = "Cat",
        type = TransactionType.EXPENSE,
        date = 0L,
        note = note
    )

    @Test
    fun `empty input returns empty list`() {
        aggregateNoteBuckets(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `frequent word groups repeated merchant with extra words`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок суббота", 1000.0), tx("рынок", 500.0))
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1500.0
    }

    @Test
    fun `word order does not affect grouping`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("суббота рынок", 400.0), tx("рынок", 600.0))
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1000.0
    }

    @Test
    fun `stop word is not used as bucket key`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("оплата рынок", 300.0), tx("рынок", 700.0))
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1000.0
    }

    @Test
    fun `stop-only and blank notes go to other`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("оплата", 200.0), tx("", 100.0), tx("рынок", 700.0))
        )

        buckets.size shouldBe 2
        buckets[0].label shouldBe "рынок"
        buckets[0].amount shouldBe 700.0
        buckets[1].label shouldBe "Другое"
        buckets[1].amount shouldBe 300.0
        buckets[1].isOther shouldBe true
    }

    @Test
    fun `higher corpus frequency wins the key`() {
        val buckets = aggregateNoteBuckets(
            listOf(
                tx("магнит кофе", 100.0),
                tx("кофе", 200.0),
                tx("кофе", 300.0),
                tx("магнит", 50.0)
            )
        )

        // "кофе" встречается 3 раза, "магнит" — 2: «магнит кофе» группируется по "кофе".
        buckets.map { it.label } shouldBe listOf("кофе", "магнит")
        buckets[0].amount shouldBe 600.0
        buckets[1].amount shouldBe 50.0
    }

    @Test
    fun `tie break picks token that appears first in the note`() {
        val buckets = aggregateNoteBuckets(
            listOf(
                tx("магнит пятёрочка", 100.0),
                tx("пятёрочка", 200.0),
                tx("магнит", 50.0)
            )
        )

        // Частоты равны (по 2). «магнит пятёрочка» присоединяется к группе "магнит" (первый в примечании).
        buckets.map { it.label } shouldBe listOf("пятёрочка", "магнит")
        buckets[0].amount shouldBe 200.0
        buckets[1].amount shouldBe 150.0
    }

    @Test
    fun `label uses original casing of first occurrence`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("МАГНИТ", 400.0), tx("магнит", 600.0))
        )

        buckets.map { it.label } shouldBe listOf("МАГНИТ")
        buckets.single().amount shouldBe 1000.0
    }

    @Test
    fun `top five buckets plus other with isOther flags`() {
        val list = listOf(
            tx("Магнит", 1000.0),
            tx("магнит", 500.0),
            tx("Пятёрочка", 300.0),
            tx("", 200.0),
            tx("АЗС", 150.0),
            tx("Интернет", 100.0),
            tx("Кино", 90.0),
            tx("Такси", 80.0),
            tx("Кофе", 30.0)
        )
        val buckets = aggregateNoteBuckets(list)

        buckets.size shouldBe 6
        buckets[0].label shouldBe "Магнит"
        buckets[0].amount shouldBe 1500.0
        buckets[0].isOther shouldBe false
        buckets[1].label shouldBe "Пятёрочка"
        buckets.last().label shouldBe "Другое"
        buckets.last().amount shouldBe 310.0
        buckets.last().isOther shouldBe true
    }

    @Test
    fun `other bucket is omitted when nothing is left`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 100.0), tx("Пятёрочка", 300.0))
        )

        buckets.map { it.label } shouldBe listOf("Пятёрочка", "Магнит")
        buckets.none { it.isOther } shouldBe true
    }

    @Test
    fun `custom other label is used`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 100.0), tx("", 300.0)),
            otherLabel = "Без примечаний"
        )

        buckets.last().label shouldBe "Без примечаний"
        buckets.last().amount shouldBe 300.0
    }

    @Test
    fun `equal sum ties keep insertion order`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("А", 500.0), tx("Б", 500.0))
        )

        buckets.map { it.label } shouldBe listOf("А", "Б")
    }

    @Test
    fun `notes surrounded by whitespace and punctuation tokenize correctly`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("  рынок, мама ", 400.0), tx("рынок", 600.0))
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1000.0
    }
}
```

- [ ] **Step 2: Запустить тесты — убедиться, что падают**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"`
Expected: FAIL — набор соберётся (поля `label`/`amount`/`isOther` и сигнатура на месте), но частотные и токенизационные кейсы не проходят на старом точном матчинге.

- [ ] **Step 3: Переписать `NoteBuckets.kt` + минимальный апдейт screen + удалить `donut_percent`**

Заменить полностью `app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt`:

```kotlin
package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import java.util.Locale
import kotlin.math.abs

data class NoteBucket(
    val label: String,
    val amount: Double,
    val isOther: Boolean = false
)

private val STOP_WORDS = setOf(
    "в", "на", "за", "и", "с", "по", "из", "о", "не",
    "оплата", "оплаты", "покупка", "покупки", "перевод", "переводы",
    "заказ", "заказы", "касса", "чек", "товар", "товары"
)

private val TOKEN_REGEX = Regex("[^\\p{L}\\p{N}]+")

private fun String.tokens(): List<String> =
    split(TOKEN_REGEX).filter { it.isNotEmpty() }.map { it.lowercase(Locale.ROOT) }

fun aggregateNoteBuckets(
    transactions: List<Transaction>,
    top: Int = 5,
    otherLabel: String = "Другое"
): List<NoteBucket> {
    if (transactions.isEmpty()) return emptyList()

    val frequencies = mutableMapOf<String, Int>()
    for (tx in transactions) {
        for (token in tx.note.tokens()) {
            if (token !in STOP_WORDS) frequencies[token] = (frequencies[token] ?: 0) + 1
        }
    }

    fun keyOf(note: String): String? {
        val tokens = note.tokens()
        val candidates = tokens.filter { it !in STOP_WORDS }
        if (candidates.isEmpty()) return null
        return candidates.maxWithOrNull { a, b ->
            val fa = frequencies[a] ?: 0
            val fb = frequencies[b] ?: 0
            if (fa != fb) fa - fb
            else tokens.indexOf(b) - tokens.indexOf(a)
        }
    }

    val groups = linkedMapOf<String, Double>()
    for (tx in transactions) {
        val key = keyOf(tx.note) ?: continue
        groups[key] = (groups[key] ?: 0.0) + tx.amount
    }

    fun labelFor(key: String): String {
        for (tx in transactions) {
            val lowered = tx.note.lowercase(Locale.ROOT)
            val tokensLower = lowered.split(TOKEN_REGEX).filter { it.isNotEmpty() }
            val idx = tokensLower.indexOf(key)
            if (idx != -1) {
                return tx.note.split(TOKEN_REGEX).filter { it.isNotEmpty() }[idx]
            }
        }
        return key
    }

    val ordered = groups.entries.sortedByDescending { abs(it.value) }
    val topEntries = ordered.take(top)
    val otherAmount = ordered.drop(top).sumOf { it.value } +
        transactions.filter { keyOf(it.note) == null }.sumOf { it.amount }

    val buckets = topEntries.map { (key, amount) -> NoteBucket(labelFor(key), amount) }.toMutableList()
    if (otherAmount != 0.0) buckets += NoteBucket(otherLabel, otherAmount, isOther = true)
    return buckets
}
```

Заменить в `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt` блок `DonutLegendRowData`/конструктора/текста легенды (процент → сумма):

```kotlin
            val rows = remember(buckets, otherLabel) {
                buckets.map { bucket ->
                    val color = if (bucket.isOther) DonutNeutralColor
                    else DonutSegmentPalette[paletteIndex++]
                    DonutLegendRowData(
                        color = color,
                        label = bucket.label,
                        amount = bucket.amount,
                        share = (abs(bucket.amount) / totalAbs).toFloat()
                    )
                }
            }
```

```kotlin
        Text(
            text = formatMoney(row.amount),
            style = FinanceTypography.label2_strong,
            color = FinanceTheme.colors.textSoft
        )
    }
}

private data class DonutLegendRowData(
    val color: Color,
    val label: String,
    val amount: Double,
    val share: Float
)
```

И в том же composable заменить a11y-строку (содержала `row.percent`):

```kotlin
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clearAndSetSemantics { contentDescription = "${row.label}, ${formatMoney(row.amount)}" },
        verticalAlignment = Alignment.CenterVertically
    )
```

`formatMoney` уже импортирован (строка 45).

Удалить из `app/src/main/res/values/strings.xml` строку: `<string name="donut_percent">%1$d %%</string>`.

- [ ] **Step 4: Проверить компиляцию и весь unit-набор**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный (129 активных тестов, NoteBucketsTest 13).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt app/src/main/res/values/strings.xml
git commit -m "feat: частотная группировка примечаний пончика — ключ-слово, стоп-слова, суммы вместо процентов"
```

---

### Task 2: Легенда-чипы `FlowRow` (визуальный редизайн)

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt` (метод `DonutLegendRow` → `DonutLegendChip`; вызов в `DonutCard` — строки легенды → `FlowRow`)

**Interfaces:**
- Consumes: `NoteBucket(label, amount, isOther)` из Task 1; `DonutLegendRowData(color, label, amount, share)` из Task 1; `DonutChart`, `DonutSegmentPalette`, `DonutNeutralColor` (без изменений).
- Produces: чипы легенды, wrap в `FlowRow`.

**Импорты (добавить):** `androidx.compose.foundation.layout.ExperimentalLayoutApi`, `androidx.compose.foundation.layout.FlowRow`, `androidx.compose.foundation.layout.Arrangement` (если нет), `RoundedCornerShape`/`CircleShape`/`TextOverflow` уже есть.

- [ ] **Step 1: Заменить вызов легенды в `DonutCard`**

В `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\screens\CategoryTransactionsScreen.kt` заменить блок (текущий вид после Task 1):

```kotlin
            Spacer(modifier = Modifier.height(8.dp))

            rows.forEach { row ->
                DonutLegendRow(row)
            }
```

на:

```kotlin
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rows.forEach { row ->
                    DonutLegendChip(row)
                }
            }
```

- [ ] **Step 2: Заменить последнюю строку-подпись на ассерт-подпись `DonutLegendRow`, чип-подпись**

Заменить composable `DonutLegendRow` (весь блок до `private data class DonutLegendRowData`) на:

```kotlin
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DonutLegendChip(row: DonutLegendRowData) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(FinanceTheme.colors.backgroundElevated02)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = "${row.label}, ${formatMoney(row.amount)}" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(row.color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = row.label,
            style = FinanceTypography.label2,
            color = FinanceTheme.colors.textDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formatMoney(row.amount),
            style = FinanceTypography.label2_strong,
            color = FinanceTheme.colors.textSoft
        )
    }
}
```

`DonutLegendRowData(color, label, amount, share)` из Task 1 сохраняется **без изменений** (заодно проверить, что `share` по-прежнему используется для кольца: `DonutChart(slices = rows.map { it.color to it.share })`).

- [ ] **Step 3: Проверить компиляцию и unit-набор**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный, без изменений относительно Task 1.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt
git commit -m "refactor: легенда пончика — чипы FlowRow (пятно + label + сумма)"
```

---

### Task 3: Обновить документацию и леджер

**Files:**
- Modify: `docs/history.md`
- Modify: `.superpowers/sdd/progress.md`

- [ ] **Step 1: Добавить запись в `docs/history.md`**

В конец файла:

```markdown
## Пончик v2 — суммы и частотная группировка (2026-09-08)

- Частотный ключ примечания (стоп-слова, тай-брейк по порядку); percent удалён из NoteBucket и строк donut_percent.
- Легенда — чипы FlowRow: точка + label + formatMoney(amount); маска и условия показа без изменений.
- NoteBucketsTest переписан (13 кейсов). Визуальная проверка чипов на устройстве не выполнялась (нет эмулятора) — остаточный риск в тёмной теме.
```

- [ ] **Step 2: Обновить `.superpowers/sdd/progress.md`**

В конец файла секция (хэши — фактические SHA из `git log`, подставить после Task 1–2):

```markdown
## Plan: donut-v2 (2026-09-08, master)

| Task | Status | Commits | Review |
|------|--------|---------|--------|
| 1 | DONE | <actual-sha-task-1> | - |
| 2 | DONE | <actual-sha-task-2> | - |
```

- [ ] **Step 3: Commit**

```bash
git add docs/history.md .superpowers/sdd/progress.md
git commit -m "docs: пончик v2 — записи history и леджер"
```