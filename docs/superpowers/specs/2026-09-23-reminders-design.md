# Уведомления-напоминания (backlog 9.6)

## Context & Problem

Приложение полностью локальное, без сети. Пользователь устанавливает, но не всегда регулярно вносит расходы/доходы и делает бекапы. Цель — два редких полезных уведомления (не спам):

1. **Простой:** если `MAX(date)` по транзакциям старше заданного порога дней (или база пуста — приложение установлено, но ни одной операции) — напомнить записать траты.
2. **Бекап:** если с последнего бекапа прошло больше порога дней — напомнить сделать CSV/JSON экспорт.

Решения, принятые на шторме (2026-09-23):

- Метрика простоя — **от последней операции** (не от последнего открытия).
- Простой — **разово** при пересечении порога; флаг привязан к дате последней операции (новая операция сбрасывает).
- Пустая база — **одно** уведомление («установил, но не записал — заведи учёт расходов») с отсчётом от даты первой установки.
- Бекап — разово за цикл: дата последнего бекапа из DataStore (пишется при экспорте/импорте); если её нет — фолбэк на дату первой установки; следующее уведомление не раньше порога после показанного.
- Тап по уведомлению — открывает приложение (MainActivity).
- Интерфейс: Настройки → новый экран «Уведомления»; два блока («Простой» и «Бекап»), каждый = тумблер (выключен по умолчанию) + выбор порога (SegmentedControl).
- Пороги: простой 3/7/14 (дефолт 7), бекап 14/30/60 (дефолт 30).
- Permission POST_NOTIFICATIONS (Android 13+): при включении тумблера; отказ → тумблер откатывается в выкл.
- Механизм фоновой проверки — **WorkManager** (новая зависимость, согласовано).

## Proposed Solution

### Зависимости

- `androidx.work:work-runtime-ktx` — WorkManager Core + CoroutineWorker.
- `androidx.hilt:hilt-work` + `androidx.hilt:hilt-compiler` (ksp) — `@HiltWorker` с DI-инъекцией.
- Manifest: `POST_NOTIFICATIONS`; замена дефолтного инициализатора WorkManager на Hilt-фабрику через `Configuration.Provider` (+ `tools:node="remove"` у `InitializationProvider`).

### DataStore (UserPreferencesRepository)

Новые ключи (int/long-ключи — добавить `intPreferencesKey`/`longPreferencesKey`):

| Ключ | Тип | Дефолт |
|---|---|---|
| `idle_reminders_enabled` | Boolean | false |
| `backup_reminders_enabled` | Boolean | false |
| `idle_threshold_days` | Int | 7 |
| `backup_threshold_days` | Int | 30 |
| `first_install_at` | Long (LocalDate.toEpochDay) | — (set при первом воркере/старте) |
| `last_backup_at` | Long (LocalDate.toEpochDay) | — (null если бекапа нет) |
| `idle_shown_for` | Long (LocalDate.toEpochDay) | -1 (никогда) |
| `empty_reminder_shown` | Boolean | false |
| `backup_shown_at` | Long (LocalDate.toEpochDay) | -1 (никогда) |

Все даты хранятся как **LocalDate.toEpochDay** — таймзона-безопасно и JVM-тестируемо.

### DAO / Repository

- `TransactionDao.getLastTransactionDate(): Long?` — `SELECT MAX(date) FROM transactions` (date хранится как epoch millis).
- `TransactionRepository.getLastTransactionDate(): Long?` + реализация.

### ReminderPolicy (чистая функция)

Файл `notifications/ReminderPolicy.kt`:

```kotlin
data class ReminderState(
    val idleEnabled: Boolean,
    val idleThresholdDays: Int,
    val backupEnabled: Boolean,
    val backupThresholdDays: Int,
    val firstInstallAtEpochDay: Long,
    val lastBackupAtEpochDay: Long?,   // null = бекапа не было
    val lastTransactionDateMillis: Long?, // null = база пуста
    val idleShownForEpochDay: Long,   // -1 = никогда
    val emptyReminderShown: Boolean,
    val backupShownAtEpochDay: Long   // -1 = никогда
)

enum class ReminderType { IDLE, EMPTY_DB, BACKUP }

data class ReminderDecision(
    val toShow: List<ReminderType>,
    val idleShownForEpochDay: Long,   // обновлённое значение
    val emptyReminderShown: Boolean,
    val backupShownAtEpochDay: Long
)

fun evaluate(state: ReminderState, todayEpochDay: Long): ReminderDecision
```

Логика `evaluate`:

1. **Idle** (`idleEnabled && lastTransactionDate != null`): epoch-день последней операции `lastTxDay = millisToEpochDay(lastTx)`, `idleDays = todayEpochDay - lastTxDay`. Условие показа: `idleDays >= idleThresholdDays && idleShownForEpochDay != lastTxDay`. При показе `idleShownFor' = lastTxDay`. Пока `MAX(date)` не изменится — повтор невозможен; после новой операции lastTx сдвигается → флаг сбрасывается. Храним epoch-день операции (не количество дней) — сравнение с `idle_threshold_days` всё равно через `idleDays`.

2. **Empty DB** (`idleEnabled && lastTransactionDate == null`): `sinceInstallDays = todayEpochDay - firstInstallAtEpochDay`. Если `sinceInstallDays >= idleThresholdDays && !emptyReminderShown` → `EMPTY_DB` в `toShow`, `emptyReminderShown' = true`.

3. **Backup** (`backupEnabled`): `base = lastBackupAtEpochDay ?: firstInstallAtEpochDay`. `backupDays = todayEpochDay - base`. `canShowAgain = backupShownAtEpochDay == -1L || (todayEpochDay - backupShownAtEpochDay) >= backupThresholdDays`. Если `backupDays >= backupThresholdDays && canShowAgain` → `BACKUP` в `toShow`, `backupShownAt' = todayEpochDay`.

4. Тумблеры выключены → `toShow = []`, флаги не меняются.

### NotificationController (Hilt-синглтон)

Файл `notifications/NotificationController.kt`, по образцу `VibrationController`:

- `fun ensureChannel()` — канал «Напоминания» (`IMPORTANCE_DEFAULT`), лениво, `runCatching`.
- `fun show(type: ReminderType, title: String, text: String)` — `NotificationCompat.Builder(..., REMINDERS_CHANNEL_ID)`, small icon, `setContentIntent(PendingIntent` → MainActivity`), `NotificationManager.notify(id, notification)`. id — по типу (чтобы не копились).
- Гейт: если `NotificationManagerCompat.from(context).areNotificationsEnabled()` == false (или permission не выдано на 13+) — `show()` молча no-op.

### ReminderWorker

Файл `notifications/ReminderWorker.kt`:

```kotlin
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val transactionRepository: TransactionRepository,
    private val notificationController: NotificationController,
    private val stringProvider: ... // или стоки через context
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result { ... }
}
```

`doWork()`:
1. Прочитать префсы одной транзакцией (все флоу свежие значения) + `getLastTransactionDate()`.
2. `today = LocalDate.now().toEpochDay()`.
3. `evaluate(...)` → если `firstInstallAtEpochDay` пусто — вставить.
4. Записать новые флаги в DataStore.
5. Для каждого `ReminderType` — резолв строк (title/text) и `notificationController.show(...)`.
6. `Result.success()`.

Строки (RU + EN): `reminder_idle_title`, `reminder_idle_text`, `reminder_empty_title`, `reminder_empty_text`, `reminder_backup_title`, `reminder_backup_text`. Резолв через `context.getString(...)` (у Worker есть Context).

> **Локализация строк в фоне:** `AppLocaleManager.wrapLocale` применяется только в `MainActivity.attachBaseContext` — фоновый Worker-контекст резолвит ресурсы по системной локали, игнорируя выбор языка в приложении. Поэтому в `doWork()` строки берутся из обёрнутого контекста: `localeManager.wrapLocale(applicationContext)` (проверить на устройстве; при необходимости обёртка через `createConfigurationContext`). В `ReminderWorker` дополнительно инжектится `AppLocaleManager`.

### Планирование WorkManager

- `FinanceTrackerApplication` → `implements Configuration.Provider`, `@Inject lateinit var workerFactory: HiltWorkerFactory`.
- `onCreate`: `WorkManager.getInstance(this).enqueueUniquePeriodicWork("reminders", ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<ReminderWorker>(IntervalPeriod(1, DAYS)).build())`. Плюс инициализация `first_install_at`, если пусто.
- При включении/смене тумблера в `RemindersViewModel` — `enqueueUniqueWork("reminders_immediate", REPLACE, OneTimeWorkRequestBuilder<ReminderWorker>...)` — чтобы не ждать сутки.
- Manifest: удалить `androidx.startup.InitializationProvider` (`tools:node="remove"`, authorities `${applicationId}.androidx-startup`).

### Бекап-дата (BackupViewModel)

- В ctor добавить `UserPreferencesRepository`.
- В `exportCSV()`/`exportJSON()` при `result != null`, и в `importFile()` при успехе — `setLastBackupAt(LocalDate.now().toEpochDay())`.

### UI

**Screen.Reminders** (`navigation/Screen.kt`): `object Reminders : Screen("reminders")`. Route в NavGraph с переходами как у Theme/Language.

**SettingsScreen**: новый `ActionCard` «Уведомления» (иконка `Icons.Default.Notifications`, subtitle `settings_notifications_subtitle`), navigate → `Screen.Reminders.route`.

**RemindersViewModel** (по образцу ThemeViewModel): флоу `idleEnabled`, `idleThresholdDays`, `backupEnabled`, `backupThresholdDays` (stateIn WhileSubscribed); сеттеры пишут в DataStore и запускают одноразовый воркер.

**RemindersScreen** (по образцу LanguageScreen): топбар с BackIcon, два блока:
- Заголовок «Простой» + Switch (тумблер) + SegmentedControl 3/7/14 (активен/enabled при выключенном тумблере → segments `enabled=false`).
- Заголовок «Бекап» + Switch + SegmentedControl 14/30/60.
- SegmentedControl из коробки держит 3 сегмента (аргумент `Segment(label=...)`).

**Permission (13+)**: `rememberLauncherForActivityResult(RequestPermission())` в RemindersScreen; при включении тумблера, если `SDK >= 33 && checkSelfPermission(POST_NOTIFICATIONS) != GRANTED` → launch; в коллбеке отказ → `viewModel` возвращает тумблер в false (записать в DataStore).

### Строки (RU + EN)

`settings_notifications`, `settings_notifications_subtitle`, `reminders_section_idle`, `reminders_section_backup`, `reminders_section_idle_subtitle`, `reminders_section_backup_subtitle`, `reminder_idle_title`, `reminder_idle_text`, `reminder_empty_title`, `reminder_empty_text`, `reminder_backup_title`, `reminder_backup_text`.

### Тесты

- **ReminderPolicyTest** (JVM, чистые функции, LocalDate.toEpochDay):
  - простой: порог ровно (=), выше порога, ниже — без уведомления;
  - разовость: повторный evaluate с тем же lastTx — пусто; после новой операции — показ снова;
  - пустая БД: до порога нет, на пороге одно разовое, повтор — пусто;
  - бекап: фолбэк на firstInstall; показ на пороге; повторный показ невозможен до `backup_shown_at + threshold`; после — возможен;
  - оба тумблера выкл → `toShow = []`, флаги не меняются;
  - `idle_shown_for` обновляется только при показе.
- **UserPreferencesRepositoryTest**: дефолты новых ключей, set/get круговая.
- **BackupViewModelTest**: ctor + mock self; на success export/import `setLastBackupAt` назван.
- Проверка: `:app:compileDebugKotlin` + `:app:testDebugUnitTest`, `docs/history.md`, коммит.

## Expected Outcomes

- Пользователь получает одно напоминание о простое (и одно о пустой базе, если ни разу не записывал) + бекап-напоминание не чаще раза в порог, только когда тумблеры включены.
- Всё локально, приватность не нарушена, новые зависимости обсуждены и согласованы.

## Considered Alternatives

- **AlarmManager вместо WorkManager** — отклонено: точнее в Doze, но вручную планирование/отмена/BOOT_COMPLETED, больше edge-cases.
- **Проверка только при открытии приложения** — отклонено: простой ловится плохо, т.к. юзер как раз не открывает.
- **Пороги свободным вводом / варианты+своё** — отклонено: выбраны готовые сегменты 3-7-14 / 14-30-60.
- **Тумблер один / выкл-при-включении-переспрашивать** — отклонено: выбраны два независимых тумблера, выключены по умолчанию.

## Risks & Trade-offs

- Версии `hilt-work`/`hilt-compiler` должны согласоваться с KSP/Dagger в проекте (Dagger 2.60.1, KSP) — при конфликте кодогена фолбэк: обычный `CoroutineWorker` без `@HiltWorker` (ручная инъекция через приложение) либо отказ от Hilt в воркере.
- Замена `Configuration.Provider` — критично убрать дефолтный инициализатор из манифеста, иначе `IllegalStateException: WorkManager is already initialized`.
- Doze может отложить ежедневный воркер на часы — приемлемо для порогов 3–60 дней.
- `BackupViewModel` меняет ctor → существующие тесты требуют нового mock-аргумента.
- Тап по уведомлению при выключенном permission не приходит — гейтим через `areNotificationsEnabled()`.
- «Разово на цикл» — общее количество уведомлений в месяц не больше 2 (простой + бекап) при активных тумблерах.

## Implementation Plan

Поэтапно (TDD, коммит после каждой проверенной части):

1. Зависимости + Manifest (POST_NOTIFICATIONS, InitializationProvider remove) + `Configuration.Provider` в Application + планирование периодики.
2. DataStore ключи + DAO/Repository `getLastTransactionDate`.
3. `ReminderPolicy` + тесты (красные → зелёные).
4. `NotificationController` + `ReminderWorker`.
5. Бекап-дата в BackupViewModel + тест.
6. UI: Route, NavGraph, SettingsScreen ActionCard, RemindersScreen, RemindersViewModel, permission flow.
7. Строки RU/EN.
8. Полный прогон, docs/history.md, коммит.