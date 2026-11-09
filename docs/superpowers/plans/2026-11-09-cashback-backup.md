# Кешбэк и настройки в резервном копировании — план реализации

> **Для агента-исполнителя:** обязательный скил — `superpowers:subagent-driven-development`
> (рекомендуется) или `superpowers:executing-plans`. Шаги отмечены чекбоксами `- [ ]`.
> Один шаг = одно действие с проверяемым результатом.

**Goal:** пользователь переносит на новое устройство не только транзакции, категории и цели,
но и кешбэк (банки, категории, проценты на текущий и будущие месяцы) и переносимые настройки.

**Architecture:** кешбэк собирается отдельным снимком `CashbackBackupData` (вариант A: три
блока, связи по именам), настройки — отдельным `BackupSettings`. JSON поднимается до v3 и
становится «пакетом переезда»; CSV/XLSX получают три новых секции/листа без настроек.
Восстановление кешбэка идёт в той же Room-транзакции, что и остальные данные.

**Tech Stack:** Kotlin, Jetpack Compose, Room, Coroutines/Flow, Hilt, JUnit4 + Kotest + MockK
+ Turbine, XML-строки ru/en. Новых библиотек нет.

**Spec:** `docs/superpowers/specs/2026-11-08-cashback-backup-design.md`

## Global Constraints

- Схема БД не меняется; миграции не нужны.
- Новых зависимостей нет.
- JSON: `formatVersion = 3`. Файлы v1/v2 читаются; отсутствующий блок → `null`.
- CSV/XLSX без новых секций/листов читаются как раньше; отсутствующий блок → `null`.
- Экспортируются только банки и категории кешбэка с `isCustom = true`.
- Экспортируются только записи кешбэка с `year * 12 + month >= YearMonth.now()`
  (текущий и будущие месяцы).
- «Восстановить»: заменить текущие и будущие записи кешбэка, прошлые не трогать;
  недостающие банки/категории создать; существующие не перезаписывать.
- «Импорт»: только добавить, ничего не удалять; прошлые записи из файла пропускать.
- Настройки — только JSON и только режим «Восстановить»: тема, язык, валюта, приватность,
  напоминания и их пороги.
- JSON — единственный формат с настройками; CSV/XLSX `settings` всегда `null`.
- Секции кешбэка в CSV идут **перед** `#CATEGORIES`.
- `percent` — `Double` в `0.0..100.0`; `month` — `1..12`; `year > 0`.
- Каждая задача заканчивается коммитом только своих файлов.
- Перед коммитом: `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio1\jbr'`, затем
  `./gradlew :<module>:testDebugUnitTest` (или корневой `./gradlew testDebugUnitTest`).
- Не стейджить `.idea/*`, `pal.txt`, `.superpowers/*` и чужие изменения.

## Review Focus

Пять сценариев, которые ломают переезд чаще всего. Каждый закреплён тестом в задаче-владельце.

1. **Старый файл стирает кешбэк.** JSON v1/v2, CSV без секций, XLSX с тремя листами при
   «Восстановить» обязаны оставить кешбэк нетронутым (`cashback == null` → DAO не вызывается).
   Тесты: задача 2 (repository), задача 6 (ViewModel).
2. **Файл только с кешбэком очищает транзакции.** Непустой кешбэк при пустых категориях/
   транзакциях/целях — валидный RESTORE; полностью пустой файл — ошибка без очистки.
   Тест: задача 6.
3. **Имена с разделителями и формулами.** Банк/категория с `;`, кавычкой, переводом строки
   или `=...+` должны пережить CSV round-trip; `<`, `&`, `"` — XLSX round-trip.
   Тесты: задачи 4 и 5.
4. **Правленый файл с мусором.** Прошлый месяц, `percent = 150`, `month = 13`, пустые имена —
   строка пропускается, импорт не падает. Тесты: задачи 3, 4, 5.
5. **Неизвестные настройки.** Неизвестное значение enum или пропущенное поле не должно
   сбрасывать настройку в дефолт — применяются только непустые распознанные поля.
   Тесты: задачи 3 и 6.

---

## Карта файлов

Создаются:

| Файл | Ответственность |
|-----|-----------------|
| `core/data/src/main/java/com/example/marle/data/CashbackBackupData.kt` | снимок кешбэка для файла |
| `core/data/src/test/java/com/example/marle/data/CashbackBackupSnapshotTest.kt` | фильтр месяцев, `isCustom`, имена |
| `feature/backup/src/main/java/com/example/marle/feature/backup/BackupSettings.kt` | переносимые настройки (все поля nullable) |
| `feature/backup/src/test/java/com/example/marle/feature/backup/BackupManagerCashbackTest.kt` | JSON v3 round-trip и совместимость |
| `feature/backup/src/test/java/com/example/marle/feature/backup/CSVHelperCashbackTest.kt` | CSV-секции кешбэка |
| `feature/backup/src/test/java/com/example/marle/feature/backup/XlsxCashbackTest.kt` | XLSX-листы кешбэка |

Изменяются:

- `core/data/.../CashbackDao.kt`, `CashbackRepository.kt`, `CashbackRepositoryImpl.kt`
- `core/data/.../BackupRestoreRepository.kt`, `BackupRestoreRepositoryImpl.kt`, `di/AppModule.kt`
- `core/data/src/test/.../BackupRestoreRepositoryImplTest.kt`
- `feature/backup/.../CSVHelper.kt` (`BackupData`), `BackupManager.kt`, `XlsxWriter.kt`,
  `XlsxReader.kt`, `XlsxHelper.kt`, `BackupViewModel.kt`
- `feature/backup/src/main/res/values{,-en}/strings.xml`
- `feature/backup/src/test/.../BackupManagerImportTest.kt`, `BackupViewModelTest.kt`
- `docs/history.md`

---

### Task 1: Снимок кешбэка (`CashbackBackupData`) и DAO-запросы

**Files:**
- Create: `core/data/src/main/java/com/example/marle/data/CashbackBackupData.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackDao.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackRepository.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackRepositoryImpl.kt`
- Test: `core/data/src/test/java/com/example/marle/data/CashbackBackupSnapshotTest.kt`

**Interfaces:**
- Consumes: `Bank`, `CashbackCategory`, `CashbackEntry`, `CashbackDao`.
- Produces:
  ```kotlin
  data class CashbackBackupData(
      val banks: List<Bank> = emptyList(),
      val categories: List<CashbackCategory> = emptyList(),
      val entries: List<CashbackBackupEntry> = emptyList()
  ) {
      val isEmpty: Boolean
          get() = banks.isEmpty() && categories.isEmpty() && entries.isEmpty()
  }

  data class CashbackBackupEntry(
      val bankName: String,
      val categoryName: String,
      val percent: Double,
      val year: Int,
      val month: Int
  ) {
      fun isAtOrAfter(from: YearMonth): Boolean =
          year * 12 + month >= from.year * 12 + from.monthValue
  }

  suspend fun CashbackDao.getAllBanksOnce(): List<Bank>
  suspend fun CashbackDao.getAllCategoriesOnce(): List<CashbackCategory>
  suspend fun CashbackDao.getEntriesFrom(year: Int, month: Int): List<CashbackEntry>
  suspend fun CashbackDao.deleteEntriesFrom(year: Int, month: Int)

  suspend fun CashbackRepository.getBackupSnapshot(from: YearMonth): CashbackBackupData
  ```

- [ ] **Step 1: Написать падающий тест** `CashbackBackupSnapshotTest`.

  Тесты (MockK для `CashbackDao`, `runTest`):
  - `returns only custom banks and categories` — DAO отдаёт пресет + кастом; в снимке только кастом.
  - `resolves names for preset entities used by entries` — запись ссылается на пресетный банк
    и пресетную категорию; они не попадают в `banks`/`categories`, но `bankName`/`categoryName`
    записи заполнены.
  - `asks dao for entries from the given month` — `coVerify { dao.getEntriesFrom(2026, 11) }`.
  - `skips entries with unknown bank or category` — id вне справочников → запись отсутствует.
  - `dao failure returns empty snapshot` — `getAllBanksOnce()` бросает → пустой `CashbackBackupData`.

- [ ] **Step 2: Прогнать тест и увидеть падение**

  Run: `./gradlew :core:data:testDebugUnitTest --tests "com.example.marle.data.CashbackBackupSnapshotTest"`
  Expected: FAIL — `CashbackBackupData`/`getBackupSnapshot` не существуют.

- [ ] **Step 3: Добавить DAO-запросы**

  В `CashbackDao`:
  ```kotlin
  @Query("SELECT * FROM banks ORDER BY isCustom DESC, name ASC")
  suspend fun getAllBanksOnce(): List<Bank>

  @Query("SELECT * FROM cashback_categories ORDER BY isCustom DESC, name ASC")
  suspend fun getAllCategoriesOnce(): List<CashbackCategory>

  @Query("SELECT * FROM cashback_entries WHERE year > :year OR (year = :year AND month >= :month)")
  suspend fun getEntriesFrom(year: Int, month: Int): List<CashbackEntry>

  @Query("DELETE FROM cashback_entries WHERE year > :year OR (year = :year AND month >= :month)")
  suspend fun deleteEntriesFrom(year: Int, month: Int)
  ```

- [ ] **Step 4: Создать модель и реализовать снимок**

  `CashbackBackupData.kt` — код из блока Interfaces.

  В `CashbackRepositoryImpl`:
  - берёт **все** банки и категории для карт `id → name`, но в `banks`/`categories` снимка
    оставляет только `isCustom = true`;
  - записи фильтрует SQL-запросом `getEntriesFrom(from.year, from.monthValue)`;
  - запись без имени банка или категории пропускает;
  - ошибку DAO логирует и возвращает `CashbackBackupData()` (как остальные методы репозитория).

- [ ] **Step 5: Прогнать тест**

  Run: `./gradlew :core:data:testDebugUnitTest --tests "com.example.marle.data.CashbackBackupSnapshotTest"`
  Expected: PASS.

- [ ] **Step 6: Commit**

  ```bash
  git add core/data/src/main/java/com/example/marle/data/CashbackBackupData.kt \
    core/data/src/main/java/com/example/marle/data/CashbackDao.kt \
    core/data/src/main/java/com/example/marle/data/CashbackRepository.kt \
    core/data/src/main/java/com/example/marle/data/CashbackRepositoryImpl.kt \
    core/data/src/test/java/com/example/marle/data/CashbackBackupSnapshotTest.kt
  git commit -m "feat: add cashback backup snapshot"
  ```

---

### Task 2: Восстановление и импорт кешбэка в `BackupRestoreRepository`

**Files:**
- Modify: `core/data/src/main/java/com/example/marle/data/BackupRestoreRepository.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/BackupRestoreRepositoryImpl.kt`
- Modify: `core/data/src/main/java/com/example/marle/di/AppModule.kt`
- Test: `core/data/src/test/java/com/example/marle/data/BackupRestoreRepositoryImplTest.kt`

**Interfaces:**
- Consumes: Task 1 (`CashbackBackupData`, `CashbackBackupEntry.isAtOrAfter`, DAO-запросы).
- Produces:
  ```kotlin
  suspend fun replaceAll(
      categories: List<Category>,
      transactions: List<Transaction>,
      goals: List<Goal>,
      cashback: CashbackBackupData? = null,
      cashbackFrom: YearMonth? = null
  ): RestoreReport

  suspend fun importCashback(cashback: CashbackBackupData, from: YearMonth): Int

  data class RestoreReport(
      val categoriesCount: Int,
      val transactionsCount: Int,
      val goalsCount: Int,
      val duplicates: Int,
      val cashbackCount: Int = 0
  )
  ```
  `BackupRestoreRepositoryImpl` получает пятый параметр конструктора `cashbackDao: CashbackDao`.

- [ ] **Step 1: Написать падающие тесты** в `BackupRestoreRepositoryImplTest`.

  Добавить `cashbackDao = mockk(relaxed = true)` в конструктор репозитория. Новые тесты:
  - `replaceAll without cashback does not touch cashback` — `coVerify(exactly = 0) { cashbackDao.deleteEntriesFrom(any(), any()) }`
    и столько же для `upsertEntry`.
  - `replaceAll deletes only current and future cashback` — `cashbackFrom = YearMonth.of(2026, 11)`;
    `coVerify { cashbackDao.deleteEntriesFrom(2026, 11) }`.
  - `replaceAll skips cashback entries from past months` — файл содержит запись `2026/10` и `2026/11`;
    `upsertEntry` вызван один раз, `report.cashbackCount shouldBe 1`.
  - `replaceAll creates missing cashback bank and category` — `findBankByName`/`findCategoryByName`
    возвращают `null`, `insertBank` → `10L`, `insertCategory` → `20L`; `upsertEntry` получает
    `CashbackEntry(bankId = 10L, categoryId = 20L, ...)`.
  - `replaceAll keeps existing cashback entities untouched` — `findBankByName` возвращает банк с
    `id = 5`; `insertBank` не вызывается.
  - `importCashback does not delete entries` — `coVerify(exactly = 0) { cashbackDao.deleteEntriesFrom(any(), any()) }`,
    но `upsertEntry` вызван.
  - `cashback writes run inside the transaction` — в `replaceAll` все вызовы `cashbackDao`
    записаны с `runner.inTransaction == true`.

- [ ] **Step 2: Прогнать и увидеть падение**

  Run: `./gradlew :core:data:testDebugUnitTest --tests "com.example.marle.data.BackupRestoreRepositoryImplTest"`
  Expected: FAIL — конструктор и методы не совпадают.

- [ ] **Step 3: Расширить интерфейс и реализацию**

  В `BackupRestoreRepositoryImpl`:
  - `replaceAll` после вставки целей вызывает приватный `restoreCashback(cashback, cashbackFrom)`
    только если оба параметра не `null`; результат идёт в `RestoreReport.cashbackCount`;
  - `importCashback` — `transactionRunner.runInTransaction { insertCashback(cashback, from) }`;
  - `restoreCashback` = `deleteEntriesFrom(from.year, from.monthValue)` + `insertCashback`;
  - `insertCashback`:
    1. для каждого банка/категории из блоков — `ensureBank(name, source)` / `ensureCategory(name, source)`;
    2. для каждой записи: пропустить, если `!entry.isAtOrAfter(from)` или имя пустое;
    3. найти или создать банк/категорию по имени; если `id == -1L` — запись пропустить;
    4. `upsertEntry(CashbackEntry(bankId, categoryId, percent, year, month))`, счётчик `+1`;
  - `ensureBank`/`ensureCategory`: `findByName` → существующий `id`; иначе `insert` с `id = 0`,
    `isCustom = true`; если `insert` вернул `-1L` — повторный `findByName`;
  - банк без исходной сущности создаётся с `Bank(name, isCustom = true)`, категория —
    `CashbackCategory(name, isCustom = true, iconName = "", colorIndex = -1)`.

- [ ] **Step 4: Обновить DI**

  В `AppModule.provideBackupRestoreRepository` добавить `cashbackDao: CashbackDao` и передать
  в конструктор.

- [ ] **Step 5: Прогнать тесты**

  Run: `./gradlew :core:data:testDebugUnitTest --tests "com.example.marle.data.BackupRestoreRepositoryImplTest"`
  Expected: PASS (старые тесты тоже).

- [ ] **Step 6: Commit**

  ```bash
  git add core/data/src/main/java/com/example/marle/data/BackupRestoreRepository.kt \
    core/data/src/main/java/com/example/marle/data/BackupRestoreRepositoryImpl.kt \
    core/data/src/main/java/com/example/marle/di/AppModule.kt \
    core/data/src/test/java/com/example/marle/data/BackupRestoreRepositoryImplTest.kt
  git commit -m "feat: restore and import cashback with backups"
  ```

---

### Task 3: JSON v3 — кешбэк, настройки, обратная совместимость

**Files:**
- Create: `feature/backup/src/main/java/com/example/marle/feature/backup/BackupSettings.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/CSVHelper.kt` — только `BackupData`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/BackupManager.kt`
- Test: `feature/backup/src/test/java/com/example/marle/feature/backup/BackupManagerCashbackTest.kt`
- Test: `feature/backup/src/test/java/com/example/marle/feature/backup/BackupManagerImportTest.kt:203`

**Interfaces:**
- Consumes: Task 1 (`CashbackBackupData`, `CashbackBackupEntry`).
- Produces:
  ```kotlin
  data class BackupSettings(
      val themeMode: ThemeMode? = null,
      val languageMode: LanguageMode? = null,
      val currency: Currency? = null,
      val privacyHideEnabled: Boolean? = null,
      val idleRemindersEnabled: Boolean? = null,
      val backupRemindersEnabled: Boolean? = null,
      val idleThresholdDays: Int? = null,
      val backupThresholdDays: Int? = null
  )

  data class BackupData(
      val categories: List<Category> = emptyList(),
      val transactions: List<Transaction> = emptyList(),
      val goals: List<Goal> = emptyList(),
      val errors: List<String> = emptyList(),
      val cashback: CashbackBackupData? = null,
      val settings: BackupSettings? = null
  )

  fun BackupManager.exportToJSON(
      context: Context,
      categories: List<Category>,
      transactions: List<Transaction>,
      goals: List<Goal> = emptyList(),
      cashback: CashbackBackupData? = null,
      settings: BackupSettings? = null
  ): String?

  internal fun BackupManager.buildJSON(
      categories: List<Category>,
      transactions: List<Transaction>,
      goals: List<Goal>,
      cashback: CashbackBackupData? = null,
      settings: BackupSettings? = null
  ): String
  ```

- [ ] **Step 1: Написать падающие тесты** `BackupManagerCashbackTest`.

  - `json v3 round-trip preserves cashback` — банк, категория, запись; после
    `buildJSON(...) → importFromJSON` совпадают имена, проценты, год, месяц.
  - `json v3 round-trip preserves settings` — все восемь полей.
  - `json v1 without cashback yields null blocks` — `cashback == null`, `settings == null`.
  - `json v2 without cashback yields null blocks`.
  - `cashback only file is accepted` — есть только `cashback`, нет categories/transactions/goals;
    импорт не бросает.
  - `invalid percent is skipped` — `percent = 150` и `-1` не попадают в `entries`.
  - `invalid month and year are skipped` — `month = 13`, `year = 0`.
  - `unknown settings enum values become null` — `"themeMode": "NEON"` → `themeMode == null`,
    остальные распознанные поля сохранены.
  - `empty cashback object yields empty non-null block` — `cashback != null`, `isEmpty == true`.

  Также в `BackupManagerImportTest` заменить ожидание `"formatVersion": 2` на `3` (строка 203).

- [ ] **Step 2: Прогнать и увидеть падение**

  Run: `./gradlew :feature:backup:testDebugUnitTest --tests "com.example.marle.feature.backup.BackupManagerCashbackTest"`
  Expected: FAIL — `BackupSettings` и поля отсутствуют.

- [ ] **Step 3: Создать `BackupSettings` и расширить `BackupData`**

  Поля — ровно из Interfaces, все nullable. `BackupData` расширяется **после** `errors`,
  чтобы существующие позиционные вызовы `BackupData(categories, transactions, goals, errors)`
  не сломались.

- [ ] **Step 4: Реализовать запись JSON v3**

  В `BackupManager`:
  - `FORMAT_VERSION = 3`;
  - `buildJSON` пишет `cashback` только если `cashback != null`, `settings` — только если
    `settings != null`;
  - блок `cashback`:
    `banks` (`name`, `presetKey`, `colorIndex`, `logoKey`, `isCustom`),
    `categories` (`name`, `presetKey`, `isCustom`, `iconName`, `colorIndex`),
    `entries` (`bank`, `category`, `percent`, `year`, `month`);
  - блок `settings`: только непустые поля, enum — по `.name`.

- [ ] **Step 5: Реализовать чтение JSON**

  - «Не бэкап» — если нет ни одного из ключей `categories`, `transactions`, `goals`,
    `cashback`, `settings`;
  - `cashback` объект есть → парсить; нет → `null`; объект пуст → `CashbackBackupData()`;
  - запись кешбэка пропускается, если имя пустое, `percent !in 0.0..100.0`,
    `month !in 1..12` или `year <= 0`;
  - `settings` объект есть → парсить; нет → `null`; неизвестные enum-значения → `null`;
  - отсутствующие boolean/int-поля → `null` (не дефолт).

- [ ] **Step 6: Прогнать тесты**

  Run: `./gradlew :feature:backup:testDebugUnitTest --tests "com.example.marle.feature.backup.BackupManagerCashbackTest" --tests "com.example.marle.feature.backup.BackupManagerImportTest"`
  Expected: PASS.

- [ ] **Step 7: Commit**

  ```bash
  git add feature/backup/src/main/java/com/example/marle/feature/backup/BackupSettings.kt \
    feature/backup/src/main/java/com/example/marle/feature/backup/CSVHelper.kt \
    feature/backup/src/main/java/com/example/marle/feature/backup/BackupManager.kt \
    feature/backup/src/test/java/com/example/marle/feature/backup/BackupManagerCashbackTest.kt \
    feature/backup/src/test/java/com/example/marle/feature/backup/BackupManagerImportTest.kt
  git commit -m "feat: add cashback and settings to JSON backup v3"
  ```

---

### Task 4: CSV — секции кешбэка

**Files:**
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/CSVHelper.kt`
- Test: `feature/backup/src/test/java/com/example/marle/feature/backup/CSVHelperCashbackTest.kt`

**Interfaces:**
- Consumes: Task 1 (`CashbackBackupData`), Task 3 (`BackupData.cashback`).
- Produces:
  ```kotlin
  fun CSVHelper.exportToCSV(
      context: Context,
      categories: List<Category>,
      transactions: List<Transaction>,
      goals: List<Goal> = emptyList(),
      cashback: CashbackBackupData = CashbackBackupData()
  ): String?

  internal fun CSVHelper.writeContent(
      writer: java.io.Writer,
      categories: List<Category>,
      transactions: List<Transaction>,
      goals: List<Goal> = emptyList(),
      cashback: CashbackBackupData = CashbackBackupData()
  )
  ```
  `importFromCSV` возвращает `BackupData(..., errors = errors, cashback = ...)`.

- [ ] **Step 1: Написать падающие тесты** `CSVHelperCashbackTest`.

  - `writeContent writes cashback sections before categories` — индексы `#CASHBACK_BANKS`,
    `#CASHBACK_CATEGORIES`, `#CASHBACK_ENTRIES` меньше индекса `#CATEGORIES`.
  - `csv round-trip preserves cashback` — банк с `presetKey`, `colorIndex`, `logoKey`,
    `isCustom`; категория с `iconName`/`colorIndex`; запись `5.5 / 2026 / 11`.
  - `old csv without cashback sections yields null` — секций нет → `cashback shouldBe null`.
  - `empty cashback sections yield non-null empty block` — три заголовка без строк →
    `cashback != null`, `isEmpty == true`.
  - `names with delimiters quotes and newline survive` — имя банка `Кафе; "у дома"\n2 этаж`.
  - `percent accepts comma and dot` — вручную собранный CSV с `5,5` и `5.5` → `5.5`.
  - `invalid cashback rows are skipped` — `percent=150`, `month=13`, пустые имена →
    записи нет, импорт не падает.
  - `formula-like cashback name is neutralized and restored` — `=bank` переживает round-trip.

- [ ] **Step 2: Прогнать и увидеть падение**

  Run: `./gradlew :feature:backup:testDebugUnitTest --tests "com.example.marle.feature.backup.CSVHelperCashbackTest"`
  Expected: FAIL — секций и параметра нет.

- [ ] **Step 3: Писать секции**

  Константы:
  ```kotlin
  private const val CASHBACK_BANKS_SECTION = "#CASHBACK_BANKS"
  private const val CASHBACK_CATEGORIES_SECTION = "#CASHBACK_CATEGORIES"
  private const val CASHBACK_ENTRIES_SECTION = "#CASHBACK_ENTRIES"
  private const val CASHBACK_BANKS_COLUMNS = "name;presetKey;colorIndex;logoKey;isCustom"
  private const val CASHBACK_CATEGORIES_COLUMNS = "name;presetKey;isCustom;iconName;colorIndex"
  private const val CASHBACK_ENTRIES_COLUMNS = "bank;category;percent;year;month"
  ```

  `writeContent` пишет три секции **до** `CATEGORIES_SECTION`, всегда, даже пустыми.
  Имена, `presetKey`, `logoKey`, `iconName` — через `csvEscape`. `isCustom` — `true`/`false`.
  `percent` — `BigDecimal.valueOf(percent).stripTrailingZeros().toPlainString()`
  с заменой `.` на `,`.

- [ ] **Step 4: Читать секции**

  - Новые заголовки переключают `currentSection` на `cashbackBanks` / `cashbackCategories` /
    `cashbackEntries`, поднимают `cashbackSectionsFound` и `sectionsFound`;
  - первую строку после заголовка (колонки) пропускать, как в существующих секциях;
  - `percent` читается как `replace(',', '.')` и проверяется на `0.0..100.0`;
  - `year > 0`, `month in 1..12`, имена непустые — иначе строку пропустить;
  - `cashback = if (cashbackSectionsFound > 0) CashbackBackupData(...) else null`.

- [ ] **Step 5: Прогнать тесты**

  Run: `./gradlew :feature:backup:testDebugUnitTest --tests "com.example.marle.feature.backup.CSVHelperCashbackTest" --tests "com.example.marle.feature.backup.CSVHelperImportTest"`
  Expected: PASS.

- [ ] **Step 6: Commit**

  ```bash
  git add feature/backup/src/main/java/com/example/marle/feature/backup/CSVHelper.kt \
    feature/backup/src/test/java/com/example/marle/feature/backup/CSVHelperCashbackTest.kt
  git commit -m "feat: add cashback sections to CSV backup"
  ```

---

### Task 5: XLSX — три листа кешбэка

**Files:**
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/XlsxWriter.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/XlsxReader.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/XlsxHelper.kt`
- Test: `feature/backup/src/test/java/com/example/marle/feature/backup/XlsxCashbackTest.kt`

**Interfaces:**
- Consumes: Task 1, Task 3 (`BackupData.cashback`).
- Produces:
  ```kotlin
  fun XlsxWriter.write(
      categories: List<Category>,
      transactions: List<Transaction>,
      goals: List<Goal> = emptyList(),
      cashback: CashbackBackupData = CashbackBackupData()
  ): ByteArray

  fun XlsxHelper.exportToXlsx(
      context: Context,
      categories: List<Category>,
      transactions: List<Transaction>,
      goals: List<Goal> = emptyList(),
      cashback: CashbackBackupData = CashbackBackupData()
  ): String?
  ```
  `XlsxReader.read` возвращает `BackupData(..., errors = errors, cashback = ...)`.

- [ ] **Step 1: Написать падающие тесты** `XlsxCashbackTest`.

  - `write includes three cashback sheets` — в ZIP есть `sheet4.xml`, `sheet5.xml`, `sheet6.xml`;
    `workbook.xml` содержит имена `CashbackBanks`, `CashbackCategories`, `CashbackEntries`.
  - `xlsx round-trip preserves cashback` — запись писателя читается `XlsxReader`.
  - `empty cashback sheets yield non-null empty block`.
  - `workbook with only three original sheets yields null cashback` — собрать ZIP вручную через
    `XlsxTestFixtures.zip` с `Categories`/`Transactions`/`Goals`; `cashback shouldBe null`.
  - `invalid percent month or year is skipped` — лист `CashbackEntries` с `150`, `13`, `0`.
  - `names with xml special chars survive round-trip` — `A&B <C> "D"`.

- [ ] **Step 2: Прогнать и увидеть падение**

  Run: `./gradlew :feature:backup:testDebugUnitTest --tests "com.example.marle.feature.backup.XlsxCashbackTest"`
  Expected: FAIL — новых листов нет.

- [ ] **Step 3: Писать листы**

  - `XlsxWriter`: три новых `sheet(...)`:
    `CashbackBanks` — `name, presetKey, colorIndex, logoKey, isCustom`;
    `CashbackCategories` — `name, presetKey, isCustom, iconName, colorIndex`;
    `CashbackEntries` — `bank, category, percent, year, month`.
  - `[Content_Types].xml`: `Override` для `sheet4.xml`–`sheet6.xml`.
  - `workbook.xml`: `<sheet name="CashbackBanks" sheetId="4" r:id="rId4"/>` и аналогично 5/6.
  - `workbook.xml.rels`: `rId4`–`rId6` — worksheets, `rId7` — `styles.xml`; старые
    `rId1`–`rId3` не двигать.

- [ ] **Step 4: Читать листы**

  - `recognized++` и `cashbackSheets++` для `cashbackbanks` / `cashbackcategories` /
    `cashbackentries`;
  - парсеры по заголовкам (они уже приводятся к lowercase в `dataRows`);
  - `isCustom` — `Num != 0.0` или строка `true` (без учёта регистра);
  - `percent` — `Num` или строка с запятой/точкой; проверка `0.0..100.0`;
  - `year > 0`, `month in 1..12`, имена непустые — иначе `errors += "cashback entries row skipped"`;
  - `cashback = if (cashbackSheets > 0) CashbackBackupData(...) else null`;
  - старые файлы с тремя листами дают `cashback = null`.

- [ ] **Step 5: Пробросить параметр через `XlsxHelper`**

- [ ] **Step 6: Прогнать тесты**

  Run: `./gradlew :feature:backup:testDebugUnitTest --tests "com.example.marle.feature.backup.XlsxCashbackTest" --tests "com.example.marle.feature.backup.XlsxReaderTest" --tests "com.example.marle.feature.backup.XlsxWriterTest"`
  Expected: PASS.

- [ ] **Step 7: Commit**

  ```bash
  git add feature/backup/src/main/java/com/example/marle/feature/backup/XlsxWriter.kt \
    feature/backup/src/main/java/com/example/marle/feature/backup/XlsxReader.kt \
    feature/backup/src/main/java/com/example/marle/feature/backup/XlsxHelper.kt \
    feature/backup/src/test/java/com/example/marle/feature/backup/XlsxCashbackTest.kt
  git commit -m "feat: add cashback sheets to XLSX backup"
  ```

---

### Task 6: `BackupViewModel` — экспорт, восстановление, импорт, настройки

**Files:**
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/BackupViewModel.kt`
- Modify: `feature/backup/src/main/res/values/strings.xml`
- Modify: `feature/backup/src/main/res/values-en/strings.xml`
- Test: `feature/backup/src/test/java/com/example/marle/feature/backup/BackupViewModelTest.kt`

**Interfaces:**
- Consumes: Tasks 1–5; `CashbackRepository.getBackupSnapshot`; `AppLocaleManager.setLanguageMode`;
  `BackupSettings`; `RestoreReport.cashbackCount`; `importCashback`.
- Produces: конструктор
  ```kotlin
  BackupViewModel(
      repository: TransactionRepository,
      categoryRepository: CategoryRepository,
      goalRepository: GoalRepository,
      backupRestoreRepository: BackupRestoreRepository,
      @ApplicationContext context: Context,
      eventHelper: EventHelper,
      userPreferencesRepository: UserPreferencesRepository,
      cashbackRepository: CashbackRepository,
      appLocaleManager: AppLocaleManager
  )
  ```
  `ImportResult` получает `cashbackCount: Int = 0`.

- [ ] **Step 1: Обновить тестовый setup и падающие тесты**

  В `BackupViewModelTest`:
  - добавить `cashbackRepository = mockk(relaxed = true)`, `appLocaleManager = mockk(relaxed = true)`;
  - `coEvery { cashbackRepository.getBackupSnapshot(any()) } returns CashbackBackupData()`;
  - все моки `replaceAll` — пять `any()`; `RestoreReport(..., cashbackCount = 0)`;
  - моки `BackupManager.exportToJSON` — шесть `any()`;
  - моки `CSVHelper.exportToCSV` / `XlsxHelper.exportToXlsx` — пять `any()`.

  Новые тесты:
  - `exportJSON passes cashback snapshot and settings` — prefs-флоу возвращают
    `ThemeMode.DARK`, `LanguageMode.EN`, `Currency.USD`, booleans/ints; `coVerify` с
    `eq(cashback)` и `eq(expectedSettings)`.
  - `restore applies settings` — `BackupData(..., settings = BackupSettings(themeMode = DARK, ...))`;
    `coVerify { userPreferencesRepository.setThemeMode(ThemeMode.DARK) }`,
    `coVerify { appLocaleManager.setLanguageMode(LanguageMode.EN) }`,
    `coVerify { userPreferencesRepository.setCurrency(Currency.USD) }`.
  - `import does not apply settings` — тот же `BackupData`, режим `IMPORT`;
    `coVerify(exactly = 0) { userPreferencesRepository.setThemeMode(any()) }`,
    `coVerify(exactly = 0) { appLocaleManager.setLanguageMode(any()) }`.
  - `import calls importCashback` — `coVerify { restoreRepository.importCashback(cashback, any()) }`.
  - `restore with only cashback is allowed` — пустые категории/транзакции/цели + непустой
    `cashback` → `replaceAll` вызван.
  - `cashback count sends a separate snackbar` — `RestoreReport(cashbackCount = 2)` →
    два `UiEvent.ShowSnackbar` с `SnackbarType.SUCCESS`.

- [ ] **Step 2: Прогнать и увидеть падение**

  Run: `./gradlew :feature:backup:testDebugUnitTest --tests "com.example.marle.feature.backup.BackupViewModelTest"`
  Expected: FAIL — конструктор не совпадает.

- [ ] **Step 3: Экспорт**

  - `exportCSV`/`exportXLSX`: получить `cashbackRepository.getBackupSnapshot(YearMonth.now())`
    и передать пятым аргументом.
  - `exportJSON`: тот же снимок + `readSettings()`; передать в `BackupManager.exportToJSON`.
  - `readSettings()`: `first()` каждого из восьми flow `UserPreferencesRepository`.

- [ ] **Step 4: Восстановление и импорт**

  - Гард `restoreAll`: ошибка, если пусты категории, транзакции, цели **и**
    (`cashback == null` или `cashback.isEmpty`). Файл только с настройками — ошибка.
  - `replaceAll(..., cashback = data.cashback, cashbackFrom = YearMonth.now())`.
  - После успешного `replaceAll` — `applySettings(data.settings)`; ошибка DataStore
    ловится, логируется `logger.warning`, данные считаются восстановленными.
  - `applySettings`: каждое непустое поле применяется; язык — только через
    `appLocaleManager.setLanguageMode` (он сам пишет в DataStore).
  - `importAll`: если `data.cashback != null` — `backupRestoreRepository.importCashback(data.cashback, YearMonth.now())`,
    результат в `ImportResult.cashbackCount`; настройки не трогаются.

- [ ] **Step 5: Строка счётчика**

  `values/strings.xml`: `<string name="settings_import_cashback">Кешбэк: %1$d записей</string>`;
  `values-en/strings.xml`: `<string name="settings_import_cashback">Cashback: %1$d entries</string>`.
  Snackbar показывается после основного успеха, только если `cashbackCount > 0`.

- [ ] **Step 6: Прогнать тесты**

  Run: `./gradlew :feature:backup:testDebugUnitTest --tests "com.example.marle.feature.backup.BackupViewModelTest"`
  Expected: PASS.

- [ ] **Step 7: Commit**

  ```bash
  git add feature/backup/src/main/java/com/example/marle/feature/backup/BackupViewModel.kt \
    feature/backup/src/main/res/values/strings.xml \
    feature/backup/src/main/res/values-en/strings.xml \
    feature/backup/src/test/java/com/example/marle/feature/backup/BackupViewModelTest.kt
  git commit -m "feat: wire cashback and settings into backup flow"
  ```

---

### Task 7: Запись в историю и полный прогон проверок

**Files:**
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: Tasks 1–6.
- Produces: запись Phase 4, зелёные проверки.

- [ ] **Step 1: Полный прогон unit-тестов**

  Run:
  ```powershell
  $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio1\jbr'
  ./gradlew testDebugUnitTest
  ```
  Expected: BUILD SUCCESSFUL, 0 failed.

- [ ] **Step 2: Компиляция и границы модулей**

  Run:
  ```powershell
  ./gradlew compileDebugKotlin checkModuleBoundaries
  ```
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Записать Phase 4 в `docs/history.md`**

  Новая запись сверху, формат как у существующих: `### 2026-11-09 — feat: кешбэк и настройки
  в резервном копировании`, таблица `🔍 Root Cause / 🔧 Fix / 📡 Blast Zone / ⚠️ Risks /
  ✅ How to Verify`. Указать: JSON v3, CSV/XLSX-секции, семантику «текущие и будущие»,
  настройки только RESTORE, отсутствие миграций, выполненные проверки и непроверенное
  (ручной перенос на чистой установке, если не выполнялся).

- [ ] **Step 4: Commit**

  ```bash
  git add docs/history.md docs/superpowers/specs/2026-11-08-cashback-backup-design.md docs/superpowers/plans/2026-11-09-cashback-backup.md
  git commit -m "docs: describe cashback backup changes"
  ```

---

## Ручная проверка после реализации

1. Экспорт JSON → в файле `"formatVersion": 3`, блоки `cashback` и `settings`.
2. Добавить запись кешбэка на прошлый месяц → экспорт её не содержит.
3. «Восстановить» из JSON v3 на чистой установке → банки, категории, проценты, тема,
   язык и валюта на месте.
4. «Восстановить» из старого JSON v2 → кешбэк и настройки не изменились.
5. CSV/XLSX: экспорт → импорт того же файла → кешбэк на месте, настройки не меняются.
