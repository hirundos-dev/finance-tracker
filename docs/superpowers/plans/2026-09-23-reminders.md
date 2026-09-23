# Уведомления-напоминания (backlog 9.6) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Два опциональных напоминания (простой при отсутствии операций + бекап) через WorkManager; экран «Уведомления» в настройках с тумблерами и порогами; всё выключено по умолчанию.

**Architecture:** MVVM + Background Worker. Чистая функция `ReminderPolicy.evaluate()` решает, показывать ли напоминание; `ReminderWorker` (WorkManager, `@HiltWorker`) читает DataStore + Room, вызывает политику, пишет флаги и показывает через `NotificationController`. Экран «Уведомления» — stateless Compose + `RemindersViewModel`. Дата последнего бекапа пишется в DataStore из `BackupViewModel`.

**Tech Stack:** Kotlin, Jetpack Compose, Room, DataStore Preferences, Hilt, WorkManager (`work-runtime-ktx` 2.10.1, `androidx.hilt:hilt-work` 1.4.0), Coroutines + Flow. Тесты: JUnit4 + Kotest + Turbine + MockK.

## Global Constraints

- Строки только в `res/values/strings.xml` (RU) и `res/values-en/strings.xml` (EN), никаких hardcoded строк в коде.
- Безопасные даты: хранить как `LocalDate.toEpochDay` (`Long`), конвертировать через `java.time`, `ZoneId.systemDefault()`.
- Новая зависимость WorkManager согласована; других новых библиотек не добавлять.
- Schema Room не меняется (только новый `@Query`) — миграция не нужна.
- Java: JAVA_HOME = `C:\Program Files\Android\Android Studio1\jbr` для gradlew.
- Проверки: `.\gradlew.bat :app:compileDebugKotlin --console=plain` и `.\gradlew.bat :app:testDebugUnitTest --console=plain`; логи в `C:\Users\User\AppData\Local\Temp\opencode\*.log` при перенаправлении.
- Коммиты после каждой проверенной части; не стейджить `.idea/*`, `.superpowers/sdd/*`.
- Форк-протокол: в каждой задаче явно прописаны Fail-стадии, после ответа с фиксом — секция по safe-fix в `docs/history.md`.
- Все `@Preview` компилируются без ViewModels (stateless `*Content`-функции с образцами).
- `SegmentedControl` поддерживает ровно 2..3 сегмента — варианты порогов (3 шт.) помещаются.

---

### Task 1: DataStore ключи напоминаний + `getLastTransactionDate` (DAO/Repository)

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/data/UserPreferencesRepository.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/data/UserPreferencesRepositoryTest.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/data/TransactionDao.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/data/TransactionRepository.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/data/TransactionRepositoryImpl.kt`

**Interfaces:**
- Produces (consumed in Tasks 3–7):
  - `UserPreferencesRepository.idleRemindersEnabled: Flow<Boolean>`, `.backupRemindersEnabled: Flow<Boolean>`, `.idleThresholdDays: Flow<Int>`, `.backupThresholdDays: Flow<Int>`, `.firstInstallAtEpochDay: Flow<Long>`, `.lastBackupAtEpochDay: Flow<Long>`, `.idleShownForEpochDay: Flow<Long>`, `.emptyReminderShown: Flow<Boolean>`, `.backupShownAtEpochDay: Flow<Long>`
  - `suspend fun getOrInitFirstInstallAt(): Long`
  - `suspend fun updateReminderFlags(idleShownForEpochDay: Long, emptyReminderShown: Boolean, backupShownAtEpochDay: Long)`
  - `suspend fun setLastBackupAtEpochDay(epochDay: Long)` (used in Task 6)
  - Setter-омы для тумблеров/порогов (используются в Task 7)
  - `TransactionRepository.getLastTransactionDate(): Long?` (null ⇔ база пуста)

- [ ] **Step 1: Тесты флоу-ключей (`UserPreferencesRepositoryTest`)** — добавить в конец класса (структура — как существующие тесты, `createRepository` из файла):

```kotlin
    @Test
    fun `reminder flags default to disabled`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.idleRemindersEnabled.test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        repository.backupRemindersEnabled.test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        repository.emptyReminderShown.test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `reminder thresholds default to 7 and 30 days`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.idleThresholdDays.test {
            awaitItem() shouldBe 7
            cancelAndIgnoreRemainingEvents()
        }
        repository.backupThresholdDays.test {
            awaitItem() shouldBe 30
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `epoch day fields default to -1`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.firstInstallAtEpochDay.test {
            awaitItem() shouldBe -1L
            cancelAndIgnoreRemainingEvents()
        }
        repository.lastBackupAtEpochDay.test {
            awaitItem() shouldBe -1L
            cancelAndIgnoreRemainingEvents()
        }
        repository.idleShownForEpochDay.test {
            awaitItem() shouldBe -1L
            cancelAndIgnoreRemainingEvents()
        }
        repository.backupShownAtEpochDay.test {
            awaitItem() shouldBe -1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setIdleRemindersEnabled persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.idleRemindersEnabled.test {
            awaitItem() shouldBe false
            repository.setIdleRemindersEnabled(true)
            awaitItem() shouldBe true
            repository.setIdleRemindersEnabled(false)
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setBackupRemindersEnabled persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.backupRemindersEnabled.test {
            awaitItem() shouldBe false
            repository.setBackupRemindersEnabled(true)
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setIdleThresholdDays persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.idleThresholdDays.test {
            awaitItem() shouldBe 7
            repository.setIdleThresholdDays(3)
            awaitItem() shouldBe 3
            repository.setIdleThresholdDays(14)
            awaitItem() shouldBe 14
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setBackupThresholdDays persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.backupThresholdDays.test {
            awaitItem() shouldBe 30
            repository.setBackupThresholdDays(60)
            awaitItem() shouldBe 60
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getOrInitFirstInstallAt sets and then reuses the value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        val first = repository.getOrInitFirstInstallAt()
        val second = repository.getOrInitFirstInstallAt()
        first shouldBe second
        first shouldBe LocalDate.now().toEpochDay()
    }

    @Test
    fun `setLastBackupAtEpochDay persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.lastBackupAtEpochDay.test {
            awaitItem() shouldBe -1L
            repository.setLastBackupAtEpochDay(20000L)
            awaitItem() shouldBe 20000L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updateReminderFlags persists all three values`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.updateReminderFlags(idleShownForEpochDay = 19993L, emptyReminderShown = true, backupShownAtEpochDay = 19985L)
        repository.idleShownForEpochDay.test {
            awaitItem() shouldBe 19993L
            cancelAndIgnoreRemainingEvents()
        }
        repository.emptyReminderShown.test {
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
        repository.backupShownAtEpochDay.test {
            awaitItem() shouldBe 19985L
            cancelAndIgnoreRemainingEvents()
        }
    }
```

Нужные импорты в тесте: `java.time.LocalDate` (добавить к существующим).

- [ ] **Step 2: Запустить новые тесты — ожидание FAIL** (нескомпилируются методы):
  1. `.\gradlew.bat :app:testDebugUnitTest --console=plain --tests "*UserPreferencesRepositoryTest*"` — ожидание: ошибка компиляции «unresolved reference: idleRemindersEnabled».

- [ ] **Step 3: Реализовать ключи в `UserPreferencesRepository`**. Добавить импорты `androidx.datastore.preferences.core.intPreferencesKey`, `androidx.datastore.preferences.core.longPreferencesKey`, `kotlinx.coroutines.flow.first`, `java.time.LocalDate`. Расширить `Keys` и добавить флоу + сеттеры:

```kotlin
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val PRIVACY_HIDE_ENABLED = booleanPreferencesKey("privacy_hide_enabled")
        val PRIVACY_HINT_NEVER = booleanPreferencesKey("privacy_hint_never")
        val IDLE_REMINDERS_ENABLED = booleanPreferencesKey("idle_reminders_enabled")
        val BACKUP_REMINDERS_ENABLED = booleanPreferencesKey("backup_reminders_enabled")
        val IDLE_THRESHOLD_DAYS = intPreferencesKey("idle_threshold_days")
        val BACKUP_THRESHOLD_DAYS = intPreferencesKey("backup_threshold_days")
        val FIRST_INSTALL_AT = longPreferencesKey("first_install_at")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val IDLE_SHOWN_FOR = longPreferencesKey("idle_shown_for")
        val EMPTY_REMINDER_SHOWN = booleanPreferencesKey("empty_reminder_shown")
        val BACKUP_SHOWN_AT = longPreferencesKey("backup_shown_at")
    }
```

```kotlin
    val idleRemindersEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.IDLE_REMINDERS_ENABLED] ?: false
    }

    val backupRemindersEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.BACKUP_REMINDERS_ENABLED] ?: false
    }

    val idleThresholdDays: Flow<Int> = dataStore.data.map { preferences ->
        preferences[Keys.IDLE_THRESHOLD_DAYS] ?: 7
    }

    val backupThresholdDays: Flow<Int> = dataStore.data.map { preferences ->
        preferences[Keys.BACKUP_THRESHOLD_DAYS] ?: 30
    }

    val firstInstallAtEpochDay: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.FIRST_INSTALL_AT] ?: -1L
    }

    val lastBackupAtEpochDay: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.LAST_BACKUP_AT] ?: -1L
    }

    val idleShownForEpochDay: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.IDLE_SHOWN_FOR] ?: -1L
    }

    val emptyReminderShown: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.EMPTY_REMINDER_SHOWN] ?: false
    }

    val backupShownAtEpochDay: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.BACKUP_SHOWN_AT] ?: -1L
    }

    suspend fun setIdleRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.IDLE_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun setBackupRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.BACKUP_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun setIdleThresholdDays(days: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.IDLE_THRESHOLD_DAYS] = days
        }
    }

    suspend fun setBackupThresholdDays(days: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.BACKUP_THRESHOLD_DAYS] = days
        }
    }

    suspend fun setLastBackupAtEpochDay(epochDay: Long) {
        dataStore.edit { preferences ->
            preferences[Keys.LAST_BACKUP_AT] = epochDay
        }
    }

    suspend fun getOrInitFirstInstallAt(): Long {
        val current = firstInstallAtEpochDay.first()
        if (current != -1L) return current
        val now = LocalDate.now().toEpochDay()
        dataStore.edit { preferences ->
            preferences[Keys.FIRST_INSTALL_AT] = now
        }
        return now
    }

    suspend fun updateReminderFlags(
        idleShownForEpochDay: Long,
        emptyReminderShown: Boolean,
        backupShownAtEpochDay: Long
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.IDLE_SHOWN_FOR] = idleShownForEpochDay
            preferences[Keys.EMPTY_REMINDER_SHOWN] = emptyReminderShown
            preferences[Keys.BACKUP_SHOWN_AT] = backupShownAtEpochDay
        }
    }
```

- [ ] **Step 4: Реализовать `getLastTransactionDate` в DAO/Repository**:
  - `TransactionDao.kt` — добавить после метода `getCount()` (после строки 107):

```kotlin
    // 10.1d ПОСЛЕДНЯЯ дата операции (для напоминаний; null = база пуста)
    @Query("SELECT MAX(date) FROM transactions")
    suspend fun getLastTransactionDate(): Long?
```

  - `TransactionRepository.kt` (интерфейс) — добавить строку:

```kotlin
    suspend fun getLastTransactionDate(): Long?
```

  - `TransactionRepositoryImpl.kt` — добавить метод (по образцу `getTransactionCount`):

```kotlin
    override suspend fun getLastTransactionDate(): Long? = try {
        transactionDao.getLastTransactionDate()
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getLastTransactionDate failed", e)
        _onError.tryEmit(Unit)
        null
    }
```

- [ ] **Step 5: Прогнать тесты — ожидание PASS**:
  1. `.\gradlew.bat :app:testDebugUnitTest --console=plain --tests "*UserPreferencesRepositoryTest*"` — EXIT 0.

- [ ] **Step 6: Компиляция**: `.\gradlew.bat :app:compileDebugKotlin --console=plain` — SUCCESS.

- [ ] **Step 7: Commit**:

```bash
git add app/src/main/java/com/example/financetrackercompose/data/UserPreferencesRepository.kt app/src/main/java/com/example/financetrackercompose/data/TransactionDao.kt app/src/main/java/com/example/financetrackercompose/data/TransactionRepository.kt app/src/main/java/com/example/financetrackercompose/data/TransactionRepositoryImpl.kt app/src/test/java/com/example/financetrackercompose/data/UserPreferencesRepositoryTest.kt
git commit -m "feat: ключи напоминаний в DataStore и getLastTransactionDate (backlog 9.6)"
```

---

### Task 2: ReminderPolicy (чистая функция) + тесты

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/notifications/ReminderPolicy.kt`
- Create: `app/src/test/java/com/example/financetrackercompose/notifications/ReminderPolicyTest.kt`

**Interfaces:**
- Produces (consumed by Task 4 `ReminderWorker`):

```kotlin
data class ReminderState(
    val idleEnabled: Boolean,
    val idleThresholdDays: Int,
    val backupEnabled: Boolean,
    val backupThresholdDays: Int,
    val firstInstallAtEpochDay: Long,
    val lastBackupAtEpochDay: Long?,   // null = бекапа не было
    val lastTransactionDateMillis: Long?, // null = база пуста
    val idleShownForEpochDay: Long,    // -1 = никогда
    val emptyReminderShown: Boolean,
    val backupShownAtEpochDay: Long    // -1 = никогда
)

enum class ReminderType { IDLE, EMPTY_DB, BACKUP }

data class ReminderDecision(
    val toShow: List<ReminderType>,
    val idleShownForEpochDay: Long,
    val emptyReminderShown: Boolean,
    val backupShownAtEpochDay: Long
)

fun millisToEpochDay(millis: Long): Long
fun evaluate(state: ReminderState, todayEpochDay: Long): ReminderDecision
```

- [ ] **Step 1: Написать FAIL-тесты** — весь файл `ReminderPolicyTest.kt`:

```kotlin
package com.example.financetrackercompose.notifications

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ReminderPolicyTest {

    private val today = 20_000L

    private fun day(daysAgo: Long): Long = today - daysAgo

    private fun millisOf(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun idleState(
        lastTxEpochDay: Long? = today - 7,
        idleShownFor: Long = -1L,
        threshold: Int = 7
    ) = ReminderState(
        idleEnabled = true,
        idleThresholdDays = threshold,
        backupEnabled = false,
        backupThresholdDays = 30,
        firstInstallAtEpochDay = 19_900L,
        lastBackupAtEpochDay = null,
        lastTransactionDateMillis = lastTxEpochDay?.let { millisOf(it) },
        idleShownForEpochDay = idleShownFor,
        emptyReminderShown = false,
        backupShownAtEpochDay = -1L
    )

    @Test
    fun `idle shows exactly at threshold`() = runTest {
        val state = idleState(lastTxEpochDay = day(7), idleShownFor = -1L)
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.IDLE)
        decision.idleShownForEpochDay shouldBe day(7)
        decision.emptyReminderShown shouldBe false
        decision.backupShownAtEpochDay shouldBe -1L
    }

    @Test
    fun `idle shows above threshold`() = runTest {
        val state = idleState(lastTxEpochDay = day(10), idleShownFor = -1L)
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.IDLE)
        decision.idleShownForEpochDay shouldBe day(10)
    }

    @Test
    fun `idle does not show below threshold`() = runTest {
        val state = idleState(lastTxEpochDay = day(3), idleShownFor = -1L)
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.idleShownForEpochDay shouldBe -1L
    }

    @Test
    fun `idle does not repeat for same last transaction`() = runTest {
        val state = idleState(lastTxEpochDay = day(7), idleShownFor = day(7))
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.idleShownForEpochDay shouldBe day(7)
    }

    @Test
    fun `idle shows again after new transaction crosses threshold`() = runTest {
        val previouslyShown = idleState(lastTxEpochDay = day(20), idleShownFor = day(20))
        val decision = evaluate(previouslyShown, today)
        decision.toShow shouldBe listOf(ReminderType.IDLE)
        decision.idleShownForEpochDay shouldBe day(20)
    }

    @Test
    fun `empty db shows once at threshold`() = runTest {
        val state = ReminderState(
            idleEnabled = true,
            idleThresholdDays = 7,
            backupEnabled = false,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = day(7),
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.EMPTY_DB)
        decision.emptyReminderShown shouldBe true
    }

    @Test
    fun `empty db does not show below threshold`() = runTest {
        val state = ReminderState(
            idleEnabled = true,
            idleThresholdDays = 7,
            backupEnabled = false,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = day(3),
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.emptyReminderShown shouldBe false
    }

    @Test
    fun `empty db does not repeat`() = runTest {
        val state = ReminderState(
            idleEnabled = true,
            idleThresholdDays = 7,
            backupEnabled = false,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = day(20),
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = true,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.emptyReminderShown shouldBe true
    }

    @Test
    fun `backup falls back to first install when no backup yet`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = true,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = day(31),
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.BACKUP)
        decision.backupShownAtEpochDay shouldBe today
    }

    @Test
    fun `backup does not show below threshold`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = true,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = 19_900L,
            lastBackupAtEpochDay = day(10),
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = -1L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.backupShownAtEpochDay shouldBe -1L
    }

    @Test
    fun `backup does not repeat before threshold since shown`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = true,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = 19_900L,
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = today - 15
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.backupShownAtEpochDay shouldBe today - 15
    }

    @Test
    fun `backup repeats after threshold since shown`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = true,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = 19_900L,
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = null,
            idleShownForEpochDay = -1L,
            emptyReminderShown = false,
            backupShownAtEpochDay = today - 31
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe listOf(ReminderType.BACKUP)
        decision.backupShownAtEpochDay shouldBe today
    }

    @Test
    fun `idle shownFor updates only on show`() = runTest {
        val state = idleState(lastTxEpochDay = day(2), idleShownFor = 5L)
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.idleShownForEpochDay shouldBe 5L
    }

    @Test
    fun `both toggles off returns empty with flags unchanged`() = runTest {
        val state = ReminderState(
            idleEnabled = false,
            idleThresholdDays = 7,
            backupEnabled = false,
            backupThresholdDays = 30,
            firstInstallAtEpochDay = 19_900L,
            lastBackupAtEpochDay = null,
            lastTransactionDateMillis = millisOf(day(50)),
            idleShownForEpochDay = 42L,
            emptyReminderShown = false,
            backupShownAtEpochDay = 43L
        )
        val decision = evaluate(state, today)
        decision.toShow shouldBe emptyList()
        decision.idleShownForEpochDay shouldBe 42L
        decision.emptyReminderShown shouldBe false
        decision.backupShownAtEpochDay shouldBe 43L
    }
}
```

Импорты для `runTest` (добавить): `kotlinx.coroutines.test.runTest`.

- [ ] **Step 2: Запустить — ожидание FAIL** (класса `evaluate` нет):

  1. `.\gradlew.bat :app:testDebugUnitTest --console=plain --tests "*ReminderPolicyTest*"` — ошибка «unresolved reference: evaluate».

- [ ] **Step 3: Реализовать `ReminderPolicy.kt`** (весь файл):

```kotlin
package com.example.financetrackercompose.notifications

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ReminderState(
    val idleEnabled: Boolean,
    val idleThresholdDays: Int,
    val backupEnabled: Boolean,
    val backupThresholdDays: Int,
    val firstInstallAtEpochDay: Long,
    val lastBackupAtEpochDay: Long?,
    val lastTransactionDateMillis: Long?,
    val idleShownForEpochDay: Long,
    val emptyReminderShown: Boolean,
    val backupShownAtEpochDay: Long
)

enum class ReminderType { IDLE, EMPTY_DB, BACKUP }

data class ReminderDecision(
    val toShow: List<ReminderType>,
    val idleShownForEpochDay: Long,
    val emptyReminderShown: Boolean,
    val backupShownAtEpochDay: Long
)

fun millisToEpochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

fun evaluate(state: ReminderState, todayEpochDay: Long): ReminderDecision {
    var idleShownFor = state.idleShownForEpochDay
    var emptyShown = state.emptyReminderShown
    var backupShownAt = state.backupShownAtEpochDay
    val toShow = mutableListOf<ReminderType>()

    if (state.idleEnabled) {
        val lastTxDay = state.lastTransactionDateMillis?.let { millisToEpochDay(it) }
        if (lastTxDay != null) {
            val idleDays = todayEpochDay - lastTxDay
            if (idleDays >= state.idleThresholdDays && state.idleShownForEpochDay != lastTxDay) {
                toShow += ReminderType.IDLE
                idleShownFor = lastTxDay
            }
        } else {
            val sinceInstallDays = todayEpochDay - state.firstInstallAtEpochDay
            if (sinceInstallDays >= state.idleThresholdDays && !state.emptyReminderShown) {
                toShow += ReminderType.EMPTY_DB
                emptyShown = true
            }
        }
    }

    if (state.backupEnabled) {
        val base = state.lastBackupAtEpochDay ?: state.firstInstallAtEpochDay
        val backupDays = todayEpochDay - base
        val canShowAgain = state.backupShownAtEpochDay == -1L ||
            (todayEpochDay - state.backupShownAtEpochDay) >= state.backupThresholdDays
        if (backupDays >= state.backupThresholdDays && canShowAgain) {
            toShow += ReminderType.BACKUP
            backupShownAt = todayEpochDay
        }
    }

    return ReminderDecision(toShow, idleShownFor, emptyShown, backupShownAt)
}
```

- [ ] **Step 4: Прогнать — ожидание PASS**:

  1. `.\gradlew.bat :app:testDebugUnitTest --console=plain --tests "*ReminderPolicyTest*"` — EXIT 0, 15 тестов PASS.

- [ ] **Step 5: Commit**:

```bash
git add app/src/main/java/com/example/financetrackercompose/notifications/ReminderPolicy.kt app/src/test/java/com/example/financetrackercompose/notifications/ReminderPolicyTest.kt
git commit -m "feat: ReminderPolicy — чистая логика напоминаний о простое и бекапе (backlog 9.6)"
```

---

### Task 3: Зависимости WorkManager + строки канала/напоминаний

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values-en/strings.xml`

**Interfaces:**
- Consumes: Task 1 (нет прямых зависимостей), Task 2 (нет).
- Produces: версии/агрументы для `@HiltWorker` (Task 4), строки `reminders_channel_name`, `reminder_*` (Task 4 worker/controller).

- [ ] **Step 1: Добавить версии и библиотеки в `gradle/libs.versions.toml`**:

`[versions]`:
```toml
work = "2.10.1"
```

`[libraries]` (в блок после `# DataStore`):
```toml
# WorkManager
androidx-work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "work" }
androidx-hilt-work = { group = "androidx.hilt", name = "hilt-work", version.ref = "hiltNavigationCompose" }
androidx-hilt-work-compiler = { group = "androidx.hilt", name = "hilt-compiler", version.ref = "hiltNavigationCompose" }
```

- [ ] **Step 2: Добавить зависимости в `app/build.gradle.kts`** (в блок Hilt после `implementation(libs.hilt.navigation.compose)`, строка 99):

```kotlin
    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.work.compiler)
```

- [ ] **Step 3: Компиляция зависимостей**: `.\gradlew.bat :app:compileDebugKotlin --console=plain` — SUCCESS (зависимости резолвятся).

- [ ] **Step 4: Строки `reminders_channel_name` + 6 строк напоминаний (RU)**: в `res/values/strings.xml` перед `<string name="loading">Загрузка</string>` (строка 189):

```xml
    <!-- Уведомления (напоминания) -->
    <string name="reminders_channel_name">Напоминания</string>
    <string name="reminder_idle_title">Давно не было операций</string>
    <string name="reminder_idle_text">Не забудьте записать последние доходы и расходы</string>
    <string name="reminder_empty_title">Начните учёт операций</string>
    <string name="reminder_empty_text">Добавьте первую запись о доходах или расходах</string>
    <string name="reminder_backup_title">Пора сделать бекап</string>
    <string name="reminder_backup_text">Экспортируйте данные, чтобы не потерять их</string>
```

- [ ] **Step 5: Те же ключи (EN)**: в `res/values-en/strings.xml` перед `<string name="loading">Loading</string>` (строка 188):

```xml
    <!-- Notifications (reminders) -->
    <string name="reminders_channel_name">Reminders</string>
    <string name="reminder_idle_title">No recent entries</string>
    <string name="reminder_idle_text">Don\'t forget to record your latest income and expenses</string>
    <string name="reminder_empty_title">Start tracking operations</string>
    <string name="reminder_empty_text">Add your first income or expense entry</string>
    <string name="reminder_backup_title">Time to back up</string>
    <string name="reminder_backup_text">Export your data so you don\'t lose it</string>
```

- [ ] **Step 6: Верify parity RU/EN** — посчитать ключи (grep-ом) и убедиться, что RU==EN (оба файла +7 против базовых 190/189).

- [ ] **Step 7: Компиляция**: `.\gradlew.bat :app:compileDebugKotlin --console=plain` — SUCCESS.

- [ ] **Step 8: Commit**:

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/src/main/res/values/strings.xml app/src/main/res/values-en/strings.xml
git commit -m "feat: зависимости WorkManager + строки напоминаний (backlog 9.6)"
```

---

### Task 4: NotificationController + ReminderWorker + ReminderScheduler

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/notifications/NotificationController.kt`
- Create: `app/src/main/java/com/example/financetrackercompose/notifications/ReminderWorker.kt`
- Create: `app/src/main/java/com/example/financetrackercompose/notifications/ReminderScheduler.kt`

**Interfaces:**
- Consumes: `ReminderPolicy` (Task 2), `UserPreferencesRepository`/`TransactionRepository` (Task 1), строки (Task 3), `AppLocaleManager` (`utils/AppLocaleManager.kt`, `wrapLocale(base: Context): Context`).
- Produces:
  - `NotificationController.show(type: ReminderType, title: String, text: String)` — гейт по `areNotificationsEnabled()`.
  - `ReminderScheduler.schedulePeriodic()` и `ReminderScheduler.scheduleImmediate()` (используется Application в Task 5 и ViewModel в Task 7).

- [ ] **Step 1: `NotificationController.kt`** (весь файл; образец — `VibrationController`):

```kotlin
package com.example.financetrackercompose.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.financetrackercompose.MainActivity
import com.example.financetrackercompose.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val REMINDERS_CHANNEL_ID = "reminders"

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                REMINDERS_CHANNEL_ID,
                context.getString(R.string.reminders_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
    }

    fun show(type: ReminderType, title: String, text: String) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        ensureChannel()

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, REMINDERS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_default)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(type.notificationId, notification)
        }
    }

    private val ReminderType.notificationId: Int
        get() = when (this) {
            ReminderType.IDLE -> 1001
            ReminderType.EMPTY_DB -> 1002
            ReminderType.BACKUP -> 1003
        }
}
```

Примечание: small icon — существующий `R.drawable.ic_launcher_default` (монохромный градиент корректен как small icon). Если при сборке не резолвится — заменить на `R.mipmap.ic_launcher`.

- [ ] **Step 2: `ReminderWorker.kt`** (весь файл):

```kotlin
package com.example.financetrackercompose.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.financetrackercompose.R
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.utils.AppLocaleManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import kotlinx.coroutines.flow.first

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val transactionRepository: TransactionRepository,
    private val notificationController: NotificationController,
    private val appLocaleManager: AppLocaleManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = try {
        val today = LocalDate.now().toEpochDay()
        val firstInstall = userPreferencesRepository.getOrInitFirstInstallAt()
        val state = ReminderState(
            idleEnabled = userPreferencesRepository.idleRemindersEnabled.first(),
            idleThresholdDays = userPreferencesRepository.idleThresholdDays.first(),
            backupEnabled = userPreferencesRepository.backupRemindersEnabled.first(),
            backupThresholdDays = userPreferencesRepository.backupThresholdDays.first(),
            firstInstallAtEpochDay = firstInstall,
            lastBackupAtEpochDay = userPreferencesRepository.lastBackupAtEpochDay.first()
                .takeIf { it != -1L },
            lastTransactionDateMillis = transactionRepository.getLastTransactionDate(),
            idleShownForEpochDay = userPreferencesRepository.idleShownForEpochDay.first(),
            emptyReminderShown = userPreferencesRepository.emptyReminderShown.first(),
            backupShownAtEpochDay = userPreferencesRepository.backupShownAtEpochDay.first()
        )
        val decision = evaluate(state, today)
        userPreferencesRepository.updateReminderFlags(
            idleShownForEpochDay = decision.idleShownForEpochDay,
            emptyReminderShown = decision.emptyReminderShown,
            backupShownAtEpochDay = decision.backupShownAtEpochDay
        )

        val localized = appLocaleManager.wrapLocale(applicationContext)
        decision.toShow.forEach { type ->
            val title = localized.getString(type.titleRes())
            val text = localized.getString(type.textRes())
            notificationController.show(type, title, text)
        }
        Result.success()
    } catch (e: Exception) {
        Result.retry()
    }

    private fun ReminderType.titleRes(): Int = when (this) {
        ReminderType.IDLE -> R.string.reminder_idle_title
        ReminderType.EMPTY_DB -> R.string.reminder_empty_title
        ReminderType.BACKUP -> R.string.reminder_backup_title
    }

    private fun ReminderType.textRes(): Int = when (this) {
        ReminderType.IDLE -> R.string.reminder_idle_text
        ReminderType.EMPTY_DB -> R.string.reminder_empty_text
        ReminderType.BACKUP -> R.string.reminder_backup_text
    }
}
```

- [ ] **Step 3: `ReminderScheduler.kt`** (весь файл):

```kotlin
package com.example.financetrackercompose.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val PERIODIC_WORK_NAME = "reminders_periodic"
    private val IMMEDIATE_WORK_NAME = "reminders_immediate"

    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleImmediate() {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
```

- [ ] **Step 4: Прогнать компиляцию + существующие тесты**:

  1. `.\gradlew.bat :app:compileDebugKotlin --console=plain` — SUCCESS.
  2. `.\gradlew.bat :app:testDebugUnitTest --console=plain` — EXIT 0 (без регрессий).

- [ ] **Step 5: Commit**:

```bash
git add app/src/main/java/com/example/financetrackercompose/notifications/NotificationController.kt app/src/main/java/com/example/financetrackercompose/notifications/ReminderWorker.kt app/src/main/java/com/example/financetrackercompose/notifications/ReminderScheduler.kt
git commit -m "feat: NotificationController, ReminderWorker, ReminderScheduler (backlog 9.6)"
```

---

### Task 5: Application (Configuration.Provider) + Manifest + планирование периодики + инициализация first_install_at

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/FinanceTrackerApplication.kt`
- Modify: `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `ReminderScheduler.schedulePeriodic()` (Task 4), `UserPreferencesRepository.getOrInitFirstInstallAt()` (Task 1).

- [ ] **Step 1: `FinanceTrackerApplication.kt`** (полная замена содержимого):

```kotlin
package com.example.financetrackercompose

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.notifications.ReminderScheduler
import com.example.financetrackercompose.utils.AppLocaleManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FinanceTrackerApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var localeManager: AppLocaleManager

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    override fun getWorkManagerConfiguration(): Configuration =
        Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        runBlocking {
            localeManager.initFromPreferences()
            userPreferencesRepository.getOrInitFirstInstallAt()
        }
        reminderScheduler.schedulePeriodic()
    }
}
```

Импорт `kotlinx.coroutines.runBlocking` (уже был, сохранить).

Почему init периодики в `onCreate`: `schedulePeriodic` с `ExistingPeriodicWorkPolicy.KEEP` не задваивает воркер при перезапуске процесса, а one-shot-проверка при включении тумблера закрывает «ждать сутки до первого срабатывания». `getOrInitFirstInstallAt()` ставит `first_install_at` до первого `evaluate` — политика всегда имеет корректный отсчёт.

- [ ] **Step 2: `AndroidManifest.xml`**:
  - Добавить permission после `VIBRATE` (строка 13):

```xml
    <!-- Уведомления-напоминания (backlog 9.6) -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

  - Внутри `<application>` (после открывающего тега, строка 35) добавить отмену дефолтного инициализатора WorkManager (иначе `IllegalStateException: WorkManager is already initialized`):

```xml
        <!-- WorkManager: кастомная HiltWorkerFactory через Configuration.Provider (backlog 9.6) -->
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="${applicationId}.androidx-startup"
            tools:node="remove" />
```

`tools` namespace уже объявлен в корневом `<manifest>` (строка 3).

- [ ] **Step 3: Компиляция**: `.\gradlew.bat :app:compileDebugKotlin --console=plain` — SUCCESS.

- [ ] **Step 4: Полный unit-прогон**: `.\gradlew.bat :app:testDebugUnitTest --console=plain` — EXIT 0.

- [ ] **Step 5: Commit**:

```bash
git add app/src/main/java/com/example/financetrackercompose/FinanceTrackerApplication.kt app/src/main/AndroidManifest.xml
git commit -m "feat: HiltWorkerFactory через Configuration.Provider, POST_NOTIFICATIONS, дневная периодика напоминаний (backlog 9.6)"
```

---

### Task 6: Дата последнего бекапа в BackupViewModel + тесты

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/viewmodels/BackupViewModel.kt`
- Modify: `app/src/test/java/com/example/financetrackercompose/viewmodels/BackupViewModelTest.kt`

**Interfaces:**
- Consumes: `UserPreferencesRepository.setLastBackupAtEpochDay(epochDay: Long)` (Task 1).
- Produces: `last_backup_at` пишется при успешном экспорте CSV/JSON и при успешном импорте (восстановление/добавление) — фолбэк политики получает актуальную дату.

- [ ] **Step 1: Изменить ctor + вызовы в `BackupViewModel.kt`**:
  - Добавить параметр `private val userPreferencesRepository: UserPreferencesRepository` (последним в ctor, строка ~38).
  - Импорт: `com.example.financetrackercompose.data.UserPreferencesRepository`, `java.time.LocalDate`.
  - В `exportCSV()` внутри `if (result != null)` (строка 72) перед `eventHelper.sendEvent(...)` — добавить:

```kotlin
                userPreferencesRepository.setLastBackupAtEpochDay(LocalDate.now().toEpochDay())
```

  - В `exportJSON()` внутри `if (result != null)` (строка 89) — то же (1 строка).
  - В `importFile()` в `else`-ветке успеха (строки 119–124) в начале блока добавить:

```kotlin
                userPreferencesRepository.setLastBackupAtEpochDay(LocalDate.now().toEpochDay())
```

- [ ] **Step 2: Тесты (`BackupViewModelTest.kt`)**:
  - Добавить поле + мок в `setup()` + передать в ctor (строка 84):

```kotlin
    private lateinit var userPreferencesRepository: UserPreferencesRepository
```

```kotlin
        userPreferencesRepository = mockk(relaxed = true)
```

```kotlin
        viewModel = BackupViewModel(repository, categoryRepository, goalRepository, context, eventHelper, userPreferencesRepository)
```

  - Импорт: `com.example.financetrackercompose.data.UserPreferencesRepository`.
  - Добавить в конец класса (после `importFile invalid format sends error`):

```kotlin
    @Test
    fun `exportCSV success records last backup date`() = runTest {
        every { CSVHelper.exportToCSV(any(), any(), any(), any()) } returns "backup.csv"

        viewModel.exportCSV()

        coVerify { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `exportCSV failure does not record last backup date`() = runTest {
        every { CSVHelper.exportToCSV(any(), any(), any(), any()) } returns null

        viewModel.exportCSV()

        coVerify(exactly = 0) { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `exportJSON success records last backup date`() = runTest {
        every { BackupManager.exportToJSON(any(), any(), any(), any()) } returns "backup.json"

        viewModel.exportJSON()

        coVerify { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }

    @Test
    fun `importFile success records last backup date`() = runTest {
        val backupData = BackupData(
            categories = listOf(testCategory),
            transactions = listOf(testTransaction),
            goals = listOf(testGoal)
        )
        every { CSVHelper.importFromCSV(any()) } returns backupData
        every { contentResolver.openInputStream(any()) } returns
            ByteArrayInputStream("#FINANCETRACKER BACKUP".toByteArray())

        val uri = mockk<Uri>()
        viewModel.importFile(uri, ImportMode.RESTORE)

        awaitImportCompletion()

        coVerify { userPreferencesRepository.setLastBackupAtEpochDay(any()) }
    }
```

- [ ] **Step 3: Прогнать тесты — ожидание PASS**:

  1. `.\gradlew.bat :app:testDebugUnitTest --console=plain --tests "*BackupViewModelTest*"` — EXIT 0.

- [ ] **Step 4: Компиляция**: `.\gradlew.bat :app:compileDebugKotlin --console=plain` — SUCCESS.

- [ ] **Step 5: Commit**:

```bash
git add app/src/main/java/com/example/financetrackercompose/viewmodels/BackupViewModel.kt app/src/test/java/com/example/financetrackercompose/viewmodels/BackupViewModelTest.kt
git commit -m "feat: фиксируем дату последнего бекапа при экспорте/импорте (backlog 9.6)"
```

---

### Task 7: UI — экран «Уведомления», RemindersViewModel, permission, строки

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/navigation/Screen.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/navigation/NavGraph.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt`
- Create: `app/src/main/java/com/example/financetrackercompose/viewmodels/RemindersViewModel.kt`
- Create: `app/src/main/java/com/example/financetrackercompose/screens/RemindersScreen.kt`
- Create: `app/src/test/java/com/example/financetrackercompose/viewmodels/RemindersViewModelTest.kt`
- Modify: `app/src/main/res/values/strings.xml` (RU)
- Modify: `app/src/main/res/values-en/strings.xml` (EN)

**Interfaces:**
- Consumes: `UserPreferencesRepository` (Task 1), `ReminderScheduler.scheduleImmediate()` (Task 4).

- [ ] **Step 1: Строки UI (RU)** — в `res/values/strings.xml` добавить рядом с `settings_language_subtitle` (после строки 101) и в секцию настроек:

```xml
    <string name="settings_notifications">Уведомления</string>
    <string name="settings_notifications_subtitle">Напоминания о записях и бекапе</string>
    <string name="reminders_section_idle">Напоминать о записи операций</string>
    <string name="reminders_section_idle_subtitle">Если операций не было дольше порога</string>
    <string name="reminders_section_backup">Напоминать о бекапе</string>
    <string name="reminders_section_backup_subtitle">Если с экспорта прошло дольше порога</string>
```

- [ ] **Step 2: Строки UI (EN)** — в `res/values-en/strings.xml` рядом с `settings_language_subtitle` (строка 101):

```xml
    <string name="settings_notifications">Notifications</string>
    <string name="settings_notifications_subtitle">Reminders about entries and backups</string>
    <string name="reminders_section_idle">Remind to record entries</string>
    <string name="reminders_section_idle_subtitle">When there have been no entries for longer than the threshold</string>
    <string name="reminders_section_backup">Remind about backups</string>
    <string name="reminders_section_backup_subtitle">When the last export was longer ago than the threshold</string>
```

- [ ] **Step 3: `Screen.kt`** — добавить в sealed class после `Language` (строка 27):

```kotlin
    object Reminders : Screen("reminders")
```

- [ ] **Step 4: `RemindersViewModel.kt`** (весь файл; образец — `ThemeViewModel`):

```kotlin
package com.example.financetrackercompose.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RemindersViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val idleEnabled: StateFlow<Boolean> = userPreferencesRepository.idleRemindersEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val idleThresholdDays: StateFlow<Int> = userPreferencesRepository.idleThresholdDays.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 7
    )

    val backupEnabled: StateFlow<Boolean> = userPreferencesRepository.backupRemindersEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val backupThresholdDays: StateFlow<Int> = userPreferencesRepository.backupThresholdDays.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 30
    )

    fun setIdleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setIdleRemindersEnabled(enabled)
            if (enabled) reminderScheduler.scheduleImmediate()
        }
    }

    fun setBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setBackupRemindersEnabled(enabled)
            if (enabled) reminderScheduler.scheduleImmediate()
        }
    }

    fun setIdleThreshold(days: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setIdleThresholdDays(days)
        }
    }

    fun setBackupThreshold(days: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setBackupThresholdDays(days)
        }
    }
}
```

- [ ] **Step 5: `RemindersScreen.kt`** (весь файл; образцы: `LanguageScreen` для навигации, `SettingsScreen` для карточек, `Signals` для permission). Дизайн: Scaffold + CustomNavigationBar (title = `settings_notifications`, BackIcon → popBackStack) + Column с двумя `SectionCard`: заголовок/подзаголовок + `Switch` справа + `SegmentedControl` под ним. Пороги: idle `[3, 7, 14]`, backup `[14, 30, 60]`.

```kotlin
package com.example.financetrackercompose.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.Segment
import com.example.financetrackercompose.ui.components.SegmentedControl
import com.example.financetrackercompose.ui.components.Switch
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import com.example.financetrackercompose.viewmodels.RemindersViewModel
import androidx.core.content.ContextCompat

private val IDLE_OPTIONS = listOf(3, 7, 14)
private val BACKUP_OPTIONS = listOf(14, 30, 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    remindersViewModel: RemindersViewModel,
    navController: NavController
) {
    val idleEnabled by remindersViewModel.idleEnabled.collectAsStateWithLifecycle()
    val idleThreshold by remindersViewModel.idleThresholdDays.collectAsStateWithLifecycle()
    val backupEnabled by remindersViewModel.backupEnabled.collectAsStateWithLifecycle()
    val backupThreshold by remindersViewModel.backupThresholdDays.collectAsStateWithLifecycle()

    RemindersScreenContent(
        navController = navController,
        idleEnabled = idleEnabled,
        idleThreshold = idleThreshold,
        backupEnabled = backupEnabled,
        backupThreshold = backupThreshold,
        onIdleToggle = { on -> remindersViewModel.setIdleEnabled(on) },
        onIdleThreshold = { remindersViewModel.setIdleThreshold(it) },
        onBackupToggle = { on -> remindersViewModel.setBackupEnabled(on) },
        onBackupThreshold = { remindersViewModel.setBackupThreshold(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemindersScreenContent(
    navController: NavController,
    idleEnabled: Boolean,
    idleThreshold: Int,
    backupEnabled: Boolean,
    backupThreshold: Int,
    onIdleToggle: (Boolean) -> Unit,
    onIdleThreshold: (Int) -> Unit,
    onBackupToggle: (Boolean) -> Unit,
    onBackupThreshold: (Int) -> Unit
) {
    val context = LocalContext.current
    var pendingToggle by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingToggle?.invoke(true)
        pendingToggle = null
    }

    fun requestOrEnable(desiredState: Boolean, onSet: (Boolean) -> Unit) {
        if (!desiredState) {
            onSet(false)
            return
        }
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            onSet(true)
        } else {
            pendingToggle = onSet
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.settings_notifications),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            ReminderSection(
                title = stringResource(R.string.reminders_section_idle),
                subtitle = stringResource(R.string.reminders_section_idle_subtitle),
                enabled = idleEnabled,
                options = IDLE_OPTIONS,
                selected = idleThreshold,
                onToggle = { desired -> requestOrEnable(desired, onIdleToggle) },
                onSelect = onIdleThreshold
            )
            ReminderSection(
                title = stringResource(R.string.reminders_section_backup),
                subtitle = stringResource(R.string.reminders_section_backup_subtitle),
                enabled = backupEnabled,
                options = BACKUP_OPTIONS,
                selected = backupThreshold,
                onToggle = { desired -> requestOrEnable(desired, onBackupToggle) },
                onSelect = onBackupThreshold
            )
        }
    }
}

@Composable
private fun ReminderSection(
    title: String,
    subtitle: String,
    enabled: Boolean,
    options: List<Int>,
    selected: Int,
    onToggle: (Boolean) -> Unit,
    onSelect: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(Radius.lg),
        color = FinanceTheme.colors.backgroundSurface01,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = FinanceTypography.label1,
                        color = FinanceTheme.colors.textDefault
                    )
                    Text(
                        text = subtitle,
                        style = FinanceTypography.caption,
                        color = FinanceTheme.colors.textSoft
                    )
                }
                Switch(checked = enabled, onClick = { onToggle(!enabled) })
            }
            SegmentedControl(
                segments = options.map { Segment(label = it.toString(), enabled = enabled) },
                selectedIndex = options.indexOf(selected).coerceAtLeast(0),
                onSelect = { onSelect(options[it]) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun RemindersScreenPreview() {
    FinanceTrackerTheme {
        val navController = rememberNavController()
        RemindersScreenContent(
            navController = navController,
            idleEnabled = true,
            idleThreshold = 7,
            backupEnabled = false,
            backupThreshold = 30,
            onIdleToggle = {},
            onIdleThreshold = {},
            onBackupToggle = {},
            onBackupThreshold = {}
        )
    }
}
```

Внимание: двойной импорт `androidx.compose.ui.platform.LocalContext` в заготовке выше — при копировании оставить ОДИН уникальный импорт. `Signals`-подобного компонента нет — permission-флоу реализован локально через `rememberLauncherForActivityResult`.

- [ ] **Step 6: `SettingsScreen.kt`** — добавить ActionCard «Уведомления» после карточки «Язык» (после строки 139), импорт `androidx.compose.material.icons.filled.NotificationsActive`:

```kotlin
            item {
                ActionCard(
                    icon = {
                        AppIcon24(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = FinanceTheme.colors.infoDefault
                        )
                    },
                    iconBackground = FinanceTheme.colors.infoMuted,
                    title = stringResource(R.string.settings_notifications),
                    subtitle = stringResource(R.string.settings_notifications_subtitle),
                    onClick = { navController.navigate(Screen.Reminders.route) }
                )
            }
```

- [ ] **Step 7: `NavGraph.kt`** — добавить после composable `Screen.Language` (после строки 167), импорт `RemindersScreen` (уже есть wildcard `com.example.financetrackercompose.screens.*`) и `RemindersViewModel`:

```kotlin
        composable(
            route = Screen.Reminders.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            val remindersViewModel: RemindersViewModel = hiltViewModel()
            RemindersScreen(
                remindersViewModel = remindersViewModel,
                navController = navController
            )
        }
```

Импорт `com.example.financetrackercompose.viewmodels.RemindersViewModel` добавить к существующим (строка ~24).

- [ ] **Step 8: `RemindersViewModelTest.kt`** (весь файл):

```kotlin
package com.example.financetrackercompose.viewmodels

import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.notifications.ReminderScheduler
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemindersViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: UserPreferencesRepository
    private lateinit var scheduler: ReminderScheduler
    private lateinit var viewModel: RemindersViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.idleRemindersEnabled } returns MutableStateFlow(false)
        every { repository.idleThresholdDays } returns MutableStateFlow(7)
        every { repository.backupRemindersEnabled } returns MutableStateFlow(false)
        every { repository.backupThresholdDays } returns MutableStateFlow(30)
        scheduler = mockk(relaxed = true)
        viewModel = RemindersViewModel(repository, scheduler)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `setIdleEnabled persists and schedules immediate check on enable`() = runTest {
        viewModel.setIdleEnabled(true)

        coVerify { repository.setIdleRemindersEnabled(true) }
        verify { scheduler.scheduleImmediate() }
    }

    @Test
    fun `setIdleEnabled false does not schedule immediate check`() = runTest {
        viewModel.setIdleEnabled(false)

        coVerify { repository.setIdleRemindersEnabled(false) }
        verify(exactly = 0) { scheduler.scheduleImmediate() }
    }

    @Test
    fun `setBackupEnabled schedules immediate check only on enable`() = runTest {
        viewModel.setBackupEnabled(true)
        viewModel.setBackupEnabled(false)

        coVerify { repository.setBackupRemindersEnabled(true) }
        coVerify { repository.setBackupRemindersEnabled(false) }
        verify(exactly = 1) { scheduler.scheduleImmediate() }
    }

    @Test
    fun `setIdleThreshold persists threshold`() = runTest {
        viewModel.setIdleThreshold(14)

        coVerify { repository.setIdleThresholdDays(14) }
    }

    @Test
    fun `setBackupThreshold persists threshold`() = runTest {
        viewModel.setBackupThreshold(60)

        coVerify { repository.setBackupThresholdDays(60) }
    }

    @Test
    fun `threshold and toggle flows expose stored values`() = runTest {
        viewModel.idleEnabled.value shouldBe false
        viewModel.idleThresholdDays.value shouldBe 7
        viewModel.backupEnabled.value shouldBe false
        viewModel.backupThresholdDays.value shouldBe 30
    }
}
```

Добавить импорт `io.kotest.matchers.shouldBe`.

- [ ] **Step 9: Прогнать тесты + компиляцию**:

  1. `.\gradlew.bat :app:testDebugUnitTest --console=plain` — EXIT 0 (все, включая `RemindersViewModelTest`).
  2. `.\gradlew.bat :app:compileDebugKotlin --console=plain` — SUCCESS.
  3. Parity-check RU/EN (grep-ом) — новые ключи есть в обоих файлах.

- [ ] **Step 10: Commit**:

```bash
git add app/src/main/java/com/example/financetrackercompose/navigation/Screen.kt app/src/main/java/com/example/financetrackercompose/navigation/NavGraph.kt app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt app/src/main/java/com/example/financetrackercompose/viewmodels/RemindersViewModel.kt app/src/main/java/com/example/financetrackercompose/screens/RemindersScreen.kt app/src/test/java/com/example/financetrackercompose/viewmodels/RemindersViewModelTest.kt app/src/main/res/values/strings.xml app/src/main/res/values-en/strings.xml
git commit -m "feat: экран Уведомления с тумблерами и порогами (backlog 9.6)"
```

---

### Task 8: Полный прогон, docs/history.md, коммит

**Files:**
- Modify: `docs/history.md`

- [ ] **Step 1: Полный прогон**:
  1. `.\gradlew.bat :app:compileDebugKotlin --console=plain` — SUCCESS.
  2. `.\gradlew.bat :app:testDebugUnitTest --console=plain` — EXIT 0 (все unit-тесты проекта).

- [ ] **Step 2: Parity-check строк RU/EN** — количества ключей в `values/strings.xml` и `values-en/strings.xml` равны.

- [ ] **Step 3: Запись в `docs/history.md`** — добавить в начало (после строки 1 `# Change History`) таблицу по safe-fix шаблону (как предыдущие записи):

```markdown
### 2026-09-23 — feat: уведомления-напоминания о простое и бекапе (backlog 9.6)

| | |
|---|---|
| 🔍 Root Cause | Приложение не напоминало о регулярном учёте операций и бекапах: у пользователя-новичка БД пуста, а у активного пользователя операции/бекапы сходят на нет без обратной связи. Архитектурно возможностей отправлять системные уведомления не было вовсе (нет NotificationChannel / POST_NOTIFICATIONS), фона-планировщика — тоже. |
| 🔧 Fix | Два опциональных напоминания через WorkManager (daily `PeriodicWorkRequestBuilder`, KEEP; одноразовая проверка при включении тумблера). Чистая функция `ReminderPolicy.evaluate` решает показ (простой — от `MAX(date)` транзакций, разово, флаг = дата последней операции; пустая БД — разово от `first_install_at`; бекап — от `last_backup_at`, повтор не раньше порога). Состояние в DataStore (9+ ключей, даты как epoch-day). `NotificationController` (канал «Напоминания», id по типу, гейт `areNotificationsEnabled()`). `ReminderWorker` — `@HiltWorker`, Application — `Configuration.Provider` + `HiltWorkerFactory`, из манифеста убран дефолтный инициализатор. Экран «Уведомления» (Settings → ActionCard): два блока Switch + SegmentedControl (3/7/14 и 14/30/60), тумблеры off по умолчанию; permission POST_NOTIFICATIONS (13+) при включении, отказ — тумблер остаётся выкл. `BackupViewModel` пишет дату бекапа при успешном экспорте/импорте. |
| 📡 Blast Zone | New: `notifications/` (ReminderPolicy, NotificationController, ReminderWorker, ReminderScheduler), `viewmodels/RemindersViewModel`, `screens/RemindersScreen`. Modified: `UserPreferencesRepository` (+9 ключей), `TransactionDao/Repository(Impl)` (+getLastTransactionDate), `BackupViewModel` (+ctor UserPreferencesRepository), `FinanceTrackerApplication`, `AndroidManifest.xml` (+POST_NOTIFICATIONS, InitializationProvider remove), `navigation/Screen.kt` (+Reminders), `navigation/NavGraph.kt`, `screens/SettingsScreen.kt` (+ActionCard), `res/values*/strings.xml` (+13 RU / +13 EN). Тесты: ReminderPolicyTest (15), RemindersViewModelTest (6), UserPreferencesRepositoryTest (+10), BackupViewModelTest (+4). Ранее рабочие сценарии не затронуты (все существующие тесты зелёные). |
| ⚠️ Risks | 1) Custom WorkerFactory требует удаления InitializationProvider — иначе `IllegalStateException` при запуске; проверено компиляцией, рантайм — на устройстве. 2) №-ятериальные иконки: уведомление использует `ic_launcher_default` — на устройствах может показаться серым квадратом; альтернатива — отдельный vector small icon. 3) WorkManager в Doze может отложить daily-проверку на часы — для порогов 3–60 дней приемлемо. 4) `POST_NOTIFICATIONS` пермишен 13+ — на <13 тумблер работает без запроса. 5) При выключенном permission `NotificationController.show` молчит (гейт) — не спамит в системном журнале. |
| ✅ How to Verify | 1) `testDebugUnitTest` — EXIT 0. 2) `compileDebugKotlin` — SUCCESS. 3) Устройство (13+): Настройки → Уведомления → включить «Напоминать о записи операций» — системный запрос разрешения; при отказе тумблер остаётся выкл. Порог 3 дня + пустая БД + долгое ожидание (или ручной immediate-воркер через `adb shell cmd jobscheduler`/ждём сутки) — push «Начните учёт операций». Экспорт CSV/JSON — дата бекапа обновится; следующий reminder — по порогу. |
```

- [ ] **Step 4: Commit**:

```bash
git add docs/history.md
git commit -m "docs: история уведомлений-напоминаний (backlog 9.6)"
```

---

## Self-Review

**1. Spec coverage:**
- DataStore 9 ключей — Task 1 ✔
- DAO/Repo `getLastTransactionDate` — Task 1 ✔
- ReminderPolicy + все edge-cases из спеки (порог =/</>, разовость idle, новая операция сбрасывает, empty DB разово, backup фолбэк на firstInstall, повтор не раньше порога, тумблеры выкл) — Task 2 (15 тестов) ✔
- NotificationController (канал, id по типу, гейт) — Task 4 ✔
- ReminderWorker + локализация строк через wrapLocale — Task 4 ✔
- Application Configuration.Provider + первый запуск периодики + first_install_at инициализация — Task 5 ✔
- Manifest POST_NOTIFICATIONS + InitializationProvider remove — Task 5 ✔
- BackupViewModel setLastBackupAt при экспорте/импорте + тест — Task 6 ✔
- UI: Screen.Reminders, NavGraph, SettingsScreen ActionCard, RemindersScreen (2 блока Switch+SegmentedControl), RemindersViewModel, permission 13+ с откатом — Task 7 ✔
- Строки RU/EN (12 UI/напоминаний + channel) — Task 3, 7 ✔
- Полный прогон + docs/history.md + коммит — Task 8 ✔

**2. Placeholder scan:** все шаги содержат конкретный код/команды; единственное уточнение в Task 4 Step 1 — фолбэк на `R.mipmap.ic_launcher`, если `ic_launcher_default` не резолвится. Никаких TBD/TODO.

**3. Type consistency:**
- `updateReminderFlags(idleShownForEpochDay: Long, emptyReminderShown: Boolean, backupShownAtEpochDay: Long)` — определения Task 1 и вызовы Task 4 совпадают.
- `getOrInitFirstInstallAt(): Long` — Task 1, вызывается Task 4 (worker) и Task 5 (Application).
- `ReminderScheduler.schedulePeriodic()` / `.scheduleImmediate()` — Task 4→5 (periodic), Task 7 (immediate).
- `ReminderState` поля совпадают между Task 2 (определение) и Task 4 (конструктор), порядок args совпадает.
- `setLastBackupAtEpochDay(epochDay: Long)` — Task 1 → Task 6.
- `setIdleThreshold`/`setBackupThreshold` в VM (Task 7) вызывают repo-сеттеры из Task 1 — имена согласованы.
- ReminderType extension `titleRes()`/`textRes()` — самодостаточны внутри ReminderWorker.