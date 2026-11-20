# Мерчанты Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Добавить справочник мерчантов и показывать их картинку в строках операций при совпадении ключевых слов с комментарием, не меняя сами операции.

**Architecture:** Новая таблица `merchants` в `core:data` без изменения схемы `Transaction`. Чистый `MerchantMatcher` строит индекс «ключевое слово → мерчант» и кэширует результат по комментарию; `MerchantVisuals` в `core:ui` превращает совпадение в иконку/цвет/фото. Сопоставление вызывается для уже загруженных строк UI (History — Paging 3), поэтому число операций в БД не влияет на стоимость показа. CRUD и бэкап идут через новые методы существующих репозиториев.

**Tech Stack:** Kotlin, Jetpack Compose, Room 2 + Migration, Coroutines/Flow, Paging 3, Hilt, JUnit4 + Kotest, MockK, Turbine.

**Spec:** `docs/superpowers/specs/2026-11-20-merchants-design.md`

## Global Constraints

- Версия БД: **19 → 20**; миграция `MIGRATION_19_20` добавляется в `FinanceDatabase.allMigrations()`, засев предустановок вызывается и в миграции, и в `RoomDatabase.Callback` на свежей установке.
- Схема `transactions` **не изменяется**; никаких полей `merchantId` и бэкфилла.
- `merchants`: уникальный индекс **только** по `name`; `presetKey` не уникален (у своих мерчантов он пустой).
- Ключевые слова: разделители `,`, `;`, `\n`; нормализация `lowercase(Locale.ROOT)`; сравнение по `contains`.
- Пустой комментарий → нет совпадения. Совпали разные мерчанты → картинку не показываем.
- Предустановки: `name` — каноническое (не локализованное) название, подпись берётся по `presetKey`; предустановку нельзя удалить и нельзя переименовать.
- RESTORE: полная замена таблицы мерчантов; если секции нет — очистить и засеять только предустановки. IMPORT: уже существующие имена пропускаются (`INSERT OR IGNORE`), без перезаписи.
- Если в бэкапе есть `imagePath`, но байтов фото нет — при импорте путь очищается.
- Новые библиотеки запрещены; `GlobalScope` запрещён; только `viewModelScope`.
- Строки — `values/strings.xml` и `values-en/strings.xml` соответствующего модуля; проверка `./gradlew checkModuleBoundaries` обязательна.
- Один логический коммит на задачу; перед коммитом — `./gradlew testDebugUnitTest` для затронутых модулей.

## Review Focus

- **Комментарий совпадает с ключевыми словами двух разных мерчантов** → картинку не показываем, а не берём первого попавшегося. Тест: `MerchantMatcherTest.ambiguous_match_returns_null` (Task 2).
- **Кириллица, регистр и ключевое слово внутри слова** (`"магнит"` в `"МАГНИТ у дома"`) → совпадение регистронезависимое. Тест: `MerchantMatcherTest.matches_case_insensitively_in_cyrillic` (Task 2).
- **Фото в бэкапе отсутствует, а `imagePath` есть** → путь очищается, показывается иконка, а не битая картинка. Тест: `BackupViewModelTest.stale_merchant_image_path_is_cleared` (Task 7).
- **Старый бэкап без секции мерчантов при RESTORE** → свои мерчанты удаляются, предустановки засеваются заново. Тест: `BackupRestoreRepositoryImplTest.restore_without_merchants_reseeds_only_presets` (Task 7).
- **Много операций и скролл** → индекс и кэш создаются один раз на набор мерчантов, а не на строку; в History обрабатываются только загруженные страницы. Тесты: `MerchantMatcherTest.index_built_once_and_cache_reused` (Task 2) + замер на 10 000 операций в эмуляторе (Task 8).

---

## File Structure

- `core/data/.../Merchant.kt` — entity.
- `core/data/.../MerchantDao.kt` — DAO.
- `core/data/.../MerchantPresets.kt` — предустановки и SQL-засев.
- `core/data/.../MerchantRepository.kt`, `MerchantRepositoryImpl.kt` — CRUD + `seedPresets`.
- `core/data/.../MerchantMatcher.kt` — чистое сопоставление без Compose/Android.
- `core/data/.../FinanceDatabase.kt`, `di/AppModule.kt` — схема, миграция, DI (модификация).
- `core/ui/.../MerchantVisuals.kt`, `MerchantLabel.kt`, `components/VisualSelectionRow.kt` — визуал и локализация; `VisualSelectionRow` переезжает из `feature/categories`.
- `core/presentation/.../MerchantViewModel.kt`, `FinanceViewModel.kt` — CRUD и поток `merchantVisuals`.
- `core/ui/.../navigation/Screen.kt`, `components/SwipeTransactionRow.kt` — маршруты и строка операции.
- `feature/settings/.../MerchantsScreen.kt`, `MerchantFormScreen.kt`, `SettingsScreen.kt`, `SettingsViewModel.kt` — UI настроек.
- `feature/overview/.../components/{TransactionRow,RecentTransactionsCard}.kt`, `feature/transactions/.../History.kt`, `feature/categories/.../CategoryTransactionsScreen.kt`, `feature/goals/.../GoalTransactionsScreen.kt` — передача визуала мерчанта в строки.
- `feature/backup/.../{CSVHelper,XlsxWriter,XlsxReader,BackupManager,BackupViewModel}.kt`, `core/data/.../{BackupRestoreRepository,BackupRestoreRepositoryImpl}.kt` — бэкап.
- `app/.../{MainActivity,MarleApp,navigation/NavGraph}.kt` — DI и навигация.

---

### Task 1: Сущность `Merchant`, DAO, предустановки и миграция 19→20

**Files:**
- Create: `core/data/src/main/java/com/example/marle/data/Merchant.kt`
- Create: `core/data/src/main/java/com/example/marle/data/MerchantDao.kt`
- Create: `core/data/src/main/java/com/example/marle/data/MerchantPresets.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt`
- Modify: `core/data/src/main/java/com/example/marle/di/AppModule.kt:57-75`
- Test: `core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt`

**Interfaces:**
- Produces: `Merchant`, `MerchantDao`, `merchantPresets`, `merchantSeedSql()`, `FinanceDatabase.merchantDao()`, `MIGRATION_19_20`.

- [ ] **Step 1: Добавить тест миграции и свежей установки**

В `MigrationTest.kt` по образцу существующего теста «свежая установка = обновление» добавить тест `merchants_table_created_and_seeded_on_fresh_install_and_upgrade`: открыть БД версии 20 через `allMigrations()`, проверить, что таблица `merchants` существует, что `SELECT COUNT(*) FROM merchants` равен `merchantPresets.size`, что каждая строка имеет непустые `name`, `presetKey`, `keywords`, и что схема `transactions` не изменилась. Отдельным тестом `merchant_name_is_unique` вставить строку с уже существующим именем и ожидать `SQLiteConstraintException`.

- [ ] **Step 2: Запустить тест и убедиться, что он падает**

Run: `./gradlew :core:data:connectedDebugAndroidTest --tests '*MigrationTest.merchants*'`
Expected: FAIL — классов `Merchant`/`merchantPresets` ещё нет (эмулятор `emulator-5554` уже подключён).

- [ ] **Step 3: Создать entity и DAO**

```kotlin
@Entity(tableName = "merchants", indices = [Index(value = ["name"], unique = true)])
data class Merchant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val keywords: String = "",
    val iconName: String = "",
    val colorIndex: Int = 0,
    val imagePath: String = "",
    val presetKey: String = "",
    val isCustom: Boolean = true,
    val sortOrder: Int = 0
)
```

`MerchantDao`: `@Insert suspend fun insert(merchant: Merchant): Long`, `@Insert(onConflict = IGNORE) suspend fun insertIgnore(merchant: Merchant): Long`, `@Update suspend fun update`, `@Delete suspend fun delete`, `@Query("SELECT * FROM merchants ORDER BY sortOrder, name") fun getAll(): Flow<List<Merchant>>`, такой же `suspend fun getAllOnce()`, `getById(id: Long)`, `findByName(name: String)`, `@Query("DELETE FROM merchants") suspend fun deleteAll()`.

- [ ] **Step 4: Создать предустановки и засев**

`MerchantPresets.kt`: `data class MerchantPreset(val presetKey: String, val name: String, val keywords: String, val iconName: String, val colorIndex: Int)`, `val merchantPresets: List<MerchantPreset>` (6–10 брендов: продукты, аптека, маркетплейс, такси, кофе, АЗС; у каждого 2–4 ключевых слова, в том числе кириллица; `iconName` — имя из `availableIcons`) и `fun merchantSeedSql(): List<String>`, возвращающий `INSERT OR IGNORE INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) VALUES ...` с каноническими именами и `isCustom = 0`. Апострофы в именах запрещены (как в `CashbackPresets.kt`).

- [ ] **Step 5: Подключить к БД и DI**

В `FinanceDatabase`: `version = 20`, `Merchant::class` в `entities`, `abstract fun merchantDao()`, `MIGRATION_19_20` с точным SQL:
`CREATE TABLE IF NOT EXISTS \`merchants\` (\`id\` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, \`name\` TEXT NOT NULL, \`keywords\` TEXT NOT NULL, \`iconName\` TEXT NOT NULL, \`colorIndex\` INTEGER NOT NULL, \`imagePath\` TEXT NOT NULL, \`presetKey\` TEXT NOT NULL, \`isCustom\` INTEGER NOT NULL, \`sortOrder\` INTEGER NOT NULL)` и `CREATE UNIQUE INDEX IF NOT EXISTS \`index_merchants_name\` ON \`merchants\` (\`name\`)`, плюс `merchantSeedSql().forEach(db::execSQL)`; добавить миграцию в `allMigrations()` и `seedMerchants` в `addCallback` рядом с `seedCashbackPresets`. В `AppModule` — `provideMerchantDao(database)`.

- [ ] **Step 6: Прогнать тесты и закоммитить**

Run: `./gradlew :core:data:connectedDebugAndroidTest --tests '*MigrationTest*'`
Expected: PASS.
`git add core/data && git commit -m "feat: merchants table, presets and 19->20 migration"`

---

### Task 2: `MerchantRepository` и `MerchantMatcher`

**Files:**
- Create: `core/data/src/main/java/com/example/marle/data/MerchantRepository.kt`
- Create: `core/data/src/main/java/com/example/marle/data/MerchantRepositoryImpl.kt`
- Create: `core/data/src/main/java/com/example/marle/data/MerchantMatcher.kt`
- Test: `core/data/src/test/java/com/example/marle/data/MerchantMatcherTest.kt`

**Interfaces:**
- Consumes: `Merchant`, `MerchantDao`, `merchantPresets`, `parseKeywords` из `NoteBuckets.kt`.
- Produces:
```kotlin
interface MerchantRepository {
    fun observeAll(): Flow<List<Merchant>>
    suspend fun getAllOnce(): List<Merchant>
    suspend fun getById(id: Long): Merchant?
    suspend fun findByName(name: String): Merchant?
    suspend fun add(merchant: Merchant): Long
    suspend fun addIgnore(merchant: Merchant): Long
    suspend fun update(merchant: Merchant)
    suspend fun delete(merchant: Merchant)
    suspend fun deleteAll()
    suspend fun seedPresets()
}
class MerchantMatcher(merchants: List<Merchant>) {
    fun match(note: String): Merchant?
}
```

- [ ] **Step 1: Написать тесты сопоставления**

`MerchantMatcherTest`: `blank_note_never_matches`; `matches_case_insensitively_in_cyrillic` (ключ `магнит`, комментарий `МАГНИТ у дома`); `supports_comma_semicolon_and_newline_keywords`; `ambiguous_match_returns_null` (два мерчанта с ключами `магнит` и `у дома`, комментарий содержит оба); `same_merchant_two_keywords_is_not_ambiguous`; `index_built_once_and_cache_reused` (один и тот же комментарий вызывается дважды, результат тот же самый; индекс создаётся в `init` и не пересоздаётся вызовом `match`).

- [ ] **Step 2: Запустить и убедиться, что тесты падают**

Run: `./gradlew :core:data:testDebugUnitTest --tests '*MerchantMatcherTest*'`
Expected: FAIL — `MerchantMatcher` не существует.

- [ ] **Step 3: Реализовать `MerchantMatcher`**

В `init`: для каждого мерчанта разобрать `parseKeywords(keywords)`, привести к `lowercase(Locale.ROOT)`, построить `Map<String, Long?>`: keyword → `merchant.id`, а если тот же keyword уже принадлежит другому id — записать `null` (неоднозначность). `match(note)`: пустой `note` → null; взять из `LinkedHashMap<String, Merchant?>`-кэша (максимум 512 записей, вытеснение по LRU); иначе `val lower = note.lowercase(Locale.ROOT)`, собрать id по всем keyword, для которых `lower.contains(keyword)`, уникализировать; ровно один id → вернуть мерчанта из `byId`, ноль или больше → null; положить в кэш.

- [ ] **Step 4: Реализовать репозиторий**

`MerchantRepositoryImpl(merchantDao)` — прямая передача вызовов. `seedPresets()` — `merchantPresets.forEach { merchantDao.insertIgnore(Merchant(name = it.name, keywords = it.keywords, iconName = it.iconName, colorIndex = it.colorIndex, presetKey = it.presetKey, isCustom = false, sortOrder = index)) }`.

- [ ] **Step 5: Прогнать тесты и закоммитить**

Run: `./gradlew :core:data:testDebugUnitTest --tests '*MerchantMatcherTest*'`
Expected: PASS.
`git add core/data/src/main core/data/src/test && git commit -m "feat: merchant repository and keyword matcher"`

---

### Task 3: `MerchantViewModel` — CRUD и фото

**Files:**
- Create: `core/presentation/src/main/java/com/example/marle/core/presentation/MerchantViewModel.kt`
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/MerchantViewModelTest.kt`

**Interfaces:**
- Consumes: `MerchantRepository`, `VisualStore`, `EventHelper`, `parseKeywords`.
- Produces: `MerchantViewModel` с `merchants: StateFlow<List<Merchant>>`, `suspend fun getById(id: Long): Merchant?`, `fun add(name, keywords, iconName, colorIndex, imageUri)`, `fun update(merchant, newImageUri, clearImage)`, `fun delete(merchant)`.

- [ ] **Step 1: Написать тесты ViewModel**

По образцу `CategoriesViewModelTest` (MockK + Turbine): `add_trims_name_and_normalizes_keywords` (`" Магнит "`, `"Магнит, МАГНИТ; magnet\nMagnet"` → имя `Магнит`, ключевые слова в нижнем регистре без дублей); `add_rejects_duplicate_name_with_warning`; `update_replaces_photo_and_deletes_old_file`; `update_with_clearImage_deletes_photo`; `delete_rejects_preset` (`isCustom = false` → event `WARNING`, репозиторий не вызывается).

- [ ] **Step 2: Запустить и убедиться, что тест падает**

Run: `./gradlew :core:presentation:testDebugUnitTest --tests '*MerchantViewModelTest*'`
Expected: FAIL — класса нет.

- [ ] **Step 3: Реализовать ViewModel**

`@HiltViewModel class MerchantViewModel @Inject constructor(merchantRepository, @ApplicationContext context, eventHelper, visualStore)`. `merchants` — `observeAll().stateIn(viewModelScope, WhileSubscribed(5000), emptyList())`. Нормализация ключевых слов — как в `CategoriesViewModel.normalizeKeywords`: `,`, `;`, `\n`, trim, `lowercase()`, `distinct()`, `joinToString(", ")`. Проверка дубля имени — через `getAllOnce()`. `imageUri?.let { visualStore.save(it) }.orEmpty()`. В `update` — та же логика замены/удаления файла, что в `CategoriesViewModel.updateCategory`: сохранить новый путь → удалить старый; `clearImage = true` → удалить старый и записать `""`; иначе оставить прежний. `delete` сначала проверяет `isCustom`.

- [ ] **Step 4: Прогнать тесты и закоммитить**

Run: `./gradlew :core:presentation:testDebugUnitTest --tests '*MerchantViewModelTest*'`
Expected: PASS.
`git add core/presentation && git commit -m "feat: MerchantViewModel CRUD with visual storage"`

---

### Task 4: Визуал и локализация мерчанта в `core:ui`

**Files:**
- Create: `core/ui/src/main/java/com/example/marle/core/ui/MerchantVisuals.kt`
- Create: `core/ui/src/main/java/com/example/marle/core/ui/MerchantLabel.kt`
- Create: `core/ui/src/main/java/com/example/marle/core/ui/components/VisualSelectionRow.kt` (перемещение из `feature/categories/.../VisualSelectionRow.kt`)
- Modify: `feature/categories/.../AddCategoryScreen.kt`, `EditCategoryScreen.kt` (импорт)
- Modify: `core/ui/src/main/res/values/strings.xml`, `values-en/strings.xml`

**Interfaces:**
- Consumes: `Merchant`, `MerchantMatcher`, `availableIconsByName`, `availableColors`, `CategoryVisuals` как образец.
- Produces:
```kotlin
@Stable data class MerchantVisual(val icon: ImageVector, val background: Color, val imagePath: String)
class MerchantVisuals(merchants: List<Merchant>) {
    fun visualFor(note: String): MerchantVisual?
}
@Composable fun merchantLabel(merchant: Merchant): String
```

- [ ] **Step 1: Перенести `VisualSelectionRow` в `core:ui`**

Переместить файл без изменения сигнатуры, сделать `public`, заменить импорты в `AddCategoryScreen.kt` и `EditCategoryScreen.kt`. Проверка: `./gradlew :feature:categories:compileDebugKotlin` → PASS.

- [ ] **Step 2: Создать `MerchantVisuals`**

Конструктор (не Composable!) создаёт `MerchantMatcher(merchants)` один раз и `Map<Long, MerchantVisual>`: `icon = availableIconsByName[m.iconName]?.icon ?: Icons.Rounded.ShoppingCart`, `background = availableColors.getOrElse(m.colorIndex) { availableColors[0] }`, `imagePath = m.imagePath`. `visualFor(note)` = `matcher.match(note)?.let { visuals[it.id] }`. КэшMatchera живёт внутри и переиспользуется между вызовами.

- [ ] **Step 3: Создать `merchantLabel`**

`@Composable` функция с `when (merchant.presetKey)`, возвращающим `stringResource(R.string.merchant_preset_<key>)` для каждого ключа из `merchantPresets`, иначе `merchant.name`. Добавить строки `merchant_preset_<key>` в `values/strings.xml` и `values-en/strings.xml` (для русского — каноническое имя, для английского — английское название бренда).

- [ ] **Step 4: Проверить сборку и закоммитить**

Run: `./gradlew :core:ui:compileDebugKotlin :feature:categories:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.
`git add core/ui feature/categories && git commit -m "refactor: merchant visuals and shared selection row"`

---

### Task 5: Экран «Мерчанты» в настройках и навигация

**Files:**
- Create: `feature/settings/src/main/java/com/example/marle/feature/settings/MerchantsScreen.kt`
- Create: `feature/settings/src/main/java/com/example/marle/feature/settings/MerchantFormScreen.kt`
- Modify: `core/ui/.../navigation/Screen.kt`
- Modify: `feature/settings/.../SettingsScreen.kt`, `SettingsViewModel.kt`
- Modify: `app/.../{MainActivity,MarleApp,navigation/NavGraph}.kt`
- Modify: `feature/settings/src/main/res/values/strings.xml`, `values-en/strings.xml`
- Test: `feature/settings/src/test/java/com/example/marle/feature/settings/SettingsViewModelTest.kt`

**Interfaces:**
- Consumes: `MerchantViewModel`, `merchantLabel`, `VisualSelectionRow`, `Screen`, `SettingsGroupCard`/`SettingsRow`.
- Produces: `Screen.Merchants`, `Screen.AddMerchant`, `Screen.EditMerchant(id)` с `routePattern = "edit_merchant/{id}"`, `SettingsViewModel.merchantsCount: StateFlow<Int>`.

- [ ] **Step 1: Добавить тест счётчика**

В `SettingsViewModelTest` (где мок `CategoryRepository`) добавить мок `MerchantRepository` с `observeAll()` потоками из 3 мерчантов и проверить, что `merchantsCount.value == 3`. Обновить всех создателей `SettingsViewModel` в тестах.

- [ ] **Step 2: Запустить и убедиться, что тест падает**

Run: `./gradlew :feature:settings:testDebugUnitTest --tests '*SettingsViewModelTest*'`
Expected: FAIL — поля нет.

- [ ] **Step 3: Добавить маршруты и ViewModel в граф**

В `Screen.kt`: `object Merchants`, `object AddMerchant`, `data class EditMerchant(val id: Long) : Screen("edit_merchant/$id")` + `routePattern`. В `MainActivity`/`MarleApp` — `merchantViewModel = hiltViewModel()` по образцу существующих провайдеров. В `NavGraph` — `screen(Screen.Merchants.route) { MerchantsScreen(...) }`, `screen(Screen.AddMerchant.route)`, `screen(Screen.EditMerchant.routePattern)` с передачей `id` из `backStackEntry.arguments`.

- [ ] **Step 4: Сделать экран списка**

`MerchantsScreen(merchantViewModel, navController)`: `Scaffold` + `CustomNavigationBar` «Мерчанты», поле поиска по названию (`merchantLabel`), список из `EntityRow` с аватаром (иконка/цвет/фото через `rememberVisualImageModel`), нажатие → `EditMerchant(id)`. У предустановки в строке нет пункта «Удалить»; у своих есть. Кнопка добавления ведёт в `AddMerchant`.

- [ ] **Step 5: Сделать форму**

`MerchantFormScreen(merchantViewModel, merchantId: Long?, navController)`: поля «Название» и «Ключевые слова», блок `VisualSelectionRow` + `openVisualPicker`/`rememberVisualSelectionResult` по образцу `AddCategoryScreen`. Для `merchantId != null` загрузить мерчанта через `getById`; если `!isCustom`, поле названия недоступно и вместо него показывается `merchantLabel(merchant)`. Сохранение вызывает `add`/`update`, удаление — `delete` с подтверждением через существующий диалог.

- [ ] **Step 6: Добавить строку в настройки**

В `SettingsViewModel` — `merchantsCount` из `merchantRepository.observeAll().map { it.size }.stateIn(...)`. В `SettingsScreenContent` — новый параметр `merchantsCount: Int` и строка «Мерчанты» с подписью-счётчиком в группе «Данные», рядом с «Категориями» и «Бэкапом», ведущая в `Screen.Merchants.route`.

- [ ] **Step 7: Прогнать тесты и закоммитить**

Run: `./gradlew :feature:settings:testDebugUnitTest :app:compileDebugKotlin`
Expected: PASS.
`git add core/ui feature/settings app && git commit -m "feat: merchants settings screens and navigation"`

---

### Task 6: Показ картинки мерчанта в строках операций

**Files:**
- Modify: `core/ui/.../components/SwipeTransactionRow.kt`
- Modify: `core/presentation/.../FinanceViewModel.kt`
- Modify: `feature/overview/.../components/{TransactionRow,RecentTransactionsCard}.kt`, `OverviewScreen.kt`
- Modify: `feature/transactions/.../History.kt`
- Modify: `feature/categories/.../CategoryTransactionsScreen.kt`
- Modify: `feature/goals/.../GoalTransactionsScreen.kt`
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/FinanceViewModelTest.kt`

**Interfaces:**
- Consumes: `MerchantRepository`, `MerchantVisuals`, `MerchantVisual`.
- Produces: `FinanceViewModel.merchantVisuals: StateFlow<MerchantVisuals?>`; у `SwipeTransactionRow` — новый необязательный параметр `merchantVisual: MerchantVisual? = null`; у `TransactionRow` — `imageModel: Any? = null`.

- [ ] **Step 1: Добавить поток в `FinanceViewModel`**

Тест: при изменении потока мерчантов `merchantVisuals.value?.visualFor("МАГНИТ")` возвращает визуал с `imagePath` мерчанта; при пустом списке — null. Реализация: `merchantRepository.observeAll().map { MerchantVisuals(it) }.stateIn(viewModelScope, WhileSubscribed(5000), null)`. Внедрить `MerchantRepository` в конструктор (обновить моки в тестах).

- [ ] **Step 2: Пробросить визуал в `SwipeTransactionRow`**

Добавить последним параметром `merchantVisual: MerchantVisual? = null` (не ломает 7 существующих вызовов). Когда он не null: `icon = merchantVisual.icon`, `iconBackground = merchantVisual.background`, `imageModel = rememberVisualImageModel(merchantVisual.imagePath)`; иначе — существующая ветка с `categoryVisuals`. `subtitle`/`title` остаются данными операции.

- [ ] **Step 3: Пробросить в вызывающие экраны**

В `History.kt`, `CategoryTransactionsScreen.kt`, `GoalTransactionsScreen.kt` собрать `val merchantVisuals by viewModel.merchantVisuals.collectAsStateWithLifecycle()` и передать `merchantVisual = merchantVisuals?.visualFor(transaction.note)`. Для History передача идёт в `SwipeTransactionRow` внутри уже загруженной страницы — `PagingData` и `getTransactionsSearchPaged` не меняются.

- [ ] **Step 4: Пробросить в «Недавние операции»**

В `TransactionRow` добавить `imageModel: Any? = null`; если он не null, вместо `Box` с `Icon` рисовать `EntityAvatar(imageModel = imageModel, icon = null, background = colors.neutralMuted, size = 48.dp)`. В `RecentTransactionsCard` добавить параметр `merchantVisuals: MerchantVisuals?`, для каждой операции найти `visualFor(transaction.note)` и передать `imageModel = rememberVisualImageModel(visual.imagePath)` и `icon = visual.icon`. `OverviewScreen` передаёт `merchantVisuals` из `FinanceViewModel`.

- [ ] **Step 5: Проверить сборку и закоммитить**

Run: `./gradlew testDebugUnitTest :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.
`git add core/ui core/presentation feature app && git commit -m "feat: show merchant avatar in transaction rows"`

---

### Task 7: Бэкап мерчантов (CSV, XLSX, JSON, RESTORE/IMPORT)

**Files:**
- Modify: `core/data/.../{BackupRestoreRepository,BackupRestoreRepositoryImpl}.kt`
- Modify: `feature/backup/.../{CSVHelper,XlsxWriter,XlsxReader,BackupManager,BackupViewModel}.kt`
- Modify: `core/data/.../di/AppModule.kt`
- Modify: `feature/backup/src/main/res/values/strings.xml`, `values-en/strings.xml`
- Test: `feature/backup/src/test/java/com/example/marle/feature/backup/{CSVHelperTest,XlsxCashbackTest,BackupManagerTest,BackupViewModelTest}.kt`, `core/data/src/test/java/com/example/marle/data/BackupRestoreRepositoryImplTest.kt`

**Interfaces:**
- Consumes: `Merchant`, `MerchantRepository`, `merchantPresets`.
- Produces: `BackupData.merchants: List<Merchant>`, `BackupData.hasMerchants: Boolean`; `replaceAll(..., merchants: List<Merchant>? = null)`; `RestoreReport.merchantsCount`; `ImportResult.merchantSkipped`.

- [ ] **Step 1: Написать тесты форматов и восстановления**

- `BackupManagerTest.json_merchants_round_trip`: `buildJSON(..., merchants = listOf(...))` → `importFromJSON` вернёт те же поля и `hasMerchants = true`; без аргумента — `hasMerchants = false`.
- `CSVHelperTest.merchants_section_round_trip`: секция `#MERCHANTS` с колонками `name;presetKey;keywords;iconName;colorIndex;imagePath;isCustom;sortOrder`; старый файл без секции → `hasMerchants = false`.
- `XlsxCashbackTest.merchants_sheet_round_trip`: лист `Merchants` пишется и читается.
- `BackupRestoreRepositoryImplTest.restore_without_merchants_reseeds_only_presets`: `replaceAll(merchants = null)` → в базе только `merchantPresets`; `replaceAll(merchants = listOf(custom))` → только он.
- `BackupViewModelTest.stale_merchant_image_path_is_cleared`: в разобранном бэкапе у мерчанта `imagePath = "uuid.jpg"`, но байтов нет → в `replaceAll` уходит merchant с пустым `imagePath`.
- `BackupViewModelTest.import_skips_existing_merchant_names`.

- [ ] **Step 2: Запустить и убедиться, что тесты падают**

Run: `./gradlew :feature:backup:testDebugUnitTest :core:data:testDebugUnitTest --tests '*merchant*' --tests '*Merchant*'`
Expected: FAIL — полей и параметров пока нет.

- [ ] **Step 3: Расширить `BackupData` и все три формата**

`BackupData(..., merchants: List<Merchant> = emptyList(), hasMerchants: Boolean = false)`. Во все публичные функции экспорта добавить последним параметром `merchants: List<Merchant>? = null`: `null` = секцию не писать (старые вызовы и тесты работают как прежде), не-null = писать. CSV — `#MERCHANTS` + `csvEscape` для текстовых полей; JSON — `root.put("merchants", array)` только при не-null; XLSX — седьмой лист `Merchants` в `XlsxWriter.write` и ветка `"merchants"` в `XlsxReader.read` (с `*sheet()` парсером по образцу `parseCashbackBanks`). Чтение ставит `hasMerchants = true` только при наличии секции/листа.

- [ ] **Step 4: Расширить репозиторий восстановления**

`replaceAll(..., merchants: List<Merchant>? = null)`: внутри той же транзакции `merchantRepository.deleteAll()`, затем если `merchants == null` → `merchantRepository.seedPresets()`, иначе вставить все строки через `insertIgnore`. `RestoreReport.merchantsCount`. В `AppModule` передать `merchantRepository` в `provideBackupRestoreRepository`.

- [ ] **Step 5: Подключить к `BackupViewModel`**

Экспорт (CSV/JSON/XLSX): передавать `merchantRepository.getAllOnce()` во все три вызова. `importFile`: после `writeVisuals` применить очистку путей — для каждого `merchant` с непустым `imagePath`, если `File(visualStore.directory, merchant.imagePath).exists() == false`, заменить путь на `""`, сохранив `hasMerchants`. `restoreAll`: передать `merchants = if (data.hasMerchants) data.merchants else null`; добавить merchants в проверку «пустой файл»; включить `merchantsCount` в отчёт. `importAll`: для каждого мерчанта `findByName(name) != null` → пропустить и увеличить `merchantSkipped`, иначе `addIgnore`. Добавить строки отчёта в `values`/`values-en`.

- [ ] **Step 6: Прогнать тесты и закоммитить**

Run: `./gradlew :feature:backup:testDebugUnitTest :core:data:testDebugUnitTest`
Expected: PASS.
`git add core/data feature/backup && git commit -m "feat: include merchants in backup and restore"`

---

### Task 8: Финальная проверка и запись в change log

**Files:**
- Modify: `docs/history.md`
- Modify: `docs/superpowers/specs/2026-11-20-merchants-design.md` (если проверка выявила расхождение)

**Interfaces:**
- Consumes: результаты Tasks 1–7.

- [ ] **Step 1: Полная проверка**

Run: `./gradlew testDebugUnitTest checkModuleBoundaries assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 2: Проверка на эмуляторе**

Run: `./gradlew :app:installDebug` и вручную: добавить мерчант «ТестМаг» с ключом `тест`, создать операцию с комментарием `ТестМаг`, убедиться, что в главной и в истории вместо иконки категории показывается оформление мерчанта; проверить, что при двух совпадающих мерчантах картинка не показывается; проверить экспорт/импорт JSON и CSV. Удалить тестовые данные.

- [ ] **Step 3: Замер на 10 000 операций**

Сгенерировать 10 000 операций через импорт CSV, открыть историю и прокрутить несколько экранов; записать, что задержки при отрисовке строк нет (индекс строится один раз на набор мерчантов, обрабатываются только загруженные страницы). Результат записать в `docs/history.md`.

- [ ] **Step 4: Записать Phase 4 в `docs/history.md`**

Добавить запись с датой, причиной и решением, списком затронутых модулей, результатами проверок и оставшимися рисками, как требуется `docs/safe-fix.md`.

- [ ] **Step 5: Закоммитить**

`git add docs && git commit -m "docs: record merchants feature verification"`

---

## Self-Review

- **Spec coverage:** таблица и миграция — Task 1; сопоставление и индекс/кэш — Task 2; CRUD и фото — Task 3; локализация предустановок — Task 4; настройки и экраны — Task 5; подстановка в строки — Task 6; бэкап со всеми согласованными правилами — Task 7; проверка на 10 000 — Task 8.
- **Review Focus:** все пять строк из раздела выше закреплены тестами в Task 2 / Task 7 и ручным замером в Task 8.
- **Type consistency:** `Merchant`, `MerchantDao`, `MerchantRepository`, `MerchantMatcher`, `MerchantVisual(s)`, `merchantLabel`, `BackupData.merchants/hasMerchants`, `merchants` в `replaceAll` — имена одинаковы во всех задачах.
- **Proportion:** план фиксирует интерфейсы, SQL и тесты; тела алгоритмов описаны только там, где они неоднозначны (индекс/кэш матчера, замена фото, очистка путей).
