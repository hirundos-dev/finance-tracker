# Лидерборд: группировка по ключевым словам категории + полный текст Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Заменить частотную токенизацию в `aggregateNoteBuckets` на группировку по ключевым словам категории (contains) + полному тексту примечания, вынести общий разбор ключевых слов в `parseKeywords`.

**Architecture:** `utils/NoteBuckets.kt` переписывается: ключ группы = первое совпавшее ключевое слово категории (`Category.keywords`, метка = ключ целиком) либо `note.trim().lowercase()` (метка = первое вхождение в оригинале); пустые примечания и хвост за `top=5` → «Другое» как сейчас. Task 1 фиксирует новую сигнатуру (ломающее изменение) вместе с минимальным апдейтом единственного потребителя — `CategoryTransactionsScreen.kt`. Task 2 — чистый рефакторинг `detectCategoryFromKeywords` на `parseKeywords` (поведение не меняется). Task 3 — история изменений.

**Tech Stack:** Kotlin, JUnit4 + Kotest `shouldBe` (тесты), Room-сущность `Category` не меняется.

## Global Constraints

- JDK: `C:\Program Files\Android\Android Studio1\jbr`. Сборка/тесты из репозитория через PowerShell:
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
- `NoteBucket(label: String, amount: Double, isOther: Boolean = false)` **не меняется**.
- `Category.keywords` уже нормализуется при сохранении (`normalizeKeywords` в `CategoriesViewModel.kt:95-102`: split `, ; \n`, trim, lowercase, distinct) — на чтение агрегатор должен быть устойчив к любой разделительной схеме.
- Разделители ключей: `,`, `;`, `\n`; ключи тримятся; пустые отбрасываются (темя же семантика, что в `detectCategoryFromKeywords`).
- Совпадение ключа — **substring** без учёта регистра (как `detectCategoryFromKeywords`: `normalizedInput.contains(keyword)`). Первый совпавший ключ по порядку в поле категории.
- UI лидерборда, `NoteBucket`, `DonutChart`, Дашборд, строки `strings.xml` — не трогаются.
- Тесты: обязательно зелёные на каждом коммите; `NoteBucketsTest` заменяется полностью.
- Коммит после каждой задачи; стейджить только свои файлы; `.idea/*` и `.superpowers/sdd/*report.md`/`*brief.md`/`*.diff` **не коммитить**. Стиль: `feat:`/`refactor:`/`docs:`.

---

### Task 1: Новый агрегатор + `parseKeywords` + тесты + минимальный апдейт экрана

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt` (полностью)
- Modify: `app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt` (полностью)
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt:123-126`

**Interfaces:**
- Consumes: `Transaction(note: String, amount: Double, type, date, category)`; `Category.keywords: String`.
- Produces: `parseKeywords(raw: String): List<String>` (public, top-level в NoteBuckets.kt); `aggregateNoteBuckets(transactions: List<Transaction>, keywords: String, top: Int = 5, otherLabel: String = "Другое"): List<NoteBucket>`. `NoteBucket` без изменений.
- Обратная совместимость: нет (единственный потребитель обновляется в этой же задаче — `CategoryTransactionsScreen.kt:125`).

- [ ] **Step 1: Переписать тест целиком**

Полностью заменить `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\test\java\com\example\financetrackercompose\utils\NoteBucketsTest.kt` на:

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
        aggregateNoteBuckets(emptyList(), keywords = "") shouldBe emptyList()
    }

    @Test
    fun `configured keyword merges notes with extra words`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок суббота", 1000.0), tx("рынок", 500.0)),
            keywords = "рынок"
        )

        buckets.map { it.label } shouldBe listOf("рынок")
        buckets.single().amount shouldBe 1500.0
    }

    @Test
    fun `multiword keyword is used as label whole`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("вкусно и точка", 700.0), tx("вкусно и точка с доставкой", 300.0)),
            keywords = "вкусно и точка"
        )

        buckets.map { it.label } shouldBe listOf("вкусно и точка")
        buckets.single().amount shouldBe 1000.0
    }

    @Test
    fun `non-matching note becomes its own group with full text label`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("вкусно и точка", 100.0)),
            keywords = "кафе"
        )

        buckets.map { it.label } shouldBe listOf("вкусно и точка")
        buckets.single().amount shouldBe 100.0
        buckets.single().isOther shouldBe false
    }

    @Test
    fun `identical texts merge ignoring case and edge whitespace`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Вкусно и точка ", 400.0), tx("вкусно и точка", 600.0), tx("Вкусно и точка!", 100.0)),
            keywords = ""
        )

        buckets.map { it.label } shouldBe listOf("Вкусно и точка", "вкусно и точка!")
        buckets[0].amount shouldBe 1000.0
        buckets[1].amount shouldBe 100.0
    }

    @Test
    fun `first configured keyword wins when several match`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок вкусно", 700.0), tx("рынок", 500.0)),
            keywords = "вкусно, рынок"
        )

        buckets.map { it.label } shouldBe listOf("вкусно", "рынок")
        buckets[0].amount shouldBe 700.0
        buckets[1].amount shouldBe 500.0
    }

    @Test
    fun `blank and stop-only notes go to other`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("рынок", 700.0), tx("", 200.0), tx("   ", 100.0)),
            keywords = "рынок"
        )

        buckets.size shouldBe 2
        buckets[0].label shouldBe "рынок"
        buckets[0].amount shouldBe 700.0
        buckets[1].label shouldBe "Другое"
        buckets[1].amount shouldBe 300.0
        buckets[1].isOther shouldBe true
    }

    @Test
    fun `without keywords grouping is by full text only`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("продукты", 500.0), tx("Продукты", 300.0), tx("такси", 200.0)),
            keywords = ""
        )

        buckets.map { it.label } shouldBe listOf("продукты", "такси")
        buckets[0].amount shouldBe 800.0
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
        val buckets = aggregateNoteBuckets(list, keywords = "")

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
            listOf(tx("Магнит", 100.0), tx("Пятёрочка", 300.0)),
            keywords = "магнит, пятёрочка"
        )

        buckets.map { it.label } shouldBe listOf("пятёрочка", "магнит")
        buckets.none { it.isOther } shouldBe true
    }

    @Test
    fun `custom other label is used`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("Магнит", 100.0), tx("", 300.0)),
            keywords = "магнит",
            otherLabel = "Без примечаний"
        )

        buckets.last().label shouldBe "Без примечаний"
        buckets.last().amount shouldBe 300.0
    }

    @Test
    fun `equal sum ties keep insertion order`() {
        val buckets = aggregateNoteBuckets(
            listOf(tx("А", 500.0), tx("Б", 500.0)),
            keywords = ""
        )

        buckets.map { it.label } shouldBe listOf("А", "Б")
    }

    @Test
    fun `parseKeywords splits on comma semicolon newline and trims`() {
        parseKeywords("вкусно, рынок;  касса \n такси") shouldBe listOf("вкусно", "рынок", "касса", "такси")
    }

    @Test
    fun `parseKeywords drops empties`() {
        parseKeywords(",,\n ;   ") shouldBe emptyList()
    }
}
```

Ожидание: 14 тестов (7 из них — новые ключевые кейсы: keyword merge, multiword label, own-group full text, case/whitespace merge, first-keyword wins, without-keywords, parseKeywords×2; остальные — топ-5/Другое/порядок сохранены по смыслу из v2).

- [ ] **Step 2: Запустить тест — убедиться, что падает/не компилируется**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"`
Expected: FAIL — старое тело `aggregateNoteBuckets` не принимает `keywords` (или «parameter not provided», либо fail по поведениям). Это RED шаг TDD.

- [ ] **Step 3: Переписать `NoteBuckets.kt` целиком**

Полностью заменить `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\utils\NoteBuckets.kt` на:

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
    var otherAmount = 0.0

    for (tx in transactions) {
        val noteLower = tx.note.trim().lowercase(Locale.ROOT)
        val match = keywordPairs.firstOrNull { noteLower.contains(it.second) }
        when {
            match != null -> {
                amounts[match.second] = (amounts[match.second] ?: 0.0) + tx.amount
                labels.putIfAbsent(match.second, match.first)
            }
            noteLower.isNotEmpty() -> {
                amounts[noteLower] = (amounts[noteLower] ?: 0.0) + tx.amount
                labels.putIfAbsent(noteLower, tx.note.trim())
            }
            else -> otherAmount += tx.amount
        }
    }

    val ordered = amounts.entries.sortedByDescending { abs(it.value) }
    val topEntries = ordered.take(top)
    val buckets = topEntries.map { (key, amount) -> NoteBucket(labels.getValue(key), amount) }.toMutableList()

    val tailAmount = ordered.drop(top).sumOf { it.value }
    val otherTotal = otherAmount + tailAmount
    if (otherTotal != 0.0) buckets += NoteBucket(otherLabel, otherTotal, isOther = true)
    return buckets
}
```

- [ ] **Step 4: Минимальный апдейт единственного потребителя**

В `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\screens\CategoryTransactionsScreen.kt` заменить (строки 123–126):

```kotlin
    val otherLabel = stringResource(R.string.donut_other)
    val buckets = remember(transactions, otherLabel) {
        aggregateNoteBuckets(transactions, otherLabel = otherLabel)
    }
```

на:

```kotlin
    val otherLabel = stringResource(R.string.donut_other)
    val buckets = remember(transactions, otherLabel, category?.keywords) {
        aggregateNoteBuckets(transactions, keywords = category?.keywords.orEmpty(), otherLabel = otherLabel)
    }
```

(`category` уже в области видимости, строка 80–82; ключ в `remember` добавлен, чтобы лидерборд перестраивался при смене ключевых слов категории.)

- [ ] **Step 5: Зелёный прогон — NoteBucketsTest, затем весь suite**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.NoteBucketsTest"`
Expected: PASS, 14/14.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный (133 теста — NoteBucketsTest вырос с 13 до 14).

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/utils/NoteBuckets.kt app/src/test/java/com/example/financetrackercompose/utils/NoteBucketsTest.kt app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt
git commit -m "feat: группировка лидерборда по ключевым словам категории и полному тексту"
```

---

### Task 2: Реюз `parseKeywords` в авто-выборе категории

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/AddTransaction.kt:1-46` (импорты), `:313-328` (функция)

**Interfaces:**
- Consumes: `parseKeywords(raw: String): List<String>` из Task 1 (пакет `com.example.financetrackercompose.utils`).
- Produces: без новых API; `detectCategoryFromKeywords(input, categories): Category?` — поведение побайтово эквивалентно текущему (тот же split/trim/empty-drop + lowercase + contains).

- [ ] **Step 1: Добавить импорт**

В `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\screens\AddTransaction.kt` вставить после `import com.example.financetrackercompose.ui.theme.FinanceTypography` (строка 47, алфавитный порядок `data` → `ui.theme` → `utils` → `viewmodels`):

```kotlin
import com.example.financetrackercompose.utils.parseKeywords
```

- [ ] **Step 2: Заменить тело `detectCategoryFromKeywords`**

Заменить (строки 313–328):

```kotlin
private fun detectCategoryFromKeywords(
    input: String,
    categories: List<Category>
): Category? {
    val normalizedInput = input.lowercase()
    if (normalizedInput.isBlank()) return null

    val matches = categories.filter { category ->
        category.keywords
            .split(',', ';', '\n')
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .any { keyword -> normalizedInput.contains(keyword) }
    }

    return if (matches.size == 1) matches.first() else null
}
```

на:

```kotlin
private fun detectCategoryFromKeywords(
    input: String,
    categories: List<Category>
): Category? {
    val normalizedInput = input.lowercase()
    if (normalizedInput.isBlank()) return null

    val matches = categories.filter { category ->
        parseKeywords(category.keywords)
            .map { it.lowercase() }
            .any { keyword -> normalizedInput.contains(keyword) }
    }

    return if (matches.size == 1) matches.first() else null
}
```

(Разбор идентичен прежнему: `split(',',';','\n')` + `trim` + `isNotBlank` — это ровно поведение `parseKeywords`; `lowercase` применён как раньше. Стоп-слов нет — их тут и не было.)

- [ ] **Step 3: Скомпилировать и прогнать suite**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный (133 теста).

Проверка регрессии: grep, чтобы в `AddTransaction.kt` не осталось прямого `.split(',', ';', '\n')` у `category.keywords`.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/AddTransaction.kt
git commit -m "refactor: авто-выбор категории использует общий parseKeywords"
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
## Лидерборд: группировка по ключевым словам категории (2026-09-08)

- `aggregateNoteBuckets` переписан: ключ группы — первое совпавшее ключевое слово категории (contains, case-insensitive, метка = ключ целиком из настроек категории), иначе полный текст примечания (trim + lowercase; метка = первое вхождение в оригинале). Пустые примечания и хвост top-5 → «Другое».
- Частотная токенизация удалена (STOP_WORDS, TOKEN_REGEX, keyOf, labelFor). Добавлен публичный `parseKeywords`, реюз в `detectCategoryFromKeywords` (поведение не изменилось).
- NoteBucketsTest переписан (14 кейсов). Общий счёт тестов 133. Визуальная проверка на устройстве — пользователем.
```

- [ ] **Step 2: Commit**

```bash
git add docs/history.md
git commit -m "docs: лидерборд — группировка по ключам категории"
```