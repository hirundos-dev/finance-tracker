# Дизайн: Кешбэк — виджет на бета-обзоре и экран выбора кешбэка

Дата: 2026-10-18
Статус: утверждён (brainstorming)
Источник: Figma `Page 1` — виджет `Frame 206` (60:85), экран «Слайд 104» (60:863)

## Контекст и проблема

Приложение считает доходы и расходы, но не помогает решить, **какой картой платить**:
у каждого банка кешбэк месяца привязан к своим категориям с разными процентами,
и держать это в голове тяжело. Нужен раздел «Кешбэк»: записать по банкам
«категория → процент» на текущий и следующий месяц и видеть сводку прямо
на бета-обзоре.

Ориентир — CashMap (https://apps.apple.com/by/app/cashmap/id6766790905):
список категорий месяца, где видно, какой банк сколько даёт.

Область: только локальные данные, офлайн, без сетевых запросов.
Прошлые месяцы в UI не показываются.

## Референс из Figma — что задано макетом

### Виджет `Frame 206` (60:85) — секция на бета-экране

- 360×140, `VERTICAL`, gap 8, padding H16, **без фона и без радиуса** —
  это не карточка (в отличие от «Доступно»), а полноширинная секция поверх фона
  экрана. Разделение — только отступом.
- Заголовок «Кешбэк»: 21px SF Pro Display Semibold, fill ≈ `#35373B`, высота 28.
- Ниже облако чипсов высотой 104 ≈ 3 ряда (в макете чипсы уложены в один
  `HORIZONTAL`-фрейм 328 шириной, т.е. фактически с переносом), gap 4.
  Чипс: фон `#E6E6E6`, радиус 12, padding L12 R8 T6 B6, высота 32, внутри
  gap 4 (текст → стопка логотипов). Текст 12px Onest SemiBold (≈ `#1C1C21`).
  Чипсы в макете: «Красота», «Рестораны и кафе», «Медицина», «Продукты»,
  «Спортивные товары», «Все траты».
- В каждом чипсе — стопка логотипов банков: `Ellipse` 20×20, нахлёст −8
  (ширина стопки = 20 + (n−1)·12), картинки (IMAGE fill, реальные логотипы).
- Процентов, месяца и кнопки добавления в виджете макета нет.
- Вопрос при реализации: нужна ли всё-таки карточка-подложка (как у «Доступно»)
  или секция на фоне экрана, как в макете. По умолчанию — как в макете.

### Экран «Слайд 104» (60:863) — открывается тапом по виджету

- 360×800; топбар: «Кешбэк» (28 SemiBold) + назад.
- Сегмент-контрол 329×48 (обёртка `Radius.full`, padding 4, фон `#E9EBEC`):
  сегменты **«Текущий» / «Будущий»** (14 Medium).
- Список карточек категорий: белые, радиус 16, padding 16; слева колонка
  (название 16 SemiBold `#35373B`, ниже подпись 14 Regular `#606B7E`),
  справа — стопка логотипов банков 40×40 с нахлёстом −16.
- Варианты подписи в макете: `Т-банк 5%, ВТБ 5%, Сбербанк 5%, Озон`
  (первая карточка) и просто `5%` (остальные три — заглушки с одинаковым
  текстом «Рестораны и кафе 5%»; считаем заглушкой, см. «Открытые вопросы»).

## Решения (утверждены в brainstorming)

1. Пишем **банк + категория + процент**; запись месячная (год + месяц).
2. Храним **текущий и следующий** месяц (сегменты «Текущий/Будущий»);
   истории прошлых месяцев нет.
3. Категории кешбэка — **свой справочник**, независимый от категорий трат:
   преднастроенный список + свои.
4. Банки — **преднастроенный набор с логотипами** + «свой банк» (название + цвет).
5. Ввод — **«+» на экране «Кешбэк»**: выбрать банк → категории с процентами;
   запись попадает в месяц активного сегмента.
6. Архитектура — **Room-подсистема** (вариант A): сущности, DAO, репозиторий,
   `CashbackViewModel`. Не DataStore/JSON и не инлайн-ввод.
7. Логотипы банков — свободные версии с Wikimedia Commons; где не найдём —
   кружок цвета банка с первой буквой (`BankAvatar`).
8. Бэкап/экспорт, история месяцев, OCR скриншотов — **вне объёма** этой работы.

## Модель данных

БД `12 → 13`, три таблицы.

| Таблица | Поля | Ключи и индексы |
|---|---|---|
| `banks` | `id: Long`, `name: String`, `presetKey: String`, `colorIndex: Int`, `logoKey: String`, `isCustom: Boolean` | unique(`name`) |
| `cashback_categories` | `id: Long`, `name: String`, `presetKey: String`, `isCustom: Boolean` | unique(`name`) |
| `cashback_entries` | `id: Long`, `bankId: Long`, `categoryId: Long`, `percent: Double`, `year: Int`, `month: Int` | unique(`bankId`,`categoryId`,`year`,`month`), index(`year`,`month`), FK → `banks`/`cashback_categories` с `CASCADE` |

```kotlin
@Stable
@Entity(tableName = "banks", indices = [Index(value = ["name"], unique = true)])
data class Bank(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val presetKey: String = "",
    val colorIndex: Int = 0,
    val logoKey: String = "",
    val isCustom: Boolean = false
)

@Stable
@Entity(tableName = "cashback_categories", indices = [Index(value = ["name"], unique = true)])
data class CashbackCategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val presetKey: String = "",
    val isCustom: Boolean = false
)

@Stable
@Entity(
    tableName = "cashback_entries",
    foreignKeys = [
        ForeignKey(entity = Bank::class, parentColumns = ["id"], childColumns = ["bankId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CashbackCategory::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["bankId", "categoryId", "year", "month"], unique = true), Index(value = ["year", "month"])]
)
data class CashbackEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankId: Long,
    val categoryId: Long,
    val percent: Double,
    val year: Int,
    val month: Int
)
```

Правила модели:

- `month` — **0..11**, как везде в проекте (`MonthSummary.month`, `getMonthNamePrepositional`).
- `percent` — `Double`, допустимо 0..100 (в т.ч. дробные: 1,5 %).
- `presetKey` непустой только у преднастроек: по нему UI берёт локализованное
  имя из `strings.xml`; у своих записей имя показывается как есть.
- `logoKey` — ключ ассета (`logo_tbank` и т.п.); пусто → `BankAvatar` рисует
  кружок цвета банка с первой буквой названия.
- `colorIndex` — индекс в существующей палитре проекта (как `Category.colorIndex`),
  отдельной палитры банков не заводим.
- «Мои банки» отдельной сущностью не храним: банк считается используемым,
  если на него есть записи (`cashback_entries`).
- Логотип: если у банка `logoKey` есть в ресурсах — картинка, иначе фолбэк.

## Миграция БД и засев преднастроек

- `FinanceDatabase`: `version = 13`, `entities += Bank, CashbackCategory, CashbackEntry`.
- `MIGRATION_12_13`: `CREATE TABLE`/`CREATE INDEX` для трёх таблиц +
  `INSERT OR IGNORE` преднастроек (для тех, кто обновляется).
- `AppModule.provideDatabase`: миграция добавляется в `.addMigrations(...)`;
  засев для чистой установки — в `onCreate`-колбэк (рядом с `seedDefaultCategory`).
- `app/schemas/com.example.marle.data.FinanceDatabase/13.json` коммитится.
- `MigrationTest` дополняется переходом 12→13.

Преднастроенные банки (`cashback/bankPresets`), ~8–10 записей:
Т-Банк, Сбербанк, ВТБ, Альфа-Банк, Газпромбанк, Ozon Банк, Яндекс Пэй, Точка,
Райффайзен, Совкомбанк. `presetKey` = `tbank|sberbank|vtb|alfa|gazprom|ozon|yandex_pay|tochka|raiffeisen|sovcom`,
`logoKey` = `logo_<presetKey>` (ассеты — фаза 4), `colorIndex` — из палитры проекта.

Преднастроенные категории (`cashback_categoryPresets`), 11 записей
(`presetKey` → ru / en):

| presetKey | ru | en |
|---|---|---|
| `groceries` | Продукты | Groceries |
| `cafe` | Рестораны и кафе | Restaurants & cafés |
| `beauty` | Красота | Beauty |
| `medicine` | Медицина | Health |
| `sport` | Спортивные товары | Sports goods |
| `fuel` | АЗС | Fuel |
| `transport` | Транспорт | Transport |
| `entertainment` | Развлечения | Entertainment |
| `clothes` | Одежда | Clothes |
| `supermarkets` | Супермаркеты | Supermarkets |
| `all_spending` | Все траты | All spending |

Имена банков не переводятся — это бренды, одинаковые в ru и en.

## Слой доступа

### `CashbackDao` (по образцу существующих DAO)

- `observeEntries(year: Int, month: Int): Flow<List<CashbackEntryRow>>` —
  JOIN записей с банками и категориями (плоские строки для группировки в Kotlin,
  как `MonthTotalDto`/`PeriodSummaryDto` в проекте);
- `observeBanks(): Flow<List<Bank>>`, `observeCategories(): Flow<List<CashbackCategory>>`;
- `upsertEntry(...)` — конфликт по unique-ключу → замена (обновление процента,
  а не дубль);
- `deleteEntry(id: Long)`, `updatePercent(id: Long, percent: Double)`;
- `insertBank(...): Long`, `insertCategory(...): Long` (при конфликте имени —
  возврат существующего id через `INSERT OR IGNORE` + `findBankByName/findCategoryByName`);
- `deleteBank(id)`, `deleteCategory(id)` (нужно только для своих записей).

### `CashbackRepository` + `CashbackRepositoryImpl`

Интерфейс/реализация по образцу `CategoryRepository`/`CategoryRepositoryImpl`;
в `AppModule` добавляются `provideCashbackDao` и `provideCashbackRepository`.
Репозиторий не содержит логики представления: только чтение/запись и вызов
чистых функций группировки.

### Чистые функции (ядро, TDD)

Типы (в `cashback/CashbackModels.kt`):

```kotlin
data class CashbackPeriod(val year: Int, val month: Int)          // month 0..11
data class CashbackEntryRow(                                       // плоская строка JOIN'а
    val bank: Bank,
    val category: CashbackCategory,
    val percent: Double
)
data class BankPercent(val bank: Bank, val percent: Double)
data class CashbackGroup(val category: CashbackCategory, val banks: List<BankPercent>)
data class CategoryPercent(val categoryId: Long, val percent: Double)   // вход формы ввода
```

- `cashbackPeriod(offset: Int, today: LocalDate): CashbackPeriod` →
  `CashbackPeriod(year, month)` для offset 0 (текущий) и 1 (следующий),
  с корректным переходом декабрь → январь;
- `buildCashbackGroups(rows: List<CashbackEntryRow>): List<CashbackGroup>`,
  где `CashbackGroup(category, banks: List<BankPercent>)` — одна и та же
  группировка используется и виджетом (чипсы), и экраном (карточки);
- `formatPercent(value: Double): String` — `5.0 → "5%"`, `1.5 → "1,5%"` (по локали);
- `normalizePercentInput(raw: String): Double?` — принимает `1,5` и `1.5`,
  возвращает `null` вне 0..100.

### `CashbackViewModel` (`@HiltViewModel`)

- Состояние: `monthOffset: StateFlow<Int>` (0 — Текущий, 1 — Будущий),
  `groups: StateFlow<List<CashbackGroup>>` (через `flatMapLatest` по offset),
  `banks`, `categories`; действия:
  `saveEntries(bankId, List<CategoryPercent>, monthOffset)` — пачка в одной
  транзакции; `addCustomBank(name, colorIndex)`, `addCustomCategory(name)`,
  `deleteEntry(id)`, `updatePercent(id, percent)`.
- Ошибки — через существующий `UiEvent`/Snackbar-паттерн проекта.
- Создаётся и передаётся по тому же паттерну, что остальные VM
  (`MainActivity` → `MarleApp` → `MarleNavGraph`).

## UI

### Виджет на бета-экране (`OverviewBetaScreen`)

- Секция «Кешбэк» следующей после «Доступно»: заголовок + облако чипсов
  (`FlowRow`), чипс = название категории + `BankAvatarStack` (20dp, нахлёст −8),
  фон/радиус чипса — по макету, но токенами темы.
- Данные — только **текущий месяц**; `CashbackViewModel`.
- Вся секция кликабельна (`role = Role.Button`) → `navigate(Screen.Cashback.route)`.
- Пустой месяц: секция **не прячется**, показываем подсказку
  «Настройте кешбэк» — иначе фичу не найти.
- Цвета: ближайшие токены темы; если подходящего токена нет
  (фон чипса `#E6E6E6` из макета) — локальная константа с пометкой
  `// ponytail:` и апгрейдом до `SemanticColors`, как в карточке «Доступно».
  Хардкод light-цветов «в лоб» не переносим: в тёмной теме он развалится.

### `CashbackScreen` (route `cashback`)

- `CustomNavigationBar(title = «Кешбэк», leftIcon = BackIcon,
  rightIcon1 = «+» → add_cashback)`.
- `SegmentedControl(listOf(Segment(«Текущий»), Segment(«Будущий»)))`;
  выбранный индекс = `monthOffset`.
- `LazyColumn` карточек: категория (16 SemiBold) + подпись
  `Т-банк 5%, ВТБ 5%, Сбербанк 5%, Ozon` (14 Regular, `maxLines = 2`,
  `overflow = Ellipsis`) + `BankAvatarStack` 40dp, нахлёст −16.
- Пустое состояние: «Пока ничего не добавлено» + кнопка перехода к вводу.
- Таббара нет (как у `AddCategory`: `OverviewBeta`/`cashback` не в `mainRoutes`).

### `AddCashbackScreen` (route `add_cashback`) — один экран, без визарда

- Верх — выбор банка: преднастроенные + «Свой банк» (диалог: название + цвет
  из палитры).
- Ниже — категории с полями процента: преднастроенные + «Своя категория»
  (диалог: название). Числовая клавиатура, `normalizePercentInput`.
- Месяц берётся из активного сегмента экрана «Кешбэк» (подпись «Текущий/Будущий»).
- **Тот же экран — и управление**: выбрав банк, видно и правится его записи
  за месяц (правка/удаление без отдельного UI, которого нет в макете).
- Сохранение → назад + Snackbar.

### Обвязка навигации

- `Screen.kt`: `object Cashback : Screen("cashback")`, `object AddCashback : Screen("add_cashback")`.
- `NavGraph.kt`: два `composable(...)` (переходы — как у `OverviewBeta`/`AddCategory`),
  `CashbackViewModel` добавляется в параметры `MarleNavGraph` и прокидывается
  из `MarleApp`/`MainActivity` по существующему паттерну.
- Таббара на обоих экранах нет: `MarleApp` показывает `MainNavigationBar`
  только для `mainRoutes` (`Overview`, `Settings`).

### Компонент `BankAvatar` / `BankAvatarStack`

- `BankAvatar(bank, size)`: если `logoKey` есть в ресурсах — картинка,
  иначе кружок цвета банка с первой буквой названия.
- `BankAvatarStack(banks, size, overlap = size * 0.4f)` — нахлёст −8 при 20dp
  и −16 при 40dp (по макету); обводка цветом фона для разделения стопки.

## i18n

- Все подписи — ru (`values/`) и en (`values-en/`): «Кешбэк», «Текущий»,
  «Будущий», «Добавить», «Свой банк», «Своя категория», пустые состояния,
  подсказка виджета.
- Преднастроенные **категории** переводятся через `presetKey` →
  `cashback_category_<key>` (таблица выше).
- Преднастроенные **банки** не переводятся (бренды).
- Числа/проценты — через локаль (`1,5` в ru, `1.5` в en).

## Края и правила

| Случай | Правило |
|---|---|
| Декабрь → январь | `cashbackPeriod` считает год+месяц, не только месяц |
| Пустой месяц | виджет показывает подсказку, экран — пустое состояние |
| Повтор «банк + категория + месяц» | обновляет процент (unique-индекс), не дублирует |
| Удаление своего банка/категории | `CASCADE` уносит его записи |
| Дубль имени своего банка/категории | переиспользуем существующую запись |
| 0 % | допустимо |
| Ввод `1,5` / `1.5` | `normalizePercentInput`, вне 0..100 — ошибка поля |
| «Все траты» | обычная категория, без особой логики |
| Прошлые месяцы | лежат в БД, в UI не показываются |

## Тестирование

- Чистые функции — unit (TDD): группировка, `cashbackPeriod` (в т.ч. декабрь),
  `formatPercent`/`normalizePercentInput`, дедуп по unique-ключу.
- DAO — instrumented (как у остальных DAO).
- Миграция 12→13 — `MigrationTest` + схема `13.json` в репозитории.
- `CashbackViewModel` — unit с фейковым репозиторием (как `CategoriesViewModelTest`).
- Перед коммитом: `./gradlew testDebugUnitTest` и `:app:compileDebugKotlin`.

## Фазы

1. Данные: сущности, DAO, репозиторий, миграция 12→13, засев, чистые функции,
   тесты.
2. `CashbackViewModel` + экран «Кешбэк» + экран ввода.
3. Виджет на бета-экране + навигация + пустое состояние.
4. Отдельно: логотипы банков (ассеты), бэкап/экспорт, история месяцев.

Каждая фаза — отдельный проверяемый коммит по `docs/safe-fix.md`.

## Не входит в объём

- Экспорт/импорт кешбэка в бэкап.
- История прошлых месяцев, аналитика «сколько накопилось».
- OCR скриншотов кешбэка банка (как в CashMap).
- Логотипы банков как ассеты — фаза 4 (до неё работает фолбэк «цвет + буква»).
- Приватность (маскировка сумм) — не применима: в UI проценты, а не суммы.

## Открытые вопросы

1. **Подпись карточки категории**: берём вариант первой карточки мока
   (`Банк 5%, Банк 5%…`, `maxLines = 2`); вариант «просто `5%`» считаем
   заглушкой. При реализации — подтвердить на устройстве, что длинные строки
   не ломают компоновку.
2. **Порядок сортировки**: виджет — по убыванию максимального процента
   (сверху самое выгодное), экран — по алфавиту; либо везде одинаково.
   Решается на этапе реализации (проверяемо на устройстве).
3. **Обводка в `BankAvatarStack`** — цвет/толщина по макету уточняется
   при реализации.
