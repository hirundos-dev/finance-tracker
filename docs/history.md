### 2026-12-18 — fix: остатки UI переведены на токены Figma

| | |
|---|---|
| 🔍 Root Cause | Часть UI обходила дизайн-токены: палитра сущностей `availableColors` (22 Tailwind-цвета) и `CategoryExpense.color: Long` с серым `0xFF9E9E9E`, `MerchantVisual.background`, точечные `Color.White`/`Black`/`Transparent`, Material-тени (`ElevationTokens`, `elevationShadow`, `mediumShadow`, `FinanceTheme.elevations`), а `Avatar` считал кегль как `size / 2.5` с `FontWeight.Bold`. |
| 🔧 Fix | В `CategoryPalette.kt` добавлены `categoryColors(index)` и `categoryPickerColors()` на 17 theme-aware пар Figma `additional/*`; `CashbackCategoryVisuals` делегирует им. `CategoryVisuals` получил `foregroundMap`, `MerchantVisual` хранит `colorIndex`, `CategoryExpense.color` заменён на `colorIndex` (`UNRESOLVED_COLOR_INDEX = -1`), `DashboardDecorator`/тест обновлены. Удалён `CategoryColors.kt`; `BankAvatar`, `EntityAvatar`, `VisualSelectionRow`, `Pickers`, `VisualPicker`, `SwipeTransactionRow`, `AddCashbackScreen`, `MerchantsScreen`, `CategoriesScreen`, `CategoryTransactionsScreen`, `Dashboard` берут цвета через токены/пары. `Color.Transparent` → `backgroundNone`, `Color.White` → `staticLight`/пары, `Color.Black` в `ModalCard` → `staticDark`. Тени: карточки списков и `FinanceWidget` → `figmaShadow(SHADOW_1)`, `FloatingAddButton` → `SHADOW_2`, `UniversalCell` → `cardElevation(0.dp)`, удалены `ElevationTokens`/`LightElevations`/`smallShadow`/`mediumShadow`/`largeShadow`/`elevationShadow`/`ElevationLevel`/`LocalElevations`. `Avatar` переведён на `FinanceTypography` (h4/h5/h6/caption), обновлены `elevation.md` и `finance-widget.md`. |
| 📡 Blast Zone | Затронуты `core:designsystem` (токены/тени), `core:ui` (визуалы/пикеры/компоненты), `core:data` (`CategoryExpense`), `core:presentation` (декоратор и тест), `feature:*` (overview/categories/transactions/goals/cashback/settings) и docs. Схема БД, миграции, `CashbackPresets` и сигнатуры репозиториев не менялись; `ColorContrast.kt` и технический `android.graphics.Color.WHITE` в `figmaShadow` не тронуты. |
| 🧪 Проверки | Полный `./gradlew testDebugUnitTest` — BUILD SUCCESSFUL (EXIT=0). В main не осталось `availableColors`, `ElevationTokens`, `elevationShadow`, `Color.White/Black/Transparent` и hex кроме токенов `Primitives`/`AdditionalPalette` и алгоритма `ColorContrast`. |
| ⚠️ Risks | Внешний вид категорий/банков/мерчантов меняется на более мягкие пары `additional/*`; старые `colorIndex` 17–21 отображаются по кругу `.mod(17)` (БД не мигрируется). `FloatingAddButton` получил `SHADOW_2` (по смыслу поднятого элемента) — проверить на устройстве; ручного прогона на эмуляторе не было. |
| ✅ How to Verify | `./gradlew testDebugUnitTest` зелёный; на экранах «Категории», «Обзор» (донат/список/недавние), «История», «Мерчанты», «Кешбэк» и пикере оформления аватары используют пары `additional/*` в обеих темах; карточки — `SHADOW_1`, кнопка «+» — `SHADOW_2`; в полях/чекбоксах/радиокнопках фон прозрачный токен. |

### 2026-12-18 — fix: цветовые токены приведены к Figma

| | |
|---|---|
| 🔍 Root Cause | В Figma `Palka UI` семантика разошлась с кодом и доками: `background/surface/02` light = `#f5f5f5` (было `#fafafa`), dark `neutral/soft` = `#5f5e61` (было `#424146`), dark `neutral/muted` = `#2d2c33` (было `#1c1b20`), `background/none` в обеих темах имеет opacity 0% (было непрозрачно); в `numbers` 75 переменных (`spacing/negative120`), а не 74. |
| 🔧 Fix | `Theme.kt`: `LightTheme.backgroundSurface02 = Gray100`, `DarkTheme.neutralSoft = Gray600`, `DarkTheme.neutralMuted = Gray800`, `LightTheme.backgroundNone` / `DarkTheme.backgroundNone` — `.copy(alpha = 0f)`. Обновлены `colors.md` (4 токена), `spacing.md` и `design-system/README.md` (75, `spacing/negative120`), `finance-widget.md` (dark `neutralSoft` = `gray/600`), `LightThemeBackgroundTest` (`#F5F5F5`) и новый `SemanticColorsFigmaTest` (dark neutral, alpha 0). |
| 📡 Blast Zone | Затронуты только значения в `core:designsystem` и документация; сигнатуры и потребители не менялись. `availableColors`, точечные `Color.White`/`Black`, `ElevationTokens` и формат данных не тронуты. |
| 🧪 Проверки | `:core:designsystem:testDebugUnitTest` — BUILD SUCCESSFUL; полный `./gradlew testDebugUnitTest` — BUILD SUCCESSFUL (EXIT=0). |
| ⚠️ Risks | Фон светлой темы и dark `neutralSoft`/`neutralMuted` меняют оттенок на всех экранах и в компонентах (ожидаемо по Figma); ручного прогона на эмуляторе не было. `backgroundNone` в UI пока не используется. |
| ✅ How to Verify | `./gradlew :core:designsystem:testDebugUnitTest` зелёный; в светлой теме фон экранов `#F5F5F5`, в тёмной `neutralSoft`/`neutralMuted` — `#5f5e61` / `#2d2c33`. |

### 2026-12-17 — feat: экран «Машина» приведён к макету Figma

| | |
|---|---|
| 🔍 Root Cause | `CarScreen` был собран на отдельных карточках-заглушках (`backgroundElevated01`, `Radius.lg`, нижний `ButtonBar`) и не совпадал с макетом «Машина» (`7394:88449`): не было карточки авто с зоной фото, жёлтого информера, чипов и поиска, а журнал — разрозненными строками без общей белой карточки. |
| 🔧 Fix | `CarScreen.kt` перевёрстан по макету: шапка `AppHeaderH1` «Машина» + подпись двигатель/КПП, карточка авто r20 + `SHADOW_2` (`AppHeaderH3` модель/марка, иконка спецификации, зона 160 dp с плейсхолдером авто и inline-правкой одометра), информер `warningMuted` r20 по самому срочному `DueItem`, `ChipSelect` (Все/Замена/Проверка/Своя) + `AppSearchField` с живой фильтрацией по работам/заметке/дате/пробегу, белая карточка r24 + `SHADOW_1` со строками журнала (48 dp фото/иконка, `h5` работы, `label2` заметка, `label1_strong` пробег, `label2` дата). «Добавить запись» перенесена в `+` шапки и CTA информера, «Спецификация» — иконкой карточки; нижний `ButtonBar` убран. Строки ru/en: `car_title` → «Машина», новые `car_filter_*`, `car_search_placeholder`, `car_no_results`, `car_odometer_cancel`. |
| 📡 Blast Zone | Затронуты только `feature/car/CarScreen.kt` и `values`/`values-en/strings.xml`; `CarViewModel`, Room 30, `CarRepository`, бэкап и напоминания не менялись. `CarScreenContent` приватный, контракт `CarScreen(navController)` прежний. `CarRecordScreen` и `CarSpecScreen` не тронуты. |
| 🧪 Проверки | `./gradlew :feature:car:testDebugUnitTest :app:compileDebugKotlin` — BUILD SUCCESSFUL, тесты зелёные. На `Api36Test`: Профиль → Car; скриншот сверен с макетом; фильтр «Check» скрывает записи и показывает «Nothing found», inline-правка одометра открывает поле с «Cancel»/«Save», переходы из `+` и иконки спецификации доступны. |
| ⚠️ Risks | Фото машины в схеме нет — зона 160 dp показывает плейсхолдер с иконкой авто и одометром. Информер показывает только самый срочный срок; список `SOON`/`OVERDUE` из UI убран (расчёт `DueCalculator` и уведомления сохранены). |
| ✅ How to Verify | Настройки → Car: шапка, карточка авто, жёлтый информер (при просрочке/скоро), чипы и поиск фильтруют журнал; тап по зоне авто открывает правку одометра; `+` в шапке ведёт в новую запись, иконка в карточке — в спецификацию. |

### 2026-12-16 — feat: фото в записях авто-журнала

| | |
|---|---|
| 🔍 Root Cause | Запись «заменил колодки» без снимка ничего не доказывает: через год не понять, что именно стояло и в каком состоянии был диск. Поле `photoPath` в `car_records` было с самого начала, но заполнять его было нечем — ни пикера, ни хранения, ни показа. |
| 🔧 Fix | Переиспользован `VisualStore` из `core/data` (JPEG 512 px в `filesDir/visuals/<uuid>.jpg`, в БД — относительный путь): отдельный стор дублировал бы код и не попал бы в zip-бэкап, который уже копирует `visuals/`. В `CarRecordScreen` — секция «Фото» с `PickVisualMedia`, превью 120 dp, «Заменить»/«Удалить»; в `CarRecordViewModel` — `attachPhoto`/`onPhotoSaved`/`removePhoto` (предыдущий файл удаляется, чтобы каталог не пух); в журнале — превью 96 dp рядом с записью. |
| 📡 Blast Zone | Каталог `visuals/` общий с категориями и кешбэком — формат файлов и путь те же, бэкап и восстановление работают без изменений. Схема БД не менялась. `VisualStore` не тронут. |
| 🧪 Проверки | `:feature:car:testDebugUnitTest` — 11 тестов, 0 падений (новые: путь фото пишется в запись, замена удаляет прежний файл, удаление чистит путь). На Api36Test: фото из галереи → файл в `files/visuals/`, путь в `car_records` (проверено по WAL), запись в журнале на месте, крашей нет. |
| ⚠️ Risks | При удалении записи файл фото пока не удаляется — копится мусор (нужна отдельная правка). Фото сжимается до 512 px: для чека читаемо, для мелкого текста наряда — нет. Одно фото на запись. |
| ✅ How to Verify | `./gradlew :feature:car:testDebugUnitTest`. В приложении: Настройки → Авто → «Добавить запись» → «Добавить фото» → выбрать снимок → сохранить: превью есть в журнале, после перезапуска приложения фото на месте. |

### 2026-12-16 — feat: напоминания по авто-работам

| | |
|---|---|
| 🔍 Root Cause | Сроки считались только на экране «Авто», то есть их надо было открыть самому. Владелец, который туда не заходит, узнавал о просроченной замене масла по стуку двигателя — то есть никогда. |
| 🔧 Fix | `CarReminderBuilder` в `:feature:reminders` отбирает `SOON`/`OVERDUE` из `DueCalculator.computeFor(...)` и молчит о работе, о которой уже напоминал за последние 7 дней (метки — `car_reminder_shown_at` в DataStore, `"key=epochDay"`). `NotificationController` получил `showCar`/`cancelCar` с id `2000 + hash(workKey) % 1000`, `ReminderWorker` — отдельный проход по машине внутри существующей суточной проверки, строки `car_reminder_*` в ru/en. |
| 📡 Blast Zone | Существующие напоминания `IDLE`/`EMPTY_DB`/`BACKUP` не изменены: ветка авто стоит после них и выходит молча, если машины нет или двигатель не BCA. Канал уведомлений общий, поэтому разрешение `POST_NOTIFICATIONS` — то же. `CarViewModel` переведён на `computeFor`, чтобы экран и уведомления считали одинаково. |
| 🧪 Проверки | `:core:data:testDebugUnitTest` — 131, `:feature:reminders:testDebugUnitTest` — 47 (включая `CarReminderBuilderTest` 6), `:feature:car` — 8, `:feature:backup` — 169, падений нет. `:app:compileDebugKotlin` зелёный. |
| ⚠️ Risks | Напоминание живёт в том же суточном воркере: если WorkManager отложен системой, уведомление придёт позже. Антиспам по 7 дням значит, что «просрочено» не будет ежедневным, но и не потеряется. Оценка по км использует одометр из карточки — если его давно не обновляли, напоминание опоздает. |
| ✅ How to Verify | Записать масло с пробегом 10 000 на машине с одометром 17 600 → в «Сроках» «Скоро, осталось 400 км». Дождаться суточного воркера (или `adb shell cmd jobscheduler run`) — приходит уведомление «Масло двигателя и масляный фильтр: осталось 400 км»; повторно в тот же день его нет. |

### 2026-12-16 — feat: авто-журнал в бэкапе

| | |
|---|---|
| 🔍 Root Cause | Бэкап знал про операции, цели, кешбэк, мерчантов и задачи, но не про машину: после смены телефона журнал работ и одометр исчезали, хотя файл восстановления считался полным. |
| 🔧 Fix | `CarBackupData`/`CarBackupRecord` в `core/data` (работы вложены в записи — `recordId` не нужно пересобирать). `FORMAT_VERSION` поднят до 4, `buildJSON` пишет блок `car`, `parseCar` читает его терпимо: без модели блок игнорируется, записи с отрицательным пробегом и работы без названия пропускаются. `BackupRestoreRepository.replaceAll` принимает `car` и восстанавливает его в той же транзакции, что и остальные таблицы. |
| 📡 Blast Zone | Старые файлы версий 1–3 читаются как раньше: нет блока — нет `car`, существующая машина не стирается. CSV/XLSX-экспорт не тронут. `BackupViewModel` получил `CarRepository`, тесты моков и `any()`-счётчики обновлены; ожидание `formatVersion` в `BackupManagerImportTest` теперь 4. |
| 🧪 Проверки | `:feature:backup:testDebugUnitTest` — 169, 0 падений (включая `BackupManagerCarTest` 4: roundtrip, CUSTOM-работа без интервалов, чтение версии 3 без блока, запись версии 4). `:core:data` — 131, `:feature:car` — 8. `:app:compileDebugKotlin` зелёный. |
| ⚠️ Risks | Фото записи попадает в JSON только как путь: файл в архиве появится вместе с задачей про фото. `createdAtMillis`/`updatedAtMillis` машины восстанавливаются как есть, записи получают текущее время создания — на расчёт сроков это не влияет. |
| ✅ How to Verify | Сделать бэкап → удалить машину (или переустановить приложение) → восстановить файл: карточка, одометр, записи и работы на месте. Открыть старый файл версии 3 — приложение восстанавливает остальное и не падает. |

### 2026-12-15 — feat: экраны авто-журнала, вход из настроек

| | |
|---|---|
| 🔍 Root Cause | Данные журнала появились, но добраться до них было нельзя: маршрутов и экранов нет, из настроек входа нет. Фича существовала только в коде слоя данных. |
| 🔧 Fix | Три экрана в `:feature:car`: `CarScreen` (карточка машины с правкой одометра, блок «Сроки» по `DueCalculator`, журнал записей), `CarRecordScreen` (дата, пробег, чекбоксы работ каталога + «своя работа», заметка) и `CarSpecScreen` (жидкости с допусками, регламент с нашими и официальными интервалами VW). Маршруты `CAR`/`CAR_SPEC`/`ADD_CAR_RECORD(carId)` в `Screen.kt` и `MarleDestination.kt`, ветки в `NavGraph.kt`, строка «Авто» в разделе «Данные» настроек. Группировка тысяч вынесена в `CarFormat.kt`, строки — `values`/`values-en`. Ключи элементов `LazyColumn` в спецификации префиксованы (`fluid_*`/`work_*`): жидкости и работы делят ключи (`engine_oil`, `coolant`), без префикса экран падал с `IllegalArgumentException`. |
| 📡 Blast Zone | Существующие маршруты не тронуты; `when` в `NavGraph` исчерпывающий, так что новый маршрут без ветки не компилируется. В `feature/car` добавлены hilt-плагины и `hilt-navigation-compose`, в `app` — зависимость на `:feature:car`. Настройки получили одну строку в существующей карточке. |
| 🧪 Проверки | `:feature:car:testDebugUnitTest` — 8 тестов, 0 падений (`CarViewModelTest` 3, `CarRecordViewModelTest` 5). `:app:installDebug checkModuleBoundaries` — зелёные. На Api36Test пройден весь путь: настройки → «Авто» → создание машины → запись масла на 17 600 км → журнал и одометр обновились после перезапуска; спецификация открывается. |
| ⚠️ Risks | Пока одна машина и один двигатель: `CarCatalog.golf5` бросает исключение на чужом коде двигателя, ViewModel это проверяет и показывает пустые сроки. Фото в записи ещё не прикрепляется. Официальные интервалы — справка, расчёт идёт по нашим. |
| ✅ How to Verify | Настройки → «Авто» → «Добавить Golf V 1.4» → «Добавить запись»: отметить масло, ввести пробег 17 600, сохранить. В журнале появляется запись, в «Сроках» — «Скоро, осталось 400 км» (если запись с пробегом 10 000). «Спецификация» показывает жидкости и оба интервала. |

### 2026-12-15 — feat: данные авто-журнала, миграция 29→30

| | |
|---|---|
| 🔍 Root Cause | Журнала работ по машине не было, хотя PRD описывает его как часть MVP: владелец помнит только «что-то делал полгода назад» и не знает, когда менять масло. Хранить негде — в Room 29 нет ни машины, ни записей о работах. |
| 🔧 Fix | Модуль `:feature:car` (каркас под экраны) и три таблицы: `cars` (модель, код двигателя, КПП, одометр), `car_records` (дата, пробег, заметка, фото) и `car_record_works` (вид REPLACE/CHECK/CUSTOM, снимок интервалов и официальный регламент VW). В `core/data` — `CarCatalog` (пилот Golf V 1.4 BCA: 4 жидкости, 16 работ) и `DueCalculator` (следующий срок по дате и пробегу, статусы NO_DATA/OK/SOON/OVERDUE, окна 500 км и 14 дней). |
| 📡 Blast Zone | Миграция добавляет только новые таблицы, существующие не меняются; `MIGRATION_29_30` дописана в конец `allMigrations()`. `TaskDeadlineFieldTest` сверял номер версии текстом — обновлён под 30. Бэкап про авто пока не знает (отдельная фаза), старые файлы читаются как раньше. |
| 🧪 Проверки | `:core:data:testDebugUnitTest` — 131 тест, 0 падений (новые `CarRepositoryImplTest` 7, `DueCalculatorTest` 7). `MigrationTest` 29→30 и `CarDaoTest` — на Api36Test. Схема `core/data/schemas/30.json` экспортирована, `:app:compileDebugKotlin` зелёный. |
| ⚠️ Risks | Каталожные интервалы — личные, более частые, чем регламент VW (масло 8 000, ремень ГРМ 65 000); официальные значения лежат рядом в `officialKm/Months` как справка. `DueCalculator` считает сроки, а не износ: колодки и шины он напомнит по пробегу/дате, но состояние не оценит. |
| ✅ How to Verify | `./gradlew :core:data:testDebugUnitTest` — 131 тест; `connectedDebugAndroidTest` с фильтром `MigrationTest,CarDaoTest`. В приложении: после обновления БД с 29 до 30 операции и цели на месте. |

### 2026-12-13 — fix: текст снекбара по макету

| | |
|---|---|
| 🔍 Root Cause | `Snackbar` рисовал сообщение стилем `caption` 12/16. В Figma компонент `snackbar` на доске компонентов (`Frame 2136137771`) задаёт 14/20 Regular — в нашей шкале это `label2`. Расхождение на 2 sp появилось при переводе токенов на набор `[Mobile]`: до этого `caption` был 14/18 и визуально почти совпадал, поэтому разница не бросалась в глаза. |
| 🔧 Fix | В `core/ui/.../components/Snackbar.kt` стиль сообщения заменён на `FinanceTypography.label2`. Больше ничего не менялось: геометрия, иконка, цвета и тайминги те же. |
| 📡 Blast Zone | Один файл, один параметр — но через него проходят все снекбары приложения (сохранение/удаление операции, импорт бэкапа и ошибки, напоминания). Остальные компоненты сверены с доской Figma и совпали: `Button` (h5), `Chip` (h6), `AppTextField`/`AppSearchField` (h5), `BottomSheet`/`PanelHeader` (h2), `AppHeader*` (h1–h4). |
| 🧪 Проверки | `:app:compileDebugKotlin testDebugUnitTest` — BUILD SUCCESSFUL, `installDebug` на Api36Test. На устройстве: сохранение операции «750 groceries2» даёт снекбар «Entry saved» — текст заметно крупнее прежнего, в одну строку, не обрезается. Инлайновая валидация формы («Enter an amount and a category») идёт отдельным стилем и не менялась. |
| ⚠️ Risks | Строка стала выше на 4 dp, поэтому длинные сообщения (например, ошибка импорта) могут начать переноситься на две строки — у снекбара это допустимо, но в очень узком окне стоит глянуть. Тёмная тема и снекбары с длинным текстом глазами не проверялись. |
| ✅ How to Verify | Сохранить операцию: снекбар «Entry saved» — 14/20, в одну строку. Затем вызвать ошибку импорта бэкапа — сообщение должно читаться тем же кеглем. |

### 2026-12-13 — fix: заголовки карточек дашборда по макету

| | |
|---|---|
| 🔍 Root Cause | У заголовков карточек дашборда было три разных стиля на одну роль: «Recent transactions» — `AppHeaderH3` (20/28), «Cashback»/«Goal»/«Smart spending»/«Upcoming events» — `h5` (16/24), «Active tasks» — `h4` (18/24). В макете `7447:22158` все заголовки виджетов — 18/24 SemiBold, `[Mobile]/text/H4`. Сумма в строке операции дашборда шла `label1_strong`, а в макете таблица ячеек — `numberL-strong`. |
| 🔧 Fix | Четыре заголовка переведены на `h4` (`CashbackCard`, `MetricTile`, `ActionCard`, `RecentTransactionsCard` — `AppHeaderH3` → `AppHeaderH4`), сумма строки — на `numberL_strong`. Стили в `OverviewTopBar` и `FinanceWidget` не менялись: они уже совпадали с макетом по метрикам и весу. Спека `docs/design-system/components/recent-transactions.md` приведена в соответствие (h3 → h4, `label1_strong` → `numberL_strong`). |
| 📡 Blast Zone | `feature/overview/.../components/`: `CashbackCard.kt`, `MetricTile.kt`, `ActionCard.kt`, `RecentTransactionsCard.kt` (+ импорт `AppHeaderH4`), `TransactionRow.kt`. Логика, отступы, тени, `GoalProgressRing` и `MaskedAmountText` не тронуты; `Dashboard.kt` (недоступный из навигации экран) не менялся. |
| 🧪 Проверки | `:app:compileDebugKotlin testDebugUnitTest` — BUILD SUCCESSFUL; `:app:installDebug`; скриншот Api36Test: все заголовки карточек одного размера 18/24, сумма строки — Medium с tracking. Визуально совпадает с `7447:22158`. Тёмная тема и пустое состояние глазами не смотрены. |
| ⚠️ Risks | Плитка «Smart spending» теперь обрезается сильнее — `Smart spe…` вместо `Smart spendi…`: фиксированная высота 72 dp и половина ширины экрана не вмещают длинную подпись при 18/24. Это ограничение текста, а не типографики — вынесено в бэклог. `AppHeaderH4` используется впервые в фиче overview; при ручном изменении заголовка карточки легко вернуть `H3`. |
| ✅ How to Verify | Открыть дашборд: «Cashback», «Goal», «Active tasks», «Recent transactions», «Upcoming events» — одного кегля; сумма в строке операции — `-1,250 ₽` без утолщения, с плотным трекингом. |

### 2026-12-13 — fix: история операций в типографике макета

| | |
|---|---|
| 🔍 Root Cause | Строка операции рисуется общим `UniversalCell`, где подпись жёстко `caption` 12/16, а сумма — `label1_strong`. В макете «Слайд 54» ячейка `bs.cellTable` задаёт подпись `themeTypography/label2` 14/20 и сумму `numberL-strong` 16/24 Medium с tracking −0.7. Заголовок экрана стоял на `AppHeaderH2` 24/32 — единственный такой экран в приложении, макет просит H1 28/36. |
| 🔧 Fix | `UniversalCell` получил `subtitleStyle` (дефолт `caption`) и `valueStyle` (дефолт `label1_strong`). `SwipeTransactionRow` передаёт `label2` и `numberL_strong`, включая `MaskedAmountText`; в `History.kt:372` `AppHeaderH2` → `AppHeaderH1`. |
| 📡 Blast Zone | `core/ui/.../UniversalCell.kt`, `SwipeTransactionRow.kt`, `History.kt`. Через `SwipeTransactionRow` правка видна в истории, операциях цели и категории — везде одна и та же ячейка операции. Настройки, категории, бэкап, напоминания, дашборд используют `UniversalCell` с дефолтами и не изменились. |
| 🧪 Проверки | `:app:compileDebugKotlin` и `testDebugUnitTest` — BUILD SUCCESSFUL. `installDebug` на Api36Test: заголовок 28/32, подпись «Food» 14/20, сумма Medium с tracking — рядом с «Слайд 54» размеры совпадают. |
| ⚠️ Risks | Сверен один экран; операции цели и категории, тёмная тема не смотрены. Заголовок дня остался `h4` 18/24 (в макете 18/28 без привязанного стиля — решения нет). Индикатор типа в шторке `History.kt:680,704` не тронут: выбор там читается радиокнопкой. |
| ✅ How to Verify | Открыть «История»: заголовок крупнее прежнего, подпись под названием операции 14/20, сумма Medium. Сравнить с макетом «Слайд 54». |

### 2026-12-13 — fix: типографика совпала с Figma `[Mobile]`

| | |
|---|---|
| 🔍 Root Cause | `f528fe2` (07.12) поднял `label1_strong`, `label2_strong`, `caption_strong` с Medium до SemiBold ради контраста, а `label2` остался 14/16 после перевода шкалы на `[Mobile]`. Сверка с реестром Figma показала обратное: во всех трёх мобильных семействах strong-стили — Medium, а label2 — 14/20. Разошлись 4 токена из 23. |
| 🔧 Fix | `Type.kt`: три strong-стиля → `FontWeight.Medium`, `label2` lineHeight 16→20. `typography.md`: label2 и label2-strong 14/16→14/20. Больше ничего: инлайновой типографики (размеров мимо токенов) в проекте нет. |
| 📡 Blast Zone | Все 129 вызовов `FinanceTypography`; экранных правок не было. Ослаблен контраст индикатора выбранного типа в `History.kt:680,704` (`label1_strong` против `label1`) — вынесено в бэклог отдельным пунктом. |
| 🧪 Проверки | Через MCP прочитан полный реестр Figma: 92 локальных стиля, 4 семейства по 23. После правки `[Mobile]` и `FinanceTypography` совпадают 23/23. `:app:compileDebugKotlin testDebugUnitTest` — BUILD SUCCESSFUL; `installDebug` на Api36Test: дашборд и история с реальной операцией — сумма Medium, подпись 12/16, вёрстка не разъехалась. |
| ⚠️ Risks | Глазами смотрены два экрана (дашборд, история) в светлой теме; тёмная тема и остальные 9 мест с `label1_strong` не проверены. Запись `f528fe2` в этом файле содержит неверное «в Figma SemiBold» — исправлена этой записью, старая не переписана. |
| ✅ How to Verify | История: сумма операции выглядит Medium, не SemiBold. Токены: сравнить `Type.kt` с набором `[Mobile]` в Figma — 23/23, `label2` 14/20. |

### 2026-12-12 — fix: heap сборки хватает для dexing androidTest

| | |
|---|---|
| 🔍 Root Cause | `org.gradle.jvmargs` держал `-Xmx2048m`, а `connectedDebugAndroidTest` собирает androidTest-APK для всех модулей параллельно (`org.gradle.parallel=true`), причём dexing идёт в том же демоне. D8 не влезал в 2 ГБ и падал с `OutOfMemoryError: Java heap space` на `:core:common:mergeExtDexDebugAndroidTest` и `:app:mergeExtDexDebugAndroidTest`. Debug- и release-сборки проходили, потому что там dexing один — поэтому проблема всплыла только на полном прогоне. |
| 🔧 Fix | `org.gradle.jvmargs=-Xmx4096m -XX:MaxMetaspaceSize=1024m -Dfile.encoding=UTF-8`. Metaspace ограничен явно, чтобы он не отгрызал heap у D8; других настроек сборки не менялось. |
| 📡 Blast Zone | Только `gradle.properties`. Модули, плагины и зависимости не тронуты; на скорость обычных сборок правка не влияет, CI не затрагивает (эмулятора там нет, `assembleRelease` проходит и с 2 ГБ). |
| 🧪 Проверки | До правки `connectedDebugAndroidTest` — `D8: OutOfMemoryError` на merge-задачах. После: `assembleDebugAndroidTest` — BUILD SUCCESSFUL, все 14 merge-задач зелёные; `connectedDebugAndroidTest` на Api36Test — BUILD SUCCESSFUL, **165 тестов в 8 модулях, 0 падений, 0 ошибок, 0 skipped**. Шесть модулей без `src/androidTest` пропущены ожидаемо. |
| ⚠️ Risks | 4 ГБ рассчитаны на 18-поточную машину; на стенде с меньшей памятью при полном прогоне может не хватить (в CI инструментальные тесты не гоняются). Один промежуточный прогон упал на `:feature:settings:mergeExtDexDebugAndroidTest` с пустым `DexArchiveMergerException` — задача в изоляции и в итоговом полном прогоне зелёная, то есть это был разовый сбой под нагрузкой. |
| ✅ How to Verify | `./gradlew connectedDebugAndroidTest` при подключённом Api36Test: BUILD SUCCESSFUL, 165 тестов; `./gradlew assembleDebugAndroidTest` не падает с `OutOfMemoryError`. |

### 2026-12-12 — refactor: явный opt-in для `flatMapLatest`

| | |
|---|---|
| 🔍 Root Cause | `CashbackViewModel` переключает месяцы через `flatMapLatest` — экспериментальный API kotlinx-coroutines. Компилятор требует `@OptIn(ExperimentalCoroutinesApi::class)`, но аннотации не было, и сборка годами шла с предупреждением, которое никто не читал (нашлось при разборе вывода `assembleRelease`). Соседний `FinanceViewModel` опт-ин имеет. |
| 🔧 Fix | `@OptIn(ExperimentalCoroutinesApi::class)` над классом, как в `FinanceViewModel`, плюс импорт. Логика не тронута. |
| 📡 Blast Zone | `core/presentation/.../CashbackViewModel.kt` — только импорт и аннотация. `selectedGroups`, `currentGroups` и экраны кешбэка работают как раньше. |
| 🧪 Проверки | `:core:presentation:compileDebugKotlin` — BUILD SUCCESSFUL, предупреждение `This declaration needs opt-in` из вывода ушло. |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | `./gradlew :core:presentation:compileDebugKotlin` не должен печатать `CashbackViewModel.kt:66 ... needs opt-in`. |

### 2026-12-12 — test: DataStore-тесты проходят на Windows

| | |
|---|---|
| 🔍 Root Cause | `FileStorageConnection.writeScope` (datastore-core 1.2.1) пишет в `<file>.tmp` и публикует результат через `File.atomicMoveTo`: на Android это `Files.move(REPLACE_EXISTING)`, но в JVM-тестах `Build.VERSION.SDK_INT == 0`, поэтому берётся fallback `File.renameTo` — а он на Windows не заменяет существующий файл. Любая вторая запись в тот же DataStore падала с `IOException`, поэтому валились ровно те 7 тестов, что пишут дважды. |
| 🔧 Fix | В `UserPreferencesRepositoryTest` добавлена приватная обёртка `WindowsFileStorage`: внутри настоящий `FileStorage` с `PreferencesFileSerializer`, а `writeScope` удаляет целевой файл перед записью — та же семантика «переименовать поверх», которую DataStore получает от POSIX и от `Files.move`. Все тесты переведены на неё через `newDataStore(file, scope)`. Продовый код не менялся. |
| 📡 Blast Zone | Один тестовый файл `core/data/src/test/.../UserPreferencesRepositoryTest.kt`. Продовые `UserPreferencesRepository`, `AppLocaleManager` и граф зависимостей не тронуты; на Linux и на устройстве поведение DataStore прежнее. |
| 🧪 Проверки | До правки `:core:data:testDebugUnitTest --tests UserPreferencesRepositoryTest` — 7 падений из 26 (те, что пишут дважды). После — 26/26, весь модуль `:core:data` — 117 тестов, 0 падений, на Windows. Красное состояние зафиксировано в логе прошлого прогона. |
| ⚠️ Risks | Обёртка опирается на контракт `StorageConnection` из datastore 1.2.1 — при мажорном обновлении библиотеки её нужно перепроверить. Удаление перед записью на Windows чуть слабее атомарного переименования (окно без файла), но только в тестах и только там, где платформа и так не даёт атомарности. |
| ✅ How to Verify | `./gradlew :core:data:testDebugUnitTest` на Windows — BUILD SUCCESSFUL, 117 тестов; в CI на ubuntu результат не изменился. |

### 2026-12-12 — fix: язык системы применяется без перезапуска процесса

| | |
|---|---|
| 🔍 Root Cause | `AppLocaleManager` снимал `Locale.getDefault()` один раз — в конструкторе синглтона (`systemLocale`), а `cachedLocale` пересчитывался только в `apply()` (старт процесса и смена режима). В режиме `SYSTEM` смена языка системы пересоздаёт Activity, но процесс жив, поэтому `wrapLocale` в `attachBaseContext` возвращал прежнюю локаль: строки оставались на старом языке, а суммы — они читают `Locale.getDefault()`, который система уже обновила, — перерисовывались по-новому. Получался интерфейс на двух языках сразу. |
| 🔧 Fix | `wrapLocale` для `SYSTEM` берёт локаль из `base.resources.configuration.locales[0]` — актуальной конфигурации Activity; явные `RU`/`EN` по-прежнему используют `cachedLocale`. Расхождение с `cachedLocale` записывается и в кэш, и в `Locale.setDefault`, чтобы строки и суммы не разъезжались. `apply()` запоминает режим в `@Volatile private var mode` (стартовое значение `SYSTEM`). |
| 📡 Blast Zone | `core/data/.../AppLocaleManager.kt` — поле `mode`, `apply`, `wrapLocale`. Локаль для всего приложения берётся из одного `wrapLocale` в `MainActivity.attachBaseContext`, других обёрток контекста в проекте нет. `initFromPreferences`, `toLocale` и персистенс настройки не тронуты. |
| 🧪 Проверки | Новый `AppLocaleManagerWrappingTest` (3 кейса: SYSTEM следует базовому контексту, RU его игнорирует, `Locale.setDefault` синхронизируется) — 3/3 на Api36Test; red-proof: со старым `wrapLocale` тесты падают, правка возвращена через `git stash pop`. `AppLocaleManagerTest` — 3/3. На устройстве (процесс жив, режим SYSTEM, en): `cmd locale set-app-locales ... --locales ru-RU` — до фикса строки английские при русских суммах, после — всё на русском; снятие override возвращает английский. |
| ⚠️ Risks | Проверен один переход en↔ru; смена только региона (`en-GB`) и второй язык в SYSTEM не смотрены. `Locale.setDefault` теперь меняется в момент сборки контекста — код, который прочитал бы его до первого Activity, увидел бы системную локаль, а не сохранённый выбор (сейчас такого нет). Локальный `:core:data:testDebugUnitTest` на Windows падает 7/26 в `UserPreferencesRepositoryTest` — pre-existing, воспроизведено на чистом `HEAD`, вынесено в бэклог 20.3. |
| ✅ How to Verify | В режиме `SYSTEM` сменить язык системы при запущенном приложении и вернуться: строки и суммы на новом языке без перезапуска. Быстрее: `adb shell cmd locale set-app-locales com.example.marle --locales ru-RU`, затем `--locales ""`. |

### 2026-12-10 — docs: 20.1 закрыт — суммы перерисовываются при смене языка

| | |
|---|---|
| 🔍 Root Cause | Пункт утверждал, что `formatMoney`/`formatAmountEdit`/`formatMoneyEdit`/`formatPercent` берут `Locale.getDefault()` по умолчанию и вызов из composable «не перерисуется» при смене языка. Условие недостижимо: `LanguageScreen` явно вызывает `recreate()`, а в манифесте нет `configChanges`, поэтому смена языка (и своя, и системная) всегда пересоздаёт Activity — новая composition читает `Locale.setDefault`, который выставил `AppLocaleManager.apply`. Упоминание `parseMoneyEdit` тоже неверно: он локаль не принимает. |
| 🔧 Fix | Код не менялся. Проверка на устройстве подтвердила, что формат суммы следует за языком; 20.1 помечен `closed` как невоспроизводимый, формулировка исправлена, пункт записан в `docs/archive/backlog-done.md` §31. Найденный при разборе риск для `LanguageMode.SYSTEM` вынесен отдельным пунктом 20.2. |
| 📡 Blast Zone | Только `docs/`: `backlog.md` (20.1 → closed, +20.2) и архив. `FormatUtils`, `CashbackCalc`, `AppLocaleManager`, экраны не тронуты. |
| 🧪 Проверки | Api36Test: дашборд на английском — `-615,000 ₽`; после «Профиль → Язык → Русский» (Activity пересоздалась) интерфейс и та же сумма — `-615 000 ₽`. Все вызовы форматтеров (≈26) проверены: только composable/`remember`, ни одного в ViewModel. |
| ⚠️ Risks | Проверен один экран (дашборд); остальные зовут те же функции из composable, но глазами не смотрены. 20.2 (SYSTEM-локаль при живом процессе) остаётся непроверенным — код подтверждает риск, устройство не воспроизводило. |
| ✅ How to Verify | «Настройки → Язык»: переключить ru/en и вернуться на дашборд — разделитель тысячи меняется (`615 000 ₽` ↔ `615,000 ₽`). |

### 2026-12-10 — docs: PRD на шесть фич без описания

| | |
|---|---|
| 🔍 Root Cause | PRD были только у трёх фич из девяти (`cashback`, `settings`, `tasks`). У `transactions`, `categories`, `goals`, `overview`, `backup`, `reminders` продуктовая память отсутствовала: зачем фича существует и по какому критерию считать её удавшейся, знал только владелец. |
| 🔧 Fix | Написаны шесть PRD по шаблону `_template.md`: Description, Problem, Why, Success, Audience, What (сценарии + правила), Edge cases & Errors, How, Ideas backlog. Статусы: `Done` у `transactions`, `overview`, `backup`, `reminders`; `In progress` у `categories` (нет создания доходной категории, бэклог 12.14) и `goals`. |
| 📡 Blast Zone | Только `docs/prd/app/`: шесть новых файлов. Код, макеты и спеки экранов не тронуты; `docs/prd/README.md` не менялся — реестра там нет по правилу. |
| 🧪 Проверки | Все файлы прочитаны после записи; таблица секций совпадает с шаблоном; ссылки только на существующие пути (`docs/prd/app/*`, `docs/ui/screens/*`, бэклог). |
| ⚠️ Risks | PRD у `transactions`/`goals` написаны задним числом по работающему продукту: часть формулировок — восстановленное намерение, а не записанное до разработки. Если намерение отличалось, правится текст, а не код. |
| ✅ How to Verify | Открыть любой PRD и проверить, что `Success`/`How` содержат измеримый критерий, а «What» совпадает с поведением приложения. |

### 2026-12-10 — fix: нижний бар без заливки, как в макете

| | |
|---|---|
| 🔍 Root Cause | `ButtonBar` умел красить себя, и 14 экранов передавали `BarBackground.SEMI_TRANSPARENT` — это `alphaWhiteSoft`, белый с alpha 0.50 из категории `overlay/*`. В светлой теме он почти невидим, в тёмной даёт светло-серую полосу под кнопками. В Figma `buttonBar` (`6966:25389`) собственной заливки нет — бар прозрачный; отклонение было записано как 16.1 ещё в ноябре. |
| 🔧 Fix | Параметр `background` и `enum BarBackground` удалены из `ButtonBar.kt` вместе с расчётом фона; из 14 вызовов убраны строки `background = BarBackground.SEMI_TRANSPARENT` и лишние импорты. KDoc компонента фиксирует: бар живёт в `Scaffold(bottomBar)`, высоту резервирует `Scaffold`, поэтому фон не нужен. |
| 📡 Blast Zone | `core/ui/.../ButtonBar.kt`, `core/ui/.../VisualPicker.kt` и 10 экранов фич (кешбэк ×2, категории ×2, цели ×2, настройки, задачи, операции ×2). `BarOrientation`, `navigationBarsPadding()`, `LocalButtonBar*` не тронуты; шторки и бары без заливки работали так же. |
| 🧪 Проверки | `compileDebugKotlin testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL. `:app:installDebug`; на Api36Test: экран «New entry» в тёмной и светлой теме — область бара совпадает с фоном, полосы нет, кнопка на месте над полосой жеста. |
| ⚠️ Risks | Проверены визуально только два экрана (добавление операции) в двух темах; остальные 12 используют тот же компонент без параметров, но глазами не смотрены. Если когда-нибудь бар окажется поверх скролла, фон придётся вернуть осознанно — по токенам поверхности. |
| ✅ How to Verify | Открыть «Новая запись» в тёмной теме: под кнопкой нет светлой полосы, фон бара совпадает с фоном экрана. |

### 2026-12-10 — fix: месяц закрытия цели реагирует на смену языка

| | |
|---|---|
| 🔍 Root Cause | `GoalContributionCalculator` брал локаль из `Locale.getDefault()` прямо в composable. Lint (`NonObservableLocale`) справедливо ругался: это чтение не наблюдаемое, при смене языка приложения текст месяца не перерисуется — «закрытие в январе» осталось бы на старом языке. |
| 🔧 Fix | Локаль берётся из конфигурации Compose — `LocalConfiguration.current.locales[0]`; `AppLocaleManager.wrapLocale` кладёт язык приложения именно в конфигурацию контекста, поэтому значение совпадает с языком интерфейса и обновляется при его смене. Неиспользуемый импорт `java.util.Locale` удалён. |
| 📡 Blast Zone | Один файл `core/ui/.../components/GoalContributionCalculator.kt` (импорт + две строки). Формат, тень, слайдер и тексты не тронуты. |
| 🧪 Проверки | `:core:ui:compileDebugKotlin` — BUILD SUCCESSFUL; `lintDebug` по всем модулям — без ошибок. |
| ⚠️ Risks | Тот же дефект остаётся в `FormatUtils`/`CashbackCalc`: там `locale: Locale = Locale.getDefault()` по умолчанию, и вызов без параметра из composable тоже не перерисуется при смене языка. Lint такие функции не проверяет — вынесено в бэклог отдельным пунктом. |
| ✅ How to Verify | В «Настройки → Язык» переключить ru/en при открытой цели: месяц в подписи закрытия меняется на выбранный язык. |

### 2026-12-10 — fix: импорт бэкапа больше не теряет строки молча

| | |
|---|---|
| 🔍 Root Cause | В `importAll` четыре цикла (категории, цели, мерчанты, задачи) ловили `catch (_: Exception) { }`: если репозиторий бросал исключение на вставке, строка **не появлялась в базе и нигде не считалась** — ни в логе, ни в итоге импорта. Пользователь видел «успешно», а часть данных после восстановления отсутствовала. |
| 🔧 Fix | Пустые `catch` заменены на `logger.warning(...)` + счётчик `failedRows`; поле добавлено в `ImportResult` (`failedRows` рядом с `skippedRows`). После импорта при `failedRows > 0` показывается предупреждение `settings_import_failed` («Не удалось перенести строк: %1$d») — тем же путём, что уже работал для `skippedRows`/`merchantSkipped`. `CancellationException` по-прежнему пробрасывается. |
| 📡 Blast Zone | `feature/backup/BackupViewModel.kt` (4 цикла + `ImportResult` + один snackbar), `values/strings.xml` и `values-en/strings.xml` (+1 ключ в каждой). `restoreAll` не менялся: там вставка идёт одной транзакцией репозитория. Экраны бэкапа не тронуты. |
| 🧪 Проверки | Новый тест `BackupViewModelTest.import counts rows that failed to insert` (падают категория и цель → `settings_import_failed` с числом 2). Red-proof: возврат одного `catch (_: Exception) { }` роняет тест с `Verification failed`; после восстановления — зелёный. `:feature:backup:testDebugUnitTest` и `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Счётчик считает строки, на которых бросил репозиторий, но не объясняет причину — текст предупреждения общий. Причина остаётся только в логе (`AndroidLogger.warning`) — для офлайн-приложения без телеметрии это предел. |
| ✅ How to Verify | Импортировать бэкап, где часть строк нарушает уникальный индекс: должно появиться предупреждение «Не удалось перенести строк: N» рядом с обычным «Добавлено: …». |

### 2026-12-09 — test: инструментальные тесты расблокированы (образ API 36) + регрессия 16.3

| | |
|---|---|
| 🔍 Root Cause | На AVD с образом API 37 падали **все** тесты `:core:ui` (28/28) с `NoSuchMethodException: InputManager.getInstance`: метод убрали из платформы, а Espresso 3.7.0 в `InputController` ещё вызывает его через reflection. Код приложения был ни при чём — стоял сломанный стенд, поэтому Compose-тесты компонентов были недоступны. |
| 🔧 Fix | Создан AVD `Api36Test` (копия `Pixel_10`, `image.sysdir.1` → `android-36/google_apis_playstore/x86_64`): **29/29 тестов `:core:ui` зелёные**, включая ранее падавшие. Добавлен `BottomSheetFullHeightTest` — регрессионный тест на 16.3: шторка с `fillMaxHeight = true` и высоким контентом, `ButtonBar` должен быть виден; второй кейс проверяет, что шторка без `fillMaxHeight` не изменилась. |
| 📡 Blast Zone | Тесты и `docs/architecture.md` (раздел «Тесты»). Продовый код не менялся: фикс 16.3 перепроверен откатом — без него новый тест падает с «Применить is not displayed», с ним проходит. |
| 🧪 Проверки | `:core:ui:connectedDebugAndroidTest` на API 36 — 29 тестов, 0 падений. Отдельный тест запускается фильтром `-Pandroid.testInstrumentationRunnerArguments.class=<FQCN>`. |
| ⚠️ Risks | Для инструментальных тестов теперь нужен именно образ API 36 или старше; на API 37 они падают по причине стенда (записано в `docs/architecture.md`). Обновление Espresso до версии с поддержкой API 37 снимет ограничение — отдельная задача. |
| ✅ How to Verify | `./gradlew :core:ui:connectedDebugAndroidTest` на `Api36Test` — BUILD SUCCESSFUL. |

### 2026-12-09 — feat: убрать таббар, оставить одну кнопку добавления

| | |
|---|---|
| 🔍 Root Cause | Нижняя панель держала два таба — «Финансы» и «Настройки», хотя «Настройки» уже открывались с аватара в шапке Обзора, а второй таб вёл на тот же экран. Панель занимала 56 dp + 28 dp отступа на каждом экране и требовала собственной логики выбора таба, хаптики и тестов — при том что реальной навигации было одна кнопка «добавить операцию». |
| 🔧 Fix | `FloatingTabBar.kt` (257 строк) удалён вместе с `TabIndexForRouteTest` и `FloatingTabBarHapticsTest`. Вместо него `FloatingAddButton` — круг 48 dp в слоте `bottomBar` (высоту резервирует `Scaffold`, контент не перекрывается), с `navigationBarsPadding()`. В `MarleApp` кнопка показывается только при `currentRoute == Screen.Overview.route`. |
| 📡 Blast Zone | `:app` (MarleApp), `:core:ui` (компонент + 2 теста + строка `nav_settings` + комментарий в build.gradle). Экраны и ViewModel не тронуты. `Settings` остаётся доступным с аватара, `OverviewTopBar` не менялся. `nav_overview` сохранена — она заголовок в `Dashboard.kt`. |
| 🧪 Проверки | `:app:compileDebugKotlin`, `testDebugUnitTest checkModuleBoundaries`, `:app:assembleDebug` — BUILD SUCCESSFUL. На устройстве (Api36Test, Android 16, жесты): кнопка «+» на Обзоре (низ 28 dp от края), открывает «New entry» без панели, возврат восстанавливает кнопку, аватар открывает настройки, на прочих экранах кнопки нет. |
| ⚠️ Risks | Удалена хаптика переключения таба — вернуть её больше негде, кроме кнопки; на саму кнопку хаптику не добавлял (её и раньше не было у `AddSlot`). Если в будущем появится третий основной раздел, навигацию придётся проектировать заново — это осознанная цена решения. |
| ✅ How to Verify | Запустить приложение: на Обзоре одна круглая кнопка «+» над полосой жеста; в «Настройки» — только через аватар; на экране добавления нижней панели нет. |

### 2026-12-09 — test: Compose-тесты виджетов дашборда

| | |
|---|---|
| 🔍 Root Cause | У `feature/overview` не было тестового стенда (`testInstrumentationRunner` + androidTest-зависимости), а два существующих теста проверяют исходники как текст. Виджеты дашборда принимают простые данные и тестируются без ViewModel — этим никто не пользовался. |
| 🔧 Fix | Проведён стенд, 10 тестов на компоненты: `FinanceWidget` (сумма/доходы/расходы, переключатель режима, маскировка трёх сумм), `ActiveTasksCard` (три состояния: в работе / «взять задачу» / пусто), `CashbackCard` (подсказка при пустоте, категории начиная с самой выгодной), `TransactionRow` (сумма видна без приватности, с приватностью помечена как скрытая). Экраны и `Dashboard` не менялись — все компоненты уже публичные. |
| 📡 Blast Zone | Только `feature/overview`: 1 gradle-файл + 4 файла тестов. Прод-код не тронут. |
| 🧪 Проверки | `:feature:overview:connectedDebugAndroidTest` на `Api36Test` — 10 тестов, 0 падений. Red-proof: подмена ветки `hasBacklogTasks` на `overview_tasks_empty` роняет `suggests_taking_task_when_only_backlog_remains` с «'No tasks in progress, pick a new one' is not displayed», после возврата — зелёный. `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Два падения на первом прогоне были не багом, а неверным ожиданием: на API 31+ `MaskedAmountText` не удаляет текст, а помечает сумму `contentDescription` (визуально блюр). Тесты теперь проверяют ровно этот контракт — если маскировку переделают на удаление текста, они сломаются, и это будет повод пересмотреть контракт, а не подкрутить тест. |
| ✅ How to Verify | `./gradlew :feature:overview:connectedDebugAndroidTest` при запущенном `Api36Test`. |

### 2026-12-09 — test: Compose-тесты экранов кешбэка

| | |
|---|---|
| 🔍 Root Cause | В `feature/cashback` 1498 строк экранного кода и один тест — на пилюли банков (`CashbackPillTest`). Пустое состояние списка, сортировка по проценту, фильтр справочника и валидация формы не проверялись; `testInstrumentationRunner` в модуле тоже не был задан. |
| 🔧 Fix | Добавлен `testInstrumentationRunner`, три экранных composable стали `internal` (`CashbackGroupList`, `CashbackCategoriesScreenContent`, `CashbackCategoryFormScreenContent`). 10 тестов: пустое состояние, ожидание данных, подпись категории с процентом, «самая выгодная сверху» (по `boundsInRoot`), фильтр по запросу, пустой результат поиска, удаление только у своих категорий, сохранение недоступно без имени, доступно с именем, имя уходит без пробелов. |
| 📡 Blast Zone | Только `feature/cashback`: 1 gradle-файл, видимость трёх composable, 3 файла тестов. Прод-поведение не менялось. |
| 🧪 Проверки | `:feature:cashback:connectedDebugAndroidTest` на `Api36Test` — 11 тестов (10 новых + пилюли), 0 падений. Red-proof: `name = name.trim()` → `name = name` роняет `submitted_name_is_trimmed` с `expected:<Продукты> but was:<  Продукты  >`, после возврата — зелёный. `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Процент в тесте сравнивается через `formatPercent(...)`, чтобы не зависеть от локали: литерал «5%» на разных локалях может стать «5 %». Тесты на устройстве — в CI без эмулятора не гоняются. |
| ✅ How to Verify | `./gradlew :feature:cashback:connectedDebugAndroidTest` при запущенном `Api36Test`. |

### 2026-12-09 — test: Compose-тесты экранов целей

| | |
|---|---|
| 🔍 Root Cause | `feature/goals` — 1233 строки экранного кода и один тест, который читает исходник как текст (`GoalDeadlineCardTest`). Состояния «загрузка / пусто / список», маскировка сумм и валидация формы новой цели не проверялись ничем. |
| 🔧 Fix | Проведены `androidTestImplementation` + runner, `GoalsScreenContent` и `AddGoalScreenContent` стали `internal`. 7 тестов: пустое состояние, ожидание данных (при `null` заглушка «Нет целей» не показывается), список по имени, маскировка сумм через `contentDescription`, кнопка «Добавить цель» выключена без имени и без суммы, одни пробелы не считаются именем, в колбэк уходит `1 500` → `150_000` минорных. |
| 📡 Blast Zone | Только `feature/goals`: 1 gradle-файл, видимость двух composable, 2 файла тестов. Прод-поведение не менялось. |
| 🧪 Проверки | `:feature:goals:connectedDebugAndroidTest` на `Api36Test` — 7 тестов, 0 падений. Red-proof: инверсия `goals.isEmpty()` в экране роняет `shows_empty_state_when_there_are_no_goals` с «'No goals' is not displayed», после возврата — зелёный. `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Тесты на устройстве: без эмулятора не гоняются. `GoalStatus`-плашки проверяются косвенно (через `goalStatus` в `core:common`), отдельного теста на баннеры нет — рисование зависит от текущей даты. |
| ✅ How to Verify | `./gradlew :feature:goals:connectedDebugAndroidTest` при запущенном `Api36Test`. |

### 2026-12-09 — test: Compose-тесты экранов категорий

| | |
|---|---|
| 🔍 Root Cause | `feature/categories` — 1100+ строк экранного кода без единого теста: логика `CategoriesViewModel` покрыта в `core:presentation`, а состояния экранов (загрузка / пусто / список) и валидация формы не проверялись ничем. Стенд был виноват вдвойне: без `androidTestImplementation` тесты нечем было запускать. |
| 🔧 Fix | В модуль проведены `androidTestImplementation` (junit, ext-junit, runner, compose-ui-test-junit4) и `debugImplementation(ui-test-manifest)`, добавлен `testInstrumentationRunner`. Приватные `CategoriesScreenContent` / `AddCategoryScreenContent` стали `internal` — тесты видят состояние без ViewModel, навигация подменяется пустым `rememberNavController()`. |
| 📡 Blast Zone | Только `feature/categories`: 2 файла тестов, 1 gradle-файл, видимость двух composable. Прод-поведение не менялось — `internal` в библиотечном модуле доступен только внутри модуля и его тестов. |
| 🧪 Проверки | `:feature:categories:connectedDebugAndroidTest` на AVD `Api36Test` — 6 тестов, 0 падений. Red-proof: инверсия `isEmpty()` в экране списка роняет `lists_expense_and_income_categories` с «'Продукты' is not displayed», после возврата — зелёный. `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Тесты живут на устройстве: в CI без эмулятора они не гоняются, обычный `testDebugUnitTest` их не видит. `AddCategoryScreenContent` тянет `rememberVisualSelectionResult` — при изменении навигации визуального пикера сигнатура теста поплывёт. |
| ✅ How to Verify | `./gradlew :feature:categories:connectedDebugAndroidTest` при запущенном `Api36Test`. |

### 2026-12-09 — refactor: удалить мёртвую копию `ActionCard`

| | |
|---|---|
| 🔍 Root Cause | `core/ui/.../components/ActionCard.kt` не вызывался ни с одного экрана: единственные ссылки — собственные `@Preview`. Пункт 18.4 считал его одной из «трёх реализаций строки», хотя документация ДС всегда описывала overview-версию (`wrapper` 328×76). |
| 🔧 Fix | Файл удалён (154 строки). Оставшиеся два компонента дублями не являются: `EntityRow` — `actionCard` макета (64 dp, аватар), `feature/overview/ActionCard` — `wrapper` (76 dp, тень, один вызов). Сводить их — смена макета, не дедупликация. |
| 📡 Blast Zone | `:app` подключает `core.ui.components.*` — проверил, что `ActionCard` там не упоминается. 8 вызовов `EntityRow` (cashback, settings) и `OverviewScreen` не тронуты. |
| 🧪 Проверки | `:core:ui:compileDebugKotlin :feature:overview:compileDebugKotlin :app:compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest checkModuleBoundaries` — зелёные. `git grep -I 'ActionCard'` — остались только overview-версия и её импорт. |
| ⚠️ Risks | Если кому-то понадобится карточка с подписью и шевроном, 48-й иконкой — компонент придётся писать заново; но за 3 месяца он ни разу не понадобился ни одному экрану. |
| ✅ How to Verify | Метрика «Предстоящие события» на дашборде рисуется как раньше (overview-версия не менялась). |

### 2026-12-09 — fix: бар в шторках выбора срока прижат к низу

| | |
|---|---|
| 🔍 Root Cause | После снятия полураскрытия (16.3) шторка стала на всю высоту, но `ButtonBar` шёл сразу за `DatePicker` — кнопки висели в середине, ниже них оставалось ~200 dp пустого места. Пикер занимал свою натуральную высоту, а не отданную шторкой. |
| 🔧 Fix | В четырёх шторках срока пикер получает `Modifier.fillMaxWidth().weight(1f)` — тот же приём, что в шторке периода (`History`): календарь забирает свободную высоту, бар уезжает к низу. Файлы: `AddGoalScreen`, `EditGoalScreen`, `EditTransactionScreen`, `TaskFormScreen`. |
| 📡 Blast Zone | Только эти 4 шторки. Остальные 8 вызовов `UniversalBottomSheet` не тронуты. Тест `TaskFormDeadlineTest` проверял исходник буквально (`DatePicker(state = datePickerState)`), поэтому утверждение заменено на `DatePicker(`, `state = datePickerState` и `.weight(1f)`. |
| 🧪 Проверки | `:feature:goals/transactions/tasks:compileDebugKotlin`, `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL. На Pixel_10: шторка «Срок» в «Новая цель» и в новой задаче — календарь целиком (28–31), «Отмена» / «Применить» внизу над полосой жеста. |
| ⚠️ Risks | Пустое место не исчезло, а переехало внутрь пикера (между сеткой и баром) — это неизбежно при календаре фиксированной высоты; альтернатива — сжимать сетку, чего M3 `DatePicker` не умеет. При холодном старте эмулятора один раз прилетел ANR, но вместе с `com.android.phone` и `gms` — окружение, после перезапуска не повторился. |
| ✅ How to Verify | Открыть «Новая цель» → «Установить срок»: кнопки внизу экрана, а не под календарём. |

### 2026-12-08 — fix: шторки на всю высоту открываются полностью (регрессия 16.3)

| | |
|---|---|
| 🔍 Root Cause | `UniversalBottomSheet` по умолчанию открывается на якоре `PartiallyExpanded` (`skipPartiallyExpanded = false`), а при `fillMaxHeight = true` контент занимает всю высоту. В итоге видна ровно половина шторки: календарь обрезан на 20-м числе, `ButtonBar` с «Применить» / «Отмена» за границей экрана. `uiautomator` подтвердил: верх шторки на `y=1212` = 2424/2. |
| 🔧 Fix | `BottomSheet.kt`: `rememberModalBottomSheetState(skipPartiallyExpanded = sheetSkipsPartialExpansion(skip, fillMaxHeight))`, функция `internal` — `skip || fillMaxHeight`. Вызовы не менялись: `AddGoalScreen`, `EditGoalScreen`, `EditTransactionScreen` передают `fillMaxHeight = true` и получили раскрытие автоматически. |
| 📡 Blast Zone | `UniversalBottomSheet` (12 вызовов). Шторки без `fillMaxHeight` работают как раньше — проверено юнит-тестом, `History` (период) и `TaskFormScreen` уже передавали `skipPartiallyExpanded = true` и не меняются. Заодно снята неверная гипотеза из бэклога: `TaskFormScreen` кнопки не терял. |
| 🧪 Проверки | Новый `core/ui/src/test/.../BottomSheetPartialExpansionTest.kt`; `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL; `:app:installDebug`; на Pixel_10 шторка «Срок» в «Новая цель» раскрыта полностью — видны 28–31 и обе кнопки. |
| ⚠️ Risks | Compose-instrumented тесты в `:core:ui` на образе Android 17 падают все (28/28) с `NoSuchMethodException: InputManager.getInstance` (Espresso vs API 37) — визуальную проверку делал только на устройстве. Под кнопками остаётся пустая область ~200 dp: контент короче шторки, прижимать ли бар к низу — решение по макету. |
| ✅ How to Verify | Открыть «Новая цель» → «Установить срок»: шторка на весь экран, кнопки «Применить» / «Отмена» видны и нажимаются. |

### 2026-12-08 — fix: `ButtonBar` не заезжает под системный жест

| | |
|---|---|
| 🔍 Root Cause | Приложение рисует edge-to-edge, экраны отдают нижний инсет бару (`contentWindowInsets = systemBars.only(Top)`), но `ButtonBar` не добавлял `navigationBarsPadding()` — на устройстве системная жестовая полоса рисовалась поверх кнопки «Сохранить». |
| 🔧 Fix | В `ButtonBar` добавлен `navigationBarsPadding()` после фона и до padding 8/16; для шторок заведён `LocalButtonBarAppliesNavigationInset` (по умолчанию `true`), `UniversalBottomSheet` передаёт `false` — инсет там уже применил `ModalBottomSheet`. |
| 📡 Blast Zone | `core/ui`: `ButtonBar` (32 вызова) и `UniversalBottomSheet` (8 экранов). Контент экранов не менялся — сдвинулся только бар. |
| 🧪 Проверки | `testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL. На эмуляторе Pixel_10 (1080×2424, 420 dpi, инсет 24 dp): «Новая запись», «Категории расходов» / «Добавить категорию», «Новая цель» / «Добавить цель» — бар стоит над полосой; скриншоты до/после сравнены. |
| ⚠️ Risks | На трёхкнопочной навигации инсет 48 dp — бар станет выше; для шторок флаг выключен, но их кнопки сейчас всё равно обрезаны (новый пункт 16.3). |
| ✅ How to Verify | Открыть любую форму с нижним баром: кнопка не должна пересекаться с полосой жеста. |

### 2026-12-08 — fix: убрать импорт удалённого `Bar` в `ComponentPreview`

| | |
|---|---|
| 🔍 Root Cause | После удаления `Bar.kt` модуль `:app` перестал собираться: `ComponentPreview.kt` импортировал `com.example.marle.core.ui.components.Bar`. Проверка в коммите `cb4ff4c` шла только по `\bBar(`, поэтому импорт не попал в выборку. |
| 🔧 Fix | Удалён один импорт; файл и так подключает пакет через `components.*`. |
| 📡 Blast Zone | `:app` — превью компонентов, на прод-код не влияет. |
| 🧪 Проверки | `:app:compileDebugKotlin` и `:app:installDebug` — BUILD SUCCESSFUL. `git grep -E 'components\.Bar$|\bBar\('` — пусто. |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | `./gradlew :app:assembleDebug` проходит. |

### 2026-12-08 — chore: закрыть 12.32 (FTS4) и 16.2 (инсет бара)

| | |
|---|---|
| 🔍 Root Cause | 12.32 описывал расхождение триггеров и отсутствие бэкфилла; по коду обе половины уже неверны: `MIGRATION_6_7` создаёт те же `room_fts_content_sync_*`, а `MIGRATION_15_16` делает `rebuild` индекса. |
| 🔧 Fix | Кода не менял: пункт закрыт как невоспроизводимый, 16.2 — как сделанный; в бэклог добавлен найденный при проверке баг 16.3 (шторки с `ButtonBar` обрезают кнопки). |
| 📡 Blast Zone | Только `docs/backlog.md` и `docs/archive/backlog-done.md`. |
| 🧪 Проверки | `:core:data:connectedDebugAndroidTest` — 86 тестов, 0 падений (миграции 1→13 и 15→16 с пересборкой FTS). |
| ⚠️ Risks | 16.3 не исправлен: в шторке срока кнопки недоступны — отдельная задача. |
| ✅ How to Verify | `git grep -n '12.32\|16.2' -- docs/backlog.md` — только ссылки внутри закрытых записей. |
### 2026-12-08 — chore: починить окружение сборки (JDK 21)

| | |
|---|---|
| 🔍 Root Cause | `JAVA_HOME` пуст, у JBR из Android Studio нет `lib/jvm.cfg`, отдельного JDK в системе нет — `./gradlew` не запускался, поэтому фиксы дизайн-системы от 2026-12-07 ушли в коммиты без компиляции и прогона тестов. |
| 🔧 Fix | Установлен Eclipse Temurin JDK 21.0.13.1 в `%LOCALAPPDATA%\jdks\temurin-21` (winget не работал — дистрибутив скачан с `api.adoptium.net`); `JAVA_HOME` и `bin` в `PATH` прописаны на уровне пользователя. |
| 📡 Blast Zone | Только локальное окружение: код, Gradle-конфиги и БД не тронуты. `gradlew --version` → Gradle 9.7.1, Launcher JVM 21.0.13.1. |
| 🧪 Проверки | `compileDebugKotlin testDebugUnitTest checkModuleBoundaries` — BUILD SUCCESSFUL: 799 тестов, 0 падений, 0 ошибок. Отдельно пересобраны `:core:ui` и `:core:designsystem` — `SegmentedControl`, strong-токены, `Checkbox`, `UniversalBottomSheet` компилируются (впервые проверены компилятором). |
| ⚠️ Risks | Настройки применены к профилю пользователя — Android Studio подхватит их после перезапуска. 27 предупреждений компилятора в тестах (`USELESS_CAST`, лишние `!!`) были и до этой правки. |
| ✅ How to Verify | `./gradlew testDebugUnitTest` проходит без ручной установки `JAVA_HOME`. |

### 2026-12-08 — refactor: удалить мёртвый компонент `Bar`

| | |
|---|---|
| 🔍 Root Cause | `core/ui/.../components/Bar.kt` не имел ни одного вызова: `git grep -I '\bBar('` находил только собственное объявление; контейнеры чипов давно перешли на `ChipsBar`, `BarCloud` используется в `AddCashbackScreen`. |
| 🔧 Fix | Файл удалён; из `History.kt` убраны два мёртвых импорта — `Bar` и `BarCloud`. `ChipsBar` и `BarCloud` не тронуты. |
| 📡 Blast Zone | `:core:ui`, `:feature:transactions`. `Bar` не экспортировался в документацию дизайн-системы и не упоминался на экранах. |
| 🧪 Проверки | `:core:ui:compileDebugKotlin`, `:feature:transactions:compileDebugKotlin`, `:feature:cashback:compileDebugKotlin` — BUILD SUCCESSFUL. |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | `git grep -I '\bBar('` — пусто; экраны `History` и `AddCashbackScreen` собираются. |

### 2026-12-07 — docs: сжать спеку целей в один файл

| | |
|---|---|
| 🔍 Root Cause | Спека целей занимала 7 файлов (~540 строк) с повторами: вступление и слои дублировались, экраны описывались отдельно от правил и модели. |
| 🔧 Fix | Всё сведено в `docs/ui/screens/goals.md` (139 строк): экраны и маршруты, поведение, статусы и плашки, слои, модель, правила и неочевидные места, расхождения с макетом, ограничения, источники. Папка `screens/goals/` удалена; ссылки в `docs/ui/README.md` и `AGENTS.md` обновлены. |
| 📡 Blast Zone | Только документация: `docs/ui/`, `AGENTS.md`. Код, Gradle и БД не тронуты. Архив `goals-decisions-and-risks-2026-11.md` намеренно оставлен со старой ссылкой — исторический артефакт. |
| 🧪 Проверки | Скан живых `.md`: 0 битых относительных ссылок (33 файла). `git grep 'screens/goals/'` вне архива и истории — пусто. Все 11 технических пунктов и таблица маршрутов на месте. |
| ⚠️ Risks | Детали, которых не было в списке обязательных (дополнительные скрытые слои, точные dp отдельных блоков), не перенесены — восстанавливаются из истории git. |
| ✅ How to Verify | Открыть `docs/ui/screens/goals.md` — таблицы экранов и слоёв на месте; `docs/ui/screens/goals/` отсутствует. |

### 2026-12-07 — docs: сжать бэклог

| | |
|---|---|
| 🔍 Root Cause | 776 строк: 34 из 60 пунктов — «не делать или не сейчас», размазанные по разделам; 8 `quick-fix` устарели после починки. |
| 🔧 Fix | `docs/backlog.md` переписан: открытые (5.5, 12.32, 12.14, 16.2) — с деталями, 15 идей — списком, 32 `wontfix`/`deferred`/`declined`/`superseded` — таблица «что · статус · почему/триггер». 8 исправленных пунктов перенесены в `docs/archive/backlog-done.md` §22. |
| 📡 Blast Zone | Только `docs/backlog.md` и `docs/archive/backlog-done.md`. Код, Gradle и БД не тронуты. |
| 🧪 Проверки | Все 60 пунктов пересчитаны и распределены: 19 `wontfix`, 15 `deferred` (13 в таблице + 12.32, 12.14 живые), 15 идей, 4 открытых, 8 done, 3 closed/rejected; битых ссылок нет. |
| ⚠️ Risks | Детали отложенных пунктов (точные dp, id узлов Figma) сжаты до триггера — восстанавливаются из истории git до этого коммита. |
| ✅ How to Verify | `docs/backlog.md` — 181 строка вместо 776; `git grep '14.2'` находит пункт в `backlog-done.md`. |

### 2026-12-07 — chore: удалить мёртвые CashbackSummary и строки

| | |
|---|---|
| 🔍 Root Cause | `CashbackSummary` и `buildCashbackSummary` остались от старой сводки виджета и использовались только тестами; строки `cashback_widget_range/summary` и плюралы `cashback_widget_categories/banks` не использовались в Kotlin. |
| 🔧 Fix | Удалены data class, функция и 3 теста в `CashbackCalcTest`; из `values/strings.xml` и `values-en/strings.xml` убраны 4 ресурса. `parsePercentInput` и `transactions_count_percent` сохранены. |
| 📡 Blast Zone | Только `core/presentation` и ресурсы `feature/overview`. Код виджета, БД и навигация не тронуты. |
| 🧪 Проверки | `git grep buildCashbackSummary` и поиск удалённых строк — 0 совпадений; `git diff --check` чисто. Компиляция недоступна: JDK сломан. |
| ⚠️ Risks | Если внешний модуль (не в репозитории) использовал `CashbackSummary`, он сломается; в проекте ссылок нет. |
| ✅ How to Verify | `git grep -n 'CashbackSummary\|cashback_widget_range\|cashback_widget_summary'` — пусто; `:core:presentation` компилируется после починки JDK. |

### 2026-12-07 — fix: поправить компоненты по бэклогу

| | |
|---|---|
| 🔍 Root Cause | `CategoryAvatar` был круглым вместо r16; контент шторки имел нижний отступ 16 вместо 24, а `ButtonBar` добавлял ещё 8 и в полноэкранных `Scaffold`; у `Checkbox` не было error-состояния; `SegmentedControl` делил ширину поровну, игнорировал gap 14 и padding 12. |
| 🔧 Fix | Аватары — `RoundedCornerShape(Radius.lg)`; шторка — `bottom = Spacing.lg` + `LocalButtonBarBottomPadding = 0.dp` внутри, `ButtonBar` берёт отступ из CompositionLocal (по умолчанию 8); `Checkbox` получил `error: Boolean = false` и приоритет `disabled → error → selected`; `SegmentedControl` считает ширины через `TextMeasurer`, gap 14, padding 12. |
| 📡 Blast Zone | `core/ui`: `CategoryAvatar`, `BottomSheet`, `ButtonBar`, `Checkbox`, `SegmentedControl`. Вызовы `ButtonBar` в шторках и `Scaffold` (`AddCashbackScreen`, `CategoriesScreen`); сегменты в кешбэке, дашборде и задачах. Логика и БД не тронуты. |
| 🧪 Проверки | `git diff --check` чисто; `CircleShape` и `segmentWidthPx` в изменённых файлах отсутствуют; все вызовы сегментов текстовые; импорты сверены. Компиляция недоступна: JDK сломан. |
| ⚠️ Risks | `SegmentedControl` — самый рискованный: `TextMeasurer` и новые веса не проверены компилятором/эмулятором; возможны округления и сдвиг индикатора. Визуальный прогон шторки и чекбокса не выполнен. |
| ✅ How to Verify | 1) Шторка с футером: снизу 24, кнопки не задвоены. 2) Полноэкранный `ButtonBar` — прежние 8. 3) Аватар — скругление 16. 4) `Checkbox(error = true)` — красная рамка. 5) Сегменты: ширины по тексту, иконка→текст 14. |

### 2026-12-07 — fix: выровнять strong-типографику с Figma

| | |
|---|---|
| 🔍 Root Cause | `caption_strong`, `label1_strong`, `label2_strong` были Medium, у `label2_strong` line-height 16; в Figma — SemiBold, у `label2_strong` 14/20. |
| 🔧 Fix | В `Type.kt` три стиля переведены на SemiBold; `label2_strong` — 14/20. `h6` уже совпадал. |
| 📡 Blast Zone | Все потребители `label1_strong` (9 файлов) и `label2_strong` (5), включая чип кешбэка; `caption_strong` — глобально. Логика и размеры вне текста не тронуты. |
| 🧪 Проверки | `git diff --check` чисто; значения сверены с Figma-таблицей `typography.md`. Компиляция недоступна: JDK сломан. |
| ⚠️ Risks | Визуальный прогон не выполнен; возможны сдвиги строк из-за line-height 20 у `label2_strong`. |
| ✅ How to Verify | Открыть экран кешбэка: подписи чипов и кнопок — SemiBold 14/20; `caption_strong` — SemiBold 12/16. |

### 2026-12-07 — chore: убрать мусор из репозитория

| | |
|---|---|
| 🔍 Root Cause | В git лежали локальный лог Kotlin daemon, черновик палитры, 5 старых планов и 20 команд, ссылающихся на отсутствующих агентов `everything-claude-code:*`; рядом — неиспользуемый `@opencode-ai/plugin`, артефакты specs-cli и 1,58 ГБ `build/`. |
| 🔧 Fix | Удалён `.kotlin/errors/*.log` (+ `/.kotlin/` в `.gitignore`); планы и 20 ECC-команд перенесены в `.superpowers/archive/` (вне git), оставлены `harness-audit`, `ponytail`, `quality-gate`; светлые hex из `pal.txt` записаны в `colors.md` как кандидат, файл удалён; удалены `config/`, `specs/`, `data/`, `.opencode/node_modules` и `package*.json`; `docs/prd/app/todo.md` → `tasks.md`; снесены все `build/` (1,58 ГБ); из `opencode.json` убран блок `command` с 20 ссылками на удалённые файлы. |
| 📡 Blast Zone | Только гигиена репозитория и доки: `.gitignore`, `.opencode/{plans,commands}`, `pal.txt`, `docs/design-system/foundations/colors.md`, `docs/prd/app/tasks.md`. Код приложения, схема БД, Gradle-конфиги и навигация не тронуты. |
| 🧪 Проверки | `git status` — только ожидаемые удаления/изменения, посторонних файлов нет; `git grep todo.md` — только история/архив; в `colors.md` добавлены 3 значения, ссылки не менялись. |
| ⚠️ Risks | Планы и ECC-команды после коммита есть только в `.superpowers/archive/` (вне git): `git clean -xfd` их удалит, восстановление — из истории git до этого коммита. PRD-статусы `cashback`/`settings`/`tasks` оставлены `In progress`: экраны подключены в `NavGraph`, решение о `Done` — продуктовое. |
| ✅ How to Verify | 1) В `.opencode/commands` — 3 файла. 2) `pal.txt`, `config/`, `specs/`, `data/`, `.opencode/node_modules` отсутствуют. 3) `docs/prd/app/` — `tasks.md` без `todo.md`. 4) `Get-ChildItem -Recurse -Directory -Filter build` — 0. |

### 2026-12-07 — docs: вернуть компоненты в дизайн-систему

| | |
|---|---|
| 🔍 Root Cause | После разделения `docs/design-system` и `docs/ui` каталог компонентов оказался в UI, хотя компонент — часть дизайн-системы; экран `OverviewScreen` при этом лежал среди компонентов. |
| 🔧 Fix | `docs/ui/components/*` → `docs/design-system/components/`; `overview-screen.md` → `docs/ui/screens/overview.md`. Обновлены README дизайн-системы и UI, `AGENTS.md`, ссылки. |
| 📡 Blast Zone | Только документация: `docs/design-system/`, `docs/ui/`, `AGENTS.md`. Код, Gradle и БД не тронуты. |
| 🧪 Проверки | Обход Markdown: 0 битых относительных ссылок. `git grep ui/components` — только пути кода в ADR/backlog, не доки. |
| ⚠️ Risks | Содержимое компонентных спек не переписано — менялись пути и шапки. |
| ✅ How to Verify | 1) `docs/design-system/components/` — 7 файлов. 2) `docs/ui/` — `README.md`, `screens/overview.md`, `screens/goals/`. 3) Ссылки из `AGENTS.md` и README открываются. |

### 2026-12-03 — chore: почистить MCP и плагины OpenCode

| | |
|---|---|
| 🔍 Root Cause | Плагин `tbd` написан под API V1 и падал на каждом старте (`Missing key at ["default"]`); три Figma-интеграции (`figma-console`, `figma-bridge`, локальный `figma`) дублировали друг друга на 197 инструментов; глобальный конфиг был размазан по `opencode.json` + `opencode.jsonc` с четырьмя `.bak`-копиями; `@tarquinen/opencode-dcp` стоял в `package.json`, но нигде не подключался. |
| 🔧 Fix | В проектном `opencode.json` убраны `tbd`, `plugin` → `plugins`, удалён локальный `figma` MCP. Глобальный конфиг слит в один `opencode.jsonc` (оставлены `pencil` и `codegraph`), `figma-bridge` убран, `.bak*` вынесены в `%TEMP%\opencode\opencode-config-backup-2026-12-03`. Документация Figma переведена на `figma-console` (`docs/design-system/tooling.md`), старый `figma-mcp.md` — в архив. `@tarquinen/opencode-dcp` переустановлен из npm (git-версия была без `dist/`) и добавлен в глобальный `plugins`. |
| 📡 Blast Zone | Только конфигурация OpenCode и доки: `opencode.json`, `~/.config/opencode/opencode.jsonc`, `docs/design-system/tooling.md`, `docs/archive/figma-opencode-mcp-2026-12.md`. Код приложения, Gradle и БД не тронуты. |
| 🧪 Проверки | Лог: `config.updated`, `mcp connected` (figma-console 134 инструмента, codegraph, pencil), `loading plugin` без `tbd`; `loading plugin id=@tarquinen/opencode-dcp` без ошибок. `git grep figma-bridge` по живым докам — пусто. |
| ⚠️ Risks | `figma-console` работает только при подключённом Desktop Bridge plugin; без него чтение токенов недоступно. Версия 2.5.1 (`@latest`) не подключается к текущей сборке OpenCode (`mcp connect failed: Method not found`), поэтому закреплена `1.46.0`. `opencode-dcp` подключён глобально, его `dcp.jsonc` пуст — работает на дефолтах; CLI `opencode plugin` падает с `no such column: project_id`, установка сделана вручную. Глобальный конфиг вне git — восстанавливается из бэкапа в `%TEMP%`. |
| ✅ How to Verify | 1) Перезапустить OpenCode — в логе нет `failed to load plugin`. 2) `figma_get_variables` отвечает или явно просит Desktop Bridge. 3) `pencil` и `codegraph` подключены, лишних Figma-серверов нет. |

### 2026-12-03 — docs: разделить дизайн-систему и UI приложения

| | |
|---|---|
| 🔍 Root Cause | `docs/design-system/` смешивал универсальные токены и специфику приложения: каталог компонентов главного экрана (8 файлов) и спеку фичи «Цели» (7 файлов). `goals/decisions-and-risks.md` был процессным логом ревью, а `figma-mcp.md` описывал уже выведенный сервер. Из-за этого дизайн-система не могла читаться как модель, не привязанная к экрану. |
| 🔧 Fix | В `design-system/` остались `foundations/*`, `best-practices.md`, `tooling.md` и новый `patterns.md` (состояния, формы, оверлеи, навигация, числа, доступность). Компоненты и экраны целей перенесены в `docs/ui/{components,screens/goals}`; процессный лог и старый Figma-док — в `docs/archive/`. Ссылки, `AGENTS.md` и каталоги обновлены, в списке модулей добавлен `tasks`. |
| 📡 Blast Zone | Только `docs/` и `AGENTS.md`; код, схема БД и зависимости не менялись. Внутренние ссылки живых доков проверены. |
| 🧪 Проверки | Скрипт обхода Markdown: 0 битых относительных ссылок. `git grep` по старым путям (`design-system/components`, `design-system/screens`, `figma-mcp.md`) — пусто. |
| ⚠️ Risks | Содержимое перенесённых спек не переписано — менялись только пути и шапки; исторические ссылки внутри архивных файлов не поддерживаются. `patterns.md` — новые правила, код им ещё не проверен. |
| ✅ How to Verify | 1) `docs/design-system/` содержит только foundations, patterns, best-practices, tooling. 2) `docs/ui/` открывается из `AGENTS.md`. 3) В Obsidian все ссылки кликаются. |

### 2026-12-03 — docs: навести порядок в документации

| | |
|---|---|
| 🔍 Root Cause | 60% документации (97 файлов, 1.46 MB) — процессные артефакты superpowers, которые не поддерживаются; `history.md` дорос до 565 KB, `backlog.md` — до 231 KB при 91 закрытом пункте; `about.md` противоречил коду (схема v21 против v29). |
| 🔧 Fix | Планы/спеки/аудиты → `.superpowers/archive/` (вне git); history и backlog разбиты на живые файлы + `docs/archive/history-2026-10.md`, `history-2026-11.md` и `backlog-done.md`; `improvement.md` влит в backlog (12.32); openspec выведен (`module-boundaries` → `docs/architecture/`); `about.md` заменён страницей `docs/architecture.md`; PRD получил `README.md`, `_template.md`, `product.md`. |
| 📡 Blast Zone | Только документация и комментарии: `docs/`, `AGENTS.md`, `adr/0001`, `.opencode/*`, `.gitignore`, строки в `build.gradle.kts`, `MigrationTest.kt`, `proguard-rules.pro`. Код приложения, схема БД и зависимости не менялись. |
| 🧪 Проверки | `checkModuleBoundaries` не запущен: в окружении нет рабочего JDK (JBR без `lib/jvm.cfg`) — проблема предсуществующая. Синтаксис `build.gradle.kts` проверен чтением. `git grep` — живых ссылок на удалённые файлы не осталось. |
| ⚠️ Risks | `.superpowers/archive/` вне git: `git clean -xfd` его удалит, но содержимое восстанавливается из коммита `655d713~1` (97 файлов `docs/superpowers`). Правка строки в `build.gradle.kts` не проверена сборкой. |
| ✅ How to Verify | 1) `git grep -nE 'docs/about\.md|openspec|docs/superpowers'` → пусто. 2) Размеры: `history.md` ≈ 37 KB, `backlog.md` ≈ 56 KB. 3) В Obsidian виден `docs/` без `superpowers`. |

### 2026-12-02 — fix: логотип мерчанта в виджете кешбэка

| | |
|---|---|
| 🔍 Root Cause | `CashbackCard` на главном рисовал стопку аватаров вручную: `Box` + `Icon(cashbackCategoryIcon(...))`. Подстановка логотипа мерчанта живёт в `CategoryAvatar` → `cashbackCategoryLogoRes` и вызывалась только в списке «Категории кешбэка» и форме добавления. Поэтому виджет всегда показывал иконку категории и не показывал ни логотип мерчанта, ни своё фото категории. |
| 🔧 Fix | В `CashbackCard` блок `Box + Icon` заменён на `CategoryAvatar(category = group.category, size = 40.dp)`; лишние импорты (`Icon`, `cashbackCategoryIcon`, `cashbackCategoryColorsOf`, `size`) удалены. `CategoryAvatar` даёт те же цвета и иконку 24dp в кружке 40dp, но сначала проверяет фото категории и логотип мерчанта по совпадению названия. Геометрия стопки, сортировка, бейдж `+N` и клик по карточке не менялись. |
| 📡 Blast Zone | `:feature:overview` — только `CashbackCard.kt` и новый структурный тест `CashbackWidgetAvatarTest`. `:core:ui` (`CategoryAvatar`, `cashbackCategoryLogoRes`, `EntityAvatar`), список категорий кешбэка, визард и экран мерчантов не тронуты. Публичные сигнатуры и DI не менялись. |
| 🧪 Тесты и сборка | RED→GREEN: `CashbackWidgetAvatarTest` сначала упал на отсутствии `CategoryAvatar` и наличии `imageVector = cashbackCategoryIcon`, после правки прошёл. Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL. |
| ⚠️ Risks | Логотип подставляется только при совпадении названия категории с мерчантом из справочника (Ozon, Пятёрочка, Wildberries и т.д.); преднастроенные «Продукты», «АЗС», «Все траты» остаются с иконкой. Фото/логотип рисуются через `EntityAvatar` с `ContentScale.Crop`, поэтому неквадратное фото обрежется по кругу. |
| ✅ How to Verify | 1) `./gradlew :feature:overview:testDebugUnitTest` — зелёный. 2) На главном в виджете «Кешбек» у категории, названной как мерчант, виден его логотип; у остальных — иконка. 3) Стопка, нахлёст и бейдж `+N` выглядят как раньше. |

### 2026-12-02 — feat: задачи в ручном бэкапе JSON/ZIP, CSV и XLSX

| | |
|---|---|
| 🔍 Root Cause | Бэкап собирал категории, транзакции, цели, кешбэк, мерчантов и настройки, но не читал `TaskRepository` и не имел секций/листов задач ни в одном формате. Поэтому после restore или import задачи не возвращались, хотя схема БД для них уже была. |
| 🔧 Fix | В `TaskDao`/`TaskRepository` добавлены `getAllOnce`, `insertAll`, `clearAll` (без изменения схемы). `BackupData` получил `tasks` и `hasTasks`; `BackupManager` пишет/читает массив `tasks` (JSON и ZIP), `CSVHelper` — секцию `#TASKS`, `XlsxWriter`/`XlsxReader` — лист `Tasks`; все поля `Task` сохраняются, `status` парсится терпимо к регистру. `BackupViewModel` передаёт задачи во все экспорты, при restore кладёт их в ту же транзакцию `BackupRestoreRepository.replaceAll` (задачи заменяются только если блок был в файле, старые бэкапы их не трогают), при import добавляет отсутствующие, сравнивая `title + createdAtMillis`. Версия JSON-формата оставлена 3: добавление задач обратно совместимо, новые поля читаются опционально. |
| 📡 Blast Zone | `:core:data` — `TaskDao`, `TaskRepository(Impl)`, `BackupRestoreRepository(Impl)`, DI `AppModule`; `:feature:backup` — `BackupManager`, `CSVHelper`, `XlsxWriter`, `XlsxReader`, `XlsxHelper`, `BackupViewModel`. Схема Room, миграции, навигация и UI-экраны не менялись. `restoreAll` теперь принимает бэкап только с задачами; остальные guard-условия прежние. |
| 🧪 Тесты и сборка | RED→GREEN: новые `BackupTasksFormatTest` (JSON/CSV/XLSX round-trip и чтение старых файлов без задач), тесты `TaskRepositoryImplTest`, `BackupRestoreRepositoryImplTest` (замена задач в транзакции, нет блока — не трогать), `BackupViewModelTest` (restore/import задач). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL, EXIT=0, `Границы модулей соблюдены: 15 модулей`. |
| ⚠️ Risks | Импорт считает задачу дублем по паре `title + createdAtMillis`: две разные задачи с одинаковым названием и временем создания будут пропущены. В CSV/JSON нет ID задач — после restore они получают новые автоинкрементные ID. Старые приложения, читающие бэкап, проигнорируют неизвестный массив `tasks`, но остальные данные восстановят. |
| ✅ How to Verify | 1) `./gradlew testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL. 2) Экспортировать JSON/ZIP, CSV и XLSX с задачами и восстановить каждый файл — задачи на месте, без дублей. 3) Восстановить бэкап без блока задач — существующие задачи остаются. |

### 2026-12-02 — fix: убран аватар категории из списка кешбэка

| | |
|---|---|
| 🔍 Root Cause | В `CashbackCategoryCard` перед названием стоял `CategoryAvatar(category, 40.dp)`. Он появился 2026-11-28 в `5abc222` вместе с подстановкой логотипов мерчантов, поэтому после обновления сборки в списке кешбэка появился дополнительный кружок, которого не было раньше. Это не регрессия правки фона от `15339c3`: та меняла только `UniversalCell` и плашки срока. |
| 🔧 Fix | Удалён вызов `CategoryAvatar` из `CashbackCategoryCard` и неиспользуемый импорт в `CashbackScreen.kt`. Компонент `CategoryAvatar`, подстановка логотипов мерчантов и их использование в виджете главного, визарде и списке категорий кешбэка оставлены без изменений. Строка теперь начинается с названия категории и банковских пилюль справа. Структурный тест `CashbackCardShadowTest`: добавлена проверка, что в `CashbackScreen.kt` больше нет `CategoryAvatar`. |
| 📡 Blast Zone | `:feature:cashback` — только `CashbackCategoryCard` в `CashbackScreen.kt` и его unit-тест. `:core:ui` (`CategoryAvatar`, `CashbackCategoryLogo`), `feature/overview` (виджет кешбэка), визард и экран настроек категорий не тронуты. Сигнатуры, навигация, БД и ViewModel не менялись. |
| 🧪 Тесты и сборка | RED: `:feature:cashback:testDebugUnitTest --tests '*CashbackCardShadowTest*'` — 3 теста, 1 failed (`cashback category card has no category avatar`, `cashback-avatar-red.log`). GREEN после удаления — тот же тест BUILD SUCCESSFUL (`cashback-avatar-green.log`). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL, EXIT=0, 14s (`cashback-avatar-suite.log`). На Pixel_10 после установки APK: в списке кешбэка текст начинается с левого паддинга карточки (`x=84`), аватар 40 dp слева отсутствует; банковские пилюли справа на месте. |
| ⚠️ Risks | Если аватар в списке был нужен по обновлённому макету, это продуктовый откат: вернуть можно одной строкой и импортом. Логотипы мерчантов по-прежнему видны в виджете на главном, визарде и списке категорий кешбэка. Тест структурный, потому что в `:feature:cashback` нет unit-инфраструктуры для проверки отсутствия composable; instrumented `CashbackPillTest` не запускался. |
| ✅ How to Verify | 1) `./gradlew :feature:cashback:testDebugUnitTest --tests '*CashbackCardShadowTest*'` — 3/3. 2) Полный прогон — BUILD SUCCESSFUL. 3) Открыть «Кешбэк»: в каждой карточке слева сразу название категории, без кружка с иконкой/логотипом; справа — прежние пилюли банков с процентами. |

### 2026-12-02 — fix: строки истории и плашки срока — белые elevated01

| | |
|---|---|
| 🔍 Root Cause | Строка операции `UniversalCell` — это `Card` с `containerColor = backgroundSurface01` (`#FAFAFA`), а карточка дня на «Истории операций» — `backgroundElevated01` (`#FFFFFF`). Внутри белой карточки каждая операция оставалась серой, поэтому блок читался серым. Плашки срока `GoalDeadlineCard` и карточка «Срок» в `TaskFormScreen` тоже были на `backgroundSurface01` — их тело совпадало с фоном `#FAFAFA`, хотя в Figma это `elevated/01` (`#FFFFFF`). |
| 🔧 Fix | `UniversalCell`: `containerColor` → `backgroundElevated01`. `GoalDeadlineCard` и `TaskFormScreen.TaskDeadlineCard`: `.background(backgroundSurface01, …)` → `.background(backgroundElevated01, …)`; `figmaShadow(SHADOW_1)` уже был. Форма, размеры, отступы и поведение не менялись. Структурные проверки: `CardShadowTest` (+1 тест), новый `GoalDeadlineCardTest` (2 теста), `TaskFormDeadlineTest` (+1 тест); в `:feature:goals` добавлены `testImplementation` JUnit/Kotest. |
| 📡 Blast Zone | `:core:ui` (`UniversalCell` — история, категории, главный и бета-дашборд), `:feature:goals` (`GoalDeadlineCard`), `:feature:tasks` (`TaskDeadlineCard`) — только цвет контейнера. `MetricTile` «Цель» на главном уже был на `elevated01`, его не трогали. Схема БД, ViewModel, навигация и тексты не затронуты. |
| 🧪 Тесты и сборка | RED: `:core:ui` — 46 тестов, 1 failed; `:feature:tasks` — 18/1; `:feature:goals` — 2/1 (`plate-red.log`). GREEN после правки — все три модуля BUILD SUCCESSFUL (`plate-green.log`). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL, EXIT=0, 1m 22s (`plate-suite.log`). Pixel_10 / Android 17, светлая тема: карточка дня в «Истории операций» y≈895–1105 — `#FFFFFF`, строка операции y=975 — `#FFFFFF`, фон `#FAFAFA`; плитка «Цель» на главном y=1040–1160 — `#FFFFFF`; плашка срока в форме новой цели y≈1260–1440 — `#FFFFFF`, по краям тень `#F7F7F7…F4F4F4`. |
| ⚠️ Risks | `UniversalCell` используется и вне истории: отдельные строки на экране категорий и в бета-дашборде теперь тоже белые. Внутри белых карточек они различимы только за счёт содержимого и `xsmall`-тени — визуальный обход всех таких экранов не делался. Тесты структурные: Compose-test зависимостей в этих модулях нет. |
| ✅ How to Verify | 1) Логи `plate-red.log` / `plate-green.log`: 3 падения → 0. 2) Лог `plate-suite.log`: BUILD SUCCESSFUL, EXIT=0. 3) Светлая тема: «История операций» — карточка дня и строки операции `#FFFFFF`; главный экран — плитка «Цель» `#FFFFFF`; «Новая цель» — плашка срока `#FFFFFF`. |

### 2026-12-01 — fix: карточки интерфейса переведены на elevated01 + тень Figma

| | |
|---|---|
| 🔍 Root Cause | В светлой теме `backgroundSurface01` и `backgroundSurface02` оба `#FAFAFA` (правка от 2026-12-01), поэтому все карточки, нарисованные на `surface01` без тени, слились с фоном: на «Настройках» пиксель внутри карточки и на фоне одинаковый `#FAFAFA`, границ не видно. Плюс 9 вызовов `figmaShadow(radius = …, offsetY = …, alpha = …)` дублировали числа из Figma руками, без единого источника правды. В Figma `Palka UI` карточки — `semantic/background/elevated/01` (`#FFFFFF`) + `light/shadow-1` (blur 32, dy 8, `#393939` @5%). |
| 🔧 Fix | В `core/designsystem/theme/Theme.kt` добавлен `enum class FigmaShadowStyle(NONE, SHADOW_1 32/8/0.05, SHADOW_2 40/8/0.10, SHADOW_3 50/8/0.15)` и перегрузка `Modifier.figmaShadow(shape, style)`; старая перегрузка с явными числами удалена, все 9 существующих вызовов переведены на именованные уровни (`SHADOW_1` для карточек/калькулятора, `SHADOW_2` для `TasksScreen` и чипа в калькуляторе). На `backgroundElevated01` + `SHADOW_1` переведены 11 контейнеров: `SettingsGroupCard`, `VisualPicker.PickerSection`, `RemindersScreen`, `CashbackCategoryCard`, `AddCashbackScreen.WizardCard`, невыбранные `LanguageOption`/`CurrencyOption`, `AboutScreen`, `BackupScreen`, `RecentTransactionsCard`, `feature/overview/ActionCard`. Тень ставится перед `clip`/`background`, иначе обрезается. |
| 📡 Blast Zone | `:core:designsystem` (токены тени), `:core:ui` (2 компонента + калькулятор), `:feature:settings`, `:feature:reminders`, `:feature:cashback`, `:feature:backup`, `:feature:overview`, `:feature:goals`, `:feature:tasks` — только цвет контейнера и модификатор тени. Тёмная тема: `figmaShadow` по-прежнему no-op, но `elevated01` (`#1C1B20`) контрастнее `surface01` (`#111014`), поэтому карточки там тоже стали видны. `BottomSheet`, `ButtonBar`, `FloatingTabBar`, `ShimmerEffect`, `UniversalCell`, `core/ui/ActionCard` (используется только в превью) не тронуты — это не карточки на плоскости. Схема БД, навигация, ViewModel не затронуты. |
| 🧪 Тесты и сборка | RED: 7 модулей, 15 новых проверок — `core:designsystem 12/2 failed`, `core:ui 45/2`, `settings 22/3`, `reminders 41/1`, `cashback 2/2`, `overview 4/4`, `backup 155/1` (`figmashadow-red.log`). GREEN после правки — все 7 модулей BUILD SUCCESSFUL (`figmashadow-green.log`). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL, EXIT=0 (`figmashadow-suite.log`). На Pixel_10 / Android 17 обойдены все 11 карточек: внутри `#FFFFFF`, сбоку/снизу тень `#F5F5F5…F2F2F2` с затуханием, фон `#FAFAFA`; до правки «Настройки» давали `#FAFAFA` во всех пробах. Остальные замеры: главная — кешбэк `#F6F6F6`/`#F2F2F2`, плитки `#F6F6F6`, «Активные задачи» `#F2F2F2` снизу, «Недавние операции» `#F5F5F5`/`#F1F1F1`; кешбэк и его мастер — `#F5F5F5`/`#F6F6F6`; язык и валюта — `#F6F6F6` по краям и `#F2F2F2` в зазоре; «О приложении» и «Бэкап» — `#F5F5F5`; «Напоминания» — `#F5F5F5`/`#F4F4F4`; «Оформление» — `#F6F6F6` и `#F3F3F3` в зазоре. |
| ⚠️ Risks | Тесты структурные (читают исходник): Compose-test зависимостей в этих модулях нет, `feature/cashback` получил только `testImplementation` JUnit/Kotest. `LightTheme.backgroundSurface01` остался `#FAFAFA` — секции и ячейки внутри карточек (`UniversalCell`) по-прежнему рисуются на нём, это ожидаемо. У `GoalDeadlineCard` и карточки срока в `TaskFormScreen` тело осталось `surface01` при наличии тени — тень видна, но заливка совпадает с фоном; вынесено в backlog. Тень выходит за границы карточки и в плотных списках (настройки, выбор языка) соседние ряды слегка перекрываются — при alpha 5% незаметно. |
| ✅ How to Verify | 1) `./gradlew testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL. 2) Логи `figmashadow-red.log` / `figmashadow-green.log`: 15 падений → 0. 3) Светлая тема, «Настройки»: карточки белые с мягкой тенью снизу, фон `#FAFAFA` (пиксели выше). |

### 2026-12-01 — fix: тени карточек кешбэка и плиток главного экрана

| | |
|---|---|
| 🔍 Root Cause | У `CashbackCard` и обеих `MetricTile` на главном экране не было shadow-модификатора: при первичной сборке Overview тени Figma не перенесли из-за несовпадения эффектов с `ElevationTokens` (`docs/history.md`, 2026-11-08), а позже точечно добавили только в `ActiveTasksCard`/карточки целей. После смены фона с `#F5F5F5` на `#FAFAFA` отсутствие тени стало заметнее: белая карточка отличается от фона всего на 5/255. |
| 🔧 Fix | В `CashbackCard` форма вынесена в `RoundedCornerShape(Radius.btn)`, в `MetricTile` — в `RoundedCornerShape(Radius.xl)`; в обеих цепочках перед `clip` добавлен `figmaShadow(shape = shape, radius = 32.dp, offsetY = 8.dp, alpha = 0.05f)`. Для структурных тестов в `:feature:overview` добавлены `testImplementation` JUnit/Kotest. Обновлены `metric-tile.md` и `cashback-card.md`. |
| 📡 Blast Zone | Только `:feature:overview`: два компонента и новый `OverviewCardShadowTest`. `figmaShadow` уже используется в задачах/целях и в тёмной теме остаётся no-op. `RecentTransactionsCard` и `feature/overview/ActionCard` не тронуты; `core/ui/ActionCard` и остальные экраны не затронуты. |
| 🧪 Тесты и сборка | RED: `:feature:overview:testDebugUnitTest` — `2 tests completed, 2 failed` (`overview-shadow-red.log`). GREEN после правки — BUILD SUCCESSFUL (`overview-shadow-green.log`). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL, EXIT=0, `Границы модулей соблюдены: 15 модулей` (`overview-shadow-suite.log`). На Pixel_10 / Android 17: слева от карточки кешбэка пиксель `#F5F5F5` на x=36 против `#FFFFFF` на x=42, под карточкой — `#F2F2F2` с затуханием; у плиток тень также видна. |
| ⚠️ Risks | Тень выходит за границы карточки; при плотном ряде две плитки могут перекрываться тенью, но alpha 5% делает это незаметным. В тёмной теме тень по-прежнему отключена намеренно. Остальные карточки Overview без тени — это отдельный долг, не расширял задачу. |
| ✅ How to Verify | 1) `./gradlew :feature:overview:testDebugUnitTest` — 2/2 зелёные. 2) Полный suite — BUILD SUCCESSFUL, EXIT=0. 3) Открыть главный экран в светлой теме: у кешбэка и обеих плиток есть мягкая тень снизу и по бокам. |

### 2026-12-01 — docs: версия БД 29 в справочнике проекта

| | |
|---|---|
| 🔍 Root Cause | `docs/about.md` сообщал «Current version: 23, 22 миграции», хотя после миграции срока БД имеет версию 29 и 28 зарегистрированных миграций. Расхождение сохранялось и до этой правки (реальная версия была 28). |
| 🔧 Fix | Одна строка: `Current version: **29**. 28 миграций (v1 → v29).` Код, схема и тесты не тронуты. |
| 📡 Blast Zone | Только документация; на сборку и поведение приложения не влияет. |
| 🧪 Тесты и сборка | Не требуются (docs-only). Полный прогон после смежных правок: `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` — BUILD SUCCESSFUL, EXIT=0 (`ux-bg-suite.log`). |
| ⚠️ Risks | None identified. |
| ✅ How to Verify | 1) Открыть `docs/about.md`, раздел Database: версия 29, 28 миграций. 2) Сверить с `version = 29` и 28 константами `MIGRATION_*` в `FinanceDatabase.kt`. |

### 2026-12-01 — fix: календарь срока задачи открывается развёрнутой шторкой

| | |
|---|---|
| 🔍 Root Cause | `UniversalBottomSheet` по умолчанию `skipPartiallyExpanded = false`: календарь срока в форме задачи открывался наполовину, кнопки «Отмена»/«Применить» оказывались ниже видимой области и требовали свайпа вверх. При ручной проверке на эмуляторе без свайпа шторка показывала только дату и сетку дней. |
| 🔧 Fix | В вызове шторки календаря срока добавлен `skipPartiallyExpanded = true`. Остальные параметры (`isScrollable = false`, `fillMaxHeight = true`) не изменены. |
| 📡 Blast Zone | Только `feature/tasks`: `TaskFormScreen.kt` и структурный тест в `TaskFormDeadlineTest.kt`. Компонент `core/ui/UniversalBottomSheet` и календарь формы целей не тронуты. |
| 🧪 Тесты и сборка | RED: новый тест упал (`17 tests completed, 1 failed`, `ux-bg-red.log`). GREEN: `:feature:tasks:testDebugUnitTest` BUILD SUCCESSFUL (`ux-bg-green.log`). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` → BUILD SUCCESSFUL, EXIT=0 (`ux-bg-suite.log`). На Pixel_10 / Android 17 после тапа по переключателю «Срок» кнопки «Отмена»/«Применить» видны сразу, без свайпа. |
| ⚠️ Risks | Поведение шторки изменено только в форме задач; в форме целей осталось прежним (полураскрытие). Тест структурный, Compose-клики не покрыты: compose-test зависимостей в `feature:tasks` нет. |
| ✅ How to Verify | 1) Логи `ux-bg-red.log` / `ux-bg-green.log`: RED → GREEN. 2) Лог `ux-bg-suite.log`: BUILD SUCCESSFUL, EXIT=0. 3) Открыть «Новая задача» → включить «Срок»: шторка календаря сразу во весь экран, кнопки «Отмена»/«Применить» видимы. |

### 2026-12-01 — fix: фон светлой темы приведён к #FAFAFA из макета

| | |
|---|---|
| 🔍 Root Cause | Figma `Palka UI` (`7379:86251`) задаёт фон экрана `#FAFAFA`, а `LightTheme.backgroundSurface02` в `Theme.kt` был `ColorPrimitives.Gray100` = `#F5F5F5`. Все экраны берут фон через этот токен (`MarleTheme` → `Surface`, `Scaffold.containerColor`). |
| 🔧 Fix | Одна строка в светлой теме: `backgroundSurface02 = ColorPrimitives.Gray50` (`#FAFAFA`). Тёмная тема (`Gray999`) не тронута. Обновлён `docs/design-system/foundations/colors.md`. |
| 📡 Blast Zone | `:core:designsystem` — только значение токена; `:core:ui` и все фичи читают его без изменений. `backgroundSurface01` уже `#FAFAFA`, тень/обводка и текст остались прежними; контраст текста `ColorContrastTest` не затронут. |
| 🧪 Тесты и сборка | RED: новый `LightThemeBackgroundTest` упал (`10 tests completed, 1 failed`, `ux-bg-red.log`). GREEN: `:core:designsystem:testDebugUnitTest` + `:feature:tasks:testDebugUnitTest` BUILD SUCCESSFUL (`ux-bg-green.log`). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` → BUILD SUCCESSFUL, EXIT=0, `Границы модулей соблюдены: 15 модулей` (`ux-bg-suite.log`). На Pixel_10 / Android 17 пиксель фона главного экрана = `250,250,250`. |
| ⚠️ Risks | Фон и `backgroundSurface01` теперь одного тона: границы карточек держатся на тени/обводке. Это сознательное решение владельца (backlog 11.41 закрыт «закрыть и забыть»). Все экраны вручную не обойдены, тёмная тема не перепроверялась. |
| ✅ How to Verify | 1) Логи `ux-bg-red.log` / `ux-bg-green.log`: RED → GREEN. 2) Лог `ux-bg-suite.log`: BUILD SUCCESSFUL, EXIT=0. 3) Светлая тема на устройстве: фон `#FAFAFA` (пиксель 250,250,250). |

### 2026-12-01 — feat: срок задачи в форме и миграция 28→29

| | |
|---|---|
| 🔍 Root Cause | Figma `Palka UI` / `7379:86251` «Новая задача» задаёт блок «Срок» — карточку 328×72 с текстом «Установить срок» и выключенным switch. У модели `Task` не было поля срока, в форме не было ни карточки, ни календаря, поэтому дату сохранить было некуда. Задачи не участвуют в бэкапе, формат CSV/XLSX/JSON менять не требовалось. |
| 🔧 Fix | Добавлен `Task.deadlineEpochDay: Long? = null` (`LocalDate.toEpochDay()`, как у `Goal`); версия БД 28→29 и `MIGRATION_28_29` (`ALTER TABLE tasks ADD COLUMN deadlineEpochDay INTEGER`, nullable — старые задачи остаются без срока), зарегистрирована в `allMigrations()`, экспортирована схема `29.json`. `TasksViewModel.addTask/updateTask` приняли `deadlineEpochDay` с дефолтом `null`. В `TaskFormScreen` добавлены состояние срока, карточка с `Switch` (вкл — календарь, выкл — очистка), `DatePicker` в `UniversalBottomSheet` и поле даты; строки `tasks_deadline_*` добавлены в ru/en. |
| 📡 Blast Zone | `:core:data` (`Task`, `FinanceDatabase`, схема, новый instrumented-тест миграции), `:core:presentation` (`TasksViewModel`, новый тест), `:feature:tasks` (форма, строки, новый структурный тест). `TaskDao`, репозитории, бэкап, остальные экраны и границы модулей не тронуты: старые вызовы ViewModel работают благодаря дефолтному аргументу. |
| 🧪 Тесты и сборка | RED: structural-тесты и тест ViewModel упали до правки (`deadline-red.log`, `deadline-red-structural.log`); новый instrumented-тест миграции написан вместе с RED. GREEN: `:core:data:testDebugUnitTest :core:presentation:testDebugUnitTest :feature:tasks:testDebugUnitTest` BUILD SUCCESSFUL (`deadline-green3.log`). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` → BUILD SUCCESSFUL, EXIT=0 (`deadline-suite.log`). На эмуляторе Pixel_10 / Android 17: `MigrationTest` — 29 instrumented-тестов, BUILD SUCCESSFUL, EXIT=0 (`deadline-migration-connected.log`). |
| ⚠️ Risks | Тесты проводки структурные (читают исходник), Compose-клики не покрыты: в `feature:tasks` нет compose-test зависимостей, добавлять без обсуждения нельзя. Живой UI проверен вручную на Pixel_10 / Android 17: карточка, календарь, сохранение и переоткрытие задачи с датой `01.12.2026` работают. Кнопки «Применить/Отмена» календаря видны только после раскрытия шторки свайпом вверх — то же поведение, что у формы целей (не менялось). Дата хранится как epochDay, отображается через системный часовой пояс — при смене пояса дата может сдвинуться на сутки. `docs/about.md` сообщает устаревшую версию БД 23 (было и до этой правки) — отдельная задача. |
| ✅ How to Verify | 1) Логи `deadline-red*.log` / `deadline-green3.log`: RED → GREEN. 2) Лог `deadline-suite.log`: BUILD SUCCESSFUL, EXIT=0; `deadline-migration-connected.log`: 29 тестов на Pixel_10. 3) Открыть «Новая задача»: карточка «Установить срок», включение switch открывает календарь, «Применить» показывает дату, выключение очищает срок; после сохранения и переоткрытия дата остаётся. |

### 2026-12-01 — fix: привести режим выбора задач к макету

| | |
|---|---|
| 🔍 Root Cause | Figma `Palka UI` / `7342:21135`: в режиме выделения слева крестик, по центру «2 элемента» 16/24 SemiBold `textDefault`, выбранные карточки имеют только зелёную обводку при снятом чекбоксе, внизу две кнопки 160×56 (серая вторичная «Удалить», зелёная первичная «Переместить»). В коде счётчик был отдельным `Text` под сегментами в `textSoft` и с формулировкой «N задачи», слева была стрелка, чекбокс становился зелёным, а обе кнопки были `ButtonSize.S` и primary. |
| 🔧 Fix | `CustomNavigationBar` в режиме выделения получил `title = pluralStringResource(tasks_selected_count)` и `CloseIcon()` (тап сбрасывает выделение); отдельный `Text` со счётчиком удалён. Плюрал изменён на «элемент/элемента/элементов» (en: item/items). `Checkbox` теперь всегда показывает `task.isDone` — выделение передаётся только обводкой карточки. `BulkActions` переведена на `ButtonBar(orientation = HORIZONTAL)` с `ButtonSize.L`: «Удалить» — `SECONDARY`, «Переместить» — `PRIMARY`; зазор 8, поля 16/8 и прозрачный фон даёт сам `ButtonBar`. |
| 📡 Blast Zone | Только `feature/tasks`: `TasksScreen.kt`, `values/strings.xml`, `values-en/strings.xml`, новый `TasksSelectionModeTest`. `core/ui` (`CustomNavigationBar`, `ButtonBar`, `Button`, `Checkbox`) использованы без изменений; ViewModel, БД, навигация и остальные экраны не тронуты. |
| 🧪 Тесты и сборка | RED: четыре новых теста упали (`TasksSelectionModeTest`, `4 tests completed, 4 failed`, `selection-red.log`). GREEN: `:feature:tasks:testDebugUnitTest` BUILD SUCCESSFUL (`selection-green.log`). Полный прогон `testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug` → BUILD SUCCESSFUL, EXIT=0, `Границы модулей соблюдены: 15 модулей` (`selection-suite.log`). |
| ⚠️ Risks | Тесты структурные (проверяют проводку в исходнике), Compose-клики не покрыты: в `feature:tasks` нет compose-test зависимостей. Действие крестика — сброс выделения (в макете поведение не задано); на эмуляторе вручную не проверялось. Фон `#fafafa` против токена `#f5f5f5` и блок «Срок» формы задачи остаются отдельными задачами. |
| ✅ How to Verify | 1) Логи `selection-red.log` / `selection-green.log`: RED → GREEN. 2) Лог `selection-suite.log`: BUILD SUCCESSFUL, EXIT=0. 3) Выделить задачу долгим тапом: крестик и «N элемента» в верхней панели, чекбокс сохраняет состояние «выполнено», внизу серая «Удалить» и зелёная «Переместить» высотой 56. |

---

> Записи за октябрь–ноябрь 2026 — `docs/archive/history-2026-11.md` (ноябрь),
> `docs/archive/history-2026-10.md` (октябрь).