# Goals Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Привести фичу «Цели» к 22 макетам `Palka UI`: убрать иконку/цвет, добавить срок, статусы, экран цели с калькулятором взноса, быстрые взносы, редактирование с удалением и список операций как в истории.

**Architecture:** Схема `goals` меняется 20→21; `transactions` не меняется. Быстрый взнос — обычная `EXPENSE`-операция с `note = goal.keyword`. Статусы, интервалы, калькулятор и popular-суммы — чистые функции в `core:common`. `GoalsViewModel` объединяет потоки Goals/прогресс/месяц/последний взнос и создаёт операции. UI получает новый маршрут `goal_detail/{goalId}`; список операций переиспользует `SwipeTransactionRow`.

**Tech Stack:** Kotlin, Jetpack Compose, Material3 DatePicker/Slider, Room 2 + Migration, Coroutines/Flow, Hilt, JUnit4 + Kotest, MockK, Turbine.

**Spec:** `docs/superpowers/specs/2026-11-21-goals-redesign-design.md`

## Global Constraints

- Версия БД: **20 → 21**. Миграция `MIGRATION_20_21` добавляется в `FinanceDatabase.allMigrations()`; схема `21.json` коммитится. `transactions`, `categories` и их индексы не трогаются.
- `Goal.deadlineEpochDay: Long?` — `LocalDate.toEpochDay()`, дата без времени; `null` = срока нет.
- `note` быстрого взноса = **только** `goal.keyword`. Если keyword пуст, взнос всё равно создаётся с пустым `note`, но в прогресс цели не попадает; генерация ключа запрещена.
- Все DAO-запросы прогресса/взносов должны содержать `g.keyword <> ''`, иначе цель с пустым ключом захватит операции с пустым комментарием.
- Статусы в приоритете: выполнена → просрочка → осталось → давно не вносили → почти у цели. Порог «почти» = 10% остатка; «давно» = `today - lastContribution >= 20 дней`.
- Калькулятор: `3000..250000 ₽`, шаг `500 ₽`; `remaining / monthly` округляется вверх; дата закрытия = текущий месяц + число месяцев. `monthsToDeadline <= 0` не делит на ноль: знаменатель `max(monthsToDeadline, 1)`.
- Popular-суммы: ровно три, по возрастанию; при равенстве частот — по возрастанию суммы. Дефолт без истории: `2000 / 5000 / 10000 ₽`. В суммах хранятся копейки.
- `500 ₽` в виджете — скрытый плейсхолдер: параметр `showPlaceholder = false` по умолчанию; в целевом UI не включать.
- Новые библиотеки, `GlobalScope`, сетевые вызовы запрещены. Только `viewModelScope`.
- Строки — `values/strings.xml` и `values-en/strings.xml` затронутых модулей. Обязательны `./gradlew testDebugUnitTest`, `compileDebugKotlin`, `checkModuleBoundaries`; instrumented-тест миграций — при наличии устройства.
- Один логический коммит на задачу. **Не пушить, PR не создавать.**
- Каждая кодовая задача завершается записью в `docs/history.md` по `docs/safe-fix.md` Phase 4 в финальной задаче.

## Review Focus

- Цель с пустым `keyword`: нет авто-матчинга, нет popular-сумм из истории, дефолт `2/5/10`, статус «давно не вносили». Тесты: `GoalStatusTest`, `GoalQuickAmountsTest`, `GoalsViewModelTest`.
- Край срока: сегодня/в этом месяце/прошёл — нет деления на ноль; informative показывает «Позже срока», нужный взнос = весь остаток. Тест: `GoalCalculatorTest.deadline_in_past_uses_one_month_denominator`.
- Добор сумм: `4567 и 12546 → 15000`; `245567 → 1000`; без истории → `2000/5000/10000`. Тест: `GoalQuickAmountsTest`.
- Быстрый взнос при уже существующей категории «Сбережения»: не создаём дубликат, дописываем keyword в `keywords`. Тест: `GoalsViewModelTest.quick_contribution_updates_existing_savings_keywords`.
- Приватность: все суммы на списке целей, экране цели и списке операций маскируются. Тесты/проверка вручную на эмуляторе.
- После удаления цели из редактирования — возврат на `goals`, а не на удалённый `goal_detail`. Тест навигации/проверка вручную.

## File Structure

- `core/data/.../{Goal,GoalDao,GoalRepository,GoalRepositoryImpl,FinanceDatabase}.kt` — схема, DAO, миграция.
- `core/data/schemas/com.example.marle.data.FinanceDatabase/21.json` — новая схема.
- `core/common/.../{GoalStatus,GoalCalculator,GoalQuickAmounts,GoalCategoryMatcher}.kt` — чистые функции.
- `core/ui/.../components/{GoalProgressCell,GoalStatusBanner,GoalContributionCalculator}.kt`, `core/ui/src/main/res/values*/strings.xml` — карточка, статусы, виджет.
- `core/presentation/.../GoalsViewModel.kt`, `GoalsViewModelTest.kt` — оркестрация и быстрый взнос.
- `feature/goals/.../{GoalsScreen,GoalDetailScreen,AddGoalScreen,EditGoalScreen,GoalTransactionsScreen}.kt` — экраны.
- `core/ui/.../navigation/Screen.kt`, `app/.../navigation/{MarleDestination,NavGraph}.kt` — новый маршрут.
- `feature/backup/.../{BackupManager,CSVHelper,XlsxWriter,XlsxReader}.kt` — совместимость бэкапов.
- `feature/goals/src/main/res/values*/strings.xml` — формы, калькулятор, статусы, удаление.
- `docs/history.md`, `docs/about.md` — документация.

---

### Task 1: Данные цели, миграция 20→21 и DAO

**Files:**
- Modify: `core/data/src/main/java/com/example/marle/data/Goal.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/GoalDao.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/GoalRepository.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/GoalRepositoryImpl.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt`
- Test: `core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt`
- Generate: `core/data/schemas/com.example.marle.data.FinanceDatabase/21.json`

**Interfaces:**
- `Goal(id, name, keyword = "", targetAmountMinor, initialAmountMinor = 0L, deadlineEpochDay: Long? = null)`.
- `GoalLastContribution(id: Long, lastContributionDate: Long?)` в `GoalDao.kt`.
- `GoalDao.getLastGoalContributions(expenseType: TransactionType): Flow<List<GoalLastContribution>>`.
- `GoalRepository.getLastGoalContributions(expenseType: TransactionType)`.
- `GoalDao.updateGoal(id, name, keyword, targetAmountMinor, initialAmountMinor, deadlineEpochDay)`.

- [ ] **Step 1: Написать тест миграции (сначала красный)**

В `MigrationTest.kt` добавить `migration_20_to_21_goals_deadline_and_no_visuals`: создать БД 20 с таблицей `goals` (`id`, `name`, `keyword`, `targetAmountMinor`, `initialAmountMinor`, `iconName`, `colorIndex`) и одной строкой; прогнать `FinanceDatabase.allMigrations()` до 21; проверить `deadlineEpochDay IS NULL`, что колонок `iconName`/`colorIndex` нет, а данные `name/target/initial` сохранились. Второй тест `fresh_install_and_upgrade_agree_on_goals_21` сверить схему `goals` через `PRAGMA table_info`.

Run: `./gradlew :core:data:connectedDebugAndroidTest --tests '*MigrationTest*'` (если устройство недоступно — хотя бы `:core:data:compileDebugAndroidTestKotlin`). Expected: FAIL — `MIGRATION_20_21` ещё нет.

- [ ] **Step 2: Изменить entity и DAO**

```kotlin
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val keyword: String = "",
    val targetAmountMinor: Long,
    val initialAmountMinor: Long = 0L,
    val deadlineEpochDay: Long? = null
)
```

В обоих progress-запросах добавить `WHERE g.keyword <> ''` перед `GROUP BY`. Добавить `getLastGoalContributions` с `MAX(t.date)` и тем же условием `t.type = :expenseType`, `LOWER(t.note) = g.keyword`. Обновить `updateGoal(...)` — без `iconName`/`colorIndex`, с `deadlineEpochDay`.

- [ ] **Step 3: Подключить миграцию**

В `FinanceDatabase`: `version = 21`; добавить:

```kotlin
val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE goals_new (... `deadlineEpochDay` INTEGER)")
        db.execSQL("INSERT INTO goals_new (...) SELECT id, name, keyword, targetAmountMinor, initialAmountMinor, NULL FROM goals")
        db.execSQL("DROP TABLE goals")
        db.execSQL("ALTER TABLE goals_new RENAME TO goals")
    }
}
```

Добавить миграцию в `allMigrations()`. Сгенерировать и закоммитить `21.json` (после успешной сборки `:core:data:compileDebugKotlin`).

- [ ] **Step 4: Пробросить через репозиторий**

`GoalRepositoryImpl.getLastGoalContributions` — через `catchDbErrors(logger, ..., emptyList(), _onError)`. `updateGoal(goal)` передаёт в DAO все поля, включая `deadlineEpochDay`.

- [ ] **Step 5: Проверка и коммит**

Run: `./gradlew :core:data:testDebugUnitTest :core:data:assembleDebug` (+ connected-тест при устройстве). Expected: PASS.
`git add core/data docs/history.md && git commit -m "feat: goals deadline field and 20->21 migration"`

---

### Task 2: Бэкапы — совместимость с новой моделью цели

**Files:**
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/BackupManager.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/CSVHelper.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/XlsxWriter.kt`
- Modify: `feature/backup/src/main/java/com/example/marle/feature/backup/XlsxReader.kt`
- Test: `feature/backup/src/test/java/.../{BackupManagerImportTest,CSVHelperImportTest,XlsxReaderTest,XlsxWriterTest}.kt`

**Interfaces:** публичные функции бэкапа не меняются; меняется только сериализация `Goal`.

- [ ] **Step 1: Тесты совместимости**

Добавить: JSON round-trip сохраняет `deadlineEpochDay`; старый JSON без ключа даёт `null`; CSV round-trip сохраняет дату; старый CSV без 7-й колонки даёт `null`; XLSX round-trip сохраняет дату, старый XLSX с `iconName/colorIndex` игнорирует эти колонки. Обновить существующие `Goal(...)` в тестах — убрать `iconName/colorIndex`.

Run: `./gradlew :feature:backup:testDebugUnitTest`. Expected: FAIL.

- [ ] **Step 2: Форматы**

- JSON: писать `obj.put("deadlineEpochDay", goal.deadlineEpochDay)`; больше не писать `iconName/colorIndex`; читать `deadlineEpochDay` через `if (obj.has("deadlineEpochDay") && !obj.isNull(...)) obj.getLong(...) else null`. О старые ключи просто не читать.
- CSV: оставить 6 исторических колонок и **добавить 7-ю** `deadlineEpochDay`: `GOALS_COLUMNS = "name;keyword;targetAmount;iconName;colorIndex;initialAmount;deadlineEpochDay"`. В `formatGoalRow` писать пустую иконку, `0` и epochDay или пустоту. `parseGoalRow` читает `parts.getOrNull(6)?.toLongOrNull()`, старые строки остаются валидными.
- XLSX: заголовок `["name","keyword","targetAmount","deadlineEpochDay","initialAmount"]`; `Cell.Number(deadline.toDouble())` или пустая ячейка. `parseGoals` читает `row["deadlineepochday"]?.let { it.toLongOrNull() }`; `iconName/colorIndex` больше не запрашивать.

- [ ] **Step 3: Проверка и коммит**

Run: `./gradlew :feature:backup:testDebugUnitTest`. Expected: PASS.
`git add feature/backup && git commit -m "feat: preserve goal deadlines in backups"`

---

### Task 3: Чистая логика статусов, калькулятора и быстрых сумм

**Files:**
- Create: `core/common/src/main/java/com/example/marle/core/common/GoalStatus.kt`
- Create: `core/common/src/main/java/com/example/marle/core/common/GoalCalculator.kt`
- Create: `core/common/src/main/java/com/example/marle/core/common/GoalQuickAmounts.kt`
- Create: `core/common/src/main/java/com/example/marle/core/common/GoalCategoryMatcher.kt`
- Test: `core/common/src/test/java/com/example/marle/core/common/GoalLogicTest.kt` (или 4 отдельных файла)

**Interfaces:**

```kotlin
data class GoalInterval(val years: Int, val months: Int, val days: Int)

sealed interface GoalStatus {
    data object Completed : GoalStatus
    data object CompletedOnTime : GoalStatus
    data class Overdue(val interval: GoalInterval) : GoalStatus
    data class TimeLeft(val interval: GoalInterval) : GoalStatus
    data object LongTimeNoContribution : GoalStatus
    data object AlmostReached : GoalStatus
    data object None : GoalStatus
}

fun goalStatus(
    currentMinor: Long,
    targetMinor: Long,
    deadlineEpochDay: Long?,
    lastContributionDate: Long?,
    todayEpochDay: Long
): GoalStatus

data class GoalContributionEstimate(
    val remainingMinor: Long,
    val months: Int,
    val closingYearMonth: YearMonth,
    val monthsToDeadline: Int?,
    val deltaMonths: Int?,
    val neededMonthlyMinor: Long?,
    val isLate: Boolean
)

fun estimateGoalContribution(
    currentMinor: Long,
    targetMinor: Long,
    monthlyMinor: Long,
    deadlineEpochDay: Long?,
    todayEpochDay: Long
): GoalContributionEstimate

val MIN_MONTHLY_CONTRIBUTION_MINOR = 300_000L
val MAX_MONTHLY_CONTRIBUTION_MINOR = 25_000_000L
val MONTHLY_CONTRIBUTION_STEP_MINOR = 50_000L
val SAVINGS_CATEGORY_NAME = "Сбережения"
val DEFAULT_QUICK_AMOUNTS_MINOR = listOf(200_000L, 500_000L, 1_000_000L)

fun quickContributionAmountsMinor(historyAmountsMinor: List<Long>): List<Long>
fun findCategoryNameByKeyword(
    expenseCategories: List<Pair<String, List<String>>>,
    keyword: String
): String?
```

- [ ] **Step 1: Тесты (красные)**

Покрыть: приоритет статусов; выполнена со сроком/без; просрочка и остаток с интервалом `1 год 3 месяца и 24 дня`; 20 дней ровно = «давно»; пустой keyword = «давно»; почти у цели только после всех deadline-ветвей; `remaining=0` → informer отсутствует; `monthsToDeadline = 0/-1` → `needed = remaining`, `isLate = true`, нет деления на ноль; запас/опоздание = разница месяцев; close month = текущий + months; суммы: дефолт, два примера пользователя, 4 уникальных → 3 самые частые, равенство частот → по сумме; категория: ровно одно совпадение, ноль/два → `null`.

Run: `./gradlew :core:common:testDebugUnitTest`. Expected: FAIL.

- [ ] **Step 2: Реализация**

- `goalStatus`: строго по приоритету из Global Constraints. `CompletedOnTime` при `deadline != null`. Для интервалов использовать `Period.between(from, to)`; для просрочки `from = deadline, to = today`, для остатка наоборот.
- `estimateGoalContribution`: `ceilDiv` через `(a + b - 1) / b`; `months = if (remaining <= 0) 0 else ceilDiv(remaining, monthlyMinor)`; `closingYearMonth = YearMonth.from(today).plusMonths(months)`; `monthsToDeadline = Period.between(today, deadline).let { it.years * 12 + it.months }`; `deltaMonths = (months - monthsToDeadline).coerceAtLeast(1)` при опоздании и `monthsToDeadline - months` при запасе; `neededMonthlyMinor = ceilDiv(remaining, maxOf(monthsToDeadline, 1))` только при опоздании.
- `quickContributionAmountsMinor`: фильтр `> 0`, groupBy → sortByDescending(count).thenBy(amount) → take(3). Если history пуста — вернуть дефолт. Иначе добирать: если `max(history) >= 10_000_000` — сначала `100_000`; затем ближайшая круглая сумма выше	maxа history с шагом `500_000`; затем дефолты, которых ещё нет; затем последующие кратные `500_000`. Итог — `distinct().sorted()`.
- `findCategoryNameByKeyword`: те же семантика, что `detectCategoryFromIndex` в `AddTransaction.kt`: `input.lowercase().contains(keyword)`, keyword уже нормализован; вернуть имя только если совпала ровно одна категория.

- [ ] **Step 3: Проверка и коммит**

Run: `./gradlew :core:common:testDebugUnitTest`. Expected: PASS.
`git add core/common && git commit -m "feat: goal status and calculator pure logic"`

---

### Task 4: ViewModel — потоки, быстрый взнос, подписи форм

**Files:**
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/GoalsViewModel.kt`
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/GoalsViewModelTest.kt`

**Interfaces:**

```kotlin
data class GoalWithProgress(
    val goal: Goal,
    val currentAmountMinor: Long,
    val monthContributionMinor: Long = 0L,
    val lastContributionDate: Long? = null
)

fun getGoalContributions(keyword: String): Flow<List<Transaction>>
fun quickContributionAmounts(keyword: String): Flow<List<Long>>
fun addQuickContribution(goal: Goal, amountMinor: Long)
fun addGoal(name: String, keyword: String, targetAmountMinor: Long, initialAmountMinor: Long, deadlineEpochDay: Long?)
fun updateGoal(name: String, keyword: String, targetAmountMinor: Long, initialAmountMinor: Long, deadlineEpochDay: Long?, goalId: Long)
```

Конструктор получает пятый параметр `private val categoryRepository: CategoryRepository` (уже доступен через Hilt).

- [ ] **Step 1: Обновить тесты**

В `setup()` добавить `categoryRepository = mockk(relaxed = true)`, обновить конструктор VM, убрать `iconName/colorIndex` из `Goal(...)`, добавить мок `goalRepository.getLastGoalContributions(EXPENSE)`. Новые тесты: последний взнос попадает в `GoalWithProgress`; `quickContributionAmounts` для пустого ключа возвращает дефолт; для истории возвращает popular-суммы; `addQuickContribution` ищет категорию по keyword; если совпадения нет и «Сбережения» нет — создаёт категорию; если категория есть — обновляет её `keywords`, не создавая дубликат; `note` = keyword; повторный добавленный взнос вызывает `transactionRepository.addTransaction` с `EXPENSE`; `addGoal/updateGoal` передают `deadlineEpochDay`.

Run: `./gradlew :core:presentation:testDebugUnitTest`. Expected: FAIL.

- [ ] **Step 2: Реализация**

`goalsWithProgress` — `combine` четырёх потоков; `lastContributionDate` берётся из `associate { it.id to it.lastContributionDate }`.
`getGoalContributions`: при `keyword.isBlank()` → `flowOf(emptyList())`; иначе `transactionRepository.getTransactionsByKeyword(keyword).map { list -> list.filter { it.type == EXPENSE && it.note.equals(keyword, true) } }`.
`quickContributionAmounts`: `getGoalContributions(keyword).map { quickContributionAmountsMinor(it.map { tx -> tx.amountMinor }) }`.
`addQuickContribution`: внутри `safeLaunch` прочитать `categoryRepository.getAllOnce()`, построить индекс `category.name to parseKeywords(category.keywords)` (импорт `com.example.marle.data.parseKeywords`), вызвать `findCategoryNameByKeyword`; при `null` найти `SAVINGS_CATEGORY_NAME`, создать при отсутствии или дополнить `keywords` через `categoryRepository.updateCategory(...)`; затем `transactionRepository.addTransaction(Transaction(amountMinor = amountMinor, category = name, type = EXPENSE, date = System.currentTimeMillis(), note = goal.keyword))`; отправить success-snackbar.

- [ ] **Step 3: Проверка и коммит**

Run: `./gradlew :core:presentation:testDebugUnitTest :core:presentation:compileDebugKotlin`. Expected: PASS.
`git add core/presentation && git commit -m "feat: goal contribution flows and quick payments"`

---

### Task 5: Карточка цели и статусы на экране «Цели»

**Files:**
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/GoalProgressCell.kt`
- Create: `core/ui/src/main/java/com/example/marle/core/ui/components/GoalStatusBanner.kt`
- Modify: `core/ui/src/main/res/values/strings.xml`
- Modify: `core/ui/src/main/res/values-en/strings.xml`
- Modify: `feature/goals/src/main/java/com/example/marle/feature/goals/GoalsScreen.kt`

**Interfaces:**

```kotlin
fun GoalProgressCell(
    name: String,
    currentAmountMinor: Long,
    targetAmountMinor: Long,
    monthContributionMinor: Long,
    status: GoalStatus,
    masked: Boolean = false,
    modifier: Modifier = Modifier
)

fun GoalStatusBanner(status: GoalStatus, modifier: Modifier = Modifier)
```

- [ ] **Step 1: Строки и баннер**

Добавить `goal_status_completed`, `goal_status_completed_on_time`, `goal_status_overdue`, `goal_status_time_left`, `goal_status_long_time`, `goal_status_almost`, а также `plurals` для года/месяца/дня и `%1$s` плейсхолдер интервала. `GoalStatusBanner` — плашка 68 dp с нахлёстом 24 dp, `#FFECC2` + иконка `Info`; для выполненных статусов зелёный фон/иконка; `500 ₽` не рисовать. `formatGoalInterval` собирает части без нулей и соединяет «и».

- [ ] **Step 2: Карточка и экран**

`GoalProgressCell`: убрать проверки `isGoalAlmostReached`/`CheckCircle`; суммы обернуть в `MaskedAmountText`; взнос за месяц показывать только при `status == None`. `GoalsScreen` получить параметры `privacyHideEnabled`, `privacyHidden`; убрать `SwipeButtonLayoutBase`, `onDeleteGoal`, `rememberSwipeState`; клик по карточке → `Screen.GoalDetail(id)`; для каждой цели вычислять `goalStatus(current, target, deadline, lastContributionDate, LocalDate.now().toEpochDay())`; если `status != None` — `Box.height(146.dp)` + `GoalStatusBanner` снизу.

- [ ] **Step 3: Проверка и коммит**

Run: `./gradlew :core:ui:compileDebugKotlin :feature:goals:compileDebugKotlin`. Expected: PASS (до задачи 6 маршрут `GoalDetail` ещё не существует — временно оставить клик на `Screen.GoalTransactions`, если компиляция падает; в задаче 6 заменить).
`git add core/ui feature/goals/src/main && git commit -m "feat: goal statuses and privacy on goals list"`

---

### Task 6: Экран цели, виджет расчёта и навигация

**Files:**
- Create: `feature/goals/src/main/java/com/example/marle/feature/goals/GoalDetailScreen.kt`
- Create: `core/ui/src/main/java/com/example/marle/core/ui/components/GoalContributionCalculator.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/navigation/Screen.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/MarleDestination.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/NavGraph.kt`
- Modify: `feature/goals/src/main/res/values*/strings.xml`

**Interfaces:**

```kotlin
data class GoalDetail(val goalId: Long) : Screen("goal_detail/$goalId") {
    companion object { const val routePattern = "goal_detail/{goalId}" }
}

fun GoalDetailScreen(
    goalId: Long,
    goalsViewModel: GoalsViewModel,
    navController: NavController,
    privacyHideEnabled: Boolean,
    privacyHidden: Boolean
)

fun GoalContributionCalculator(
    currentAmountMinor: Long,
    targetAmountMinor: Long,
    deadlineEpochDay: Long?,
    masked: Boolean,
    showPlaceholder: Boolean = false,
    modifier: Modifier = Modifier
)
```

- [ ] **Step 1: Маршрут**

Добавить `Screen.GoalDetail`, `MarleDestination.GOAL_DETAIL(routePattern, longArgument("goalId"))`, ветку в `MarleNavGraph` с флагами приватности. В `GoalsScreen` заменить переход на `Screen.GoalDetail`.

- [ ] **Step 2: Виджет**

Состояние слайдера — `monthlyMinor: Long`; `Slider(value = monthlyMinor.toFloat(), valueRange = MIN..MAX, steps = 493)`; подпись «Если откладывать в месяц X ₽», дата закрытия через `estimateGoalContribution(...).closingYearMonth` и `TextStyle.FULL`. Informer: жёлтый при `isLate`, зелёный иначе; текст «Позже срока на N месяцев» / «Успеваете, запас N месяцев» плюс «Чтобы успеть… нужно X ₽ в месяц». При `showPlaceholder = true` рисовать `500 ₽` как в макете; по умолчанию выключено.

- [ ] **Step 3: Экран и быстрые взносы**

`GoalDetailScreen`: загрузить `Goal` через `getGoalById`, текущую сумму из `goalsWithProgress`; навбар с `EditIcon()` → `Screen.EditGoal(id)`; карточка «N ₽ из M ₽» с прогрессом и кнопкой «Подробнее» → `Screen.GoalTransactions(id)`; виджет; три кнопки из `quickContributionAmounts(goal.keyword)` с вызовом `addQuickContribution`. Все суммы — `MaskedAmountText`.

- [ ] **Step 4: Проверка и коммит**

Run: `./gradlew :app:compileDebugKotlin :feature:goals:compileDebugKotlin :core:ui:compileDebugKotlin`. Expected: PASS.
`git add core/ui feature/goals app && git commit -m "feat: goal detail screen and contribution calculator"`

---

### Task 7: Формы создания/редактирования, срок и удаление

**Files:**
- Modify: `feature/goals/src/main/java/com/example/marle/feature/goals/AddGoalScreen.kt`
- Modify: `feature/goals/src/main/java/com/example/marle/feature/goals/EditGoalScreen.kt`
- Modify: `feature/goals/src/main/res/values/strings.xml`
- Modify: `feature/goals/src/main/res/values-en/strings.xml`

**Interfaces:** callbacks без `iconName`/`colorIndex`, с `deadlineEpochDay: Long?`.

- [ ] **Step 1: Общие поля**

Убрать `IconPicker`, `ColorPicker`, их state и импорты. Ключевое слово и «уже накоплено» оставить необязательными; валидация — только название непустое и целевая сумма > 0. Добавить поле срока: кнопка/текст `DateMask.format(...)` или «Не указан»; `DatePicker` в `UniversalBottomSheet` по образцу `EditTransactionScreen.kt:247-282`; конвертация millis ↔ epochDay через `Instant`/`ZoneId.systemDefault()`. Добавить кнопку «Убрать срок».

- [ ] **Step 2: Редактирование и удаление**

В `EditGoalScreen` заполнить форму из `Goal.deadlineEpochDay`. Добавить кнопку удаления с `AlertDialog` подтверждения. После сохранения — `navController.popBackStack()` (возврат на экран цели). После удаления — `navController.popBackStack(Screen.Goals.route, false)`.

- [ ] **Step 3: Проверка и коммит**

Run: `./gradlew :feature:goals:compileDebugKotlin :app:compileDebugKotlin`. Expected: PASS.
`git add feature/goals && git commit -m "feat: goal deadline form and delete from edit"`

---

### Task 8: Список операций цели как в истории

**Files:**
- Modify: `feature/goals/src/main/java/com/example/marle/feature/goals/GoalTransactionsScreen.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/NavGraph.kt`
- Modify: `feature/goals/src/main/res/values*/strings.xml`

**Interfaces:** `GoalTransactionsScreen(..., categoriesViewModel: CategoriesViewModel, ...)` — добавить параметр; `NavGraph` передаёт существующий `categoriesViewModel`.

- [ ] **Step 1: Данные и оформление**

Убрать `goalVisuals`, `goalColor`, `catIcon`, `progressPercent` и расчёт итога с доходами. Итог брать из `goalsWithProgress` по `goalId` (или оставить только расходы + initial, без вычитания доходов). Список = `getGoalContributions(goal.keyword)`; при пустом ключе — пустой список. Сгруппировать по `Instant.ofEpochMilli(date).atZone(systemDefault()).toLocalDate().toEpochDay()`, заголовки: «Сегодня», «Вчера», иначе `DateMask.formatMillis(first.date)`. Для каждой строки — карточку radius 24 с `SwipeTransactionRow` без `subtitle` (как в `History`), `categoryVisuals = rememberCategoryVisuals(...)`, `merchantVisual` как раньше. Доходы не показывать.

- [ ] **Step 2: Проверка и коммит**

Run: `./gradlew :feature:goals:compileDebugKotlin :app:compileDebugKotlin`. Expected: PASS.
`git add feature/goals app && git commit -m "feat: goal transactions use history-style rows"`

---

### Task 9: Документация и финальная проверка

**Files:**
- Modify: `docs/history.md`
- Modify: `docs/about.md` (если описан маршрут/модель цели)

- [ ] **Step 1: Phase 4 safe-fix**

Добавить запись с датой 2026-11-21: root cause (макеты не реализованы), fix (кратко по задачам), blast zone (список модулей), тесты и сборка, риски, шаги проверки. Указать невыполненные проверки честно.

- [ ] **Step 2: Полный прогон**

Run: `./gradlew testDebugUnitTest compileDebugKotlin checkModuleBoundaries assembleDebug --console=plain`. Expected: BUILD SUCCESSFUL. При наличии устройства: `./gradlew :core:data:connectedDebugAndroidTest --tests '*MigrationTest*'`.

- [ ] **Step 3: Коммит**

`git add docs && git commit -m "docs: goals redesign verification record"`

## Definition of Done

- Все 22 макета имеют соответствие в коде: скрытые `Frame 214`/`Subheading`/`500 ₽` не показываются.
- Сборка и unit-тесты зелёные; границы модулей не нарушены; миграция 20→21 покрыта тестом.
- Новые коммиты есть, но push/PR не выполнялись.
- В `docs/history.md` есть финальная запись Phase 4.
