# Unit Tests Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add unit and instrumented tests covering all pure logic (CSVHelper, FormatUtils, DateUtils), all DAOs (in-memory Room), and ViewModel business logic.

**Architecture:** JUnit 4 + Kotest assertions for unit tests, Turbine for Flow testing, MockK for ViewModel mocking, Room in-memory DB for DAO tests (androidTest). Pure functions tested first (fastest, highest value), then DAOs, then ViewModels.

**Tech Stack:** JUnit 4.13.2, Kotest 5.9.1 (assertions only), Turbine 1.2.0, MockK 1.13.13, kotlinx-coroutines-test 1.9.0, Room 2.6.1 (room-testing)

## Global Constraints

- minSdk: 26, compileSdk/targetSdk: 36, Kotlin 2.0.20
- JVM target: 11
- Existing test runner: `androidx.test.runner.AndroidJUnitRunner` (JUnit 4)
- Version catalog (`libs.versions.toml`) is NOT used — dependencies inline in `build.gradle.kts`
- All strings in `res/values/strings.xml`
- Follow existing code conventions (Kotlin Coding Conventions, MVVM/UDF)

## File Structure

| File | Purpose |
|------|---------|
| `app/build.gradle.kts` | Add test dependencies |
| `app/src/test/.../utils/FormatUtilsTest.kt` | Pure function tests |
| `app/src/test/.../utils/DateUtilsTest.kt` | Pure function tests |
| `app/src/test/.../utils/CSVHelperImportTest.kt` | CSV parsing tests |
| `app/src/test/.../utils/BackupManagerImportTest.kt` | JSON parsing tests |
| `app/src/test/.../viewmodels/CategoriesViewModelTest.kt` | ViewModel + Flow tests |
| `app/src/androidTest/.../data/TransactionDaoTest.kt` | In-memory Room DAO tests |
| `app/src/androidTest/.../data/CategoryDaoTest.kt` | In-memory Room DAO tests |
| `app/src/androidTest/.../data/GoalDaoTest.kt` | In-memory Room DAO tests |
| `app/src/androidTest/.../data/TestDatabase.kt` | Shared in-memory DB factory |

---

### Task 1: Add Test Dependencies

**Files:**
- Modify: `app/build.gradle.kts`

**Interfaces:**
- Produces: all test dependencies available for Tasks 2-9

- [ ] **Step 1: Add test dependencies to app/build.gradle.kts**

Add after the existing `debugImplementation("androidx.compose.ui:ui-test-manifest")` line:

```kotlin
    // Testing
    testImplementation("io.kotest:kotest-assertions-core-jvm:5.9.1")
    testImplementation("app.cash.turbine:turbine:1.2.0")
    testImplementation("io.mockk:mockk:1.13.13")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
```

- [ ] **Step 2: Verify dependencies resolve**

Run: `./gradlew app:dependencies --configuration testImplementation 2>&1 | Select-String -Pattern "kotest|turbine|mockk|coroutines-test"`
Expected: all four libraries appear in output.

- [ ] **Step 3: Verify existing placeholder tests still pass**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.ExampleUnitTest"`
Expected: PASS

- [ ] **Step 4: Commit**

```bash
git add app/build.gradle.kts
git commit -m "test: add test dependencies (kotest, turbine, mockk, coroutines-test, room-testing)"
```

---

### Task 2: FormatUtils Tests

**Files:**
- Create: `app/src/test/java/com/example/financetrackercompose/utils/FormatUtilsTest.kt`

**Interfaces:**
- Consumes: `formatMoney()`, `formatNumber()`, `formatPercent()`, `formatAmountEdit()`, `parseAmountEdit()`, `formatCount()` from `utils/FormatUtils.kt`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/financetrackercompose/utils/FormatUtilsTest.kt`:

```kotlin
package com.example.financetrackercompose.utils

import io.kotest.matchers.shouldBe
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun `formatMoney default without sign`() {
        formatMoney(1234.5) shouldBe "1 234,5 ₽"
    }

    @Test
    fun `formatMoney zero`() {
        formatMoney(0.0) shouldBe "0 ₽"
    }

    @Test
    fun `formatMoney negative without sign`() {
        formatMoney(-500.0) shouldBe "500 ₽"
    }

    @Test
    fun `formatMoney positive with sign`() {
        formatMoney(1000.0, showSign = true) shouldBe "+1 000 ₽"
    }

    @Test
    fun `formatMoney negative with sign`() {
        formatMoney(-1000.0, showSign = true) shouldBe "-1 000 ₽"
    }

    @Test
    fun `formatMoney zero with sign`() {
        formatMoney(0.0, showSign = true) shouldBe "0 ₽"
    }

    @Test
    fun `formatMoney custom currency`() {
        formatMoney(100.0, currency = "$") shouldBe "100 $"
    }

    @Test
    fun `formatNumber default 2 decimals`() {
        formatNumber(1234.567) shouldBe "1 234,57"
    }

    @Test
    fun `formatNumber 0 decimals`() {
        formatNumber(1234.5, decimals = 0) shouldBe "1 235"
    }

    @Test
    fun `formatPercent basic`() {
        formatPercent(50.0) shouldBe "50%"
    }

    @Test
    fun `formatPercent with sign positive`() {
        formatPercent(12.5, showSign = true) shouldBe "+12.5%"
    }

    @Test
    fun `formatPercent with sign negative`() {
        formatPercent(-7.3, showSign = true) shouldBe "-7.3%"
    }

    @Test
    fun `formatPercent zero`() {
        formatPercent(0.0) shouldBe "0%"
    }

    @Test
    fun `formatPercent strips trailing zeros`() {
        formatPercent(10.10) shouldBe "10.1%"
    }

    @Test
    fun `formatAmountEdit formats with spaces`() {
        formatAmountEdit(1234.5) shouldBe "1 234,5"
    }

    @Test
    fun `formatAmountEdit zero`() {
        formatAmountEdit(0.0) shouldBe "0"
    }

    @Test
    fun `parseAmountEdit normal input`() {
        parseAmountEdit("1234.5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit with spaces`() {
        parseAmountEdit("1 234,5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit with NBSP`() {
        parseAmountEdit("1\u00A0234,5") shouldBe 1234.5
    }

    @Test
    fun `parseAmountEdit empty string`() {
        parseAmountEdit("") shouldBe null
    }

    @Test
    fun `parseAmountEdit non-numeric`() {
        parseAmountEdit("abc") shouldBe null
    }

    @Test
    fun `formatCount basic`() {
        formatCount(1234) shouldBe "1 234 опер."
    }

    @Test
    fun `formatCount small number`() {
        formatCount(5) shouldBe "5 опер."
    }

    @Test
    fun `formatCount custom unit`() {
        formatCount(100, unit = "транз.") shouldBe "100 транз."
    }
}
```

- [ ] **Step 2: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.utils.FormatUtilsTest"`
Expected: PASS (tests document existing behavior)

- [ ] **Step 3: If any test fails — check actual output and adjust expected values**

- [ ] **Step 4: Run all tests**

Run: `./gradlew testDebugUnitTest`
Expected: all PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/test/java/com/example/financetrackercompose/utils/FormatUtilsTest.kt
git commit -m "test: add FormatUtils unit tests (formatMoney, formatPercent, parseAmountEdit, formatCount)"
```

---

### Task 3: DateUtils Tests

**Files:**
- Create: `app/src/test/java/com/example/financetrackercompose/utils/DateUtilsTest.kt`

**Interfaces:**
- Consumes: `getMonthName()`, `getMonthNameGenitive()`, `startOfMonth()`, `endOfMonth()`, `toHistoryDateLabel()`, `formatDateTime()` from `utils/DateUtils.kt`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/financetrackercompose/utils/DateUtilsTest.kt`:

```kotlin
package com.example.financetrackercompose.utils

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DateUtilsTest {

    @Test
    fun `getMonthName january`() {
        getMonthName(0) shouldBe "Январь"
    }

    @Test
    fun `getMonthName december`() {
        getMonthName(11) shouldBe "Декабрь"
    }

    @Test
    fun `getMonthName out of range`() {
        getMonthName(12) shouldBe ""
    }

    @Test
    fun `getMonthNameGenitive january`() {
        getMonthNameGenitive(0) shouldBe "января"
    }

    @Test
    fun `getMonthNameGenitive december`() {
        getMonthNameGenitive(11) shouldBe "декабря"
    }

    @Test
    fun `startOfMonth returns midnight first day`() {
        val result = startOfMonth(0, 2026)
        val ldt = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        ldt.dayOfMonth shouldBe 1
        ldt.monthValue shouldBe 1
        ldt.hour shouldBe 0
        ldt.minute shouldBe 0
    }

    @Test
    fun `endOfMonth returns end of last day`() {
        val result = endOfMonth(0, 2026)
        val ldt = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        ldt.dayOfMonth shouldBe 31
        ldt.monthValue shouldBe 1
    }

    @Test
    fun `endOfMonth february non-leap`() {
        val result = endOfMonth(1, 2025)
        val ldt = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        ldt.dayOfMonth shouldBe 28
    }

    @Test
    fun `endOfMonth february leap`() {
        val result = endOfMonth(1, 2024)
        val ldt = java.time.Instant.ofEpochMilli(result)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        ldt.dayOfMonth shouldBe 29
    }

    @Test
    fun `toHistoryDateLabel today`() {
        val now = System.currentTimeMillis()
        toHistoryDateLabel(now) shouldBe "Сегодня"
    }

    @Test
    fun `toHistoryDateLabel yesterday`() {
        val yesterday = System.currentTimeMillis() - 86_400_000L
        toHistoryDateLabel(yesterday) shouldBe "Вчера"
    }

    @Test
    fun `toHistoryDateLabel older date current year`() {
        val date = ZonedDateTime.of(2026, 3, 15, 12, 0, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        toHistoryDateLabel(date) shouldBe "15 марта"
    }

    @Test
    fun `toHistoryDateLabel different year`() {
        val date = ZonedDateTime.of(2024, 3, 15, 12, 0, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        toHistoryDateLabel(date) shouldBe "15 марта 2024"
    }

    @Test
    fun `formatDateTime returns date and time`() {
        val date = ZonedDateTime.of(2026, 7, 17, 14, 30, 0, 0, ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        val result = formatDateTime(date)
        result shouldContain "17"
        result shouldContain "2026"
        result shouldContain "14:30"
    }
}
```

- [ ] **Step 2: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.utils.DateUtilsTest"`
Expected: PASS

- [ ] **Step 3: If any test fails — adjust assertions to match actual behavior**

- [ ] **Step 4: Run all tests**

Run: `./gradlew testDebugUnitTest`
Expected: all PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/test/java/com/example/financetrackercompose/utils/DateUtilsTest.kt
git commit -m "test: add DateUtils unit tests (month names, date ranges, labels)"
```

---

### Task 4: CSVHelper Import Tests

**Files:**
- Create: `app/src/test/java/com/example/financetrackercompose/utils/CSVHelperImportTest.kt`

**Interfaces:**
- Consumes: `CSVHelper.importFromCSV(InputStream)` returns `BackupData`

**Note:** `importFromCSV` is a pure function that reads an InputStream and returns `BackupData`. No Android Context needed.

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/financetrackercompose/utils/CSVHelperImportTest.kt`:

```kotlin
package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.TransactionType
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.io.ByteArrayInputStream

class CSVHelperImportTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    @Test
    fun `import valid CSV with categories and transactions`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Еда;EXPENSE;кафе,ресторан;Restaurant;2
            Зарплата;INCOME;зп,оклад;TrendingUp;0
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 14:30;EXPENSE;Еда;500.00;обед
            01.07.2026 10:00;INCOME;Зарплата;150000.00;зп за июль
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 2
        result.categories[0].name shouldBe "Еда"
        result.categories[0].type shouldBe TransactionType.EXPENSE
        result.categories[0].keywords shouldBe "кафе,ресторан"
        result.categories[0].iconName shouldBe "Restaurant"
        result.categories[0].colorIndex shouldBe 2

        result.categories[1].name shouldBe "Зарплата"
        result.categories[1].type shouldBe TransactionType.INCOME

        result.transactions shouldHaveSize 2
        result.transactions[0].category shouldBe "Еда"
        result.transactions[0].amount shouldBe 500.00
        result.transactions[0].type shouldBe TransactionType.EXPENSE
        result.transactions[0].note shouldBe "обед"

        result.transactions[1].amount shouldBe 150000.00
        result.transactions[1].type shouldBe TransactionType.INCOME
    }

    @Test
    fun `import CSV with BOM and sep header`() {
        val csv = "\uFEFFsep=;\n#FINANCETRACKER BACKUP v1\n#CATEGORIES\nname;type;keywords;iconName;colorIndex\nТранспорт;EXPENSE;metro,авто;Bus;1\n#TRANSACTIONS\ndate;type;category;amount;note\n17.07.2026 09:00;EXPENSE;Транспорт;60.00;проезд\n"
            .toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 1
        result.categories[0].name shouldBe "Транспорт"
        result.transactions shouldHaveSize 1
    }

    @Test
    fun `import CSV with empty sections`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            #TRANSACTIONS
            date;type;category;amount;note
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 0
        result.transactions shouldHaveSize 0
    }

    @Test
    fun `import CSV with quoted fields containing semicolons`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            "Кафе; рестораны";EXPENSE;еда;Restaurant;3
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00;EXPENSE;Кафе; рестораны;750.00;business lunch
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 1
        result.categories[0].name shouldBe "Кафе; рестораны"
        result.transactions[0].category shouldBe "Кафе; рестораны"
    }

    @Test
    fun `import CSV with INCOME category`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Доход;INCOME;;TrendingUp;0
            #TRANSACTIONS
            date;type;category;amount;note
            01.07.2026 08:00;INCOME;Доход;50000.00;аванс
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories[0].type shouldBe TransactionType.INCOME
        result.transactions[0].type shouldBe TransactionType.INCOME
    }

    @Test
    fun `import CSV with malformed rows skips them`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            too few columns
            Еда;EXPENSE;кафе;Restaurant;2
            #TRANSACTIONS
            date;type;category;amount;note
            also bad
            17.07.2026 12:00;EXPENSE;Еда;100.00;кофе
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 1
        result.transactions shouldHaveSize 1
    }

    @Test
    fun `import empty CSV returns empty lists`() {
        val csv = "".toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.categories shouldHaveSize 0
        result.transactions shouldHaveSize 0
    }

    @Test
    fun `import CSV with amount using comma decimal`() {
        val csv = """
            #FINANCETRACKER BACKUP v1
            #CATEGORIES
            name;type;keywords;iconName;colorIndex
            Еда;EXPENSE;;;0
            #TRANSACTIONS
            date;type;category;amount;note
            17.07.2026 12:00;EXPENSE;Еда;1234,56;обед
        """.trimIndent().toInputStream()

        val result = CSVHelper.importFromCSV(csv)

        result.transactions[0].amount shouldBe 1234.56
    }
}
```

- [ ] **Step 2: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.utils.CSVHelperImportTest"`
Expected: PASS

- [ ] **Step 3: If any test fails — investigate and adjust assertions**

- [ ] **Step 4: Run all tests**

Run: `./gradlew testDebugUnitTest`
Expected: all PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/test/java/com/example/financetrackercompose/utils/CSVHelperImportTest.kt
git commit -m "test: add CSVHelper import tests (parsing, BOM, quoted fields, edge cases)"
```

---

### Task 5: BackupManager Import Tests

**Files:**
- Create: `app/src/test/java/com/example/financetrackercompose/utils/BackupManagerImportTest.kt`

**Interfaces:**
- Consumes: `BackupManager.importFromJSON(InputStream)` returns `BackupData`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/financetrackercompose/utils/BackupManagerImportTest.kt`:

```kotlin
package com.example.financetrackercompose.utils

import com.example.financetrackercompose.data.TransactionType
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.io.ByteArrayInputStream

class BackupManagerImportTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    private fun buildJson(
        categories: List<Map<String, Any>> = emptyList(),
        transactions: List<Map<String, Any>> = emptyList()
    ): String {
        val catsArray = categories.joinToString(",") { cat ->
            """{"name":"${cat["name"]}","type":"${cat["type"]}","keywords":"${cat["keywords"] ?: ""}","iconName":"${cat["iconName"] ?: ""}","colorIndex":${cat["colorIndex"] ?: 0},"isDefault":${cat["isDefault"] ?: false}}"""
        }
        val txsArray = transactions.joinToString(",") { tx ->
            """{"amount":${tx["amount"]},"category":"${tx["category"]}","type":"${tx["type"]}","date":${tx["date"]},"note":"${tx["note"] ?: ""}"}"""
        }
        return """{"formatVersion":1,"exportDate":1721200000000,"categories":[$catsArray],"transactions":[$txsArray]}"""
    }

    @Test
    fun `import valid JSON with categories and transactions`() {
        val json = buildJson(
            categories = listOf(
                mapOf("name" to "Еда", "type" to "EXPENSE", "keywords" to "кафе", "iconName" to "Restaurant", "colorIndex" to 2)
            ),
            transactions = listOf(
                mapOf("amount" to 500.0, "category" to "Еда", "type" to "EXPENSE", "date" to 1721200000000L, "note" to "обед")
            )
        ).toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories shouldHaveSize 1
        result.categories[0].name shouldBe "Еда"
        result.categories[0].type shouldBe TransactionType.EXPENSE
        result.categories[0].iconName shouldBe "Restaurant"

        result.transactions shouldHaveSize 1
        result.transactions[0].amount shouldBe 500.0
        result.transactions[0].category shouldBe "Еда"
    }

    @Test
    fun `import JSON with INCOME type`() {
        val json = buildJson(
            categories = listOf(
                mapOf("name" to "Зарплата", "type" to "INCOME")
            ),
            transactions = listOf(
                mapOf("amount" to 150000.0, "category" to "Зарплата", "type" to "INCOME", "date" to 1721200000000L)
            )
        ).toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories[0].type shouldBe TransactionType.INCOME
        result.transactions[0].type shouldBe TransactionType.INCOME
    }

    @Test
    fun `import JSON with empty arrays`() {
        val json = """{"formatVersion":1,"exportDate":0,"categories":[],"transactions":[]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories shouldHaveSize 0
        result.transactions shouldHaveSize 0
    }

    @Test
    fun `import JSON with missing optional fields uses defaults`() {
        val json = """{"formatVersion":1,"exportDate":0,"categories":[{"name":"Test","type":"EXPENSE"}],"transactions":[{"amount":10.0,"category":"Test","type":"EXPENSE","date":0}]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories[0].keywords shouldBe ""
        result.categories[0].iconName shouldBe ""
        result.categories[0].colorIndex shouldBe 0
        result.categories[0].isDefault shouldBe false
        result.transactions[0].note shouldBe ""
    }

    @Test(expected = Exception::class)
    fun `import JSON with unsupported format version throws`() {
        val json = """{"formatVersion":99,"exportDate":0,"categories":[],"transactions":[]}""".toInputStream()

        BackupManager.importFromJSON(json)
    }

    @Test(expected = Exception::class)
    fun `import malformed JSON throws`() {
        val json = "not valid json".toInputStream()

        BackupManager.importFromJSON(json)
    }

    @Test
    fun `import JSON with multiple categories and transactions`() {
        val json = buildJson(
            categories = listOf(
                mapOf("name" to "Еда", "type" to "EXPENSE"),
                mapOf("name" to "Транспорт", "type" to "EXPENSE"),
                mapOf("name" to "Зарплата", "type" to "INCOME")
            ),
            transactions = listOf(
                mapOf("amount" to 500.0, "category" to "Еда", "type" to "EXPENSE", "date" to 1000L),
                mapOf("amount" to 200.0, "category" to "Транспорт", "type" to "EXPENSE", "date" to 2000L),
                mapOf("amount" to 100000.0, "category" to "Зарплата", "type" to "INCOME", "date" to 3000L)
            )
        ).toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories shouldHaveSize 3
        result.transactions shouldHaveSize 3
    }

    @Test
    fun `import JSON with isDefault true`() {
        val json = """{"formatVersion":1,"exportDate":0,"categories":[{"name":"Доход","type":"INCOME","isDefault":true}],"transactions":[]}""".toInputStream()

        val result = BackupManager.importFromJSON(json)

        result.categories[0].isDefault shouldBe true
    }
}
```

- [ ] **Step 2: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.utils.BackupManagerImportTest"`
Expected: PASS

- [ ] **Step 3: If any test fails — adjust assertions to match actual behavior**

- [ ] **Step 4: Run all tests**

Run: `./gradlew testDebugUnitTest`
Expected: all PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/test/java/com/example/financetrackercompose/utils/BackupManagerImportTest.kt
git commit -m "test: add BackupManager JSON import tests (parsing, version check, defaults)"
```

---

### Task 6: TransactionDao Tests (androidTest)

**Files:**
- Create: `app/src/androidTest/java/com/example/financetrackercompose/data/TestDatabase.kt`
- Create: `app/src/androidTest/java/com/example/financetrackercompose/data/TransactionDaoTest.kt`

**Interfaces:**
- Consumes: `TransactionDao` (all CRUD + query methods), `FinanceDatabase` (in-memory)

**Note:** These are **instrumented tests** (androidTest) because Room in-memory DB requires Android framework.

- [ ] **Step 1: Create shared in-memory database factory**

Create `app/src/androidTest/java/com/example/financetrackercompose/data/TestDatabase.kt`:

```kotlin
package com.example.financetrackercompose.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider

object TestDatabase {
    fun create(): FinanceDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return Room.inMemoryDatabaseBuilder(context, FinanceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }
}
```

- [ ] **Step 2: Write the failing TransactionDao test**

Create `app/src/androidTest/java/com/example/financetrackercompose/data/TransactionDaoTest.kt`:

```kotlin
package com.example.financetrackercompose.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull

@RunWith(AndroidJUnit4::class)
class TransactionDaoTest {

    private lateinit var db: FinanceDatabase
    private lateinit var dao: TransactionDao

    @Before
    fun createDb() {
        db = TestDatabase.create()
        dao = db.transactionDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun tx(
        amount: Double = 100.0,
        category: String = "Еда",
        type: TransactionType = TransactionType.EXPENSE,
        date: Long = 1721200000000L,
        note: String = ""
    ) = Transaction(amount = amount, category = category, type = type, date = date, note = note)

    @Test
    fun insert_and_getById() = runTest {
        val transaction = tx(amount = 500.0, category = "Транспорт")
        dao.insert(transaction)

        val all = dao.getAllTransactionsOnce()
        all shouldHaveSize 1
        all[0].amount shouldBe 500.0
        all[0].category shouldBe "Транспорт"
    }

    @Test
    fun insertOrIgnore_deduplicates() = runTest {
        val t1 = tx(amount = 100.0, note = "a")
        val t2 = tx(amount = 100.0, note = "a")

        dao.insertOrIgnore(t1)
        dao.insertOrIgnore(t2)

        dao.getAllTransactionsOnce() shouldHaveSize 1
    }

    @Test
    fun update_changes_fields() = runTest {
        dao.insert(tx(category = "Еда"))
        val original = dao.getAllTransactionsOnce()[0]

        dao.update(original.copy(category = "Рестораны"))

        val updated = dao.getTransactionById(original.id)
        updated.shouldNotBeNull()
        updated.category shouldBe "Рестораны"
    }

    @Test
    fun delete_removes() = runTest {
        dao.insert(tx())
        val item = dao.getAllTransactionsOnce()[0]

        dao.delete(item)

        dao.getAllTransactionsOnce() shouldHaveSize 0
    }

    @Test
    fun getTransactionById_returns_null_for_unknown() = runTest {
        dao.getTransactionById(999).shouldBeNull()
    }

    @Test
    fun getAllTransactions_ordered_by_date_desc() = runTest {
        dao.insert(tx(date = 1000L, note = "old"))
        dao.insert(tx(date = 3000L, note = "new"))
        dao.insert(tx(date = 2000L, note = "mid"))

        val all = dao.getAllTransactionsOnce()
        all[0].note shouldBe "new"
        all[1].note shouldBe "mid"
        all[2].note shouldBe "old"
    }

    @Test
    fun getTotalByType_sums_correctly() = runTest {
        dao.insert(tx(amount = 100.0, type = TransactionType.EXPENSE))
        dao.insert(tx(amount = 200.0, type = TransactionType.EXPENSE))
        dao.insert(tx(amount = 500.0, type = TransactionType.INCOME))

        dao.getSumByTypeAndPeriod(TransactionType.EXPENSE, 0L, Long.MAX_VALUE).test {
            awaitItem() shouldBe 300.0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getTransactionsByCategory_filters() = runTest {
        dao.insert(tx(category = "Еда"))
        dao.insert(tx(category = "Транспорт"))
        dao.insert(tx(category = "Еда"))

        dao.getTransactionsByCategory("Еда").test {
            awaitItem() shouldHaveSize 2
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun searchTransactions_finds_by_category() = runTest {
        dao.insert(tx(category = "Рестораны"))
        dao.insert(tx(category = "Транспорт"))

        dao.searchTransactions("Ресторан*").test {
            val results = awaitItem()
            results shouldHaveSize 1
            results[0].category shouldBe "Рестораны"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun searchTransactions_finds_by_note() = runTest {
        dao.insert(tx(note = "обед в кафе"))
        dao.insert(tx(note = "проезд"))

        dao.searchTransactions("обед").test {
            awaitItem() shouldHaveSize 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun countByUnique_detects_duplicates() = runTest {
        val date = 1000L
        dao.insert(tx(date = date, amount = 100.0, category = "Еда", note = "обед"))

        val count = dao.countByUnique(date, 100.0, "Еда", "обед")
        count shouldBe 1

        val countZero = dao.countByUnique(date, 100.0, "Еда", "другое")
        countZero shouldBe 0
    }

    @Test
    fun updateCategoryName_renames() = runTest {
        dao.insert(tx(category = "Еда"))
        dao.insert(tx(category = "Транспорт"))

        dao.updateCategoryName("Еда", "Питание")

        val all = dao.getAllTransactionsOnce()
        all.filter { it.category == "Питание" } shouldHaveSize 1
        all.filter { it.category == "Еда" } shouldHaveSize 0
    }

    @Test
    fun clearCategoryName_sets_default() = runTest {
        dao.insert(tx(category = "СтараяКатегория"))

        dao.clearCategoryName("СтараяКатегория")

        val all = dao.getAllTransactionsOnce()
        all[0].category shouldBe "Без категории"
    }

    @Test
    fun deleteAll_clears_table() = runTest {
        dao.insert(tx())
        dao.insert(tx())
        dao.insert(tx())

        dao.deleteAll()

        dao.getAllTransactionsOnce() shouldHaveSize 0
    }

    @Test
    fun getMonthTotals_groups_by_month_and_type() = runTest {
        val janStart = 1735689600000L
        dao.insert(tx(amount = 1000.0, type = TransactionType.EXPENSE, date = janStart))
        dao.insert(tx(amount = 5000.0, type = TransactionType.INCOME, date = janStart))

        dao.getMonthTotals().test {
            val totals = awaitItem()
            totals shouldHaveSize 2
            cancelAndIgnoreRemainingEvents()
        }
    }
}
```

- [ ] **Step 3: Run the test**

Run: `./gradlew connectedAndroidTest --tests "com.example.financetrackercompose.data.TransactionDaoTest"`
Expected: PASS (requires connected device/emulator)

If no device available: `./gradlew assembleDebugAndroidTest` to verify compilation.

- [ ] **Step 4: If any test fails — investigate DAO queries and adjust**

- [ ] **Step 5: Commit**

```bash
git add app/src/androidTest/java/com/example/financetrackercompose/data/TestDatabase.kt
git add app/src/androidTest/java/com/example/financetrackercompose/data/TransactionDaoTest.kt
git commit -m "test: add TransactionDao instrumented tests (CRUD, search, aggregation, FTS)"
```

---

### Task 7: CategoryDao Tests (androidTest)

**Files:**
- Create: `app/src/androidTest/java/com/example/financetrackercompose/data/CategoryDaoTest.kt`

**Interfaces:**
- Consumes: `CategoryDao`, `TestDatabase`

- [ ] **Step 1: Write the failing test**

Create `app/src/androidTest/java/com/example/financetrackercompose/data/CategoryDaoTest.kt`:

```kotlin
package com.example.financetrackercompose.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull

@RunWith(AndroidJUnit4::class)
class CategoryDaoTest {

    private lateinit var db: FinanceDatabase
    private lateinit var dao: CategoryDao

    @Before
    fun createDb() {
        db = TestDatabase.create()
        dao = db.categoryDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun cat(
        name: String = "Тест",
        type: TransactionType = TransactionType.EXPENSE,
        keywords: String = "",
        iconName: String = "",
        colorIndex: Int = 0,
        isDefault: Boolean = false
    ) = Category(name = name, type = type, keywords = keywords, iconName = iconName, colorIndex = colorIndex, isDefault = isDefault)

    @Test
    fun insert_and_getAll() = runTest {
        dao.insert(cat(name = "Еда"))
        dao.insert(cat(name = "Транспорт"))

        val all = dao.getAllOnce()
        all shouldHaveSize 2
    }

    @Test
    fun getByType_filters() = runTest {
        dao.insert(cat(name = "Еда", type = TransactionType.EXPENSE))
        dao.insert(cat(name = "Зарплата", type = TransactionType.INCOME))

        dao.getByType(TransactionType.EXPENSE).test {
            awaitItem() shouldHaveSize 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun update_changes_fields() = runTest {
        dao.insert(cat(name = "Старое"))
        val original = dao.getAllOnce()[0]

        dao.update(original.copy(name = "Новое"))

        val updated = dao.getCategoryById(original.id)
        updated.shouldNotBeNull()
        updated.name shouldBe "Новое"
    }

    @Test
    fun delete_removes() = runTest {
        dao.insert(cat(name = "Удаляемая"))
        val item = dao.getAllOnce()[0]

        dao.delete(item)

        dao.getAllOnce() shouldHaveSize 0
    }

    @Test
    fun getCategoryById_returns_null_for_unknown() = runTest {
        dao.getCategoryById(999).shouldBeNull()
    }

    @Test
    fun getAllOnce_orders_by_name() = runTest {
        dao.insert(cat(name = "Я"))
        dao.insert(cat(name = "А"))
        dao.insert(cat(name = "М"))

        val all = dao.getAllOnce()
        all[0].name shouldBe "А"
        all[1].name shouldBe "М"
        all[2].name shouldBe "Я"
    }

    @Test
    fun deleteAll_clears_table() = runTest {
        dao.insert(cat())
        dao.insert(cat())

        dao.deleteAll()

        dao.getAllOnce() shouldHaveSize 0
    }

    @Test
    fun insert_preserves_isDefault() = runTest {
        dao.insert(cat(name = "Доход", isDefault = true))

        val result = dao.getAllOnce()
        result[0].isDefault shouldBe true
    }
}
```

- [ ] **Step 2: Run the test**

Run: `./gradlew connectedAndroidTest --tests "com.example.financetrackercompose.data.CategoryDaoTest"`
Expected: PASS

- [ ] **Step 3: Commit**

```bash
git add app/src/androidTest/java/com/example/financetrackercompose/data/CategoryDaoTest.kt
git commit -m "test: add CategoryDao instrumented tests (CRUD, filter by type, ordering)"
```

---

### Task 8: GoalDao Tests (androidTest)

**Files:**
- Create: `app/src/androidTest/java/com/example/financetrackercompose/data/GoalDaoTest.kt`

**Interfaces:**
- Consumes: `GoalDao`, `TestDatabase`, `TransactionDao` (for progress tests)

- [ ] **Step 1: Write the failing test**

Create `app/src/androidTest/java/com/example/financetrackercompose/data/GoalDaoTest.kt`:

```kotlin
package com.example.financetrackercompose.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull

@RunWith(AndroidJUnit4::class)
class GoalDaoTest {

    private lateinit var db: FinanceDatabase
    private lateinit var goalDao: GoalDao
    private lateinit var transactionDao: TransactionDao

    @Before
    fun createDb() {
        db = TestDatabase.create()
        goalDao = db.goalDao()
        transactionDao = db.transactionDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun goal(
        name: String = "На отпуск",
        keyword: String = "отпуск",
        targetAmount: Double = 100000.0,
        iconName: String = "Flight",
        colorIndex: Int = 0
    ) = Goal(name = name, keyword = keyword, targetAmount = targetAmount, iconName = iconName, colorIndex = colorIndex)

    @Test
    fun insertGoal_and_getAllGoals() = runTest {
        goalDao.insertGoal(goal(name = "На отпуск"))
        goalDao.insertGoal(goal(name = "На телефон"))

        goalDao.getAllGoals().test {
            awaitItem() shouldHaveSize 2
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getGoalById_returns_correct() = runTest {
        val id = goalDao.insertGoal(goal(name = "Цель"))

        val result = goalDao.getGoalById(id)
        result.shouldNotBeNull()
        result.name shouldBe "Цель"
    }

    @Test
    fun getGoalById_returns_null_for_unknown() = runTest {
        goalDao.getGoalById(999).shouldBeNull()
    }

    @Test
    fun deleteGoalById_removes() = runTest {
        val id = goalDao.insertGoal(goal())

        goalDao.deleteGoalById(id)

        goalDao.getAllGoals().test {
            awaitItem() shouldHaveSize 0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun updateGoal_changes_fields() = runTest {
        val id = goalDao.insertGoal(goal(name = "Старое"))

        goalDao.updateGoal(id, name = "Новое", keyword = "новое", targetAmount = 50000.0, iconName = "Star", colorIndex = 1)

        val result = goalDao.getGoalById(id)
        result.shouldNotBeNull()
        result.name shouldBe "Новое"
        result.keyword shouldBe "новое"
        result.targetAmount shouldBe 50000.0
    }

    @Test
    fun getAllGoalsProgress_calculates_from_transactions() = runTest {
        val goalId = goalDao.insertGoal(goal(keyword = "отпуск"))

        transactionDao.insert(
            Transaction(
                amount = 50000.0,
                category = "Накопления",
                type = TransactionType.EXPENSE,
                date = System.currentTimeMillis(),
                note = "отпуск"
            )
        )

        goalDao.getAllGoalsProgress().test {
            val progress = awaitItem()
            progress shouldHaveSize 1
            progress[0].id shouldBe goalId
            progress[0].progress shouldBe 50000.0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getAllGoalsProgress_no_matching_transactions() = runTest {
        goalDao.insertGoal(goal(keyword = "отпуск"))

        goalDao.getAllGoalsProgress().test {
            val progress = awaitItem()
            progress shouldHaveSize 1
            progress[0].progress shouldBe 0.0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getAllGoalsProgress_ignores_income() = runTest {
        goalDao.insertGoal(goal(keyword = "отпуск"))

        transactionDao.insert(
            Transaction(
                amount = 100000.0,
                category = "Зарплата",
                type = TransactionType.INCOME,
                date = System.currentTimeMillis(),
                note = "отпуск"
            )
        )

        goalDao.getAllGoalsProgress().test {
            val progress = awaitItem()
            progress[0].progress shouldBe 0.0
            cancelAndIgnoreRemainingEvents()
        }
    }
}
```

- [ ] **Step 2: Run the test**

Run: `./gradlew connectedAndroidTest --tests "com.example.financetrackercompose.data.GoalDaoTest"`
Expected: PASS

- [ ] **Step 3: Commit**

```bash
git add app/src/androidTest/java/com/example/financetrackercompose/data/GoalDaoTest.kt
git commit -m "test: add GoalDao instrumented tests (CRUD, progress calculation with keyword matching)"
```

---

### Task 9: CategoriesViewModel Tests

**Files:**
- Create: `app/src/test/java/com/example/financetrackercompose/viewmodels/CategoriesViewModelTest.kt`

**Interfaces:**
- Consumes: `CategoriesViewModel`, `CategoryRepository` (mocked via MockK)

- [ ] **Step 1: Read CategoriesViewModel to understand structure**

Read: `app/src/main/java/com/example/financetrackercompose/viewmodels/CategoriesViewModel.kt`

- [ ] **Step 2: Write the failing test**

Create `app/src/test/java/com/example/financetrackercompose/viewmodels/CategoriesViewModelTest.kt`:

```kotlin
package com.example.financetrackercompose.viewmodels

import app.cash.turbine.test
import com.example.financetrackercompose.data.Category
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.TransactionType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import io.kotest.matchers.shouldBe
import io.kotest.matchers.collections.shouldHaveSize

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: CategoryRepository
    private lateinit var viewModel: CategoriesViewModel

    private val expenseCategory = Category(
        id = 1, name = "Еда", type = TransactionType.EXPENSE,
        keywords = "кафе", iconName = "Restaurant", colorIndex = 2
    )
    private val incomeCategory = Category(
        id = 2, name = "Зарплата", type = TransactionType.INCOME,
        keywords = "зп", iconName = "TrendingUp", colorIndex = 0
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.getExpenseCategories() } returns flowOf(listOf(expenseCategory))
        every { repository.getIncomeCategories() } returns flowOf(listOf(incomeCategory))
        viewModel = CategoriesViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `expenseCategories emits from repository`() = runTest {
        viewModel.expenseCategories.test {
            val items = awaitItem()
            items shouldHaveSize 1
            items[0].name shouldBe "Еда"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `incomeCategories emits from repository`() = runTest {
        viewModel.incomeCategories.test {
            val items = awaitItem()
            items shouldHaveSize 1
            items[0].name shouldBe "Зарплата"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addCategory calls repository`() = runTest {
        val newCat = Category(name = "Транспорт", type = TransactionType.EXPENSE)

        viewModel.addCategory(newCat)

        coVerify { repository.addCategory(newCat) }
    }

    @Test
    fun `updateCategory calls repository`() = runTest {
        val updated = expenseCategory.copy(name = "Еда и кафе")

        viewModel.updateCategory(updated)

        coVerify { repository.updateCategory(updated) }
    }

    @Test
    fun `deleteCategory calls repository`() = runTest {
        viewModel.deleteCategory(expenseCategory)

        coVerify { repository.deleteCategory(expenseCategory) }
    }
}
```

**Note:** The actual test may need adjustment after reading `CategoriesViewModel.kt` — the field names and method signatures must match the real implementation.

- [ ] **Step 3: Read CategoriesViewModel and adjust test if needed**

If the ViewModel has different field names (e.g., `allCategories` instead of `expenseCategories`), adjust the test to match.

- [ ] **Step 4: Run the test**

Run: `./gradlew testDebugUnitTest --tests "com.example.financetrackercompose.viewmodels.CategoriesViewModelTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/test/java/com/example/financetrackercompose/viewmodels/CategoriesViewModelTest.kt
git commit -m "test: add CategoriesViewModel unit tests (CRUD delegation, Flow emission)"
```

---

### Task 10: Final Verification

**Files:**
- None (verification only)

- [ ] **Step 1: Run all unit tests**

Run: `./gradlew testDebugUnitTest`
Expected: all PASS

- [ ] **Step 2: Run all instrumented tests (if device available)**

Run: `./gradlew connectedAndroidTest`
Expected: all PASS

- [ ] **Step 3: Verify compilation**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Final commit with all remaining files**

```bash
git add -A
git commit -m "test: complete unit + instrumented test suite for DAO, utils, and ViewModel"
```

---

## Test Coverage Summary

| Area | What's Tested | Type | Files |
|------|---------------|------|-------|
| **FormatUtils** | formatMoney, formatNumber, formatPercent, formatAmountEdit, parseAmountEdit, formatCount | Unit | FormatUtilsTest.kt |
| **DateUtils** | getMonthName, getMonthNameGenitive, startOfMonth, endOfMonth, toHistoryDateLabel, formatDateTime | Unit | DateUtilsTest.kt |
| **CSVHelper** | importFromCSV (BOM, sep, quoted fields, empty, malformed, comma decimal) | Unit | CSVHelperImportTest.kt |
| **BackupManager** | importFromJSON (valid, INCOME, empty, defaults, version check, malformed) | Unit | BackupManagerImportTest.kt |
| **TransactionDao** | insert, insertOrIgnore (dedup), update, delete, getById, getAll (ordered), getTotalByType, getTransactionsByCategory, searchTransactions (FTS), countByUnique, updateCategoryName, clearCategoryName, deleteAll, getMonthTotals | Instrumented | TransactionDaoTest.kt |
| **CategoryDao** | insert, getAll, getByType, update, delete, getById, deleteAll, isDefault | Instrumented | CategoryDaoTest.kt |
| **GoalDao** | insert, getAll, getById, delete, update, progress calculation (keyword match, income exclusion) | Instrumented | GoalDaoTest.kt |
| **CategoriesViewModel** | expenseCategories/incomeCategories Flow, addCategory, updateCategory, deleteCategory | Unit | CategoriesViewModelTest.kt |

## Execution Handoff

Plan complete and saved to `.opencode/plans/2026-07-17-unit-tests.md`. Two execution options:

**1. Subagent-Driven (recommended)** - I dispatch a fresh subagent per task, review between tasks, fast iteration

**2. Inline Execution** - Execute tasks in this session using executing-plans, batch execution with checkpoints

Which approach?
