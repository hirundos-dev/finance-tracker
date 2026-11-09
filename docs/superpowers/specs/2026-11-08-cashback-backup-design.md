# Дизайн: кешбэк и настройки в резервном копировании

Дата: 2026-11-08
Статус: на утверждении (brainstorming)

## Контекст и проблема

Сейчас бэкап покрывает транзакции, категории трат (включая пользовательские) и цели.
Кешбэк не экспортируется и не восстанавливается вообще:

- `banks`, `cashback_categories`, `cashback_entries` — пользовательские банки, категории
  и проценты остаются только на устройстве;
- очищать эти таблицы в режиме «Восстановить» нельзя: там лежат засеянные пресеты,
  а `ON DELETE CASCADE` унесёт и прошлые записи;
- настройки (тема, язык, валюта, приватность, напоминания) живут в DataStore и в бэкап
  не попадают.

Цель — сделать перенос на новое приложение полным: один JSON-файл должен содержать все
пользовательские данные, которые имеют смысл вне конкретной установки.

## Цели

- Кешбэк во всех трёх форматах: JSON, CSV, XLSX.
- Экспорт только текущего и будущих месяцев кешбэка; прошлые месяцы не нужны.
- Пользовательские банки и категории кешбэка переносятся вместе с визуалом и процентами.
- JSON v3 — «пакет переезда»: данные + кешбэк + переносимые настройки.
- Обратная совместимость: файлы JSON v1/v2, CSV без секций кешбэка и XLSX без новых
  листов читаются как раньше.

## Не-цели

- Не менять схему БД и модели Room-сущностей.
- Не переносить производные данные (FTS-индекс) и состояние установки
  (`firstInstallAt`, `lastBackupAt`, флаги показа напоминаний).
- Не добавлять новые библиотеки.
- Не делать «полный переезд» из CSV/XLSX: настройки только в JSON.

## Решения

1. **Вариант A — отдельные блоки для каждой сущности.** Банки, категории кешбэка и записи
   процентов лежат отдельно, связи — по именам (имя банка + имя категории + год + месяц).
   Так сохраняются кастомные банки/категории даже без ставок, а формат остаётся однородным
   с существующими категориями/целями. Плоская таблица (вариант B) отвергнута: дублирует
   атрибуты и теряет справочники без записей.
2. **Прошлые месяцы не трогаем.** Экспорт фильтрует записи кешбэка по
   `year * 12 + month >= текущий год * 12 + текущий месяц`. При восстановлении прошлые
   записи остаются как есть; текущие и будущие заменяются содержимым файла.
3. **Старый файл не стирает кешбэк.** Если в файле нет блока кешбэка (JSON v1/v2, старый
   CSV/XLSX), восстановление кешбэк не трогает. `null` в модели означает «в файле этого
   не было», пустой блок — «в файле это было, но записей нет».
4. **Настройки только в JSON и только при «Восстановить».** «Импорт» данные добавляет и
   ничего не удаляет, поэтому настройки не меняет.
5. **Пресеты не экспортируются.** В файл попадают только банки и категории с
   `isCustom = true`. При восстановлении недостающие имена создаются как пользовательские;
   пресеты уже засеяны миграциями.
6. **Существующие пользовательские банки/категории не перезаписываются.** Восстановление
   только создаёт недостающие по имени. Визуал существующих не меняется — это осознанное
   ограничение, чтобы не затирать правки, сделанные после экспорта.

## JSON v3

`formatVersion` поднимается до `3`. Структура дополняется двумя блоками; остальное не
меняется.

```json
{
  "formatVersion": 3,
  "exportDate": 1762560000000,
  "categories": [ ... ],
  "transactions": [ ... ],
  "goals": [ ... ],
  "cashback": {
    "banks": [
      {
        "name": "Мой банк",
        "presetKey": "",
        "colorIndex": 3,
        "logoKey": "",
        "isCustom": true
      }
    ],
    "categories": [
      {
        "name": "Моя категория",
        "presetKey": "",
        "isCustom": true,
        "iconName": "Star",
        "colorIndex": 5
      }
    ],
    "entries": [
      {
        "bank": "Мой банк",
        "category": "Моя категория",
        "percent": 5.0,
        "year": 2026,
        "month": 11
      }
    ]
  },
  "settings": {
    "themeMode": "SYSTEM",
    "languageMode": "SYSTEM",
    "currency": "RUB",
    "privacyHideEnabled": false,
    "idleRemindersEnabled": false,
    "backupRemindersEnabled": false,
    "idleThresholdDays": 7,
    "backupThresholdDays": 30
  }
}
```

Правила:

- `cashback` отсутствует в файлах v1/v2 → `BackupData.cashback = null`.
- `settings` отсутствует в файлах v1/v2 → `BackupData.settings = null`.
- Неизвестные ключи игнорируются, отсутствующие поля получают значения по умолчанию.
- `percent` — число от `0` до `100`; записи вне диапазона пропускаются.
- `year`/`month` валидируются (`month` 1..12).

## CSV

Секции добавляются **перед** `#CATEGORIES`, чтобы старые версии приложения не разбирали
их строки как транзакции или цели (старый парсер игнорирует неизвестные секции, пока
`currentSection` пуст). Заголовок файла и `sep=;` не меняются.

```text
#CASHBACK_BANKS
name;presetKey;colorIndex;logoKey;isCustom

#CASHBACK_CATEGORIES
name;presetKey;isCustom;iconName;colorIndex

#CASHBACK_ENTRIES
bank;category;percent;year;month
```

- Секции пишутся всегда, даже пустыми: так новый парсер отличает «не было секции»
  от «секция была, записей нет».
- Имена банка и категории экранируются существующим `csvEscape` (формулы, `;`, кавычки,
  перевод строки).
- `percent` пишется с запятой как десятичным разделителем (как суммы), читается и с
  запятой, и с точкой.
- Если ни одной из трёх секций нет → `cashback = null`.

## XLSX

Добавляются три листа; существующие `Categories`, `Transactions`, `Goals` не меняются.

| Лист | Колонки |
|---|---|
| `CashbackBanks` | name, presetKey, colorIndex, logoKey, isCustom |
| `CashbackCategories` | name, presetKey, isCustom, iconName, colorIndex |
| `CashbackEntries` | bank, category, percent, year, month |

- Листы пишутся всегда, даже пустыми.
- Чтение — по имени листа и заголовкам колонок, как сейчас.
- Если ни одного нового листа нет → `cashback = null`.
- Старая версия приложения новые листы просто игнорирует.

## Экспорт

1. Транзакции, категории и цели берутся как сейчас — без фильтра по месяцам.
2. Кешбэк собирается в `CashbackRepository.getBackupSnapshot(from: YearMonth)`:
   - все банки с `isCustom = true`;
   - все категории кешбэка с `isCustom = true`;
   - записи с `year * 12 + month >= from`.
3. Имена для записей подставляются из справочников по `bankId`/`categoryId`; запись без
   найденного имени пропускается (FK это и так исключает).
4. Настройки читаются из `UserPreferencesRepository` в `BackupViewModel` и передаются
   только в JSON-экспорт.

## Восстановление и импорт

| Данные | «Восстановить» | «Импорт» |
|---|---|---|
| Транзакции, категории трат, цели | заменить (как сейчас) | добавить недостающие (как сейчас) |
| Кешбэк, если блок в файле есть | удалить текущие и будущие записи, создать недостающие банки/категории, вставить записи | создать недостающие банки/категории, вставить записи с `month >= текущего`, ничего не удалять |
| Кешбэк, если блока в файле нет | не трогать | не трогать |
| Настройки | применить | не применять |

Детали восстановления кешбэка (в одной транзакции с остальными данными):

1. `DELETE FROM cashback_entries WHERE year * 12 + month >= from` (SQL-условие на
   `year > :year OR (year = :year AND month >= :month)`).
2. Для каждого банка из файла: найти по имени; если нет — вставить с `id = 0`.
   То же для категорий.
3. Для каждой записи: пропустить, если её месяц раньше `from` (защита от правленых
   файлов); найти банк и категорию по имени; если имени нет в справочнике — создать
   пользовательскую сущность с дефолтным визуалом; вставить через `upsertEntry`.
4. Пресеты и существующие пользовательские сущности не удаляются и не перезаписываются.

Режим «Импорт» переиспользует шаги 2–3 без шага 1.

`BackupRestoreRepository` расширяется:

```kotlin
suspend fun replaceAll(
    categories: List<Category>,
    transactions: List<Transaction>,
    goals: List<Goal>,
    cashback: CashbackBackupData? = null,
    cashbackFrom: YearMonth? = null
): RestoreReport

suspend fun importCashback(cashback: CashbackBackupData, from: YearMonth): Int
```

`RestoreReport` получает поле `cashbackCount`.

## Слои и компоненты

### `:core:data`

- Новый `CashbackBackupData.kt`:
  ```kotlin
  data class CashbackBackupData(
      val banks: List<Bank> = emptyList(),
      val categories: List<CashbackCategory> = emptyList(),
      val entries: List<CashbackBackupEntry> = emptyList()
  )

  data class CashbackBackupEntry(
      val bankName: String,
      val categoryName: String,
      val percent: Double,
      val year: Int,
      val month: Int
  )
  ```
- `CashbackDao`: `getAllBanksOnce()`, `getAllCategoriesOnce()`, `getEntriesFrom(year, month)`,
  `deleteEntriesFrom(year, month)`.
- `CashbackRepository(+Impl)`: `getBackupSnapshot(from: YearMonth): CashbackBackupData`.
- `BackupRestoreRepository(+Impl)`: новые параметры `replaceAll` и `importCashback`;
  реализация получает `CashbackDao` через DI.
- `di/AppModule.kt`: `CashbackDao` в конструктор `BackupRestoreRepositoryImpl`.

### `:feature:backup`

- `BackupData` расширяется полями `cashback: CashbackBackupData? = null` и
  `settings: BackupSettings? = null`; существующие конструкторы с `errors` не ломаются.
- Новый `BackupSettings` (все поля nullable): `themeMode`, `languageMode`, `currency`,
  `privacyHideEnabled`, `idleRemindersEnabled`, `backupRemindersEnabled`,
  `idleThresholdDays`, `backupThresholdDays`.
- `BackupManager`: `FORMAT_VERSION = 3`, запись/чтение `cashback` и `settings`.
- `CSVHelper`, `XlsxWriter`, `XlsxReader`: новые секции/листы и парсинг.
- `BackupViewModel`:
  - инжектит `CashbackRepository` и `AppLocaleManager`;
  - экспорт JSON собирает кешбэк и настройки;
  - `restoreAll` передаёт `cashback` и `YearMonth.now()` в `replaceAll`, затем применяет
    настройки (язык — через `AppLocaleManager`, остальное — через
    `UserPreferencesRepository`);
  - `importAll` вызывает `importCashback` и не трогает настройки;
  - при `cashbackCount > 0` показывает отдельный snackbar «Кешбэк: N записей».
- `res/values{,-en}/strings.xml`: строка счётчика кешбэка.

## Совместимость

- JSON v1/v2: читаются, `cashback`/`settings` = `null`, кешбэк и настройки не трогаются.
- CSV без секций кешбэка: читается, `cashback = null`.
- XLSX с тремя листами: читается, `cashback = null`.
- Старые версии приложения новый JSON v3 не прочтут — ожидаемо, как и с новым XLSX.
- Схема БД не меняется, миграции не нужны.

## Тестирование

JVM:

- JSON: round-trip v3 (банки, категории, записи, настройки); v1/v2 → `cashback == null`
  и `settings == null`; версия > 3 отвергается; процент вне 0..100 пропускается.
- CSV: round-trip секций; пустые секции → `cashback != null` с пустыми списками;
  отсутствие секций → `null`; имена с `;`, кавычками и переводом строки; `percent` с
  запятой и точкой.
- XLSX: round-trip новых листов; файл с тремя листами → `cashback == null`.
- `CashbackRepositoryImpl.getBackupSnapshot`: фильтр прошлых месяцев, только `isCustom`,
  подстановка имён.
- `BackupRestoreRepositoryImpl` (fake DAO): восстановление удаляет только текущие и
  будущие записи; `cashback == null` ничего не трогает; недостающие сущности создаются;
  импорт не удаляет.
- `BackupViewModelTest`: экспорт JSON передаёт кешбэк и настройки; восстановление
  применяет настройки; импорт — нет; счётчик кешбэка в событии.

Ручная проверка:

1. Экспорт JSON → проверить `formatVersion: 3`, блоки `cashback` и `settings`.
2. Изменить месяц записи кешбэка на прошлый в БД (или взять старый файл) → экспорт
   не содержит прошлую запись.
3. «Восстановить» из JSON v3 на чистой установке → банки, категории, проценты, тема,
   язык и валюта на месте.
4. «Восстановить» из JSON v2 → кешбэк и настройки не изменились.

## Риски

- **Неатомарные настройки.** DataStore пишется после коммита Room-транзакции. Если запись
  настроек упадёт, данные восстановятся, а настройки — нет. Ошибка логируется, данные
  считаются приоритетными.
- **Смена языка на лету.** `AppLocaleManager` обновляет `Locale.setDefault`, но уже
  отрисованные строки могут не перерисоваться до перезапуска. Поведение совпадает с
  существующим экраном выбора языка.
- **Восстановление на более новую дату.** Файл, экспортированный раньше, может содержать
  месяцы, которые к моменту восстановления уже прошли; такие записи пропускаются — это
  соответствует правилу «прошлые месяцы не нужны».
- **Потеря визуала существующих кастомных сущностей.** Если после экспорта пользователь
  поменял иконку/цвет, восстановление их не откатит. Осознанно: не затираем более
  свежие правки.
- **CSV и старые версии.** Новые секции стоят первыми, чтобы старый парсер их игнорировал;
  порядок закреплён тестом.

## Затрагиваемые файлы

Новые:

- `core/data/src/main/java/com/example/marle/data/CashbackBackupData.kt`
- тесты: `CashbackBackupTest`, `BackupRestoreRepositoryTest`

Изменяемые:

- `core/data/.../CashbackDao.kt`, `CashbackRepository.kt`, `CashbackRepositoryImpl.kt`
- `core/data/.../BackupRestoreRepository.kt`, `BackupRestoreRepositoryImpl.kt`
- `core/data/.../di/AppModule.kt`
- `feature/backup/.../BackupManager.kt`, `CSVHelper.kt`, `XlsxWriter.kt`, `XlsxReader.kt`,
  `BackupViewModel.kt`
- `feature/backup/src/main/res/values/strings.xml`, `values-en/strings.xml`
- тесты `BackupManagerImportTest.kt`, `CSVHelperTest.kt`, `XlsxRoundTripTest.kt`,
  `BackupViewModelTest.kt`
- `docs/history.md`
