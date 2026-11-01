# Деньги в минорных единицах: миграция с `Double` на `Long` (backlog 12.8)

- **Статус:** proposed (ждёт утверждения)
- **Дата:** 2026-11-01
- **Задача:** `docs/backlog.md` → 12.8 «Деньги как `Double`»
- **Протокол правок:** `docs/safe-fix.md` (Phase 1–4 на каждый шаг)

## 1. Intent

Убрать ошибку представления денег: хранить и считать суммы в целых копейках (`Long`, ×100),
а не в `Double`. Продуктовый эффект:

- восстановление из CSV больше не создаёт дубликаты операций;
- дедупликация при импорте сравнивает суммы точно, а не побитово;
- `SUM`, средние и проценты не накапливают погрешность;
- суммы месяца/цели/кешбэка совпадают с тем, что видит пользователь, до копейки.

## 2. Проблема (что ломается сегодня)

**2.1. CSV-восстановление дублирует операции из выражений.**
`evaluateExpression("100/3")` даёт `33.333333333333336`, и это значение пишется в БД без
округления. CSV экспортирует `%.2f` → `33,33`, импорт читает `33.33`. Уникальный индекс
`(date, amount, category, note)` + `INSERT OR IGNORE` видит разные ключи → вставляет вторую
строку. После восстановления из CSV у пользователя две операции и завышенные суммы.

**2.2. Дедупликация стоит на побитовом равенстве `REAL`.**
`0.1 + 0.2` и `0.3` — разные ключи. Любой путь, где сумма пришла иначе (ячейка XLSX,
CSV с другим разделителем), может не совпасть с сохранённой.

**2.3. `SUM(amount)` по `REAL` копит погрешность.**
Её маскирует формат вывода (2 знака), но внутренние сравнения и деления
(`getAverageMonthlyAmount` с `/ 3.0`, `AvailableCardCalc.perDay`, кешбэк от суммы)
работают с дрейфом.

JSON-бэкап хранит полный `Double`, поэтому восстановление из JSON точное — проблема
живёт на границе CSV/XLSX и в сравнениях.

## 3. Goals / Non-goals

**Goals**

- `transactions.amount`, `goals.targetAmount`, `goals.initialAmount` — `Long` в копейках.
- Все агрегаты DAO и DTO считают в копейках.
- Форматирование, парсинг ввода, выражения, CSV/JSON/XLSX — на границе конвертируют
  копейки ↔ рубли.
- Миграция схемы v15 → v16 без потери данных.
- Бэкапы: старые файлы читаются новым приложением, новые файлы читаются старыми
  версиями (JSON), CSV/XLSX — прежний формат.

**Non-goals**

- `cashback_entries.percent` остаётся `Double` — это процент, не деньги.
- Мультивалютность и конвертация (валюта по-прежнему только для отображения).
- Изменения UI/строк.
- `Money` value-class: Room-поддержка неочевидна, берём обычный `Long` + хелперы.
- Точность выше копейки: шкала фиксирована (×100) для всех валют.

## 4. Решение

Вариант **A**: `Long` в минорных единицах + явные имена полей (`*Minor`).

- Шкала фиксирована: `1 ₽ = 100 minor`, для всех валют (валюта — только символ).
- Хелперы конвертации и арифметики — в `:core:common` (`Money.kt`): `toMinor`, `toMajor`,
  `formatMoney`, `parseAmountEdit`.
- Форматы ввода-вывода: интерфейс остаётся в рублях (пользователь вводит и видит рубли),
  копейки — внутреннее представление.

## 5. Модель данных

### 5.1. Переименования

| Было | Стало | Где |
|---|---|---|
| `Transaction.amount: Double` | `amountMinor: Long` | entity, DAO, все экраны |
| `Goal.targetAmount: Double` | `targetAmountMinor: Long` | entity, DAO, ViewModel |
| `Goal.initialAmount: Double` | `initialAmountMinor: Long` | entity, DAO, ViewModel |
| `GoalProgress.progress: Double` | `progressMinor: Long` | DAO-проекция |
| `CategoryExpense.amount` | `amountMinor` | DAO-проекция |
| `CategoryTotalWithCount.totalAmount` | `totalAmountMinor` | DAO-проекция |
| `MonthTotalDto` / `PeriodSummaryDto` / `MonthCategoryDto` суммы | `*Minor` | `:core:presentation` |
| `AvailableCardCalc` (`income/expense/available/perDay`) | `Long` | `:core:common` |
| `NoteBuckets` суммы | `Long` | `:core:data` |
| `LauncherIconState.fromSummary(income, expense)` | `Long` | `:core:common` |

`cashback_entries.percent: Double` — без изменений.

### 5.2. Схема v16

```sql
-- transactions
CREATE TABLE transactions_new (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    amountMinor INTEGER NOT NULL,
    category TEXT NOT NULL,
    type TEXT NOT NULL,
    date INTEGER NOT NULL,
    note TEXT NOT NULL
);
INSERT INTO transactions_new (id, amountMinor, category, type, date, note)
SELECT id, CAST(ROUND(amount * 100) AS INTEGER), category, type, date, note FROM transactions;

-- после округления две записи могут стать идентичными по ключу индекса
DELETE FROM transactions_new WHERE rowid NOT IN (
    SELECT MIN(rowid) FROM transactions_new GROUP BY date, amountMinor, category, note
);

DROP TABLE transactions;
ALTER TABLE transactions_new RENAME TO transactions;

CREATE INDEX index_transactions_date ON transactions(date);
CREATE INDEX index_transactions_type ON transactions(type);
CREATE INDEX index_transactions_category ON transactions(category);
CREATE UNIQUE INDEX index_transactions_date_amount_category_note
    ON transactions(date, amountMinor, category, note);

-- goals
CREATE TABLE goals_new (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    name TEXT NOT NULL,
    keyword TEXT NOT NULL,
    targetAmountMinor INTEGER NOT NULL,
    initialAmountMinor INTEGER NOT NULL,
    iconName TEXT NOT NULL,
    colorIndex INTEGER NOT NULL
);
INSERT INTO goals_new (id, name, keyword, targetAmountMinor, initialAmountMinor, iconName, colorIndex)
SELECT id, name, keyword, CAST(ROUND(targetAmount * 100) AS INTEGER),
       CAST(ROUND(initialAmount * 100) AS INTEGER), iconName, colorIndex
FROM goals;
DROP TABLE goals;
ALTER TABLE goals_new RENAME TO goals;
```

### 5.3. FTS

`transactions_fts` — внешний контент (`content=transactions`), при пересоздании таблицы
его надо пересобрать, иначе поиск останется на старых строках:

```sql
DROP TRIGGER IF EXISTS room_fts_content_sync_transactions_fts_BEFORE_UPDATE;
DROP TRIGGER IF EXISTS room_fts_content_sync_transactions_fts_BEFORE_DELETE;
DROP TRIGGER IF EXISTS room_fts_content_sync_transactions_fts_AFTER_UPDATE;
DROP TRIGGER IF EXISTS room_fts_content_sync_transactions_fts_AFTER_INSERT;
DROP TABLE IF EXISTS transactions_fts;
-- ... пересоздание transactions из 5.2 ...
CREATE VIRTUAL TABLE transactions_fts USING fts4(
    content=`transactions`, `category`, `note`, tokenize=unicode61
);
-- 4 триггера — байт в байт как в MIGRATION_6_7
INSERT INTO transactions_fts(transactions_fts) VALUES('rebuild');
```

### 5.4. Замечания по миграции

- **minSdk 26** → SQLite без `DROP COLUMN`, поэтому только пересоздание таблиц.
- Округление в SQL (`ROUND(amount*100)`) работает с двоичным значением. Для сумм с 2
  знаками это точно; для введённых выражениями (3+ знака, напр. `2.675`) возможно
  расхождение в 1 копейку с тем, что показал бы форматтер. Принято: разовая правка,
  документируется в `history.md`.
- Дубликаты «на уровне копейки» удаляются по образцу `MIGRATION_8_9` (оставляем `MIN(rowid)`,
  то есть самую раннюю запись). Это единственное место, где миграция меняет набор строк.
- Побочно уходит индекс `index_transactions_unique`, созданный `MIGRATION_8_9`: после
  пересоздания остаётся только `index_transactions_date_amount_category_note` — имя,
  которое ожидает Room.
- Откат на старый APK после миграции невозможен (Room не понижает версию БД).

## 6. Границы форматов

### 6.1. JSON (`BackupManager`)

`formatVersion` **остаётся 2** — новые файлы читаются старыми версиями.

- Экспорт: `amount` (рубли, `Double`, для старых читателей) **и** `amountMinor` (`Long`,
  источник истины). Аналогично `targetAmount`/`targetAmountMinor`,
  `initialAmount`/`initialAmountMinor`.
- Импорт: если есть `amountMinor` — берём его; иначе (файл v1/v2 от старой версии)
  конвертируем `amount` через `BigDecimal.valueOf(...).movePointRight(2)`
  с `HALF_UP`.
- Точность обратного чтения: `Double` хранит целые до 2⁵³ ≈ 9·10¹⁵, то есть рубли с
  копейками до ~9·10¹³ — с запасом.

### 6.2. CSV (`CSVHelper`)

Формат не меняется: `%.2f` с локалью `ru` (десятичная запятая), `;` между полями.

- Экспорт: из копеек `BigDecimal.valueOf(minor, 2)` → `"33,33"`.
- Импорт: строка → `BigDecimal(text.replace(',', '.'))` → `movePointRight(2)` →
  `setScale(0, HALF_UP)` → `Long`. Нечисловое/`NaN`/`Infinity` по-прежнему уходит в `errors`.

### 6.3. XLSX (`XlsxReader` / `XlsxWriter`)

Ячейки остаются числовыми в рублях. На границе: `minor / 100.0` при записи,
`BigDecimal.valueOf(cell).movePointRight(2).setScale(0, HALF_UP)` при чтении.

## 7. Ввод и форматирование

- `evaluateExpression` **остаётся на `Double`** — это калькулятор ввода, не хранилище;
  его тесты не меняются. Конвертация результата в копейки выполняется один раз, на
  границе: `BigDecimal.valueOf(result).movePointRight(2).setScale(0, HALF_UP)`.
  `BigDecimal.valueOf` (а не `BigDecimal(double)`) важен: он идёт через десятичную
  строку, поэтому `2.675` → `2.68`, как ожидает пользователь.
- `parseAmountEdit` / `formatAmountEdit` **остаются `Double`**: ими пользуются проценты
  кешбэка (`formatPercent`, `parsePercentInput` в `CashbackCalc`) — менять их тип нельзя.
  Для денег добавляются отдельные `parseMoneyEdit(text): Long?` (та же нормализация
  разделителей, затем `BigDecimal` → копейки) и `formatMoneyEdit(minor: Long)`.
- `formatMoney(minor: Long, ...)` — `NumberFormat.format(BigDecimal.valueOf(minor, 2))`,
  знак и символ валюты как сейчас.
- `AvailableCardCalc.perDay` — копейки: `available / days` через `BigDecimal`
  с `HALF_UP`.
- Кешбэк: `percent` остаётся `Double`, денежный результат считается в копейках с
  округлением на последнем шаге (одно место — `CashbackCalc`).
- Отрицательные суммы: `DashboardDecorator` инвертирует знак у `Long` — без изменений
  по смыслу.

## 8. Затронутый код

| Слой | Файлы |
|---|---|
| `:core:data` | `Transaction.kt`, `TransactionDao.kt`, `Goal.kt`, `GoalDao.kt`, `GoalRepositoryImpl.kt`, `TransactionRepositoryImpl.kt`, `NoteBuckets.kt`, `CategoryExpense.kt`, `CategoryTotalWithCount.kt`, DTO, `FinanceDatabase.kt` (+v16) |
| `:core:common` | `FormatUtils.kt`, `AvailableCardCalc.kt`, `LauncherIconState.kt`, новый `Money.kt` |
| `:core:presentation` | `FinanceViewModel.kt`, `GoalsViewModel.kt`, `DashboardDecorator.kt`, `utils/CashbackCalc.kt`, `*ViewModel` с суммами |
| `:feature:transactions` | `AddTransaction.kt` (граница «выражение → копейки») |
| `:feature:backup` | `BackupManager.kt`, `CSVHelper.kt`, `XlsxReader.kt`, `XlsxWriter.kt` |
| `:feature:goals` / `:feature:overview` / `:feature:categories` | экраны и ячейки, принимающие суммы |
| тесты | `TransactionDaoTest`, `GoalDaoTest`, `CashbackDaoTest`, `NoteBucketsTest`, `AvailableCardCalcTest`, `FormatUtilsTest`, `BackupManagerTest`, `CSVHelperImportTest`, `Xlsx*Test`, `GoalsViewModelTest`, `FinanceViewModelTest`, `MigrationTest` |

## 9. Тесты

- **Миграция (`MigrationTest`)**: seed v15 с суммами `0.1`, `33.333333333333336`,
  `2.675`, `1234567.89`, `-0.005` → проверка копеек; две записи, становящиеся
  идентичными после округления → остаётся одна; FTS-поиск после миграции находит
  старые и новые заметки; уникальный индекс отвергает дубликат; `initialAmount`
  и `targetAmount` целей сконвертированы.
- **Round-trip**: JSON v2 (без `amountMinor`) → копейки; JSON v3-стиля (с `amountMinor`,
  но `formatVersion = 2`) читается; CSV экспорт→импорт не создаёт дубликат для суммы
  из выражения (`100/3`); XLSX round-trip.
- **Форматирование**: `formatMoney(3333)` → `33,33 ₽`; `parseAmountEdit("1 234,56")` →
  `123456`; `parseAmountEdit("2,675")` → `268`; отрицательные и ноль.
- **DAO**: `SUM` в копейках, средние за 3 месяца, суммы по категориям/периодам.

## 10. Риски

| Риск | Митигация |
|---|---|
| Миграция на реальных данных не воспроизводится тестом 1:1 | `MigrationTest` на seed-наборе + `exportSchema` → `16.json`; прогон `connectedDebugAndroidTest` |
| Округление 3+ знаков сдвигает сумму на копейку | Один раз, документируется; для 2-знаковых сумм точно |
| Удаление «копеечных» дубликатов при миграции | Только записи, неразличимые по ключу индекса; политика = `MIGRATION_8_9` |
| Массовая правка 35 файлов | Компилятор ловит все места: тип `Long` не совместим с `Double`; идём по ошибкам компиляции |
| Откат на старый APK | Явно невозможно; в `history.md` отмечаем |
| Бэкап старой версией после экспорта | `formatVersion` остаётся 2 + поле `amount` в рублях |

## 11. Порядок работ (для `writing-plans`)

1. `Money.kt` + `FormatUtils` в копейках + unit-тесты (изолированно, без схемы).
2. `:core:data`: entity/DAO/DTO/`NoteBuckets` → `Long`, миграция v16, `MigrationTest`.
3. `:core:presentation`: ViewModel'и, `DashboardDecorator`, `CashbackCalc`.
4. `:feature:*`: экраны, `AddTransaction`, бэкап (JSON/CSV/XLSX).
5. Полный прогон: unit, instrumented, `checkModuleBoundaries`, `assembleDebug`.
6. `docs/about.md`, `docs/backlog.md`, `docs/history.md`.

## 12. Acceptance criteria

- `./gradlew testDebugUnitTest` — зелёный, число тестов ≥ 481 (старые переписаны,
  новые добавлены).
- `./gradlew connectedDebugAndroidTest` — зелёный, включая миграционный тест v15→v16.
- `./gradlew checkModuleBoundaries assembleDebug` — зелёные.
- CSV-экспорт → импорт операции `100/3` не создаёт вторую строку.
- JSON старого формата (без `amountMinor`) восстанавливается с точностью до копейки.
- В `docs/history.md` есть запись с root cause, blast zone, проверками и остаточными
  рисками; `docs/backlog.md` → 12.8 `done`.
