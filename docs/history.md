### 2026-10-18 — fix: тексты кешбэка по правилам русской UI-типографики

| | |
|---|---|
| 🔍 Root Cause | Ревью новых строк кешбэка по скилу `sasha` нашло два расхождения с уже принятыми в проекте текстами: сообщения о дубле названия (`cashback_bank_exists`, `cashback_category_exists`) не говорили, что делать дальше, хотя существующий аналог `category_exists` заканчивается «Измените название»; диапазон в подсказке поля процента был написан слитным тире (`0–100`), тогда как справочник типографики требует среднее тире с пробелами (как в `25 – 27 сентября`). |
| 🔧 Fix | В обеих локалях: к `cashback_bank_exists`/`cashback_category_exists` добавлено «Измените название» / «Change the name» (согласовано с `category_exists`); `cashback_percent_error` → `0 – 100`. Тексты диалогов удаления оставлены без изменений — они совпадают с конвенцией проекта (пассив + точка, как в `category_delete_dialog_message`). |
| 📡 Blast Zone | Затронуты только `values/strings.xml` и `values-en/strings.xml`; идентификаторы строк не менялись, код (`CashbackViewModel`, `AddCashbackScreen`) использует те же `R.string.*`. |
| ⚠️ Risks | Подсказка `0 – 100` стала на 2 символа шире — в поле 96.dp может переноситься на вторую строку. Не проверял (для этого нужен взгляд на экран при вводе невалидного значения). |
| ✅ How to Verify | `compileDebugKotlin` → BUILD SUCCESSFUL; на устройстве: добавить банк с существующим названием — снэкбар содержит «Измените название»; ввести `150` в поле процента — подсказка `0 – 100`. |

### 2026-10-18 — feat: виджет кешбэка на бета-обзоре

| | |
|---|---|
| 🔍 Root Cause | Задача фичи кешбэка (план, задача 9): пользователь должен видеть подсказку «какой картой платить» прямо на бета-обзоре — секции виджета под карточкой «Доступно» не было, а без неё вся подсистема кешбэка невидима. |
| 🔧 Fix | **1)** `screens/OverviewBetaScreen.kt` — сигнатура получила `cashbackViewModel`; контент под карточкой «Доступно» стал `Column` с `verticalScroll` и `spacedBy(Spacing.md)`; секция `CashbackSection`: заголовок «Кешбэк» (`h3`, `textDefault`), `BarCloud` чипсов в порядке `sortGroupsByBestPercent` (самая выгодная категория первой), вся секция кликабельна (`Role.Button`, без ripple) → экран кешбэка. Чипс: `Row` с фоном `#E6E6E6` (`ChipBackground`, локальный `private val` + `ponytail`-комментарий), текст `#1C1C21` (`ChipText`), `padding(start = ms, end = sm, top/bottom = 6.dp)`, справа `BankAvatarStack(20.dp, overlap 8.dp, max 3)`. Данные — `cashbackViewModel.currentGroups` (**Review Focus 4**: виджет всегда про текущий месяц, что бы ни выбрал пользователь на экране). **2)** Пустое состояние — текст «Настройте кешбэк» (`body2`, `textSoft`); пока `currentGroups == null` (загрузка) — секция не рисуется, чтобы не мигать пустотой. **3)** `NavGraph` — проброс `cashbackViewModel` в `composable(Screen.OverviewBeta.route)`. **4)** Строка `cashback_widget_empty` в обеих локалях. |
| 📡 Blast Zone | Изменены только `OverviewBetaScreen.kt`, `NavGraph.kt` (один параметр) и строки. Карточка «Доступно» (`OverviewAvailableCard`) не тронута — она просто переехала внутрь `Column`; остальные экраны, VM и маршруты не затронуты. |
| ⚠️ Risks | Чипсы длинных названий категорий переносятся `FlowRow` на следующую строку — при большом числе категорий секция станет высокой, но экран скроллится. Логотипы в чипсах — буквы в кружках (ассеты — фаза 4). Идентификатор ключа чипса не задан (`key` нет) — при изменении набора Compose сопоставляет чипсы по позиции; для FlowRow с разным набором текстов допустимо. |
| ✅ How to Verify | `compileDebugKotlin` → BUILD SUCCESSFUL; `testDebugUnitTest` → PASS. На устройстве: Настройки → «Бета-обзор» — под карточкой секция «Кешбэк»; после добавления записи чипсы появляются; тап открывает экран кешбэка; после переключения на экране на «Будущий» и возврата виджет по-прежнему показывает текущий месяц. |

### 2026-10-18 — feat: экран ввода кешбэка

| | |
|---|---|
| 🔍 Root Cause | Задача фичи кешбэка (план, задача 8): пользователю негде ввести, какой процент даёт банк по категориям; экрана ввода и маршрута `add_cashback` не было, а без зарегистрированного маршрута «+» вёл бы в никуда. |
| 🔧 Fix | **1)** `screens/AddCashbackScreen.kt` — топбар с `BackIcon`; список банков строками (выбранный подсвечен `backgroundSurface03`, у `isCustom` — `DeleteIcon` с подтверждением в `ModalCard`); строка «＋ Добавить банк» → `ModalCard` с `AppTextField` + выбор цвета из `availableColors` (`BarCloud` кружков) → `addCustomBank`; после выбора банка — строки категорий с полем процента (`%`, числовая клавиатура, `isError` при непустом непарсящемся вводе) с предзаполнением из `selectedGroups` выбранного месяца, у своих категорий — удаление, строка «＋ Добавить категорию»; `ButtonBar` с «Сохранить» (`enabled` = банк выбран и все непустые поля валидны) → `saveEntries(selectedBankId, entries)` + возврат назад. **2)** `navigation/Screen.kt` — `object AddCashback("add_cashback")`; `NavGraph` — composable + `Screen.Cashback` получил «+» (`AddIcon`, `rightIcon1`); в пустом состоянии экрана кешбэка кнопка «Добавить кешбэк» ведёт на тот же маршрут. **3)** Строки: заголовок, добавление банка/категории, сохранить/отмена, подсказки имён, ошибка процента, тексты подтверждения удаления — в обеих локалях. |
| 📡 Blast Zone | Новый экран; изменены `Screen.kt` (один объект), `NavGraph.kt` (composable), `CashbackScreen.kt` (кнопка «+» и кнопка пустого состояния), строки. Существующие экраны и маршруты не тронуты. |
| ⚠️ Risks | Проценты предзаполняются один раз на банк (`LaunchedEffect` по `selectedBankId`), поэтому внешнее изменение записей при открытом экране не перебьёт ввод пользователя. Кнопку сохранения с пустыми полями можно нажать осознанно — это очистка месяца банка (`replaceBankMonth`), поведение описано в спеке. Пустое поле = «не выбрано», не ошибка. |
| ✅ How to Verify | `compileDebugKotlin` → BUILD SUCCESSFUL. На устройстве: «+» → выбрать банк → `5` и `1,5` → сохранить → карточка на экране; `150` — подсветка ошибки и неактивная кнопка; удаление своего банка/категории. |

### 2026-10-18 — feat: экран кешбэка

| | |
|---|---|
| 🔍 Root Cause | Задача фичи кешбэка (план, задача 7): пользователю нужен экран с раскладом кешбэка на текущий и будущий месяц — сегмент переключает месяц, список показывает категории и банки; маршрута и экрана не было. |
| 🔧 Fix | **1)** `screens/CashbackScreen.kt` — `SegmentedControl` («Текущий»/«Будущий» → `viewModel.selectMonth`), `LazyColumn` карточек категорий (`backgroundSurface01`, `Radius.md`): заголовок — имя категории, подпись — `Банк 5%, …` по убыванию процента, справа `BankAvatarStack(32.dp, overlap 12.dp, max 4)`; пустой список — `EmptyState`; `CustomNavigationBar` с `BackIcon`. **2)** `cashbackCategoryLabel` — локализация преднастроенных категорий по `presetKey`, свои показываются как введены. **3)** `navigation/Screen.kt` — `object Cashback("cashback")`; `NavGraph` — composable с переходами как у остальных внутренних экранов. **4)** VM проброшена activity-scoped: `MainActivity` (`hiltViewModel()`) → `MarleApp` → `MarleNavGraph`, чтобы виджет и экран делили состояние. **5)** Строки: пустое состояние и 11 названий категорий в обеих локалях. |
| 📡 Blast Zone | Новый экран; изменены `Screen.kt` (один объект), `NavGraph.kt` (параметр + composable), `MarleApp.kt`/`MainActivity.kt` (параметр VM), строки. Существующие маршруты и экраны не тронуты — только добавлены параметры. |
| ⚠️ Risks | Кнопка «Добавить кешбэк» в пустом состоянии появится в задаче 8 вместе с маршрутом `add_cashback` (иначе кнопка вела бы в незарегистрированный маршрут). Если пользователь введёт свою категорию с именем, совпадающим с преднастроенной, перевод не применится — ожидаемо. |
| ✅ How to Verify | `compileDebugKotlin` → BUILD SUCCESSFUL. Вручную: открыть экран кешбэка — сегменты переключают месяц, пустой список показывает «Пока пусто». |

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
