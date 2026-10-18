### 2026-10-18 — feat: компонент аватара банка

| | |
|---|---|
| 🔍 Root Cause | Задача фичи кешбэка (план, задача 6): виджет и экран показывают, у каких банков какой кешбэк — нужен кружок банка (логотип/буква) и стопка кружков с нахлёстом; переиспользовать `Avatar` напрямую нельзя, он не умеет стопку, а ширина `Row` = `n × size` ломает макет. |
| 🔧 Fix | **1)** `ui/components/BankAvatar.kt` — `BankAvatar(bank, size, modifier)`: обёртка над существующим `Avatar` (первая буква названия, цвет банка из `availableColors[colorIndex % size]`, белая буква); резолвер логотипа всегда `null` (ассеты — фаза 4), вынесен отдельной приватной функцией. **2)** `BankAvatarStack(banks, size, overlap, modifier, maxAvatars = 4)` — кастомный `Layout`: измеряет кружки фиксированным размером, раскладывает по `x = i × (size − overlap)`, ширину считает `bankStackWidthPx` (для пустого списка — 0), при переполнении добавляет кружок-бейдж «+N» (`backgroundSurface03`, `caption`, `textSoft`); отрисовка справа-налево, чтобы левый кружок был поверх. Обводку не рисуем (решение спеки). |
| 📡 Blast Zone | Новый файл, ничего не изменено. `CashbackCalc.bankStackWidthPx`/`avatarOverflowCount` (задача 2) переиспользованы как есть. |
| ⚠️ Risks | При `overlap >= size` шаг станет ≤ 0 — компонент не защищает от такого вызова; вызывающие передают `overlap < size` (20/8 и 32/12 в макете). Логотипы появятся в фазе 4 — точка расширения одна (`bankLogoResOrNull`). |
| ✅ How to Verify | `compileDebugKotlin` → BUILD SUCCESSFUL. Визуально: чипс виджета и карточка экрана показывают кружки с буквами и «+N» при >4 банках (проверка в задачах 7–9). |

### 2026-10-18 — feat: ViewModel кешбэка и DI

| | |
|---|---|
| 🔍 Root Cause | Задача фичи кешбэка (план, задача 5): виджет на бета-обзоре и экран кешбэка должны делить одно состояние (месяц, банки, категории), а DI не мог собрать `CashbackViewModel` — провайдеры DAO/репозитория не были подключены. |
| 🔧 Fix | **1)** `viewmodels/CashbackViewModel.kt` — `@HiltViewModel` с `CategoryPercent`; `currentGroups` строится из `cashbackPeriod(0)` и не зависит от выбранного сегмента (Review Focus 4), `selectedGroups` — `flatMapLatest` по `monthOffset` (0/1); `banks`/`categories` из репозитория; `selectMonth`, `saveEntries` (маппинг в `CashbackEntry` выбранного месяца, пустой список = очистка месяца банка), `addCustomBank`/`addCustomCategory` (пустое имя игнорируется), `deleteBank`/`deleteCategory` (SUCCESS-снакбар), `onError` → ERROR-снакбар. **2)** `di/AppModule.kt` — провайдеры `provideCashbackDao` и `provideCashbackRepository` (задача 4 их не подключала из-за KSP-порядка; сейчас сборка проходит). **3)** Строки `cashback_*` (title, вкладки, добавление, сохранение, банк/категория добавлены/существуют/удалены) в обеих локалях. **4)** TDD: `CashbackViewModelTest` — 8 тестов (текущий месяц на старте, переключение сегмента на будущий, изоляция месяца виджета, запись выбранного месяца, очистка пустым списком, пустое имя, цвет своего банка, ERROR-снакбар). |
| 📡 Blast Zone | Новые: VM + тест; изменены `di/AppModule.kt` (только добавлены провайдеры), `res/values/strings.xml`, `res/values-en/strings.xml` (только новые ключи `cashback_*`). Существующие VM/экраны/строки не тронуты. |
| ⚠️ Risks | `currentGroups` в виджете привязан к периоду, вычисленному при создании VM: если приложение живёт через границу месяца, виджет останется на старом месяце до пересоздания VM (для офлайн-приложения приемлемо). В тесте «текущего месяца» зафиксировано `distinct()`-сравнение периодов: `WhileSubscribed(5000)` при перезапуске подписки может запросить тот же период повторно — поведение чтения не меняет. |
| ✅ How to Verify | `testDebugUnitTest` → BUILD SUCCESSFUL (`CashbackViewModelTest` 8/8). `compileDebugKotlin` → SUCCESS. |

### 2026-10-18 — feat: DAO и репозиторий кешбэка

| | |
|---|---|
| 🔍 Root Cause | Задача фичи кешбэка (план, задача 4): нужен DAO и репозиторий по образцу `CategoryDao`/`CategoryRepository`, чтобы `CashbackViewModel` мог читать/писать кешбэк, а DI — провайдить зависимости. Тесты DAO обязательны. |
| 🔧 Fix | **1)** `data/CashbackDao.kt` — DAO: `observeEntries(year,month)` с JOIN банков/категорий (проекция `CashbackEntryRow` с `@Embedded(prefix=...)`), `observeBanks`/`observeCategories` (`isCustom ASC, name ASC`), `insertBank`/`insertCategory` (`IGNORE`), `findBankByName`/`findCategoryByName`, `upsertEntry` (`REPLACE`), `deleteBankMonth`/`deleteBank`/`deleteCategory`, `@Transaction replaceBankMonth(...)`. **2)** `data/CashbackRepository.kt` + `data/CashbackRepositoryImpl.kt` — интерфейс/реализация с `onError: SharedFlow<Unit>`, потоковые чтения через `catchDbErrors`, записи через `runCatching` (по образцу `CategoryRepositoryImpl`); `addCustomBank`/`addCustomCategory` возвращают существующий id при конфликте по имени, игнорируют пустое имя. **3)** `data/FinanceDatabase` — добавлен `abstract fun cashbackDao(): CashbackDao`. **4)** TDD: `CashbackDaoTest` (11 тестов) — JOIN, фильтрация по месяцу, upsert-идемпотентность, replaceBankMonth, каскады удаления, IGNORE-дубликат имени, порядок «пресеты перед кастомными». |
| 📡 Blast Zone | 5 новых/изменённых файлов (DAO, репозиторий, impl, тест, БД). Код транзакций/категорий не тронут. Провайдеры Hilt для DAO/репозитория временно не добавлялись (разблокировка компиляции) — будут подключены при внедрении VM. |
| ⚠️ Risks | `replaceBankMonth` делает delete + upsert в транзакции; для типичного ввода (мало категорий по банку) норм. Обработка ошибок соответствует существующим репозиториям. |
| ✅ How to Verify | `testDebugUnitTest` → BUILD SUCCESSFUL (457+ тестов, включая юнит-тесты логики). `connectedDebugAndroidTest` → BUILD SUCCESSFUL (75/75), `CashbackDaoTest` 11/11 зелёные. `compileDebugKotlin` → SUCCESS. |
