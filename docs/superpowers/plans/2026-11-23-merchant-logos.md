# Справочник мерчантов по доступным логотипам — план реализации

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Свести справочник мерчантов к 10 предустановкам, для которых есть логотипы в `hirundos-dev/Logos`, и показывать эти логотипы в UI без изменения схемы БД и форматов бэкапа.

**Architecture:** Стабильный `Merchant.presetKey` остаётся единственным источником истины; `:core:ui` генерирует типобезопасную карту `presetKey → R.drawable.merchant_*` из файлов `merchant_*.webp`, а тест паритета не даёт справочнику и ассетам разойтись. Миграция 22→23 перезасевает пресеты и сохраняет кастомные строки.

**Tech Stack:** Kotlin, Jetpack Compose, Room 2.x (`Migration`, `autoGenerate` schemas), Hilt, Gradle KTS + KSP, JUnit4 + Kotest, Coil (только для пользовательских фото).

**Spec:** `docs/superpowers/specs/2026-11-23-merchant-logos-design.md`

## Global Constraints

- `minSdk = 26`; WebP с альфой поддерживается платформой, новую библиотеку не добавлять.
- Приложение полностью офлайн: логотипы — локальные drawable, без network/URL.
- Мерчантовские файлы именуются строго `merchant_<presetKey>.webp`; префикс `logo_` зарезервирован банками (`logo_ozon.png` уже существует).
- Карта ресурсов генерируется, без `getIdentifier`-рефлексии.
- Новых колонок в `Merchant` нет; форматы JSON/CSV/XLSX бэкапа не меняются.
- Пользовательские мерчанты (`isCustom = true`) сохраняются при миграции и восстановлении.
- Документация и коммиты — на русском; один логический коммит на задачу; не пушить, PR не создавать.
- Не включать в коммиты `.idea/*`, `.superpowers/*`.

## Review Focus

- **Старый бэкап с шестью удалёнными пресетами** — должен восстанавливаться только кастомными мерчантами + текущими 10 пресетами; тест в Task 3.
- **Апгрейд с v22, где есть кастомный мерчант** — после `DELETE FROM merchants WHERE isCustom = 0` он обязан остаться; instrumented-тест в Task 3.
- **Расхождение справочника и ассетов** — добавление логотипа без presets (или наоборот) не должно молча проходить; тест паритета в Task 2.
- **Коллизия ключевых слов в `MerchantMatcher`** — общее слово делает сопоставление неоднозначным и ломает подписи в истории; тест в Task 1.
- **Конфликт Ozon** — банковский `logo_ozon` и мерчантовский `merchant_ozon` должны сосуществовать; проверка в Task 2.

---

### Task 1: Справочник из 10 пресетов и подписи

**Files:**
- Modify: `core/data/src/main/java/com/example/marle/data/MerchantPresets.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/MerchantLabel.kt`
- Modify: `core/ui/src/main/res/values/strings.xml`
- Modify: `core/ui/src/main/res/values-en/strings.xml`
- Test: `core/data/src/test/java/com/example/marle/data/MerchantPresetsTest.kt` (create)

**Interfaces:**
- Consumes: nothing
- Produces: `merchantPresets: List<MerchantPreset>` из 10 записей; `merchantSeedSql()` без изменений сигнатуры; строки `merchant_preset_<presetKey>` в ru/en.

- [ ] **Step 1: Write the failing test**

В `MerchantPresetsTest.kt` проверьте: `merchantPresets.map { it.presetKey }.toSet()` равно множеству
`avito, detskiy_mir, dodo_pizza, fix_price, fns, krasnoeibeloe, ozon, pyaterochka, sportmaster, vkusno_i_tochka`;
у каждой записи `name` и `keywords` непустые; после `lowercase(Locale.ROOT)` и split по `,` ни один keyword не встречается у двух разных пресетов.

- [ ] **Step 2: Run test to verify it fails**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; ./gradlew :core:data:testDebugUnitTest --tests '*MerchantPresetsTest*' --console=plain`
Expected: FAIL — текущий справочник из 8 записей.

- [ ] **Step 3: Переписать `merchantPresets` по таблице спеки**

10 записей в порядке: `avito`, `detskiy_mir`, `dodo_pizza`, `fix_price`, `fns`, `krasnoeibeloe`, `ozon`, `pyaterochka`, `sportmaster`, `vkusno_i_tochka`. Для каждой — `name`, `keywords`, `iconName = "ShoppingBag"`, `colorIndex = 0`, индексы sortOrder задаёт существующий `forEachIndexed`. Точные значения — таблица в секции «Справочник» спеки.

- [ ] **Step 4: Обновить подписи**

В `MerchantLabel.kt` замените ветки `when` на новые 10 `presetKey`. В `values/strings.xml` и `values-en/strings.xml` удалите 6 старых `merchant_preset_*` и добавьте 10 новых из таблицы спеки.

- [ ] **Step 5: Run test to verify it passes**

Run: та же команда, что в Step 2.
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add core/data/src/main/java/com/example/marle/data/MerchantPresets.kt core/ui/src/main/java/com/example/marle/core/ui/MerchantLabel.kt core/ui/src/main/res/values/strings.xml core/ui/src/main/res/values-en/strings.xml core/data/src/test/java/com/example/marle/data/MerchantPresetsTest.kt
git commit -m "feat: справочник мерчантов по доступным логотипам"
```

---

### Task 2: Ассеты и генератор карты мерчантов

**Files:**
- Create: `core/ui/src/main/res/drawable-nodpi/merchant_<key>.webp` (10 файлов)
- Modify: `core/ui/build.gradle.kts`
- Test: `core/ui/src/test/java/com/example/marle/core/ui/MerchantLogoCatalogTest.kt` (create)

**Interfaces:**
- Consumes: `merchantPresets` из Task 1
- Produces: `internal fun merchantLogoResOrNull(presetKey: String): Int?`, `internal val merchantLogoKeys: Set<String>` в `com.example.marle.core.ui.components`.

- [ ] **Step 1: Скопировать 10 логотипов**

Из `https://raw.githubusercontent.com/hirundos-dev/Logos/main/Merchants/<file>.webp` в `core/ui/src/main/res/drawable-nodpi/merchant_<presetKey>.webp`:
`avito.webp→merchant_avito.webp`, `detskiy-mir.webp→merchant_detskiy_mir.webp`, `dodo-pizza.webp→merchant_dodo_pizza.webp`, `fix-price.webp→merchant_fix_price.webp`, `fns.webp→merchant_fns.webp`, `krasnoeibeloe.webp→merchant_krasnoeibeloe.webp`, `ozon.webp→merchant_ozon.webp`, `pyaterochka.webp→merchant_pyaterochka.webp`, `sportmaster.webp→merchant_sportmaster.webp`, `vkusno-i-tochka.webp→merchant_vkusno_i_tochka.webp`.

- [ ] **Step 2: Write the failing test**

`MerchantLogoCatalogTest`: `merchantLogoKeys shouldBe merchantPresets.map { it.presetKey }.toSet()`; отдельно `merchantLogoResOrNull("ozon") shouldNotBe null` и что `merchantLogoResOrNull("logo_ozon")` равен `null` (ключ — `presetKey`, а не имя файла).

- [ ] **Step 3: Run test to verify it fails**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; ./gradlew :core:ui:testDebugUnitTest --console=plain`
Expected: FAIL — `Unresolved reference: merchantLogoKeys`.

- [ ] **Step 4: Расширить генератор**

В `generateBankLogoMap` (`core/ui/build.gradle.kts`) сохранить генерацию `BankLogoRes.kt` из `logo_*.png` без изменений и добавить второй проход по `merchant_*.webp`, который пишет `MerchantLogoRes.kt` с телом:
`internal fun merchantLogoResOrNull(presetKey: String): Int? = when (presetKey) { "<key>" -> R.drawable.merchant_<key>, ... else -> null }`
и `internal val merchantLogoKeys: Set<String> = setOf("<key>", ...)`. Обновить `inputs.dir(...).withPropertyName(...)`, комментарий задачи и текст `check` под оба набора.

- [ ] **Step 5: Run test to verify it passes**

Run: та же команда, что в Step 3.
Expected: PASS. Дополнительно убедиться, что `bankLogoResOrNull("logo_ozon")` по-прежнему не `null` (существующий тест банков).

- [ ] **Step 6: Commit**

```bash
git add core/ui/build.gradle.kts core/ui/src/main/res/drawable-nodpi/merchant_*.webp core/ui/src/test/java/com/example/marle/core/ui/MerchantLogoCatalogTest.kt
git commit -m "feat: генератор карты логотипов мерчантов"
```

---

### Task 3: Миграция 22→23 и восстановление бэкапа

**Files:**
- Modify: `core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt`
- Create: `core/data/schemas/com.example.marle.data.FinanceDatabase/23.json` (генерируется KSP)
- Modify: `core/data/src/main/java/com/example/marle/data/BackupRestoreRepositoryImpl.kt`
- Modify: `core/data/src/test/java/com/example/marle/data/BackupRestoreRepositoryImplTest.kt`
- Modify: `core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt`
- Modify: `docs/about.md`

**Interfaces:**
- Consumes: `merchantPresets` из Task 1, `merchantSeedSql()`
- Produces: Room version `23`, `MIGRATION_22_23`, обновлённый `allMigrations()`; `replaceAll(...)` засевает текущие пресеты и берёт из бэкапа только `isCustom`.

- [ ] **Step 1: Write the failing tests**

(a) В `MigrationTest` добавьте тест: создать БД v22, вставить устаревший preset (`name='Магнит', presetKey='magnit', isCustom=0`) и кастомного мерчанта (`isCustom=1`), вызвать `runMigrationsAndValidate(TEST_DB, 23, true, *FinanceDatabase.allMigrations())`; ожидать: старого preset нет, кастомный есть, 10 новых имён совпадают с `merchantPresets`. Существующие вызовы с target `21` перевести на `23`.

(b) В `BackupRestoreRepositoryImplTest` обновить `restore_without_merchants_reseeds_only_presets`: при `merchants = listOf(custom)` ожидаемые имена — `merchantPresets.map { it.name } + custom.name`, а `merchantsCount` — `merchantPresets.size + 1`. Добавить случай, где в бэкапе есть старый preset `isCustom=false`: он не должен попасть в результат.

- [ ] **Step 2: Run tests to verify they fail**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; ./gradlew :core:data:testDebugUnitTest :core:data:connectedDebugAndroidTest --console=plain`
Expected: FAIL — нет схемы 23 и миграции, старый preset возвращается из бэкапа. Флаг `--tests` для `connectedDebugAndroidTest` не поддерживается, прогонять весь task.

- [ ] **Step 3: Реализовать миграцию**

В `FinanceDatabase.kt`: `version = 23`; `MIGRATION_22_23` выполняет `DELETE FROM `merchants` WHERE `isCustom` = 0`, затем `merchantSeedSql().forEach(db::execSQL)`; добавить миграцию в `allMigrations()`. Сгенерировать и закоммитить `23.json`. В `docs/about.md`: `Current version: **23**. 22 миграции`.

- [ ] **Step 4: Реализовать очистку при восстановлении**

В `BackupRestoreRepositoryImpl.replaceAll`: после `merchantRepository.deleteAll()` всегда вызывать `merchantRepository.seedPresets()`, а из `merchants` вставлять только строки с `isCustom == true`. Счётчик `merchantsCount` должен отражать общее число вставленных строк.

- [ ] **Step 5: Run tests to verify they pass**

Run: та же команда, что в Step 2.
Expected: PASS, включая 22→23 и все существующие instrumented-тесты.

- [ ] **Step 6: Commit**

```bash
git add core/data/src/main/java/com/example/marle/data/FinanceDatabase.kt core/data/schemas/com.example.marle.data.FinanceDatabase/23.json core/data/src/main/java/com/example/marle/data/BackupRestoreRepositoryImpl.kt core/data/src/test/java/com/example/marle/data/BackupRestoreRepositoryImplTest.kt core/data/src/androidTest/java/com/example/marle/data/MigrationTest.kt docs/about.md
git commit -m "fix: перезасев справочника мерчантов при обновлении и восстановлении"
```

---

### Task 4: Логотипы в аватарах мерчантов

**Files:**
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/MerchantVisuals.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/EntityAvatar.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/UniversalCell.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/SwipeTransactionRow.kt`
- Modify: `feature/settings/src/main/java/com/example/marle/feature/settings/MerchantsScreen.kt`
- Test: `core/ui/src/test/java/com/example/marle/core/ui/MerchantVisualsTest.kt` (create)

**Interfaces:**
- Consumes: `merchantLogoResOrNull` из Task 2
- Produces: `MerchantVisual.logoRes: Int?`; `EntityAvatar(imageRes: Int? = null)`; `UniversalCell(imageRes: Int? = null)`.

- [ ] **Step 1: Write the failing test**

`MerchantVisualsTest`: для `Merchant(id=1, name="Avito", presetKey="avito", isCustom=false)` `visualFor("авито")?.logoRes` равен `merchantLogoResOrNull("avito")` и не `null`; для кастомного мерчанта с `presetKey = ""` `logoRes` равен `null`.

- [ ] **Step 2: Run test to verify it fails**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; ./gradlew :core:ui:testDebugUnitTest --console=plain`
Expected: FAIL — `Unresolved reference: logoRes`.

- [ ] **Step 3: Добавить `logoRes` в визуал**

В `MerchantVisual` добавить `val logoRes: Int?`; в `MerchantVisuals` заполнять его `merchantLogoResOrNull(m.presetKey)`.

- [ ] **Step 4: Run test to verify it passes**

Run: та же команда, что в Step 2. Expected: PASS.

- [ ] **Step 5: Пробросить логотип в отрисовку**

В `EntityAvatar` и `UniversalCell` добавить необязательный `imageRes: Int? = null` с приоритетом `imageModel → imageRes → icon` (для `imageRes` использовать `Image(painterResource(...), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())`). В `SwipeTransactionRow` передать `merchantVisual?.logoRes`; в `MerchantsScreen` — `merchantLogoResOrNull(merchant.presetKey)`. Форму, цвет, скругления и contentDescription не менять.

- [ ] **Step 6: Проверить сборку**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; ./gradlew :core:ui:compileDebugKotlin :feature:settings:compileDebugKotlin :app:compileDebugKotlin --console=plain`
Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add core/ui/src/main/java/com/example/marle/core/ui/MerchantVisuals.kt core/ui/src/main/java/com/example/marle/core/ui/components/EntityAvatar.kt core/ui/src/main/java/com/example/marle/core/ui/components/UniversalCell.kt core/ui/src/main/java/com/example/marle/core/ui/components/SwipeTransactionRow.kt feature/settings/src/main/java/com/example/marle/feature/settings/MerchantsScreen.kt core/ui/src/test/java/com/example/marle/core/ui/MerchantVisualsTest.kt
git commit -m "feat: показывать логотипы в аватарах мерчантов"
```

---

### Task 5: Верификация и запись в историю

**Files:**
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: все предыдущие задачи
- Produces: запись Phase 4 (`safe-fix.md`) с root cause, fix, blast zone, тестами, рисками и шагами проверки.

- [ ] **Step 1: Полная проверка**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; ./gradlew testDebugUnitTest compileDebugKotlin checkModuleBoundaries assembleDebug --console=plain`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 2: Инструментальные тесты и визуальная проверка**

Run: `./gradlew :core:data:connectedDebugAndroidTest --console=plain` (эмулятор `emulator-5554/5556`). Затем установить свежий APK и проверить на эмуляторе, что в списке мерчантов 10 записей с логотипами, а старых шести нет; в `logcat` нет `FATAL EXCEPTION` и `A migration from`.

- [ ] **Step 3: Записать Phase 4 в `docs/history.md`**

Заголовок `### 2026-11-23 — feat: справочник мерчантов по доступным логотипам`, таблица с 🔍 Root Cause, 🔧 Fix, 📡 Blast Zone, 🧪 Тесты и сборка, 👁 Визуальная проверка, ⚠️ Risks, ✅ How to Verify. Указать реальныеexit-коды и числа тестов.

- [ ] **Step 4: Финальные проверки и синхронизация чекаута**

Run: `git diff --check; git status --short; git -C 'C:\Users\User\Desktop\FinanceTrackerCompose' merge --ff-only merchants`
Expected: `DIFF_CHECK=0`, рабочее дерево чистое, Desktop-чекаут (из него Android Studio собирает APK) перемотан на последний коммит. Push и PR не выполнять.

- [ ] **Step 5: Commit**

```bash
git add docs/history.md
git commit -m "docs: записать результат обновления справочника мерчантов"
```
