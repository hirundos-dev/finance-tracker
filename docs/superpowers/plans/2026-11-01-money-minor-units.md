# Деньги в копейках: `Double` → `Long` (backlog 12.8) — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Заменить `Double` в деньгах на целые копейки (`Long`, ×100) во всех слоях, с миграцией схемы v15 → v16 и совместимыми бэкапами.

**Architecture:** Единица — `Long` в минорных единицах (1 ₽ = 100), имена полей `*Minor`. DAO агрегируют целые в SQL, форматирование/парсинг конвертируют на границе через `BigDecimal` (десятичная строка, не двоичное значение). Бэкапы остаются в рублях: JSON пишет и `amount`, и `amountMinor`; CSV/XLSX — прежний формат.

**Tech Stack:** Kotlin, Room (KSP), Compose, Hilt, JUnit4 + Kotest, Robolectric-free unit-тесты, instrumented-тесты на эмуляторе.

**Spec:** `docs/superpowers/specs/2026-11-01-money-minor-units-design.md`

## Global Constraints

- Деньги: `Long`, шкала фиксированная `100`; имена — `*Minor`. Проценты (`cashback_entries.percent`, `formatPercent`, `parsePercentInput`) остаются `Double`.
- `formatMoney`, `formatMoneyEdit`, `parseMoneyEdit` — только деньги. `formatAmountEdit`, `parseAmountEdit` остаются `Double` и используются ТОЛЬКО для процентов.
- Конвертация `Double → Long`: `BigDecimal.valueOf(value)` (через десятичную строку), `movePointRight(2)`, `setScale(0, HALF_UP)`. Никогда `(value * 100).roundToLong()`.
- Никаких новых зависимостей.
- Миграции: только через `FinanceDatabase.allMigrations()`; `exportSchema = true`, `16.json` обязан появиться в `core/data/schemas/`.
- Протокол правок — `docs/safe-fix.md`; запись в `docs/history.md` одна, консолидированная, в Task 6.
- Коммит после каждого таска. Полная сборка красная между Task 2 и Task 5 — это ожидаемо: гейт каждого таска — тесты и компиляция его модуля.
- Не коммитить `pal.txt` и чужие файлы.

## Review Focus

1. **Старый JSON-бэкап без `amountMinor`** — должен восстанавливаться точно до копейки, не превращая сумму в 0.
2. **CSV с `2,675` / `1.234,56` / `100,00`** — округление HALF_UP, без падения; экспорт→импорт не создаёт дубликат.
3. **Мусор и переполнение во вводе** (`abc`, `.`, `999999999999999999`) — `null`, не исключение.
4. **Миграция при коллизии после округления** (`10.001` и `10.002`) — не падает, оставляет одну строку; FTS продолжает искать.
5. **Пустая БД** — `SUM`-запросы отдают `0`, а не `null`; поиск по точной сумме работает после смены типа.

---

### Task 1: Денежные примитивы и форматирование (`:core:common`)

**Files:**
- Create: `core/common/src/main/java/com/example/marle/core/common/Money.kt`
- Create: `core/common/src/test/java/com/example/marle/utils/MoneyTest.kt`
- Modify: `core/common/src/main/java/com/example/marle/core/common/FormatUtils.kt`
- Modify: `core/common/src/test/java/com/example/marle/utils/FormatUtilsTest.kt`
- Modify: `core/common/src/main/java/com/example/marle/core/common/AvailableCardCalc.kt`
- Modify: `core/common/src/test/java/com/example/marle/utils/AvailableCardCalcTest.kt`
- Modify: `core/common/src/main/java/com/example/marle/core/common/LauncherIconState.kt`
- Modify: `core/common/src/test/java/com/example/marle/utils/LauncherIconStateTest.kt`

**Interfaces:**
- Produces:
  - `const val MINOR_UNITS_PER_UNIT: Long = 100L`
  - `fun minorToDecimal(minor: Long): BigDecimal` — `BigDecimal.valueOf(minor, 2)`
  - `fun BigDecimal.toMinorUnits(): Long` — `movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()`
  - `fun Double.toMinorUnits(): Long` — через `BigDecimal.valueOf(this)`
  - `fun Long.divideRounding(divisor: Int): Long`
  - `fun formatMoney(minor: Long, showSign: Boolean = false, currency: Currency = Currency.DEFAULT, locale: Locale = Locale.getDefault()): String`
  - `fun formatMoneyEdit(minor: Long, locale: Locale = Locale.getDefault()): String`
  - `fun parseMoneyEdit(text: String): Long?`
  - `data class AvailableCardData(val incomeMinor: Long, val expenseMinor: Long, val availableMinor: Long, val daysLeft: Int, val perDayMinor: Long, val incomeShare: Float, val expenseShare: Float)`
  - `fun computeAvailableCard(incomeMinor: Long, expenseMinor: Long, today: LocalDate = LocalDate.now()): AvailableCardData`
  - `LauncherIconState.fromSummary(incomeMinor: Long, expenseMinor: Long)`

- [x] **Step 1: Написать падающий `MoneyTest`**

```kotlin
package com.example.marle.utils

import com.example.marle.core.common.divideRounding
import com.example.marle.core.common.minorToDecimal
import com.example.marle.core.common.toMinorUnits
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.math.BigDecimal

class MoneyTest {
    @Test fun `two decimals convert exactly`() { 1234.56.toMinorUnits() shouldBe 123456L }
    @Test fun `negative converts`() { (-500.0).toMinorUnits() shouldBe -50000L }
    @Test fun `half up uses decimal representation`() { 2.675.toMinorUnits() shouldBe 268L }
    @Test fun `expression result rounds`() { 33.333333333333336.toMinorUnits() shouldBe 3333L }
    @Test fun `binary drift does not leak`() { (0.1 + 0.2).toMinorUnits() shouldBe 30L }
    @Test fun `minor to decimal keeps scale`() { minorToDecimal(3333L) shouldBe BigDecimal("33.33") }
    @Test fun `divide rounding half up`() {
        10000L.divideRounding(3) shouldBe 3333L
        100L.divideRounding(3) shouldBe 33L
    }
}
```

- [x] **Step 2: Прогнать — тест не компилируется (функций нет)**

Run: `.\gradlew.bat :core:common:testDebugUnitTest --tests "*MoneyTest*" --console=plain`
Expected: FAIL — unresolved reference.

- [x] **Step 3: Реализовать `Money.kt`**

```kotlin
package com.example.marle.core.common

import java.math.BigDecimal
import java.math.RoundingMode

/** 1 ₽ = 100 минорных единиц. Шкала общая для всех валют: валюта — только символ. */
const val MINOR_UNITS_PER_UNIT: Long = 100L

fun minorToDecimal(minor: Long): BigDecimal = BigDecimal.valueOf(minor, 2)

fun BigDecimal.toMinorUnits(): Long =
    movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()

fun Double.toMinorUnits(): Long = BigDecimal.valueOf(this).toMinorUnits()

fun Long.divideRounding(divisor: Int): Long =
    BigDecimal.valueOf(this)
        .divide(BigDecimal.valueOf(divisor.toLong()), 0, RoundingMode.HALF_UP)
        .longValueExact()
```

- [x] **Step 4: Прогнать `MoneyTest` — зелёный**

Run: `.\gradlew.bat :core:common:testDebugUnitTest --tests "*MoneyTest*" --console=plain`
Expected: PASS, 7 tests.

- [x] **Step 5: Переписать `formatMoney` на `Long` и добавить денежные функции ввода**

В `FormatUtils.kt`:
- `formatMoney(minor: Long, ...)`: число — `moneyFormatter(locale).format(minorToDecimal(minor).abs())`; знак — из `minor`.
- `formatMoneyEdit(minor: Long, locale)`: `moneyFormatter(locale).format(minorToDecimal(minor))`.
- `parseMoneyEdit(text: String): Long?`: существующая нормализация разделителей выносится в приватную `normalizeAmountSeparators(text): String?`, затем `toBigDecimalOrNull()` и `runCatching { toMinorUnits() }.getOrNull()`.
- `formatAmountEdit`/`parseAmountEdit` (Double) остаются без изменения поведения — на них висят проценты.

Обновить `FormatUtilsTest`: старые тесты `formatMoney` передают копейки (`1234.5` → `123_450L` и т.д.), добавить:

```kotlin
formatMoney(123_450L, locale = ru) shouldBe "1\u00A0234,5 ₽"
formatMoney(-50_000L, locale = ru) shouldBe "500 ₽"
formatMoney(100_000L, showSign = true, currency = Currency.EUR, locale = ru) shouldBe "+€1\u00A0000"
formatMoneyEdit(123_450L, locale = ru) shouldBe "1\u00A0234,5"
parseMoneyEdit("1 234,56") shouldBe 123_456L
parseMoneyEdit("1.234,56") shouldBe 123_456L
parseMoneyEdit("2,675") shouldBe 268L
parseMoneyEdit("0,004") shouldBe 0L
parseMoneyEdit("abc") shouldBe null
parseMoneyEdit(".") shouldBe null
parseMoneyEdit("999999999999999999") shouldBe null
```

- [x] **Step 6: Прогнать `:core:common` unit-тесты**

Run: `.\gradlew.bat :core:common:testDebugUnitTest --console=plain`
Expected: PASS (проценты через `formatAmountEdit`/`parseAmountEdit` не сломались).

- [x] **Step 7: Перевести `AvailableCardCalc` и `LauncherIconState` на копейки**

`computeAvailableCard`: `availableMinor = incomeMinor - expenseMinor`, `perDayMinor = availableMinor.divideRounding(daysLeft)`, доли — `incomeMinor.toDouble() / total` (доли — не деньги, `Double` допустим). `LauncherIconState.fromSummary` принимает `Long` и сравнивает их напрямую. Обновить оба теста: `computeAvailableCard(100_000L, 40_000L, ...)`, ожидания в копейках.

- [x] **Step 8: Прогнать `:core:common` и закоммитить**

Run: `.\gradlew.bat :core:common:testDebugUnitTest --console=plain`
Expected: PASS.

```bash
git add core/common/src/main core/common/src/test
git commit -m "refactor: add minor-unit money primitives and Long formatting"
```

---

### Task 2: Схема v16 и денежные DAO (`:core:data`)

**Files:**
- Modify: `core/data/src/main/java/com/example/marle/data/Transaction.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/TransactionDao.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/TransactionRepository.kt`, `TransactionRepositoryImpl.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/Goal.kt`, `GoalDao.kt`, `GoalRepository.kt`, `GoalRepositoryImpl.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/CategoryDao.kt`, `CategoryExpense.kt`, `CategoryTotalWithCount.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/MonthTotalDto.kt`, `MonthCategoryDto.kt`, `PeriodSummaryDto.kt`, `NoteBuckets.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt`
- Modify: `core/data/src/test/java/com/example/marle/data/NoteBucketsTest.kt`, `TransactionRepositoryImplTest.kt`, `BackupRestoreRepositoryImplTest.kt`
- Modify: `core/data/src/androidTest/java/com/example/marle/data/TransactionDaoTest.kt`, `GoalDaoTest.kt`, `MigrationTest.kt`
- Generated: `core/data/schemas/com.example.marle.data.FinanceDatabase/16.json`

**Interfaces:**
- Produces:
  - `Transaction.amountMinor: Long`; уникальный индекс `(date, amountMinor, category, note)` → имя `index_transactions_date_amount_category_note`
  - `Goal.targetAmountMinor: Long`, `Goal.initialAmountMinor: Long`
  - `GoalProgress.progressMinor: Long`
  - `GoalDao.updateGoal(id, name, keyword, targetAmountMinor, initialAmountMinor, iconName, colorIndex)`
  - `TransactionDao.getTotalByType(type): Flow<Long?>`
  - `TransactionDao.getPeriodSummary(...): Flow<PeriodSummaryDto>` (`incomeMinor`, `expenseMinor`)
  - `TransactionDao.getAverageMonthlyAmount(...): Long`
  - `TransactionDao.getCategorySumByTypeAndPeriod(...): Long`
  - `TransactionDao.countByUnique(date, amountMinor: Long, category, note): Int`
  - `TransactionDao.getTransactionsSearchAmountPaged(..., amountMinor: Long)`
  - `getMonthTotals(): Flow<List<MonthTotalDto>>` (`totalMinor`), `getMonthCategoryTotals()` (`totalAmountMinor`)
  - `CategoryExpense.amountMinor`, `CategoryTotalWithCount.totalAmountMinor`, `NoteBucket.amountMinor`
  - `FinanceDatabase.MIGRATION_15_16`, `version = 16`

- [x] **Step 1: Написать падающий `MigrationTest` v15 → v16**

```kotlin
@Test
fun migration_15_to_16_converts_amounts() {
    helper.createDatabase(TEST_DB, 15).apply {
        execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (0.1, 'Еда', 'EXPENSE', 1000, 'a')")
        execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (33.333333333333336, 'Еда', 'EXPENSE', 1001, 'b')")
        execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (2.675, 'Еда', 'EXPENSE', 1002, 'c')")
        execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (1234567.89, 'Дом', 'INCOME', 1003, 'd')")
        execSQL("INSERT INTO goals (name, keyword, targetAmount, iconName, colorIndex) VALUES ('Отпуск', 'отпуск', 200000.0, 'Flight', 1)")
        close()
    }

    val db = helper.runMigrationsAndValidate(TEST_DB, 16, true, FinanceDatabase.MIGRATION_15_16)

    db.query("SELECT amountMinor FROM transactions ORDER BY date").use { c ->
        val actual = buildList { while (c.moveToNext()) add(c.getLong(0)) }
        actual shouldBe listOf(10L, 3333L, 268L, 123456789L)
    }
    db.query("SELECT targetAmountMinor, initialAmountMinor FROM goals").use { c ->
        c.moveToFirst()
        c.getLong(0) shouldBe 20_000_000L
        c.getLong(1) shouldBe 0L
    }
    db.close()
}

@Test
fun migration_15_to_16_deduplicates_after_rounding() {
    helper.createDatabase(TEST_DB, 15).apply {
        execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (10.001, 'Еда', 'EXPENSE', 1000, 'обед')")
        execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (10.002, 'Еда', 'EXPENSE', 1000, 'обед')")
        close()
    }
    val db = helper.runMigrationsAndValidate(TEST_DB, 16, true, FinanceDatabase.MIGRATION_15_16)
    db.query("SELECT COUNT(*) FROM transactions").use { it.moveToFirst(); it.getLong(0) shouldBe 1L }
    db.close()
}

@Test
fun migration_15_to_16_rebuilds_fts() {
    helper.createDatabase(TEST_DB, 15).apply {
        execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед')")
        close()
    }
    val db = helper.runMigrationsAndValidate(TEST_DB, 16, true, FinanceDatabase.MIGRATION_15_16)
    db.query("SELECT COUNT(*) FROM transactions_fts WHERE transactions_fts MATCH 'обед'").use {
        it.moveToFirst(); it.getLong(0) shouldBe 1L
    }
    // и новый индекс отвергает дубликат
    db.execSQL("INSERT OR IGNORE INTO transactions (amountMinor, category, type, date, note) VALUES (10000, 'Еда', 'EXPENSE', 1000, 'обед')")
    db.query("SELECT COUNT(*) FROM transactions").use { it.moveToFirst(); it.getLong(0) shouldBe 1L }
    db.close()
}
```

- [x] **Step 2: Прогнать — падает (нет `MIGRATION_15_16`, нет колонок)**

Run (нужен эмулятор): `.\gradlew.bat :core:data:connectedDebugAndroidTest --tests "*MigrationTest*" --console=plain`
Expected: FAIL — unresolved `MIGRATION_15_16`.

- [x] **Step 3: Переименовать поля и типы в entity/DTO/DAO**

`Transaction`: `amount: Double` → `amountMinor: Long`; в `Index` — `"amountMinor"`.
`Goal`: `targetAmountMinor`, `initialAmountMinor: Long = 0`.
`GoalProgress.progressMinor`.
В `TransactionDao` заменить `amount` → `amountMinor` во всех выражениях: `SUM(amountMinor)`, `COALESCE(SUM(...), 0)`, `amount = :amount` → `amountMinor = :amountMinor`, `GROUP BY ... totalAmountMinor DESC`.
`getAverageMonthlyAmount`: `CAST(ROUND(COALESCE(SUM(amountMinor), 0) / 3.0) AS INTEGER)` → `Long`.
DTO-алиасы обязаны совпадать с именами полей: `AS totalMinor`, `AS totalAmountMinor`, `AS incomeMinor`, `AS expenseMinor`, `AS amountMinor`.
`NoteBuckets`: `sumOf { it.amountMinor }`.

- [x] **Step 4: Написать `MIGRATION_15_16` и поднять версию**

`FinanceDatabase`: `version = 16`; добавить `MIGRATION_15_16` и в конец `allMigrations()`.

> **Отклонение от исходного наброска (реализовано так):** конвертация
> `Double → Long` идёт **в Kotlin** через `Double.toMinorUnits()`, а не SQL
> `CAST(ROUND(amount * 100) AS INTEGER)`. Причина: `ROUND(2.675 * 100)` в SQLite
> даёт `267` (двоичный дрейф), а `toMinorUnits()` идёт по десятичному
> представлению с HALF_UP и даёт `268` — то же число, что приложение показывает
> и записывает при обычном вводе. Строки читаются курсором в память и
> вставляются bind-параметрами.
>
> Имя уникального индекса тоже пришло из сгенерированной схемы:
> `index_transactions_date_amountMinor_category_note` (Room выводит имя из имён
> колонок; `index_transactions_unique` уходит вместе с `DROP TABLE`).

```kotlin
val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // FTS — внешний контент: снимаем триггеры и таблицу, пересоберём после пересоздания.
        listOf(
            "room_fts_content_sync_transactions_fts_BEFORE_UPDATE",
            "room_fts_content_sync_transactions_fts_BEFORE_DELETE",
            "room_fts_content_sync_transactions_fts_AFTER_UPDATE",
            "room_fts_content_sync_transactions_fts_AFTER_INSERT"
        ).forEach { db.execSQL("DROP TRIGGER IF EXISTS `$it`") }
        db.execSQL("DROP TABLE IF EXISTS `transactions_fts`")

        // Читаем в память: конвертация должна идти тем же правилом, что и в приложении.
        val transactions = mutableListOf<Array<Any>>()
        db.query("SELECT id, amount, category, type, date, note FROM transactions").use { c ->
            while (c.moveToNext()) {
                transactions += arrayOf(
                    c.getLong(0),
                    c.getDouble(1).toMinorUnits(),
                    c.getString(2),
                    c.getString(3),
                    c.getLong(4),
                    c.getString(5)
                )
            }
        }
        db.execSQL("""
            CREATE TABLE `transactions_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `amountMinor` INTEGER NOT NULL,
                `category` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `date` INTEGER NOT NULL,
                `note` TEXT NOT NULL
            )
        """.trimIndent())
        transactions.forEach { row ->
            db.execSQL(
                "INSERT INTO `transactions_new` (`id`, `amountMinor`, `category`, `type`, `date`, `note`) " +
                    "VALUES (?, ?, ?, ?, ?, ?)",
                row
            )
        }
        // Округление может сделать записи идентичными по ключу индекса — оставляем самую раннюю.
        db.execSQL("""
            DELETE FROM `transactions_new` WHERE rowid NOT IN (
                SELECT MIN(rowid) FROM `transactions_new`
                GROUP BY `date`, `amountMinor`, `category`, `note`
            )
        """.trimIndent())
        db.execSQL("DROP TABLE `transactions`")
        db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")

        db.execSQL("CREATE INDEX `index_transactions_date` ON `transactions` (`date`)")
        db.execSQL("CREATE INDEX `index_transactions_type` ON `transactions` (`type`)")
        db.execSQL("CREATE INDEX `index_transactions_category` ON `transactions` (`category`)")
        db.execSQL("CREATE UNIQUE INDEX `index_transactions_date_amountMinor_category_note` ON `transactions` (`date`, `amountMinor`, `category`, `note`)")

        db.execSQL("""
            CREATE VIRTUAL TABLE `transactions_fts` USING fts4(
                content=`transactions`, `category`, `note`, tokenize=unicode61
            )
        """.trimIndent())
        db.execSQL("CREATE TRIGGER `room_fts_content_sync_transactions_fts_BEFORE_UPDATE` BEFORE UPDATE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
        db.execSQL("CREATE TRIGGER `room_fts_content_sync_transactions_fts_BEFORE_DELETE` BEFORE DELETE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
        db.execSQL("CREATE TRIGGER `room_fts_content_sync_transactions_fts_AFTER_UPDATE` AFTER UPDATE ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
        db.execSQL("CREATE TRIGGER `room_fts_content_sync_transactions_fts_AFTER_INSERT` AFTER INSERT ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
        db.execSQL("INSERT INTO `transactions_fts`(`transactions_fts`) VALUES('rebuild')")

        val goals = mutableListOf<Array<Any>>()
        db.query(
            "SELECT id, name, keyword, targetAmount, initialAmount, iconName, colorIndex FROM goals"
        ).use { c ->
            while (c.moveToNext()) {
                goals += arrayOf(
                    c.getLong(0),
                    c.getString(1),
                    c.getString(2),
                    c.getDouble(3).toMinorUnits(),
                    c.getDouble(4).toMinorUnits(),
                    c.getString(5),
                    c.getInt(6)
                )
            }
        }
        db.execSQL("""
            CREATE TABLE `goals_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `keyword` TEXT NOT NULL,
                `targetAmountMinor` INTEGER NOT NULL,
                `initialAmountMinor` INTEGER NOT NULL,
                `iconName` TEXT NOT NULL,
                `colorIndex` INTEGER NOT NULL
            )
        """.trimIndent())
        goals.forEach { row ->
            db.execSQL(
                "INSERT INTO `goals_new` (`id`, `name`, `keyword`, `targetAmountMinor`, " +
                    "`initialAmountMinor`, `iconName`, `colorIndex`) VALUES (?, ?, ?, ?, ?, ?, ?)",
                row
            )
        }
        db.execSQL("DROP TABLE `goals`")
        db.execSQL("ALTER TABLE `goals_new` RENAME TO `goals`")
    }
}
```

- [x] **Step 5: Сгенерировать схему и проверить `16.json`**

Run: `.\gradlew.bat :core:data:assembleDebug --console=plain`
Expected: BUILD SUCCESSFUL; файл `core/data/schemas/com.example.marle.data.FinanceDatabase/16.json` существует и содержит `amountMinor INTEGER NOT NULL`, индекс по `amountMinor`, `goals` без `targetAmount`.

- [x] **Step 6: Обновить DAO-тесты и unit-тесты `:core:data`**

`TransactionDaoTest`/`GoalDaoTest`: суммы в копейках (`100.0` → `10000L`), проверки `getAverageMonthlyAmount` (например `30000L` за 3 месяца → `10000L`), `countByUnique(..., 10000L, ...)`, поиск по точной сумме. `NoteBucketsTest`: `tx("рынок", 100_000L)` → `amountMinor shouldBe 100_000L`. `TransactionRepositoryImplTest`, `BackupRestoreRepositoryImplTest` — суммы в копейках.

- [x] **Step 7: Прогнать unit и instrumented тесты `:core:data`, закоммитить**

Run: `.\gradlew.bat :core:data:testDebugUnitTest :core:data:connectedDebugAndroidTest --console=plain`
Expected: PASS (unit + DAO/Migration; эмулятор `marle_test` запущен).

```bash
git add core/data
git commit -m "refactor: store money as minor units in Room with v16 migration"
```

---

### Task 3: ViewModel'и и агрегаты (`:core:presentation`)

**Files:**
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/FinanceViewModel.kt`
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/GoalsViewModel.kt`
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/DashboardDecorator.kt`
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/DashboardMonthAggregator.kt`
- Modify: `core/presentation/src/test/java/com/example/marle/core/presentation/{FinanceViewModelTest,GoalsViewModelTest,DashboardDecoratorTest,DashboardMonthAggregatorTest}.kt`

**Interfaces:**
- Consumes: Task 2 (`*Minor`, DAO-типы) и Task 1 (`formatMoney(Long)`, `parseMoneyEdit`, `toMinorUnits`).
- Produces: те же публичные API ViewModel'ей, но денежные параметры/поля — `Long` в копейках; денежный ввод — только через `parseMoneyEdit`.

- [x] **Step 1: Обновить `GoalsViewModel` и тесты**

`GoalWithProgress.currentAmountMinor: Long`; `updateGoal(..., targetAmountMinor: Long, initialAmountMinor: Long, ...)`; `addGoal(...)` аналогично; `currentAmountMinor = (progressMap[goal.id] ?: 0L) + goal.initialAmountMinor`. Тесты: `targetAmountMinor = 10_000_000L`, `progressMinor = 2_500_000L`, ожидания в копейках.

- [x] **Step 2: Обновить `FinanceViewModel`**

Все суммы — `Long`; любые `formatMoney(...)` получают `*Minor`; денежный ввод (`searchByAmount` и т.п.) — `parseMoneyEdit`, не `parseAmountEdit`. Если ViewModel отдаёт `perDay` — берёт `AvailableCardData.perDayMinor`.

- [x] **Step 3: Обновить `DashboardDecorator` / `DashboardMonthAggregator`**

`amountMinor`, инверсия знака `-ct.totalAmountMinor`, суммы в `Long`. Тесты — ожидания в копейках.

- [x] **Step 4: Прогнать и закоммитить**

Run: `.\gradlew.bat :core:presentation:testDebugUnitTest --console=plain`
Expected: PASS.

```bash
git add core/presentation
git commit -m "refactor: presentation layer works with minor units"
```

---

### Task 4: Экраны, ввод и приложение (`:core:ui`, `:feature:*`, `:app`)

**Files:**
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/GoalProgressCell.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/SwipeTransactionRow.kt`
- Modify: `feature/transactions/src/main/java/com/example/marle/feature/transactions/AddTransaction.kt`, `EditTransactionScreen.kt`
- Modify: `feature/goals/src/main/java/com/example/marle/feature/goals/{AddGoalScreen,EditGoalScreen,GoalsScreen,GoalTransactionsScreen}.kt`
- Modify: `feature/categories/src/main/java/com/example/marle/feature/categories/CategoryTransactionsScreen.kt`
- Modify: `feature/overview/src/main/java/com/example/marle/feature/overview/{Dashboard,OverviewBetaScreen}.kt`
- Modify: `app/src/main/java/com/example/marle/MainActivity.kt`
- Test: `feature/transactions/src/test/java/com/example/marle/feature/transactions/AddTransactionTest.kt`

**Interfaces:**
- Consumes: Task 1–3.
- Produces: `GoalProgressCell(currentAmountMinor: Long, targetAmountMinor: Long)`; `AddTransaction` сохраняет `calculatedAmount?.toMinorUnits()` (переполнение/`null` → ввод невалиден).

- [x] **Step 1: Граница «выражение → копейки» в `AddTransaction`**

`evaluateExpression`/`parseInputWithMath` остаются на `Double`. В месте сохранения:

```kotlin
val amountMinor = runCatching { calculatedAmount?.toMinorUnits() }.getOrNull()
```

`null` — тот же путь, что и невалидный ввод. Добавить тест:

```kotlin
@Test fun `expression result converts to minor units`() {
    evaluateExpression("100/3")!!.toMinorUnits() shouldBe 3333L
}
```

- [x] **Step 2: Прогнать тесты `:feature:transactions`**

Run: `.\gradlew.bat :feature:transactions:testDebugUnitTest --console=plain`
Expected: PASS.

- [x] **Step 3: Обновить экраны и компоненты**

`formatMoney(tx.amountMinor, ...)`, `formatMoneyEdit(goal.targetAmountMinor)`, `parseMoneyEdit(input)` для полей сумм. `GoalProgressCell`: доля = `if (targetAmountMinor > 0) currentAmountMinor.toFloat() / targetAmountMinor else 0f`. `MainActivity`: `LauncherIconState.fromSummary(incomeMinor, expenseMinor)`.

- [x] **Step 4: Собрать затронутые модули и приложение**

Run: `.\gradlew.bat :app:assembleDebug --console=plain`
Expected: BUILD SUCCESSFUL — компилятор подтверждает, что все денежные места переведены.

- [x] **Step 5: Закоммитить**

```bash
git add core/ui feature/transactions feature/goals feature/categories feature/overview app/src/main
git commit -m "refactor: UI and forms operate on minor units"
```

---

### Task 5: Бэкапы JSON / CSV / XLSX (`:feature:backup`)

**Files:**
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/BackupManager.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/CSVHelper.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/XlsxReader.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/XlsxWriter.kt`
- Modify: `feature/backup/src/test/java/com/example/marle/feature/backup/{BackupManagerImportTest,BackupViewModelTest,CSVHelperImportTest,XlsxReaderTest,XlsxWriterTest}.kt`

**Interfaces:**
- Consumes: Task 1 (`minorToDecimal`, `toMinorUnits`), Task 2 (`*Minor`).
- Produces: JSON `formatVersion` остаётся `2`; экспорт пишет `amount` (рубли) + `amountMinor`; импорт предпочитает `amountMinor`, иначе конвертирует `amount`. CSV/XLSX — рубли, как раньше.

- [x] **Step 1: Написать падающие тесты совместимости**

```kotlin
private fun String.toInputStream(): ByteArrayInputStream = ByteArrayInputStream(toByteArray())

@Test fun `imports old json without amountMinor`() {
    val json = """{"formatVersion":2,"categories":[],"goals":[],"transactions":[
        {"amount":33.33,"category":"Еда","type":"EXPENSE","date":1000,"note":"обед"}]}"""
    val data = BackupManager.importFromJSON(json.byteInputStream())
    data.transactions.single().amountMinor shouldBe 3333L
}

@Test fun `exports both amount and amountMinor`() {
    val json = BackupManager.buildJSON(
        emptyList(),
        listOf(Transaction(amountMinor = 3333L, category = "Еда", type = TransactionType.EXPENSE, date = 1000, note = "обед")),
        emptyList()
    )
    json.contains("\"amountMinor\":3333") shouldBe true
    json.contains("\"formatVersion\":2") shouldBe true
}

@Test fun `csv export writes two decimals from minor units`() {
    val row = CSVHelper.formatTransactionRow(
        Transaction(amountMinor = 3333L, category = "Еда", type = TransactionType.EXPENSE, date = 0L, note = "обед")
    )
    row shouldContain ";33,33;"
}

@Test fun `csv import of three decimals rounds half up`() {
    val csv = """
        #FINANCETRACKER BACKUP v1
        #TRANSACTIONS
        date;type;category;amount;note
        17.07.2026 12:00;EXPENSE;Еда;2,675;обед
    """.trimIndent().toInputStream()
    CSVHelper.importFromCSV(csv).transactions.single().amountMinor shouldBe 268L
}

@Test fun `csv round trip of expression amount keeps one minor value`() {
    val csv = """
        #FINANCETRACKER BACKUP v1
        #TRANSACTIONS
        date;type;category;amount;note
        17.07.2026 12:00;EXPENSE;Еда;33,33;обед
    """.trimIndent().toInputStream()
    CSVHelper.importFromCSV(csv).transactions.single().amountMinor shouldBe 3333L
}
```

`CSVHelper.formatTransactionRow` сейчас `private` — сделать `internal` (прецедент: `XlsxReader.unzip` уже `internal` ради тестов). Формат CSV-секций — как в `CSVHelperImportTest` (`#FINANCETRACKER BACKUP v1`, `#TRANSACTIONS`, `date;type;category;amount;note`).

- [x] **Step 2: Прогнать — падает**

Run: `.\gradlew.bat :feature:backup:testDebugUnitTest --console=plain`
Expected: FAIL — нет `amountMinor`.

- [x] **Step 3: JSON — писать оба поля, читать с фолбэком**

```kotlin
obj.put("amount", tx.amountMinor / 100.0)
obj.put("amountMinor", tx.amountMinor)
// goals:
obj.put("targetAmount", goal.targetAmountMinor / 100.0)
obj.put("targetAmountMinor", goal.targetAmountMinor)
obj.put("initialAmount", goal.initialAmountMinor / 100.0)
obj.put("initialAmountMinor", goal.initialAmountMinor)
```

Чтение:

```kotlin
private fun JSONObject.moneyMinor(primary: String, legacy: String): Long =
    if (has(primary)) getLong(primary)
    else getDouble(legacy).toMinorUnits()
```

- [x] **Step 4: CSV и XLSX — конвертация на границе**

CSV экспорт: `BigDecimal.valueOf(minor, 2).toPlainString().replace('.', ',')` (даёт `33,33` и `100,00`).
CSV импорт: `text.replace(',', '.').toBigDecimalOrNull()?.toMinorUnits()`; `null` → строка в `errors` (не исключение).
XLSX запись: числовая ячейка `minor / 100.0`; чтение: `cell.toMinorUnits()`.

- [x] **Step 5: Прогнать тесты `:feature:backup` и закоммитить**

Run: `.\gradlew.bat :feature:backup:testDebugUnitTest --console=plain`
Expected: PASS.

```bash
git add feature/backup
git commit -m "refactor: backup formats convert minor units at the boundary"
```

---

### Task 6: Полная проверка и документация

**Files:**
- Modify: `docs/history.md` (запись сверху)
- Modify: `docs/backlog.md` (12.8 → done)
- Modify: `docs/about.md` (схема v16, 15 миграций, счётчики тестов)

- [x] **Step 1: Unit-тесты, границы модулей, сборка**

Run: `.\gradlew.bat testDebugUnitTest checkModuleBoundaries assembleDebug assembleDebugAndroidTest --console=plain`
Expected: BUILD SUCCESSFUL; unit ≥ 481, 0 падений.

- [x] **Step 2: Instrumented-тесты на эмуляторе**

```bash
emulator -avd marle_test -no-window -no-audio -no-snapshot -gpu swiftshader_indirect
.\gradlew.bat connectedDebugAndroidTest --console=plain
```

Expected: PASS, 0 падений; `MigrationTest` включает новые тесты v15 → v16.

- [ ] **Step 3: Ручной сценарий совместимости** — автоматизированные аналоги покрыты unit-тестами (`imports old json without amountMinor`, `import prefers amountMinor over legacy amount`, `csv round trip of expression amount`); ручной прогон на устройстве не делался.

1. Экспорт CSV → импорт того же файла: число операций не выросло.
2. Экспорт JSON → правка `amountMinor` на 1 копейку → импорт: сумма изменилась ровно на копейку (доказывает приоритет `amountMinor`).

- [x] **Step 4: Записать `docs/history.md`, закрыть backlog 12.8, обновить `about.md`**

Запись по формату `docs/history.md`: Root Cause / Fix / Blast Zone / Risks / How to Verify; упомянуть: удаление копеечных дубликатов при миграции, невозможность отката на старый APK, `formatVersion` остаётся 2. `about.md`: «Current version: 16. 15 миграций», счётчики тестов, упоминание `Money.kt`.

- [x] **Step 5: Финальный коммит**

```bash
git add docs
git commit -m "docs: record money minor-units migration"
```

---

## Self-Review

**Spec coverage:** intent/проблема → Tasks 1–5; миграция v16 → Task 2; форматы → Task 5; ввод/форматирование → Tasks 1, 4; тесты → Tasks 1–5; риски и приёмка → Task 6. Проценты остаются `Double` (Global Constraints). `formatAmountEdit`/`parseAmountEdit` не ломают кешбэк — это учтено в Task 1 (отличие от первой редакции спеки, где они упомянуты как денежные; поведение сохранено, добавлены отдельные `*MoneyEdit`).

**Type consistency:** `amountMinor` / `targetAmountMinor` / `initialAmountMinor` / `progressMinor` / `totalMinor` / `totalAmountMinor` / `incomeMinor` / `expenseMinor` используются одинаково во всех тасках; `formatMoney(Long)`, `formatMoneyEdit(Long)`, `parseMoneyEdit(String): Long?`, `toMinorUnits()` — единые имена.

**Review Focus → tests:** (1) Task 5 Step 1; (2) Task 5 Steps 1, 4; (3) Task 1 Step 5 (`abc`, `.`, переполнение); (4) Task 2 Step 1; (5) Task 2 Steps 3, 6 (COALESCE, поиск по сумме).
