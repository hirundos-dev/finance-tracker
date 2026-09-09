# Backlog — Planned improvements & known issues

All items follow the template from `docs/improvement.md`.

## Status reference
- **quick-fix** — < 15 минут, низкий риск
- **medium** — 30–60 минут, средний риск
- **deferred** — нужен отдельный заход (указан триггер)
- **wontfix** — сознательное решение не делать
- **done** — выполнено
- **idea** — идея, нужен дизайн/шторм

---

## 1. Security & Data Protection

### 1.1 Backup rules — allowBackup=true, пустые экслады
**Status:** done
**Источник:** security-review

**Проблема:** `allowBackup=true` + пустые `data_extraction_rules.xml`/`backup_rules.xml` — любой с ADB вытягивает всю БД.

**Fix:**
```xml
<application android:allowBackup="false" ...>
```
Или закрыть exclude-ами:
```xml
<exclude domain="database" path="."/>
```

---

### 1.2 exception.message в Snackbar
**Status:** done
**Источник:** security-review

**Проблема:** `FinanceViewModel.kt:143-170` и `CategoriesViewModel.kt:79-81` — `context.getString(R.string.xxx, e.message)` — пользователь видит Exception message (пути, SQL, имена классов).

**Fix:** убрать `e.message` из Snackbar-сообщений, логировать отдельно.

---

### 1.3 Нет лимита на размер импортируемого файла
**Status:** done
**Источник:** security-review

**Проблема:** `FinanceViewModel.kt:217-219` — `inputStream.readBytes()` читает весь файл в память без лимита.

**Fix:** `readNBytes(10 * 1024 * 1024 + 1)`, при превышении — ошибка.

---

### 1.4 READ_MEDIA_* permissions в merged manifest
**Status:** done
**Источник:** security-review

**Проблема:** зависимости тянут `READ_MEDIA_IMAGES/VIDEO/AUDIO` — приложение не использует медиа.

**Fix:** добавить `tools:node="remove"` в AndroidManifest.xml.

---

### 1.5 requestLegacyExternalStorage=true
**Status:** done (уже удалён из манифеста)
**Источник:** security-review

**Проблема:** флаг для Android 10, ignored на 11+. Но сигнализирует о несоответствии scoped storage.

**Fix:** удалить, перевести export на MediaStore/SAF.

---

### 1.6 Экспорт в общедоступную Downloads
**Status:** wontfix
**Источник:** security-review
**Почему:** продуктовое решение 2026-07-16. Экспорт работает, пользователи не жаловались. SAF/MediaStore — другая фича, без запроса не трогаем.

---

### 1.7 База не шифрована (SQLCipher)
**Status:** wontfix
**Источник:** security-review
**Почему:** для локального трекера финансов оверхед (новая зависимость, миграция БД, сложность билда). Пересмотреть если появится синхронизация/облако.

---

## 2. Architecture

### 2.1 ViewModel — не per-screen, не UiState
**Status:** wontfix
**Источник:** architect-review, kotlin-review

**Почему:** продуктовое решение 2026-07-16. 5 StateFlow работают стабильно, пользователь не видит разницы. Переход на UiState — рефакторинг без продуктовой ценности. Триггер снят.

---

### 2.2 SettingsScreen bypasses ViewModel UiEvent
**Status:** done (2026-07-15)
**Источник:** architect-review

**Проблема:** `SettingsScreen.kt` дёргал `SnackbarManager.show()` напрямую, а не через `viewModel.sendEvent(UiEvent.ShowSnackbar)`. Два параллельных event-потока.

**Fix:** export/import логика перенесена в ViewModel с UiEvent; `allTransactions` удалён из composable state; SnackbarManager выпилен из SettingsScreen.

---

### 2.3 NavController протаскивается через все экраны
**Status:** wontfix
**Источник:** kotlin-review, architect-review

**Почему:** продуктовое решение 2026-07-16. 12 экранов принимают navController — шаблонный код, но работает надёжно. Переход на лямбды — рефакторинг без пользы для пользователя. Триггер снят.

---

### 2.4 CategoryTransactionsScreen — lazy-загрузка сломана
**Status:** done (2026-07-30)
**Источник:** kotlin-review

**Проблема:** все транзакции в одном `item {}` — каждый рекомпоз перерисовывает весь список.

**Fix:** `items(transactions, key = { it.id })` с per-item Card.

---

### 2.5 История dayGroups — нестабильный ключ remember
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Fix:** `remember(pagedTransactions.itemCount, pagedTransactions.loadState.refresh)`. Прекращает O(n) dayGrouping на каждый paging emission.

---

## 3. Code Quality & Dead Code

### 3.1 Hardcoded strings (75+)
**Status:** wontfix — **данные неверны**
**Источник:** code-review, architect-review, kotlin-review

**Реальность (ревизия 2026-07-16):** в production-коде 0 хардкод-строк. Все 75+ уже в strings.xml. Осталось 22 строки в `@Preview`-функциях (`ComponentPreview.kt`, `AppImage.kt`, `EmptyState.kt`) — не влияют на production, локализация превью не требуется.

---

### 3.2 Dead code — MonthYear.kt, CategoryTotal.kt
**Status:** done
**Источник:** code-review, kotlin-review

**Файлы:** удалены.

---

### 3.3 Dead code — unused import в History.kt
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Файл:** `History.kt` — `import availableIcons` удалён.

---

### 3.4 File naming — 4 файла с маленькой буквы
**Status:** wontfix
**Источник:** architect-review

**Почему:** продуктовое решение 2026-07-16. Косметика, не влияет на сборку или пользователя. Риск сломать импорты не стоит выгоды.

---

### 3.5 data/ тянет Compose UI (CategoryIcons.kt)
**Status:** wontfix
**Источник:** architect-review

**Почему:** продуктовое решение 2026-07-16. Нарушение слоёв есть, но не вызывает проблем на практике. Перенос — рефакторинг без продуктовой ценности.

---

### 3.6 ProGuard rules — over-keep
**Status:** done
**Источник:** code-review, security-review

**Fix:** `-keep class kotlinx.coroutines.**` удалён.

---

### 3.7 SearchScreen — лишние пустые строки
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Файл:** `SearchScreen.kt:62-63`.

**Fix:** форматирование.

---

### 3.8 AddCategoryScreen — всегда EXPENSE
**Status:** wontfix
**Источник:** продуктовое решение 2026-07-16

**Решение:** это фича, не баг. Income-категории в этом приложении — продуктовая история (автоматическое определение из транзакций). UI для создания income-категорий не нужен, пока не появится явный продуктовый запрос от пользователей.

---

## 4. Duplication & Reuse

### 4.1 Chip / ChipItem — 90% дубликатов
**Status:** wontfix
**Источник:** architect-review

**Почему:** продуктовое решение 2026-07-16. `Chip` (standalone) и `ChipItem` (внутренний для ChipContainer) действительно похожи, но один публичный API, другой — private реализация. Унификация усложнит код без пользы.

---

### 4.2 Category icon/color map копируется в 3 экранах
**Status:** wontfix
**Источник:** architect-review

**Почему:** продуктовое решение 2026-07-16. Дублирование есть, но каждая карта зависит от локального стейта (`remember`). Вынесение в утилиту потребует передачи categories как параметра — код станет не проще.

---

### 4.3 AddCategory / EditCategory — 80% UI дублируется
**Status:** wontfix
**Источник:** architect-review

**Почему:** продуктовое решение 2026-07-16. Дублирование есть, но `CategoryForm` будет сложнее читать (conditional fields). Оба экрана стабильны, изменений не требуется.

---

## 5. UX & State

### 5.1 Формы сбрасываются при rotation
**Status:** done (2026-07-30)
**Источник:** architect-review

**Где:** History (фильтры), AddTransaction, EditTransaction, SearchScreen, SettingsScreen, AddCategory, EditCategory, AddGoal, EditGoal.

**Fix:** `remember` → `rememberSaveable`. Все form-поля на всех экранах используют `rememberSaveable`.

---

### 5.2 ViewModel методы без try/catch
**Status:** done
**Источник:** architect-review

**Где:** `CategoriesViewModel.addCategory()`, `updateCategory()` — не ловят исключения. При ошибке в БД — молчаливый crash.

**Fix:** обернуть в try/catch, показать Snackbar.

---

### 5.3 SnackbarManager — глобальный singleton
**Status:** wontfix
**Источник:** architect-review

**Почему:** продуктовое решение 2026-07-16. Буфер 5 — не проблема на практике. Тесты можно писать через UiEvent обход. Переделка не стоит усилий.

---

## 6. Performance

### 6.1 allMonthsData — 3N активных Room-флоу
**Status:** wontfix — **данные неверны**
**Источник:** backlog (1.1)

**Реальность:** 2 SQL-запроса с GROUP BY на всю историю (не per-month). Для 5 лет — те же 2 запроса. 3N — ошибочная оценка.

**Сделано (2026-07-16):** добавлен `.distinctUntilChanged()` на `allMonthsData` — фильтрация структурно идентичных результатов.

---

### 6.2 ContentType в History itemsIndexed
**Status:** wontfix — `contentType` ломает type inference для деструктуризации `(date, transactions)` в `itemsIndexed`. Key-fix достаточен.

---

### 6.3 SettingsScreen collectAsState → lifecycle-aware
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Fix:** 4× `collectAsState()` → `collectAsStateWithLifecycle()`.

---

### 6.4 SearchScreen LazyColumn keys
**Status:** done (2026-07-16)
**Источник:** kotlin-review

**Fix:** добавлены `key = "header_$date"` / `key = "card_$date"` на item-блоки в groupedResults.

---

### 6.5 ShimmerEffect — deprecated `composed` API
**Status:** done (2026-07-30)
**Источник:** kotlin-review

**Fix:** добавлен `inspectorInfo = { name = "shimmer" }` параметр. `composed` без `inspectorInfo` — deprecated с Compose 1.7.

---

## 7. Testing

### 7.1 Нет тестов
**Status:** done (2026-07-30)
**Источник:** все ревью

**Текущее покрытие:** 9 unit-файлов (~90 тестов): CategoriesViewModel, GoalsViewModel, BackupViewModel, FormatUtils, DateUtils, CSVHelper, BackupManager, DashboardMonthAggregator. +6 instrumented DAO-тестов.

**Ещё нужно:** Compose-тесты (createComposeRule) — deferred, без даты.

---

## 8. Тема (2026-09-04)

### 8.1 Выбор темы — добавлена зависимость DataStore Preferences
**Status:** done
**Источник:** план темы (`docs/superpowers/specs/2026-09-03-theme-selector.md`)

**Отклонение от «no new libraries without discussion»:** добавлены `androidx.datastore:datastore-preferences:1.1.7` (implementation) и `datastore-preferences-core` (testImplementation, для in-memory unit-тестов). Обоснование — SharedPreferences нереактивен; Room нарушает «UI state not in DB» и требует миграции. Согласовано пользователем.

**Хранилище:** `data/UserPreferencesRepository.kt`, ключ `theme_mode`, enum-значение как name-строка (устойчиво к переупорядочиванию), default SYSTEM.

**Тесты:** `UserPreferencesRepositoryTest`, `ThemeViewModelTest`, `ThemeModeTest` (новые, ~10 тестов).

### 8.2 Цвета категорий без тёмного набора (P1)
**Status:** deferred — нужен JDK/эмулятор для визуальной проверки контраста
**Источник:** план темы

**Проблема:** `availableColors` (CategoryIcons.kt, 22 Tailwind-500) одинаковы для обеих тем; на тёмном фоне блекнут.

**Предложение:** второй набор тонов для тёмной темы или перенос в `CategoryVisuals` с учётом темы. Нужна оценка контраста на реальном рендере.

**Сделано:** удалён мёртвый код `availableColorLongs` (CategoryIcons.kt:91) — не использовался.

### 8.3 Тень/elevation — вероятные дефекты (P2)
**Status:** partially done (тень в тёмной теме убрана 2026-09-04; elevation-опечатка deferred)
**Источник:** план темы

**Сделано (2026-09-04):** в тёмной теме тень карточек полностью отключена (`ShadowSystem.*` возвращают `Modifier` при тёмной теме; светлая — прежняя тёмная тень). Details — `docs/history.md` (2026-09-04).

**Открыто (deferred, без даты):** (1) `ShadowSystem.small` использует `LightElevations.large`(8.dp) — вероятная опечатка (small-уровень с большой высотой; small и large сейчас = 8.dp) — затронуло бы светлую тему без возможности визуальной проверки. (2) Light `backgroundElevated01..05` = 5 одинаковых `GrayWhite` — остаётся.

**Предложение:** исправить после визуальной проверки на устройстве/эмуляторе.

### 8.4 Material3-компоненты не знали о теме (тёмный текст/иконки)
**Status:** done (2026-09-04)
**Источник:** пользовательский баг-репорт

**Проблема:** `FinanceTrackerTheme` не провайдил `MaterialTheme`/`LocalContentColor`. material3-компоненты (`NavigationBar`/`Item`, `OutlinedTextField`, `AlertDialog`, material3-`RadioButton`, `Card`) и 12 standalone `Text` в screens/ без `color` использовали дефолтную светлую `ColorScheme` Material → тёмный текст/иконки в тёмной теме (таббар внизу, заголовок «Категории», лейблы форм, диалог, статус-бар).

**Fix:** в `Theme.kt` добавлены `LightColorScheme`/`DarkColorScheme` (маппинг токенов→Material3 `ColorScheme`), `FinanceTrackerTheme` оборачивает контент в `MaterialTheme`. Статус-бар адаптирован (`isAppearanceLightStatusBars = !darkTheme`). 12 standalone `Text` чинятся автоматически через `onSurface = textDefault`. Подробности — в `docs/history.md` (2026-09-04).

## 9. Идеи (2026-09-04)

### 9.1 Подсказки частых примечаний в AddTransaction
**Status:** idea → продумать эстетичный UX

**Идея:** при вводе «Примечание» предлагать частые комбинации из истории (условно «рынок», «спар»), чтобы не печатать каждый раз одно и то же. Продумать, как реализовать красиво (чипы/автодополнение).

---

### 9.2 Кастомные компоненты ввода
**Status:** idea → дизайн

**Идея:** все поля ввода сделать компонентами с собственным фирменным дизайном. Ревизия: какие ещё Material-компоненты используются — и переход на свои кастомные максимально.

---

### 9.3 Search: автофокус + клавиатура
**Status:** idea (потенциально quick-fix)

**Идея:** при переходе на экран поиска сразу поднимать клавиатуру и делать строку поиска активной — без лишнего тапа.

---

### 9.4 Скрытие баланса поворотом экрана
**Status:** done (2026-09-08)

**Реализовано:** переключатель в Настройках (по умолчанию выкл). Переворот face-down переключает режим скрытия сумм **на всех экранах с суммами** (Обзор, История, операции по категории, Поиск, операции по целям): состояние `privacyHidden` и сенсор живут в `SettingsViewModel` (переживает навигацию), маска — `MaskedAmountText` (blur; h1 — 12dp, остальное — 8dp) + параметр `masked` в `SwipeTransactionRow`, дельта на экране категории — «↑/↓ •••». Подсказка — на корне `FinanceTrackerApp`, при первой активации с любого экрана. Сенсор паузится в фоне (ON_STOP/ON_START), `gate.reset()` при выключении/фоне. Маска не переживает смерть процесса — осознанно (как в банковских приложениях).

**Открыто пользователем:** вибро-отклик на переворот — единственная точка внедрения: тоггл маски в `SettingsViewModel` (`gate.onGravity(z)` → `_privacyHidden.value = !_privacyHidden.value`), нужен permission `VIBRATE`.

**Открыто по производительности:** `blur` на API < 31 — software fallback; при жабе на длинных списках — фолбэк «•••» в `MaskedAmountText` вместо blur.

---

### 9.5 Виброотклик
**Status:** idea → определить действия

**Идея:** добавить виброинтерактив, не бесящий частотой. Стартовый сценарий — короткое вибро на ошибку (реализуемо в `AppSnackbarHost`; нужен permission `VIBRATE`). Для face-down маскировки готовая точка входа: тоггл в `SettingsViewModel` (см. 9.4). Может быть прикольно и на другие действия — продумать где, чтобы не раздражать.

---

### 9.6 Редкие уведомления-напоминания
**Status:** idea → шторм

**Идея:** если человек не заходил неделю или больше — редкое уведомление, чтобы подсветить необходимость записывать траты, а не копить. Плюс напоминание сделать бекап. Возможно короткие полезные «финансовые идеи». Цель — полезно, а не спам.

---

### 9.7 Онбординг
**Status:** idea

**Идея:** предусмотреть для новых пользователей. Дизайн есть — осталось сделать шаблон экрана; продумать, как вытащить его из Figma и показать opencode.

---

### 9.8 Экран загрузки
**Status:** idea

**Идея:** сделать более приятным. Сейчас просто логотип в плохом разрешении; хочется красивого, учитывающего тему приложения.

---

### 9.9 Иконка приложения по финансовому состоянию (как Duolingo)
**Status:** idea → шторм

**Идея:** adaptive icon на телефоне меняется по финансовой ситуации: весёлый смайлик когда доходов больше расходов, спокойный когда чуть больше, грустный когда расходов много, а доходов мало.

---

### 9.10 Голосовой ввод (low)
**Status:** idea (low) → шторм

**Идея:** сказать «500 рынок» — и сразу сохранилась запись. Вероятно ресурсоёмко (требует ресурсов), поэтому низкий приоритет, но стоит проштормить.

---

### 9.11 Категории: изображения вместо иконок
**Status:** idea → шторм

**Идея:** оценить, насколько использование изображений вместо векторных иконок категорий нагрузит систему.

---

### 9.12 Полезная статистика из трат
**Status:** idea → шторм

**Идея:** вытащить ещё полезные метрики/статистику из данных о тратах, которые дадут пользователю ценность.

---

### 9.13 Финансовые цели — законченный флоу
**Status:** idea → шторм

**Идея:** прогресбар есть, но хочется более законченного флоу, чтобы целями можно было реально пользоваться, а не «для галочки».

---

### 9.14 Защита данных / пинкод на вход
**Status:** idea → шторм

**Идея:** шифрование БД (или иной способ), чтобы данные нельзя было просто вытащить; оценить нужен ли пинкод на вход в приложение.

---

### 9.15 Языки (i18n)
**Status:** idea

**Идея:** переключение языка приложения без артефактов.

---

### 9.16 Пакетное добавление операций (QR) (low)
**Status:** idea (low)

**Идея:** пакетное добавление операций, возможно через QR-код. Низкий приоритет.

---

### 9.17 Профиль пользователя
**Status:** idea → шторм

**Идея:** нужен ли профиль; по сути: имя, фотка/аватар и какая-то статистика.

---

### 9.18 Живые анимации и иллюстрации
**Status:** idea → шторм

**Идея:** микровзаимодействия для приятного опыта — анимировать иконки в таббаре и прочее.

---

### 9.19 Лидерборд категории — визуальная проверка на устройстве
**Status:** deferred — нужен эмулятор/устройство
**Источник:** whole-branch review лидерборда v3 (2026-09-08)

**Проблема:** лидерборд (номер места + название + сумма) в `CategoryTransactionsScreen` реализован и закоммичен, но визуально не проверен (нет эмулятора в среде). Чипы-легенда v2 удалены, их визуальная проверка больше не актуальна.

**Проверить:** выравнивание ранга при 2-значных номерах (фикс. 24.dp), ellipsis длинных названий, «Другое» без номера (тот же отступ), общее содержание TalkBack-семантики строк. Дополнительно (v4, 2026-09-08): группировка по ключевым словам категории и полному тексту заметно меняет состав групп — проверить читаемость меток при совпадении по ключу/тексту и «Другое» при пустых примечаниях. Дополнительно (v5, аккордеон, 2026-09-09): макет строки (иконка+название+сумма+шеврон), анимация раскрытия `animateContentSize()` и поворот шеврона, SwipeTransactionRow внутри раскрытой группы, состояние после ротации, TalkBack («Развернуть»/«Свернуть»). **v6 (аккордеоны как единственный список, 2026-09-09):** общий список под лидербордом УДАЛЁН — проверить, что аккордеоны покрывают все операции месяца (топ-5 + «Другое»), раскрытие мгновенное (без анимации), несколько групп раскрываются одновременно; при включённой защите приватности суммы заголовков и операции маскируются (blur/•••), карточка остаётся на экране; категория с одной группой примечаний показывает один аккордеон. **v7 (LazyColumn вместо verticalScroll, 2026-09-09):** при раскрытии группы свайп-кнопки Edit/Delete должны располагаться рядом со строкой (не распухать и не уезжать вниз), скролл длинного контента — рабочий; фикс закоммичен (`89e0648`), после устройства подтвердить.

---

### 9.20 Пончик/лидерборд — `share` = NaN при нулевом знаменателе
**Status:** closed — риск устранён удалением `DonutCard`
**Источник:** whole-branch review пончика v2 (2026-09-08)

**Проблема:** в `DonutCard` `share = abs(amount) / totalAbs`; при нулевой суммарной |сумме| группы давал NaN в слайсах кольца.

**Итог:** `DonutCard` удалён в v3 (лидерборд не делит на знаменатель). На Дашборде аналогичного риска нет: `DonutChart` рисуется только при `income > 0 || expense > 0`, знаменатель `(income + expense)` строго положителен (`Dashboard.kt:218-224`), слайсы фильтруются `amount != 0.0`.

---

### 10.1 Экран категории — вечный LoadingBlock при пустом периоде
**Status:** open
**Источник:** диагностика «долгая загрузка» экрана категории (2026-09-08)

**Проблема:** `CategoryTransactionsScreen.kt:104-109` — `loaded` ставится только на второй эмиссии `snapshotFlow { transactions }.drop(1)`. Если Room вернёт `emptyList()` (пустой период), состояние не изменится (`emptyList == emptyList`), `snapshotFlow` не переэмитит → вместо EmptyState вечный спиннер.

**Решение (варианты):** ставить `loaded` по факту прихода первого значения `txFlow` (не через `drop(1)`), либо маркер-флаг «поток завершил первый эмит». Затронет только логику загрузки, не рендер.

### 10.2 Лидерборд — краш `SnapshotStateList cannot be saved` на устройстве
**Status:** done (2026-09-09)
**Источник:** пользовательский краш-репорт на устройстве

**Проблема:** `rememberSaveable { mutableStateListOf<String>() }` в `LeaderboardCard` падал при отрисовке (`IllegalArgumentException: SnapshotStateList cannot be saved … requireCanBeSaved`). `SnapshotStateList` не Bundle-тип; допущение о сериализуемости AutoSaver'ом из плана аккордеона оказалось неверным. Компиляция и unit-тесты не ловили — только устройство.

**Fix:** `listSaver<SnapshotStateList<String>, String>` (`save { it.toList() }`, `restore { it.toMutableStateList() }`) в `CategoryTransactionsScreen.kt`. Восстановление при ротации — по сохранённому плоскому списку. Итог: 136 тестов / 0 падений.
