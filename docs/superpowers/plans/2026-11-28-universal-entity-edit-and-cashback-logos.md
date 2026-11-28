# Универсальное редактирование сущностей, лого мерчантов и круглые аватары: Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Сделать имя предустановок редактируемым без потери логотипа, добавить 12 логотипов мерчантов, подставлять их в категории кешбэка, завести редактор категорий кешбэка, поставить «Все траты» первой и сделать круг дефолтной формой аватара.

**Architecture:** Имя сущности читается из БД, как только пользователь его изменил (`isCustom = true`), а `presetKey` продолжает служить только для локализации до правки и для логотипа/иконки. Логотип категории кешбэка вычисляется чистой функцией сопоставления имени с каталогом мерчантов и рисуется через уже существующий `CategoryAvatar`. Всё остальное — точечные правки существующих экранов и новая пара экранов в `:feature:cashback`.

**Tech Stack:** Kotlin, Jetpack Compose, Room 27, Hilt, Coil 3, Coroutines/Flow, JUnit4 + Kotest + MockK + Turbine.

**Spec:** `docs/superpowers/specs/2026-11-28-universal-entity-edit-and-cashback-logos-design.md`

## Global Constraints

- Источник визуала — Figma `Palka UI`, fileKey `BTkfAm8ZYJXQIAGYTnWWsQ`; при расхождении со старым spec верить Figma.
- `presetKey` **никогда** не обнуляется и не перезаписывается при переименовании.
- Никаких новых библиотек; `GlobalScope` запрещён, только `viewModelScope`/`safeLaunch`.
- Каждый новый строковый ресурс добавляется сразу в `values` и `values-en`.
- Единственное изменение схемы БД — версия `26 → 27` и миграция `26→27`; все остальные колонки и DAO-контракты остаются.
- Коммит содержит только файлы задачи. Не стейджить: `.idea/*`, `SafeLaunch.kt`, `BackupRestoreRepositoryImpl*`, `BackupViewModel*`, `feature/transactions/.../History.kt`, `temp/`, `feature/overview/src/main/res/drawable-nodpi/`.
- Каждая кодовая правка закрывается записью в `docs/history.md` (Task 8); без неё fix не считается завершённым.
- Команды запуска из корня репозитория: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat <tasks>`.

## Review Focus

1. **Переименованная предустановка:** новое имя видно везде, старый логотип/иконка остаются → тест в Task 1 (`update marks renamed preset as custom`).
2. **Дубликат имени при переименовании:** сохранение отклоняется, форма остаётся открытой → тест в Task 1 (`update rejects duplicate ...`).
3. **Миграция с пользовательским мерчантом, у которого сохранён `presetKey`:** строка выживает и не перезаписывается → тест в Task 2 (`migration_26_to_27_reseeds_logos_and_keeps_custom_merchants`).
4. **«Все траты» при минимальном проценте:** всё равно первая и на экране, и в виджете → тест в Task 4 (`all spending category stays first with the lowest percent`).
5. **Фото категории важнее подстановленного лого:** если `imagePath` непуст, лого не рисуется → тест в Task 3 (`photo path wins over matched merchant logo`).

---

### Task 0: Закоммитить правки виджета задач и полноэкранной формы

**Files:**
- Modify: `app/src/main/java/com/example/marle/navigation/MarleDestination.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/NavGraph.kt`
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/TasksViewModel.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/navigation/Screen.kt`
- Modify: `feature/overview/src/main/java/com/example/marle/feature/overview/OverviewScreen.kt`
- Modify: `feature/overview/src/main/java/com/example/marle/feature/overview/components/ActiveTasksCard.kt`
- Modify: `feature/overview/src/main/res/values/strings.xml`, `feature/overview/src/main/res/values-en/strings.xml`
- Modify: `feature/tasks/src/main/java/com/example/marle/feature/tasks/TasksScreen.kt`
- Create: `feature/tasks/src/main/java/com/example/marle/feature/tasks/TaskFormScreen.kt`
- Modify: `feature/tasks/src/main/res/values/strings.xml`, `feature/tasks/src/main/res/values-en/strings.xml`
- Modify: `docs/history.md`

- [ ] **Step 1: Проверить, что рабочие правки задач самодостаточны**

Run: `git diff -- app/src/main/java/com/example/marle/navigation/MarleDestination.kt app/src/main/java/com/example/marle/navigation/NavGraph.kt core/presentation/src/main/java/com/example/marle/core/presentation/TasksViewModel.kt core/ui/src/main/java/com/example/marle/core/ui/navigation/Screen.kt feature/overview feature/tasks`
Expected: только счётчик `IN_PROGRESS && !isDone`, 4 подзаголовка карточки, полноэкранная форма, маршруты `ADD_TASK`/`EDIT_TASK`, тег «Важно»; чужих правок нет.

- [ ] **Step 2: Прогнать проверки**

Run: `.\gradlew.bat :feature:tasks:compileDebugKotlin :app:compileDebugKotlin :core:presentation:testDebugUnitTest --tests '*TasksViewModelTest*'`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Добавить запись в `docs/history.md`**

Новая запись в начале файла по шаблону существующих: заголовок `### 2026-11-28 — feat: полноэкранная форма задачи и счётчик «В работе»`, таблица с 🔍 Root Cause / 🔧 Fix / 📡 Blast Zone / 🧪 Тесты и сборка / ⚠️ Risks / ✅ How to Verify. В Fix явно перечислить счётчик, 4 состояния подзаголовка по Figma, `TaskFormScreen`, маршруты и `только Важно`.

- [ ] **Step 4: Закоммитить только перечисленные файлы**

```bash
git add docs/history.md app/src/main/java/com/example/marle/navigation/MarleDestination.kt app/src/main/java/com/example/marle/navigation/NavGraph.kt core/presentation/src/main/java/com/example/marle/core/presentation/TasksViewModel.kt core/ui/src/main/java/com/example/marle/core/ui/navigation/Screen.kt feature/overview/src/main/java/com/example/marle/feature/overview/OverviewScreen.kt feature/overview/src/main/java/com/example/marle/feature/overview/components/ActiveTasksCard.kt feature/overview/src/main/res/values/strings.xml feature/overview/src/main/res/values-en/strings.xml feature/tasks/src/main/java/com/example/marle/feature/tasks/TasksScreen.kt feature/tasks/src/main/java/com/example/marle/feature/tasks/TaskFormScreen.kt feature/tasks/src/main/res/values/strings.xml feature/tasks/src/main/res/values-en/strings.xml
git commit -m "feat: full-screen task form and in-progress widget"
```

---

### Task 1: Единое правило имени для предустановок

**Files:**
- Create: `core/ui/src/main/java/com/example/marle/core/ui/EntityLabels.kt`
- Create: `core/ui/src/test/java/com/example/marle/core/ui/EntityLabelsTest.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/MerchantLabel.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/CashbackCategoryLabel.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackDao.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackRepository.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackRepositoryImpl.kt`
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/MerchantViewModel.kt`
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/CashbackViewModel.kt`
- Modify: `core/presentation/src/main/res/values/strings.xml`, `core/presentation/src/main/res/values-en/strings.xml`
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/MerchantViewModelTest.kt`
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/CashbackViewModelTest.kt`

**Interfaces:**
- Consumes: `CashbackCategory(id, name, presetKey, isCustom, iconName, colorIndex, imagePath)`, `Merchant`, `MerchantRepository.update`, `VisualStore.save/delete`.
- Produces: `localizedMerchantLabelRes(presetKey: String): Int?`, `localizedCashbackCategoryLabelRes(presetKey: String): Int?`, `resolvedEntityName(isCustom: Boolean, dbName: String, localizedName: String?): String` — все в `com.example.marle.core.ui`.
- Produces: `CashbackRepository.updateCategory(id: Long, name: String, isCustom: Boolean, iconName: String, colorIndex: Int, imagePath: String)`; DAO-метод с тем же именем и параметрами.
- Produces: `CashbackViewModel.updateCategory(category: CashbackCategory, newImageUri: Uri? = null, clearImage: Boolean = false): Boolean`.

- [ ] **Step 1: Написать RED-тесты纯净-логики**

`core/ui/src/test/java/com/example/marle/core/ui/EntityLabelsTest.kt`:

```kotlin
@Test fun `custom name wins over localized preset`() {
    resolvedEntityName(true, "Новое", "Старое") shouldBe "Новое"
}
@Test fun `untouched preset is localized`() {
    resolvedEntityName(false, "Старое", "Локализация") shouldBe "Локализация"
}
@Test fun `unknown preset falls back to database name`() {
    resolvedEntityName(false, "Своё", null) shouldBe "Своё"
}
@Test fun `preset resource maps exist`() {
    localizedMerchantLabelRes("avito") shouldBe R.string.merchant_preset_avito
    localizedCashbackCategoryLabelRes("all") shouldBe R.string.cashback_category_all
    localizedMerchantLabelRes("unknown") shouldBe null
}
```

- [ ] **Step 2: Написать RED-тесты ViewModel**

В `MerchantViewModelTest` (для новых тестов взять локальную копию мерчанта из `setup` с `presetKey = "avito", isCustom = false`):

```kotlin
@Test fun `update marks renamed preset as custom but keeps preset key`() = runTest {
    viewModel.update(merchant.copy(name = "Новый"), newImageUri = null, clearImage = false) shouldBe true
    val slot = slot<Merchant>()
    coVerify { merchantRepository.update(capture(slot)) }
    slot.captured.name shouldBe "Новый"
    slot.captured.isCustom shouldBe true
    slot.captured.presetKey shouldBe "avito"
}
@Test fun `update keeps preset flag when only visuals change`() = runTest {
    viewModel.update(merchant) shouldBe true
    val slot = slot<Merchant>()
    coVerify { merchantRepository.update(capture(slot)) }
    slot.captured.isCustom shouldBe false
}
```

В `CashbackViewModelTest`:

```kotlin
@Test fun `updateCategory renames preset and keeps preset key`() = runTest {
    viewModel.updateCategory(groceries.copy(name = "Продукты 2")) shouldBe true
    coVerify { repository.updateCategory(id = 1L, name = "Продукты 2", isCustom = true,
        iconName = any(), colorIndex = any(), imagePath = any()) }
}
```

- [ ] **Step 3: Показать падение**

Run: `.\gradlew.bat :core:ui:testDebugUnitTest --tests '*EntityLabelsTest*' :core:presentation:testDebugUnitTest --tests '*MerchantViewModelTest*' --tests '*CashbackViewModelTest*'`
Expected: FAIL — `Unresolved reference: resolvedEntityName`, `Unresolved reference: updateCategory`, `Unresolved reference: isCustom` в каптуре.

- [ ] **Step 4: Реализовать чистые хелперы и подписи**

В `EntityLabels.kt` перенести `when`-таблицы из `MerchantLabel.kt` и `CashbackCategoryLabel.kt` в `localizedMerchantLabelRes`/`localizedCashbackCategoryLabelRes`, добавить `resolvedEntityName`. В обоих `@Composable`-файлах заменить тело на `resolvedEntityName(entity.isCustom, entity.name, resId?.let(::stringResource))`.

- [ ] **Step 5: Реализовать запись имени в БД**

В `CashbackDao` добавить:
```kotlin
@Query("UPDATE cashback_categories SET name = :name, isCustom = :isCustom, iconName = :iconName, colorIndex = :colorIndex, imagePath = :imagePath WHERE id = :id")
suspend fun updateCategory(id: Long, name: String, isCustom: Boolean, iconName: String, colorIndex: Int, imagePath: String)
```
В `CashbackRepository`/`CashbackRepositoryImpl` — одноимённый метод с `runCatching` + `_onError.tryEmit(Unit)` + ретровсением, как у `updateCategoryVisuals`.

- [ ] **Step 6: Реализовать ViewModel-методы**

`MerchantViewModel.update`: при `trimmedName != merchantRepository.getById(id)?.name` проставить `isCustom = true` в `copy(...)`; проверка дубликата и работа с фото не меняются. Форма заполняет поле из БД-имени (`current.name`), а не из локализованной подписи, поэтому правка только оформления не помечает предустановку как свою.
`CashbackViewModel.updateCategory`: зеркалить `MerchantViewModel.update`, но без `keywords`; дубликат искать по `categories.value.orEmpty()` (`id != category.id`), новые ресурсы `cashback_category_updated` (RU «Категория обновлена», EN «Category updated») и существующий `cashback_category_exists`; фото — через уже существующий `resolvePhotoPath`.

- [ ] **Step 7: GREEN-проверка и коммит**

Run: тот же набор `--tests`, что в Step 3; затем `.\gradlew.bat :core:presentation:compileDebugKotlin :feature:settings:compileDebugKotlin :feature:cashback:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

```bash
git add core/ui/src/main/java/com/example/marle/core/ui/EntityLabels.kt core/ui/src/test/java/com/example/marle/core/ui/EntityLabelsTest.kt core/ui/src/main/java/com/example/marle/core/ui/MerchantLabel.kt core/ui/src/main/java/com/example/marle/core/ui/CashbackCategoryLabel.kt core/data/src/main/java/com/example/marle/data/CashbackDao.kt core/data/src/main/java/com/example/marle/data/CashbackRepository.kt core/data/src/main/java/com/example/marle/data/CashbackRepositoryImpl.kt core/presentation/src/main/java/com/example/marle/core/presentation/MerchantViewModel.kt core/presentation/src/main/java/com/example/marle/core/presentation/CashbackViewModel.kt core/presentation/src/main/res
git commit -m "feat: keep custom names of renamed presets"
```

---

### Task 2: 12 логотипов и миграция БД 26→27

**Files:**
- Create: `core/ui/src/main/res/drawable-nodpi/merchant_{aliexpress,baucenter,bristol,centralMarket,dns,emex,liberty,rigla,spar,vkusvill,wildberries,zdravcity}.webp`
- Modify: `core/data/src/main/java/com/example/marle/data/MerchantPresets.kt`
- Modify: `core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/EntityLabels.kt`
- Modify: `core/ui/src/main/res/values/strings.xml`, `core/ui/src/main/res/values-en/strings.xml`
- Test: `core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt`
- Test: `core/ui/src/test/java/com/example/marle/core/ui/components/MerchantLogoCatalogTest.kt`

**Interfaces:**
- Consumes: `merchantSeedSql(): List<String>` — уже существует и используется и в `onCreate`, и в миграции.
- Produces: `FinanceDatabase.MIGRATION_26_27`, версия БД `27`; `merchantPresets` из 22 записей; `merchantLogoResOrNull` из 22 ключей (генерируется `:core:ui:generateBankLogoMap`).

- [ ] **Step 1: Скачать 12 файлов**

Для каждого ключа URL `https://raw.githubusercontent.com/hirundos-dev/Logos/main/Merchants/<file>.webp`, сохранить как `core/ui/src/main/res/drawable-nodpi/merchant_<key>.webp`. Соответствие файл→ключ: `aliexpress`, `baucenter`, `bristol`, `centralMarket` (camelCase сохранить), `dns`, `emex`, `liberty`, `rigla`, `spar`, `vkusvill`, `wildberries`, `zdravcity`.

Run: `Get-ChildItem core/ui/src/main/res/drawable-nodpi/merchant_*.webp | Measure-Object`
Expected: Count = 22.

- [ ] **Step 2: Добавить RED-тест миграции**

В `MigrationTest` рядом с `migration_22_to_23_reseeds_presets_and_keeps_custom_merchants`:

```kotlin
@Test fun migration_26_to_27_reseeds_logos_and_keeps_custom_merchants() {
    val migration = FinanceDatabase.MIGRATION_26_27
    FinanceDatabase.allMigrations().contains(migration) shouldBe true
    helper.createDatabase(TEST_DB, 26).apply {
        execSQL("INSERT INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) VALUES ('Мой Ozon','озон','ShoppingBag',0,'','ozon',1,99)")
        execSQL("INSERT INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) VALUES ('Удалённый','x','ShoppingBag',0,'','old',0,98)")
        close()
    }
    val db = helper.runMigrationsAndValidate(TEST_DB, 27, true, *FinanceDatabase.allMigrations())
    val rows = db.readMerchantRows()
    rows.map { it.first }.toSet() shouldBe merchantPresets.map { it.name }.toSet() + "Мой Ozon"
    rows.any { it.first == "Удалённый" } shouldBe false
    rows.size shouldBe merchantPresets.size + 1
    db.close()
}
```

- [ ] **Step 3: Показать падение**

Run: `.\gradlew.bat :core:ui:generateBankLogoMap :core:data:connectedDebugAndroidTest --tests '*MigrationTest*migration_26_to_27*'`
Expected: FAIL — не компилируется `MIGRATION_26_27`; либо тест падает на 21 логотипе.

- [ ] **Step 4: Добавить пресеты и локализацию**

В `merchantPresets` дописать 12 записей (`iconName = "ShoppingBag"`, `colorIndex = 0` у всех):

| presetKey | name (SQL/RU) | RU ресурс | EN ресурс | keywords |
|---|---|---|---|---|
| aliexpress | AliExpress | AliExpress | AliExpress | алиэкспресс, aliexpress, ali express |
| baucenter | Бауцентр | Бауцентр | Baucenter | бауцентр, baucenter |
| bristol | Бристоль | Бристоль | Bristol | бристоль, bristol |
| centralMarket | Центральный рынок | Центральный рынок | Central Market | центральный рынок, central market |
| dns | DNS | DNS | DNS | dns, днс |
| emex | Емекс | Емекс | Emex | емекс, emex |
| liberty | Либерти | Либерти | Liberty | либерти, liberty |
| rigla | Ригла | Ригла | Rigla | ригла, rigla |
| spar | SPAR | SPAR | SPAR | спар, spar |
| vkusvill | ВкусВилл | ВкусВилл | VkusVill | вкусвилл, вкус вилл, vkusvill |
| wildberries | Wildberries | Wildberries | Wildberries | вайлдберриз, wildberries |
| zdravcity | ЗдравСити | ЗдравСити | ZdravCity | здравсити, здрав сити, zdravcity |

Имена ресурсов: `merchant_preset_<key>` (для `centralMarket` — `merchant_preset_central_market`). Добавить 12 ветвей в `localizedMerchantLabelRes` (файл из Task 1) и по 12 строк в оба `strings.xml`. Апострофы в SQL-именах запрещены.

- [ ] **Step 5: Добавить миграцию**

```kotlin
val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM `merchants` WHERE `isCustom` = 0")
        merchantSeedSql().forEach(db::execSQL)
    }
}
```

Бампнуть `@Database(version = 27)`; добавить `MIGRATION_26_27` в конец `allMigrations()`. `seedMerchants` в `onCreate` не трогать — он уже вызывает `merchantSeedSql()`.

- [ ] **Step 6: GREEN-проверка и коммит**

Run: `.\gradlew.bat :core:ui:testDebugUnitTest --tests '*MerchantLogoCatalogTest*' :app:testDebugUnitTest --tests '*CashbackPresetsTest*' :core:data:connectedDebugAndroidTest --tests '*MigrationTest*'`
Expected: BUILD SUCCESSFUL; `generated_keys_match_preset_keys` проходит на 22 ключах.

```bash
git add core/ui/src/main/res/drawable-nodpi core/ui/src/main/res/values core/ui/src/main/java/com/example/marle/core/ui/EntityLabels.kt core/data/src/main/java/com/example/marle/data/MerchantPresets.kt core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt
git commit -m "feat: add 12 merchant logos and migrate database to 27"
```

---

### Task 3: Лого мерчанта в аватаре категории кешбэка

**Files:**
- Create: `core/ui/src/main/java/com/example/marle/core/ui/CashbackCategoryLogo.kt`
- Create: `core/ui/src/test/java/com/example/marle/core/ui/CashbackCategoryLogoTest.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/CategoryAvatar.kt`
- Modify: `feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackScreen.kt`

**Interfaces:**
- Consumes: `cashbackCategoryLabel(CashbackCategory)`, `localizedMerchantLabelRes`, `merchantLogoResOrNull(presetKey)`, `merchantPresets`.
- Produces: `internal fun merchantPresetKeyByLabel(label: String, aliases: List<Pair<String, String>>): String?` и `@Composable fun cashbackCategoryLogoRes(category: CashbackCategory): Int?` в `com.example.marle.core.ui`.
- Produces: `CategoryAvatar(category: CashbackCategory, size: Dp, modifier: Modifier = Modifier, imageRes: Int? = null)` — новый последний параметр с дефолтом.

- [ ] **Step 1: RED-тест сопоставления**

```kotlin
@Test fun `label matches preset ignoring case`() {
    merchantPresetKeyByLabel("OZON", listOf("ozon" to "Ozon")) shouldBe "ozon"
}
@Test fun `russian localized label matches preset`() {
    merchantPresetKeyByLabel("Авито", listOf("avito" to "Авито")) shouldBe "avito"
}
@Test fun `unknown label has no logo`() {
    merchantPresetKeyByLabel("Нет такого", listOf("ozon" to "Ozon")) shouldBe null
}
```

- [ ] **Step 2: Показать падение**

Run: `.\gradlew.bat :core:ui:testDebugUnitTest --tests '*CashbackCategoryLogoTest*'`
Expected: FAIL — `Unresolved reference: merchantPresetKeyByLabel`.

- [ ] **Step 3: Реализовать сопоставление**

`merchantPresetKeyByLabel` — `firstOrNull` по `aliases` с `candidate.equals(label.trim(), ignoreCase = true)`.
`cashbackCategoryLogoRes` строит `aliases` из `merchantPresets` как три пары на пресет: локализованная подпись через `merchantLabel`, `preset.name` и `presetKey.replace('_', ' ')`; подставляет `cashbackCategoryLabel(category)`; возвращает `merchantLogoResOrNull(key)`.

- [ ] **Step 4: Подключить лого к аватару и списку**

`CategoryAvatar(category)`: `matchedLogo` считается только при пустом `imagePath`; итоговый `imageRes = resolveCategoryImageRes(category.imagePath, imageRes, matchedLogo)`, где фото имеет приоритет и над подстановкой, и над явным `imageRes`. Ядро `CategoryAvatar` получает `imageRes` и передаёт его в `EntityAvatar`.
`CashbackCategoryCard` (`CashbackScreen.kt:133`): добавить `CategoryAvatar(category = group.category, size = 40.dp)` перед `Text` — теперь лого видно и в списке кешбэка.

- [ ] **Step 5: GREEN-проверка и коммит**

Run: `.\gradlew.bat :core:ui:testDebugUnitTest --tests '*CashbackCategoryLogoTest*' :feature:cashback:compileDebugKotlin :feature:overview:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

```bash
git add core/ui/src/main/java/com/example/marle/core/ui/CashbackCategoryLogo.kt core/ui/src/test/java/com/example/marle/core/ui/CashbackCategoryLogoTest.kt core/ui/src/main/java/com/example/marle/core/ui/components/CategoryAvatar.kt feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackScreen.kt
git commit -m "feat: show merchant logo in cashback category avatar"
```

---

### Task 4: «Все траты» всегда первая

**Files:**
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/utils/CashbackCalc.kt`
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/CashbackViewModel.kt`
- Test: `core/presentation/src/test/java/com/example/marle/utils/CashbackCalcTest.kt`
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/CashbackViewModelTest.kt`

**Interfaces:**
- Produces: `fun sortCategoriesWithAllFirst(categories: List<CashbackCategory>): List<CashbackCategory>` в `com.example.marle.utils`.

- [ ] **Step 1: RED-тесты**

В `CashbackCalcTest`:

```kotlin
@Test fun `all spending category stays first with the lowest percent`() {
    val groups = buildCashbackGroups(listOf(
        CashbackEntryRow(bank = bank, category = allSpending, percent = 1.0),
        CashbackEntryRow(bank = bank, category = medicine, percent = 10.0)
    ))
    sortGroupsByBestPercent(groups).first().category.presetKey shouldBe "all"
}
@Test fun `sortCategoriesWithAllFirst preserves the rest of the order`() {
    sortCategoriesWithAllFirst(listOf(a, all, b, c)).map { it.id } shouldBe listOf(all.id, a.id, b.id, c.id)
}
```

В `CashbackViewModelTest`: `viewModel.categories.test { awaitItem()!!.first().presetKey shouldBe "all" }` — добавить `"Все траты"` в `observeCategories()` в `setup`.

- [ ] **Step 2: Показать падение**

Run: `.\gradlew.bat :core:presentation:testDebugUnitTest --tests '*CashbackCalcTest*' --tests '*CashbackViewModelTest*'`
Expected: FAIL — первым идёт «Медицина» / `Unresolved reference: sortCategoriesWithAllFirst`.

- [ ] **Step 3: Реализовать**

`sortCategoriesWithAllFirst` — стабильная перестановка: `filter { presetKey == "all" } + filterNot`.
`sortGroupsByBestPercent`: `compareBy<CashbackGroup> { it.category.presetKey != "all" }` как первый критерий, затем существующие `thenByDescending(percent)` и `thenBy(name)`.
`CashbackViewModel.categories`: вставить `.map(::sortCategoriesWithAllFirst)` до `stateIn`.

- [ ] **Step 4: GREEN-проверка и коммит**

Run: тот же набор `--tests`; затем `.\gradlew.bat :feature:overview:compileDebugKotlin :feature:cashback:compileDebugKotlin`.
Expected: BUILD SUCCESSFUL.

```bash
git add core/presentation/src/main/java/com/example/marle/core/presentation/utils/CashbackCalc.kt core/presentation/src/main/java/com/example/marle/core/presentation/CashbackViewModel.kt core/presentation/src/test/java/com/example/marle/utils/CashbackCalcTest.kt core/presentation/src/test/java/com/example/marle/core/presentation/CashbackViewModelTest.kt
git commit -m "fix: pin all-spending cashback category to the top"
```

---

### Task 5: Круг — форма иконки/картинки по умолчанию

**Files:**
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/EntityAvatar.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/UniversalCell.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/VisualPicker.kt`
- Modify: `feature/overview/src/main/java/com/example/marle/feature/overview/components/TransactionRow.kt`

**Interfaces:**
- Consumes: `Radius.lg/md`, `CircleShape`.
- Produces: `EntityAvatar(..., shape: Shape = CircleShape, ...)` — изменён только дефолт, сигнатура не изменилась.

- [ ] **Step 1: RED-проверка через grep**

Run: `grep -n "RoundedCornerShape(Radius.lg)" core/ui/src/main/java/com/example/marle/core/ui/components/EntityAvatar.kt core/ui/src/main/java/com/example/marle/core/ui/components/UniversalCell.kt feature/overview/src/main/java/com/example/marle/feature/overview/components/TransactionRow.kt`
Expected: три совпадения (дефолт EntityAvatar, слот UniversalCell, fallback TransactionRow).

- [ ] **Step 2: Заменить форму поля**

`EntityAvatar` — дефолт `shape: Shape = CircleShape`, убрать неиспользуемый импорт `Radius`/`RoundedCornerShape`, если больше не нужен.
`UniversalCell` — только слот 48dp (`line 89`) → `CircleShape`; `Card` (`line 68`) оставить скруглённой.
`TransactionRow` — fallback `Box` 48dp → `CircleShape`; скругление самой строки `Radius.btn` оставить.
`VisualPicker` — `IconCell`, `PhotoCell`, `MorePhotosCell` → `CircleShape`; `PickerSection` (карточка) и цветовые кружки не трогать.

- [ ] **Step 3: GREEN-проверка и коммит**

Run: `.\gradlew.bat :core:ui:compileDebugKotlin :feature:overview:compileDebugKotlin :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.
Run: тот же grep из Step 1.
Expected: совпадений нет (кроме card/row, если искать по всему файлу).

```bash
git add core/ui/src/main/java/com/example/marle/core/ui/components/EntityAvatar.kt core/ui/src/main/java/com/example/marle/core/ui/components/UniversalCell.kt core/ui/src/main/java/com/example/marle/core/ui/components/VisualPicker.kt feature/overview/src/main/java/com/example/marle/feature/overview/components/TransactionRow.kt
git commit -m "refactor: use circle as default avatar shape"
```

---

### Task 6: Редактор категорий кешбэка в настройках

**Files:**
- Create: `feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackCategoriesScreen.kt`
- Create: `feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackCategoryFormScreen.kt`
- Modify: `feature/cashback/src/main/res/values/strings.xml`, `feature/cashback/src/main/res/values-en/strings.xml`
- Modify: `feature/settings/src/main/java/com/example/marle/feature/settings/SettingsViewModel.kt`
- Modify: `feature/settings/src/main/java/com/example/marle/feature/settings/SettingsScreen.kt`
- Modify: `feature/settings/src/main/res/values/strings.xml`, `feature/settings/src/main/res/values-en/strings.xml`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/navigation/Screen.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/MarleDestination.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/NavGraph.kt`

**Interfaces:**
- Consumes: `CashbackViewModel.categories`, `CashbackViewModel.updateCategory(...) -> Boolean`, `CashbackViewModel.getCategory(id)`, `CashbackViewModel.deleteCategory(id)`, `CashbackViewModel.addCustomCategory(name, iconName, colorIndex, imageUri)`.
- Produces: `Screen.CashbackCategories`, `Screen.AddCashbackCategory`, `Screen.EditCashbackCategory(id)` + `routePattern = "edit_cashback_category/{id}"`; `MarleDestination.CASHBACK_CATEGORIES`, `ADD_CASHBACK_CATEGORY`, `EDIT_CASHBACK_CATEGORY`.
- Produces: `SettingsViewModel.cashbackCategoriesCount: StateFlow<Int>`; `SettingsScreen(..., cashbackCategoriesCount: Int)`.

- [ ] **Step 1: RED-проверка маршрутов**

В `app/src/test/.../NavigationTest` (если есть тест контракта графа) добавить проверку, что все три новых destination зарегистрированы.
Run: `.\gradlew.bat :app:testDebugUnitTest --tests '*NavigationTest*'`
Expected: FAIL — `Unresolved reference: CASHBACK_CATEGORIES`.

- [ ] **Step 2: Добавить маршруты и регистрацию**

В `Screen.kt` рядом с `Cashback`/`AddCashback`:
```kotlin
object CashbackCategories : Screen("cashback_categories")
object AddCashbackCategory : Screen("add_cashback_category")
data class EditCashbackCategory(val id: Long) : Screen("edit_cashback_category/$id") {
    companion object { const val routePattern = "edit_cashback_category/{id}" }
}
```
В `MarleDestination` — три записи, для edit `longArgument("id")`. В `NavGraph` — три ветки: список, форма с `categoryId = null`, форма с `id` из `backStackEntry.arguments?.getLong("id")`.

- [ ] **Step 3: Реализовать список и форму**

`CashbackCategoriesScreen` — по образцу `MerchantsScreen`: `cashbackViewModel.categories.collectAsStateWithLifecycle()`, `EntityRow` с `CategoryAvatar` и `cashbackCategoryLabel`, тап → `Screen.EditCashbackCategory(id)`, кнопка добавления → `Screen.AddCashbackCategory`.
`CashbackCategoryFormScreen` — по образцу `MerchantFormScreen`: имя (обязательное), `VisualSelectionRow` через `rememberVisualSelectionResult(navController)`, «Сохранить», удаление только для `isCustom`. Для `categoryId == null` вызывать `addCustomCategory` и `popBackStack`; для существующей — `updateCategory(...)` и `popBackStack` только при `true`. Подпись `cashbackCategoryLabel` для уже переименованной предустановки берёт имя из БД (Task 1).

- [ ] **Step 4: Добавить строку настроек и счётчик**

В `SettingsViewModel` внедрить `CashbackRepository`, добавить `cashbackCategoriesCount` через `observeCategories().map { it.size }.stateIn(...)`.
В `SettingsScreen` — новый параметр и `SettingsRow` в группе «Данные» между «Категориями» и «Мерчантами»: заголовок `settings_row_cashback_categories` («Категории кешбека» / «Cashback categories»), подпись `settings_cashback_categories_count` (RU: 1 categorия / 2 категории / 5 категорий; EN: 1 category / N categories), иконка `Icons.Rounded.CardGiftcard`, `onClick = { navController.navigate(Screen.CashbackCategories.route) }`. Обновить вызов в `NavGraph` и превью `SettingsScreenPreview`.

- [ ] **Step 5: GREEN-проверка и коммит**

Run: `.\gradlew.bat :feature:cashback:compileDebugKotlin :feature:settings:compileDebugKotlin :core:presentation:compileDebugKotlin :app:compileDebugKotlin :app:testDebugUnitTest --tests '*NavigationTest*'`
Expected: BUILD SUCCESSFUL.

```bash
git add feature/cashback feature/settings core/ui/src/main/java/com/example/marle/core/ui/navigation/Screen.kt app/src/main/java/com/example/marle/navigation/MarleDestination.kt app/src/main/java/com/example/marle/navigation/NavGraph.kt
git commit -m "feat: cashback categories editor in settings"
```

---

### Task 7: Полная проверка и визуальный прогон

**Files:** нет кода; только проверки.

- [ ] **Step 1: Юнит-тесты, границы модулей, сборка**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat testDebugUnitTest checkModuleBoundaries compileDebugKotlin assembleDebug --rerun-tasks`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 2: Инструментальные тесты миграции**

Run: `.\gradlew.bat :core:data:connectedDebugAndroidTest --tests '*MigrationTest*'`
Expected: BUILD SUCCESSFUL, включая `migration_26_to_27_reseeds_logos_and_keeps_custom_merchants`. Если эмулятор недоступен — явно отметить как непроверенное.

- [ ] **Step 3: Визуальная проверка на эмуляторе**

Установить APK с `-r`, проверить: `PRAGMA user_version = 27`; настройки → «Категории кешбека» → список, первая «Все траты»; тап по категории → форма, смена имени и сохранение → новое имя видно в списке, визарде и на главной; лого мерчанта в аватаре при совпадении имени; аватары и плитки пикера — круги.

---

### Task 8: Запись в `docs/history.md`

**Files:**
- Modify: `docs/history.md`

- [ ] **Step 1: Добавить записи по каждому логическому изменению**

В начале файла, в порядке Task 1 → 6, по одной записи на коммит с тем же шестиполем форматом, что и существующие записи. В `🧪 Тесты и сборка` указать реальные команды из задач; в `⚠️ Risks` — переименованную предустановку можно удалить, `centralMarket` как camelCase-ключ, визуальную проверку при отсутствии эмулятора.

- [ ] **Step 2: Закоммитить документацию**

```bash
git add docs/history.md
git commit -m "docs: record entity naming, logos and avatar shape changes"
```
