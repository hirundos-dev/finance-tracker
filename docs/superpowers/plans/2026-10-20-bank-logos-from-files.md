# План реализации: банки из файлов логотипов

> **Для агентов:** требуемый суб-скилл — `superpowers:subagent-driven-development`
> (рекомендуется) или `superpowers:executing-plans`. Шаги отмечены `- [ ]`.

**Goal:** Список преднастроенных банков строится из файлов `logo_*.png` при
сборке, карта ресурсов генерируется там же, а в список добавляются 36 банков
из топа по активам — всего 46.

**Architecture:** Gradle-задача читает `src/main/res/drawable-nodpi/logo_*.png`,
извлекает ключи и пишет Kotlin-файл в каталог сборки: `bankPresets` (ключ из
имени файла, название из таблицы `BankNames`) и `bankLogoResOrNull`
(карта `"logo_x" → R.drawable.logo_x`). Доезд новых банков до установленных
приложений — миграцией Room 13→14, использующей существующий `cashbackSeedSql()`.

**Tech Stack:** Kotlin, Gradle (Kotlin DSL), Room, KSP, Hilt, JUnit4 + Kotest,
`androidx.room:room-testing` (instrumented).

**Spec:** `docs/superpowers/specs/2026-10-20-bank-logos-and-codegen-design.md`

## Global Constraints

- Приложение офлайн: не добавлять `INTERNET`, сетевые библиотеки, синхронизацию.
- Новые зависимости и плагины Gradle **не добавлять**, кроме уже объявленных.
- Существующие 10 ключей банков не переименовывать.
- Имена банков — без апострофов (подставляются в SQL как есть).
- `colorIndex` преднастроенных банков — константа `0`, вручную не назначается.
- Столбцы и типы таблиц `banks`, `cashback_categories`, `cashback_entries`
  не меняются; миграция добавляет только строки.
- `getIdentifier`-рефлексия запрещена: имена ресурсов только через `R.drawable.*`.
- Коммит после каждого шага, стиль `feat:` / `test:` / `docs:`.
- Пак логотипов (`melpnz/rblp`) используется без лицензии — факт фиксируется
  в `docs/history.md`, публикация остаётся решением владельца.

## Review Focus

- **Отсутствующий файл логотипа.** Ключ в списке без `logo_<ключ>.png` даёт
  банк без картинки и, после переноса логики, может тихо исчезнуть из списка.
  Ожидание: такого состояния не существует — тест сверяет список с файлами.
- **Ключ без названия.** Банк есть, а в таблице названий для него нет записи →
  в UI попадёт технический ключ вместо имени. Ожидание: падение теста.
- **Опечатка в названии файла.** `logo_tbank.png` → `logo_tbnak.png` меняет
  список банков молча. Ожидание: тест уникальности ключей плюс набор
  существующих 10 ключей как контроль.
- **Повторный запуск миграции/сида.** Открытие БД после обновления не должно
  дублировать банки или затирать пользовательские.
- **Пользовательский банк.** Банк, добавленный пользователем (`isCustom = 1`),
  не должен пострадать ни от миграции, ни от пересборки списка.

---

### Task 1: Генерация исходников при сборке (пустой набор)

Задача даёт рабочий механизм генерации и проверку, что каталог сгенерированных
исходников подхватывается. Банки и карта пока пустые.

**Files:**
- Modify: `app/build.gradle.kts`
- Create: `buildSrc/…` или задача в `app/build.gradle.kts` (см. шаг 3)
- Test: `app/src/test/java/com/example/marle/data/GeneratedBankLogosTest.kt`

**Interfaces:**
- Produces: `generatedBankLogoResOrNull(logoKey: String): Int?` — `internal`,
  генерируется в пакете `com.example.marle.ui.components`. В Task 2
  переименовывается в `bankLogoResOrNull`.

- [ ] **Step 1: Проверить, есть ли уже buildSrc**

Run: `Get-ChildItem -Path . -Filter buildSrc -Directory`
Expected: пусто (если каталог есть — использовать его, не создавать новый).

- [ ] **Step 2: Написать задачу генерации в `app/build.gradle.kts`**

Задача типа `DefaultTask` с двумя входами (каталог `drawable-nodpi`) и одним
выходом (файл в `build/generated/banklogos/com/example/marle/ui/components/GeneratedBankLogos.kt`).
Пишет:

```kotlin
package com.example.marle.ui.components

internal fun generatedBankLogoResOrNull(logoKey: String): Int? = null
```

- [ ] **Step 3: Подключить каталог и порядок задач**

- в `android { sourceSets { getByName("main") { kotlin.srcDir(...) } } }` добавить
  каталог `build/generated/banklogos`;
- связать задачу с `preBuild`, чтобы она выполнялась до компиляции Kotlin;
- **конфликт имён обязателен к разрешению на этом шаге:** сгенерированная
  `bankLogoResOrNull` и существующая приватная функция в `BankAvatar.kt` —
  разные объявления с одним именем. Чтобы Task 1 проверял механизм, не ломая
  сборку, сгенерировать на этом шаге функцию с временным именем
  `generatedBankLogoResOrNull(logoKey: String): Int?`, а переименование в
  `bankLogoResOrNull` и удаление старой функции сделать в Task 2 (потребителя
  ещё нет, поэтому конфликта не будет).

- [ ] **Step 4: Проверить сборку «с нуля»**

Run: `./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL; файл
`app/build/generated/banklogos/com/example/marle/ui/components/GeneratedBankLogos.kt`
существует.

- [ ] **Step 5: Commit**

```bash
git add app/build.gradle.kts
git commit -m "feat: генерация исходников логотипов при сборке"
```

### Task 2: Перенос 10 существующих банков на генерацию

Задача проверяет механизм на реальных данных: список и карта переезжают в
генерацию без изменения состава банков.
**Files:**
- Create: `app/src/main/java/com/example/marle/data/BankNames.kt`
- Modify: `app/src/main/java/com/example/marle/data/CashbackPresets.kt`
- Modify: `app/src/main/java/com/example/marle/ui/components/BankAvatar.kt`
- Modify: `app/build.gradle.kts` (генерация `bankPresets` и карты)
- Test: `app/src/test/java/com/example/marle/data/CashbackPresetsTest.kt`

**Interfaces:**
- Consumes: механизм генерации из Task 1.
- Produces: `val bankNames: Map<String, String>` (ключ → русское название);
  `bankPresets` из сгенерированного файла; `bankLogoResOrNull` — из него же.

- [ ] **Step 1: Написать таблицу названий**

`BankNames.kt`: `val bankNames: Map<String, String>` с 10 записями —
`tbank → Т-Банк`, `sberbank → Сбербанк`, `vtb → ВТБ`, `alfa → Альфа-Банк`,
`gazprom → Газпромбанк`, `ozon → Ozon Банк`, `yandex_pay → Яндекс Пэй`,
`tochka → Точка`, `raiffeisen → Райффайзен`, `sovcom → Совкомбанк`
(значения скопированы из текущего `bankPresets`).

- [ ] **Step 2: Написать падающий тест на согласованность**

В `CashbackPresetsTest.kt`:

```kotlin
@Test
fun `every preset key has a name and a logo file`() {
    bankPresets.map { it.presetKey }.toSet() shouldHaveSize bankPresets.size
    bankPresets.all { it.name.isNotBlank() } shouldBe true
    bankPresets.all { bankNames.containsKey(it.presetKey) } shouldBe true
    bankPresets.all { it.logoKey == bankPresetLogoKey(it.presetKey) } shouldBe true
}
```

- [ ] **Step 3: Прогнать тест — должен упасть**

Run: `./gradlew testDebugUnitTest --tests "*CashbackPresetsTest*"`
Expected: FAIL — `bankPresets` всё ещё приходит из старого кода либо
несогласован (тест ссылается на `bankNames`, которого теперь нет в списке).

- [ ] **Step 4: Перенести `bankPresets` в генерацию**

- удалить из `CashbackPresets.kt` объявление `val bankPresets`;
- в задаче генерации (Task 1) читать каталог `drawable-nodpi`, брать
  `logo_*.png`, сортировать имена, писать `bankPresets`, а функцию
  `generatedBankLogoResOrNull` переименовать в `bankLogoResOrNull`;

```kotlin
internal val bankPresets: List<BankPreset> = listOf(
    BankPreset("alfa", "Альфа-Банк", 0),
    // ... по одному на файл, ключ = имя файла без "logo_", название из bankNames
)
```

- в генерации писать и карту:

```kotlin
internal fun bankLogoResOrNull(logoKey: String): Int? = when (logoKey) {
    "logo_tbank" -> R.drawable.logo_tbank
    else -> null
}
```

- в `BankAvatar.kt` удалить `private val bankLogoRes` (карта теперь
  сгенерирована), оставить вызов `bankLogoResOrNull(bank.logoKey)`;
- проверить, что импорт `R` в `BankAvatar.kt` больше не нужен и удалён.

- [ ] **Step 5: Прогнать тесты**

Run: `./gradlew testDebugUnitTest`
Expected: PASS. `CashbackPresetsTest.shouldHaveSize(10)` из старого теста
заменён тестом из шага 2 — проверить, что других падений нет.

- [ ] **Step 6: Commit**

```bash
git add app/build.gradle.kts app/src/main/java/com/example/marle/data/BankNames.kt \
  app/src/main/java/com/example/marle/data/CashbackPresets.kt \
  app/src/main/java/com/example/marle/ui/components/BankAvatar.kt \
  app/src/test/java/com/example/marle/data/CashbackPresetsTest.kt
git commit -m "refactor: список банков и карта логотипов строятся из файлов"
```

### Task 3: 36 новых логотипов и названий

**Files:**
- Create: `app/src/main/res/drawable-nodpi/logo_<key>.png` × 36
- Modify: `app/src/main/java/com/example/marle/data/BankNames.kt`
- Test: `app/src/test/java/com/example/marle/data/CashbackPresetsTest.kt`

**Interfaces:**
- Consumes: `bankNames`, механизм генерации (Task 2).
- Produces: 46 файлов логотипов, 46 записей названий.

- [ ] **Step 1: Скачать логотипы**

Из `https://raw.githubusercontent.com/melpnz/rblp/master/dark/png/icon/<donorId>.png`
сохранить как `app/src/main/res/drawable-nodpi/logo_<наш ключ>.png`. Ключи и
донорские id — из таблицы ниже. Файлы проверить: PNG, 120×120.

| наш ключ | донорский id | название |
|---|---|---|
| rshb | rshb | Россельхозбанк |
| domrf | domrfbank | ДОМ.РФ Банк |
| mkb | mkb | МКБ |
| nsd | nsd | НРД |
| bm_bank | bm-bank | БМ-Банк |
| novikom | novikom | НОВИКОМ |
| rossiya | abr | Банк РОССИЯ |
| bspb | bspb | БСПБ |
| akbars | akbars | Ак Барс |
| otp | otpbank | ОТП Банк |
| uralsib | uralsib | Уралсиб |
| mts | mtsbank | МТС Банк |
| unicredit | unicreditbank | ЮниКредит |
| jpmorgan | jpmorgan | Дж. П. Морган |
| tkb | tkbbank | Банк ТКБ |
| atb | atb | АТБ |
| expobank | expobank | Экспобанк |
| avers | aversbank | Банк Аверс |
| crediteurope | crediteurope | Кредит Европа |
| absolut | absolutbank | Абсолют Банк |
| zenit | zenit | БАНК ЗЕНИТ |
| eximbank | eximbank | Росэксимбанк |
| locko | lockobank | Локо-Банк |
| metallinvest | metallinvestbank | Металлинвестбанк |
| ubrr | ubrr | УБРиР |
| kuban | kk-bank | Кубань Кредит |
| autofinance | autofinancebank | Авто Финанс |
| wb | wb-bank | Вайлдберриз Банк |
| bbr | bbr | ББР Банк |
| sinara | sinara | Банк Синара |
| primsoc | pskb | Примсоцбанк |
| russian_standard | rsb | Русский Стандарт |
| gazenergo | gebank | Газэнергобанк |
| bks | bcs-bank | БКС Банк |
| centrinvest | centrinvest | Центр-инвест |
| ccb | bchinaru | Чайна Констракшн |

- [ ] **Step 2: Дописать названия**

В `BankNames.kt` добавить 36 записей из колонки «название» той же таблицы.

- [ ] **Step 3: Прогнать тесты**

Run: `./gradlew testDebugUnitTest`
Expected: PASS — тест из Task 2 подтверждает, что у каждого ключа есть
название и карта.

- [ ] **Step 4: Проверить число банков**

Run: `./gradlew testDebugUnitTest --tests "*CashbackPresetsTest*"`
Expected: PASS, число `bankPresets` = 46 (зафиксировать число в тесте шага 2).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/res/drawable-nodpi app/src/main/java/com/example/marle/data/BankNames.kt
git commit -m "feat: 36 логотипов и названий банков из топа по активам"
```

### Task 4: Миграция 13→14

**Files:**
- Modify: `app/src/main/java/com/example/marle/data/FinanceDatabase.kt`
- Modify: `app/src/main/java/com/example/marle/di/AppModule.kt`
- Modify: `app/src/androidTest/java/com/example/marle/data/MigrationTest.kt`

**Interfaces:**
- Consumes: `cashbackSeedSql()`, `bankPresets` (46 записей, Task 3).
- Produces: `FinanceDatabase.MIGRATION_13_14`.

- [ ] **Step 1: Написать падающий тест миграции**

В `MigrationTest.kt` — по образцу `migration_12_to_13_adds_cashback_tables_and_seeds_presets`:

```kotlin
@Test
fun migration_13_to_14_adds_new_bank_presets() {
    helper.createDatabase(TEST_DB, 13).close()
    val db = helper.runMigrationsAndValidate(TEST_DB, 14, true, FinanceDatabase.MIGRATION_13_14)

    val c = db.query("SELECT COUNT(*) FROM banks")
    c.moveToFirst()
    c.getLong(0) shouldBe bankPresets.size  // факт из прогона, не подставлять на глаз
    c.close()

    // пользовательский банк не тронут
    db.execSQL("INSERT INTO banks(name, presetKey, colorIndex, logoKey, isCustom) VALUES('Мой банк','',0,'',1)")
    cashbackSeedSql().forEach { db.execSQL(it) }
    val after = db.query("SELECT COUNT(*) FROM banks WHERE isCustom = 1")
    after.moveToFirst()
    after.getLong(0) shouldBe 1
    after.close()
    val reseed = db.query("SELECT COUNT(*) FROM banks WHERE presetKey <> ''")
    reseed.moveToFirst()
    reseed.getLong(0) shouldBe bankPresets.size  // повторный сид не плодит дубли
    reseed.close()
    db.close()
}
```

Тест сравнивает с `bankPresets.size`, а не с литералом: число 46 появится
после Task 3, и тест не должен требовать ручной правки дважды.

- [ ] **Step 2: Прогнать — должен упасть**

Run: `./gradlew connectedDebugAndroidTest --tests "*MigrationTest*"`
Expected: FAIL — `MIGRATION_13_14` не существует. (Нужен эмулятор; без него
шаг отмечается как отложенный и выполняется перед Task 5.)

- [ ] **Step 3: Добавить миграцию**

В `FinanceDatabase.kt`: `version = 13` → `14`; добавить

```kotlin
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        cashbackSeedSql().forEach(db::execSQL)
    }
}
```

В `AppModule.kt` дописать `MIGRATION_13_14` в `.addMigrations(...)`.

- [ ] **Step 4: Прогнать миграционный тест**

Run: `./gradlew connectedDebugAndroidTest --tests "*MigrationTest*"`
Expected: PASS; в `app/schemas/com.example.marle.data.FinanceDatabase/` появился `14.json`.

- [ ] **Step 5: Поправить существующий тест 12→13**

`migration_12_to_13_adds_cashback_tables_and_seeds_presets` содержит
`shouldBe 10` для числа банков и повторный `cashbackSeedSql()` с ожиданием 10.
Числа заменить на фактическое число преднастроек (46) — тест не должен
зависеть от размера списка дважды: сравнить с `bankPresets.size`.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/marle/data/FinanceDatabase.kt \
  app/src/main/java/com/example/marle/di/AppModule.kt \
  app/src/androidTest/java/com/example/marle/data/MigrationTest.kt \
  app/schemas
git commit -m "feat: миграция 13-14 дописывает 36 банков"
```

### Task 5: Финальные проверки и запись в историю

**Files:**
- Modify: `docs/history.md`

- [ ] **Step 1: Прогнать полный набор unit-тестов**

Run: `./gradlew clean testDebugUnitTest`
Expected: PASS, падений нет.

- [ ] **Step 2: Проверить сборку релиза**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Записать в `docs/history.md`**

Запись по протоколу `docs/safe-fix.md` (Phase 1–4): что сделано, какие
проверки выполнены, что не проверено (UI на устройстве), риск с лицензией
пака.

- [ ] **Step 4: Commit**

```bash
git add docs/history.md
git commit -m "docs: история - 46 банков и генерация карты логотипов"
```

## Отложено (не входит в план)

- логотипы для НКЦ, РенКап, НРБ, Мир Бизнес Банк (у донора нет);
- обновление логотипов из пака пачкой, свой пак, SVG, WebP, зарубежные банки;
- удаление неиспользуемой колонки `colorIndex`.
