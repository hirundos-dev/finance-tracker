# Пончик «По примечаниям» — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Показать в экране категории пончик-диаграмму, разбивающую операции категории за период по тексту примечания (top-5 + «Другое»), без рублёвых сумм, скрываемый при face-down-маске.

**Architecture:** Чистая функция `aggregateNoteBuckets` (utils) разбивает уже загруженный список операций категории на сегменты; общий компонент `DonutChart` извлекается из приватного `AllCategoriesPieChart` (Dashboard без изменения поведения); `CategoryTransactionsScreen` рисует карточку пончика + легенду между шапкой и списком.

**Tech Stack:** Kotlin, Jetpack Compose (Canvas/stroke-дуги), Room-данные из `FinanceViewModel.getTransactionsByCategoryAndDate`, JUnit4 + Kotest `shouldBe` для тестов.

## Global Constraints

- Строки пользовательского интерфейса — только в `res/values/strings.xml`, без хардкода в коде.
- Новых библиотек не добавляем. Схему БД не меняем.
- minSdk 26, targetSdk 36, compileSdk 36.
- Стиль кода — Kotlin Coding Conventions; в новом коде без комментариев (кроме ссылок на существующий стиль при необходимости).
- Поведение кольца Dashboard должно остаться идентичным (одинаковые `gapAngle`, старт `-90°`, формула `sweep = share × (360 − n×gap)`).
- Перед каждым коммитом: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
- Каждое изменение кода — запись в `docs/history.md` (safe-fix Phase 4).
- НЕ стейджить `.idea/deploymentTargetSelector.xml`.
- Тестовый паттерн: `org.junit.Test` + `io.kotest.matchers.shouldBe` (см. `FormatUtilsTest.kt`, `FaceDownToggleGateTest.kt`).

---

### Task 1: Агрегатор сегментов `NoteBuckets`

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt`
- Test: `app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt`

**Interfaces:**
- Produces: `data class NoteBucket(label: String, amount: Double, percent: Int)` и `fun aggregateNoteBuckets(transactions: List<Transaction>, top: Int = 5, otherLabel: String = "Другое"): List<NoteBucket>` — сегменты отсортированы по убыванию `|amount|`, «Другое» всегда последним. Задача 3 использует эти сигнатуры.

- [ ] **Step 1: Write the failing test**

`app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt`:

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
    fun `top five buckets plus other in descending order`() {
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
        buckets[0].percent shouldBe 61
        buckets[1].label shouldBe "Пятёрочка"
        buckets[1].percent shouldBe 12
        buckets.last().label shouldBe "Другое"
        buckets.last().amount shouldBe 310.0
        buckets.last().percent shouldBe 13
    }

    @Test
    fun `blank notes go to other and never to top`() {
        val blanks = (1..15).map { tx("", 10.0) }
        val top = listOf(tx("Своё", 500.0), tx("Аренда", 300.0))

        val buckets = aggregateNoteBuckets(blanks + top)

        buckets.size shouldBe 3
        buckets[0].label shouldBe "Своё"
        buckets[1].label shouldBe "Аренда"
        buckets[2].label shouldBe "Другое"
        buckets[2].amount shouldBe 150.0
    }

    @Test
    fun `case-insensitive notes merge into one bucket with original casing label`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("магнит", 400.0), tx("Магнит", 600.0))
        )

        buckets.size shouldBe 1
        buckets[0].label shouldBe "Магнит"
        buckets[0].amount shouldBe 1000.0
        buckets[0].percent shouldBe 100
    }

    @Test
    fun `other bucket is omitted when nothing is left`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 100.0), tx("Пятёрочка", 300.0))
        )

        buckets.map { it.label } shouldBe listOf("Пятёрочка", "Магнит")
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
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"`
Expected: FAIL — `aggregateNoteBuckets` не найдена (unresolved reference).

- [ ] **Step 3: Write minimal implementation**

`app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt`:

```kotlin
package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.Transaction
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class NoteBucket(
    val label: String,
    val amount: Double,
    val percent: Int
)

fun aggregateNoteBuckets(
    transactions: List<Transaction>,
    top: Int = 5,
    otherLabel: String = "Другое"
): List<NoteBucket> {
    if (transactions.isEmpty()) return emptyList()

    val groups = linkedMapOf<String, MutableList<Transaction>>()
    var otherAmount = 0.0
    for (tx in transactions) {
        val trimmed = tx.note.trim()
        if (trimmed.isNotEmpty()) {
            groups.getOrPut(trimmed.lowercase(Locale.ROOT)) { mutableListOf() }.add(tx)
        } else {
            otherAmount += tx.amount
        }
    }

    val ordered = groups.entries.sortedByDescending { abs(it.value.sumOf { t -> t.amount }) }
    val topEntries = ordered.take(top)
    val restAmount = ordered.drop(top).sumOf { (_, txs) -> txs.sumOf { it.amount } } + otherAmount

    val buckets = topEntries.map { (_, txs) ->
        val label = txs.maxByOrNull { it.note.trim().length }!!.note.trim()
        NoteBucket(label, txs.sumOf { it.amount }, 0)
    }.toMutableList()

    if (restAmount != 0.0) {
        buckets += NoteBucket(otherLabel, restAmount, 0)
    }

    val denominator = buckets.sumOf { abs(it.amount) }
    if (denominator == 0.0) return emptyList()

    return buckets.map { it.copy(percent = round(abs(it.amount) / denominator * 100).toInt()) }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"`
Expected: PASS (6 tests).

- [ ] **Step 5: Record in `docs/history.md`**

Append (под текущей датой 2026-09-08) запись: «feat: пончик «по примечаниям» — агрегатор `NoteBuckets` (top-5 + Другое, lowercase-слияние, пустые в Другое)».

- [ ] **Step 6: Commit**

```text
git add app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt docs/history.md
git commit -m "feat: агрегатор пончика «по примечаниям» (NoteBuckets)"
```

---

### Task 2: Извлечение компонента `DonutChart`

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/DonutChart.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/Dashboard.kt` (удалить `AllCategoriesPieChart`, использовать `DonutChart`)

**Interfaces:**
- Consumes: — (pure refactor)
- Produces: `@Composable fun DonutChart(label: String?, slices: List<Pair<Color, Float>>, modifier: Modifier = Modifier, containerHeight: Dp = 180.dp, canvasSize: Dp = 200.dp, strokeWidth: Float = 72f, gapAngle: Float = 2f)` — `slices` = (цвет, доля от полного круга), нулевые доли отбрасываются внутри. `val DonutSegmentPalette: List<Color>` (7 цветов) и `val DonutNeutralColor: Color` — используются в Задаче 3.

- [ ] **Step 1: Create the component**

`app/src/main/java/com/example/financetrackercompose/ui/components/DonutChart.kt`:

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography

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

@Composable
fun DonutChart(
    label: String?,
    slices: List<Pair<Color, Float>>,
    modifier: Modifier = Modifier,
    containerHeight: Dp = 180.dp,
    canvasSize: Dp = 200.dp,
    strokeWidth: Float = 72f,
    gapAngle: Float = 2f
) {
    Box(
        modifier = modifier.height(containerHeight),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(canvasSize).padding(8.dp)) {
            val diameter = size.minDimension - strokeWidth * 1.5f
            val nonZero = slices.filter { it.second > 0f }
            val numSegments = nonZero.size
            val availableSweep = (360f - numSegments * gapAngle).coerceAtLeast(0f)
            var startAngle = -90f

            nonZero.forEach { (color, share) ->
                val fullSweep = share * availableSweep
                val topLeft = Offset(
                    (size.width - diameter) / 2f,
                    (size.height - diameter) / 2f
                )
                if (fullSweep > 0f) {
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = fullSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth)
                    )
                }
                startAngle += fullSweep + gapAngle
            }
        }

        if (label != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = FinanceTypography.h4,
                    color = FinanceTheme.colors.textDefault
                )
            }
        }
    }
}
```

Примечание: `Text` использует импорт `androidx.compose.material3.Text` — он уже покрыт `import androidx.compose.material3.*`? В новом файле добавьте `import androidx.compose.material3.Text`.

- [ ] **Step 2: Rewire Dashboard**

`app/src/main/java/com/example/financetrackercompose/screens/Dashboard.kt`:

1. Заменить вызов `AllCategoriesPieChart(...)` (строки 223–228) на:

```kotlin
DonutChart(
    label = data.label,
    slices = remember(data) {
        data.categories
            .filter { it.amount != 0.0 }
            .map { Color(it.color) to (kotlin.math.abs(it.amount) / (data.income + data.expense)).toFloat() }
    },
    modifier = Modifier.fillMaxWidth()
)
```

2. Удалить приватную функцию `AllCategoriesPieChart` (строки 346–401) целиком.
3. Добавить импорт `com.example.financetrackercompose.ui.components.DonutChart`. Оставить неиспользуемые импорты `Canvas`/`Offset`/`Size`/`Stroke` как есть — это не ошибка сборки (warning). Замечание: формулы доли и `gapAngle` из старой функции перенесены в компонент дословно.

- [ ] **Step 3: Compile**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Run full unit suite**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL, все тесты зелёные (без учёта новых тестов Задачи 1 — 119/125).

- [ ] **Step 5: Record in `docs/history.md`**

Append: «refactor: вынести `DonutChart` из `AllCategoriesPieChart` (Dashboard без изменения поведения)».

- [ ] **Step 6: Commit**

```text
git add app/src/main/java/com/example/financetrackercompose/ui/components/DonutChart.kt app/src/main/java/com/example/financetrackercompose/screens/Dashboard.kt docs/history.md
git commit -m "refactor: вынести DonutChart из AllCategoriesPieChart"
```

---

### Task 3: Пончик в экране категории

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`
- Modify: `app/src/main/res/values/strings.xml` (новые строки `donut_other`, `donut_percent`)

**Interfaces:**
- Consumes: `aggregateNoteBuckets`/`NoteBucket` (Task 1), `DonutChart`/`DonutSegmentPalette`/`DonutNeutralColor` (Task 2), `masked` из `settingsViewModel` (уже есть в экране).
- Produces: карточка пончика между шапкой категории и списком операций; скрытие при `masked` или `buckets.size < 2`.

- [ ] **Step 1: Add strings**

`app/src/main/res/values/strings.xml` — добавить рядом с `privacy_amount_placeholder`:

```xml
<string name="donut_other">Другое</string>
<string name="donut_percent">%1$d %%</string>
```

- [ ] **Step 2: Add imports**

`CategoryTransactionsScreen.kt` — добавить импорты:

```kotlin
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.example.financetrackercompose.ui.components.DonutChart
import com.example.financetrackercompose.ui.components.DonutNeutralColor
import com.example.financetrackercompose.ui.components.DonutSegmentPalette
import com.example.financetrackercompose.utils.NoteBucket
import com.example.financetrackercompose.utils.aggregateNoteBuckets
import kotlin.math.abs
```

- [ ] **Step 3: Compute buckets in the screen**

В `CategoryTransactionsScreen`, после `val currentAmount = ...` (строка ~115), добавить:

```kotlin
val otherLabel = stringResource(R.string.donut_other)
val buckets = remember(transactions, otherLabel) {
    aggregateNoteBuckets(transactions, otherLabel = otherLabel)
}
```

- [ ] **Step 4: Insert donut card before the list**

В ветке `else` (после `} else {` на строке ~205, где `transactions` не пуст), ПЕРЕД `val swipeState = rememberSwipeState()` добавить:

```kotlin
if (!masked && buckets.size >= 2) {
    DonutCard(
        buckets = buckets,
        otherLabel = otherLabel,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(12.dp))
}
```

- [ ] **Step 5: Add `DonutCard` composable**

В конец файла `CategoryTransactionsScreen.kt` (после закрывающей скобки `fun CategoryTransactionsScreen`) добавить:

```kotlin
@Composable
private fun DonutCard(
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
            val totalAbs = buckets.sumOf { abs(it.amount) }
            var paletteIndex = 0
            val rows = remember(buckets, otherLabel) {
                buckets.map { bucket ->
                    val color = if (bucket.label == otherLabel) DonutNeutralColor
                    else DonutSegmentPalette[paletteIndex++]
                    DonutLegendRowData(
                        color = color,
                        label = bucket.label,
                        percent = bucket.percent,
                        share = (abs(bucket.amount) / totalAbs).toFloat()
                    )
                }
            }

            DonutChart(
                label = null,
                slices = rows.map { it.color to it.share },
                modifier = Modifier.fillMaxWidth(),
                containerHeight = 160.dp,
                canvasSize = 180.dp,
                strokeWidth = 64f
            )

            Spacer(modifier = Modifier.height(8.dp))

            rows.forEach { row ->
                DonutLegendRow(row)
            }
        }
    }
}

@Composable
private fun DonutLegendRow(row: DonutLegendRowData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .semantics { contentDescription = "${row.label}, ${row.percent}%" },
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
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.donut_percent, row.percent),
            style = FinanceTypography.label2_strong,
            color = FinanceTheme.colors.textSoft
        )
    }
}

private data class DonutLegendRowData(
    val color: Color,
    val label: String,
    val percent: Int,
    val share: Float
)
```

- [ ] **Step 6: Compile**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL (проверить, что `Card`/`CardDefaults` уже импортированы — да, используются в экране; `stringResource` импортирован).

- [ ] **Step 7: Run full unit suite**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL, все тесты зелёные.

- [ ] **Step 8: Visual check (эмулятор)**

Собрать и установить `assembleDebug` на эмулятор. Открыть категорию с операциями, у которых разные примечания. Проверить:
1. Кольцо сегментировано, «Другое» последнее и серое.
2. Нет обрезки кольца верхней/нижней границей карточки.
3. При face-down кольцо с легендой исчезает.
4. Категория с 1 примечанием — пончика нет.
Если кольцо обрезано — уменьшить `containerHeight`/увеличить `canvasSize`.

- [ ] **Step 9: Record in `docs/history.md`**

Append: «feat: пончик «по примечаниям» в экране категории (top-5 + Другое, легенда без сумм, скрыт при маске)».

- [ ] **Step 10: Commit**

```text
git add app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt app/src/main/res/values/strings.xml docs/history.md
git commit -m "feat: пончик «по примечаниям» в экране категории"
```

---

## Self-Review

**Coverage спеки (`2026-09-08-category-donut-design.md`):**
- `aggregateNoteBuckets`, топ-5 + «Другое», lowercase-слияние, пустые→«Другое», подпись-оригинал, целые проценты без принудительной суммы 100 → Task 1.
- Условия показа `<2 сегментов`, скрытие при маске, «сейчас пуст → EmptyState» → Task 3 (Step 4 + ветка else).
- Извлечение `DonutChart` из `AllCategoriesPieChart` без изменения поведения → Task 2.
- Легенда без рублёвых сумм, точки, a11y `contentDescription`, «Другое» нейтральный, палитра → Task 3.
- Строки `donut_other` (+ `donut_percent`) → Task 3 Step 1.
- Тесты на агрегатор → Task 1.
- Вне скоупа (GoalTransactionsScreen, клик, суммы) — не трогаем.
- Риск «цвета в тёмной теме» — покрыт Step 8 визуальной проверкой.

**Placeholder scan:** нет TBD/«добавить валидацию»; весь код в шагах полный.

**Type consistency:** `aggregateNoteBuckets(transactions, otherLabel=...)` → `List<NoteBucket>`; `DonutChart(label, slices: List<Pair<Color,Float>>, ...)`; `DonutSegmentPalette: List<Color>`; `DonutNeutralColor: Color`; имена одинаковы в Tasks 2–3. `NoteBucket(label, amount, percent)` совпадает в Task 1 и 3.