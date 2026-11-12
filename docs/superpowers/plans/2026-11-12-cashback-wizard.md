# Кэшбэк: визард добавления и фото банков — план реализации

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Заменить экран добавления кэшбэка визардом «банк → категории → процент» по макетам Figma и подключить к банкам/категориям общий выбор оформления (иконка, цвет, фото).

**Architecture:** Один маршрут `add_cashback` с внутренними шагами; данные о фото идут через существующие `imagePath` в Room и `VisualStore`, контракт пикера выносится в `:core:ui`, чтобы фича кэшбэка не зависела от `:feature:categories`. Отрисовка фото — через `EntityAvatar` внутри `BankAvatar`/`CategoryAvatar`.

**Tech Stack:** Kotlin, Jetpack Compose, Navigation Compose, Room, Hilt, Coil 3, JUnit4 + Kotest + Turbine + MockK.

**Spec:** `docs/superpowers/specs/2026-11-10-visual-picker-design.md` (шаг 3)

## Global Constraints

- `minSdk 26`, `targetSdk 37`; UI-тексты — только через строковые ресурсы, ru + en.
- `:feature:*` не зависят друг от друга; общий код — только в `:core:*`.
- Схема БД не меняется: `imagePath` уже есть в `banks` и `cashback_categories` (миграция 16→17).
- Новые библиотеки не добавляются.
- `GlobalScope` запрещён; файловые операции — в `viewModelScope` через `VisualStore` (`Dispatchers.IO` внутри).
- Один коммит = одна задача; стиль `feat:`/`refactor:`/`test:`/`docs:`.
- Перед коммитом: `./gradlew testDebugUnitTest checkModuleBoundaries` (там, где задача меняет только UI — также `:app:compileDebugKotlin`).
- `JAVA_HOME=C:\Program Files\Android\Android Studio1\jbr`.
- Старые диалоги `AddCashbackScreen` не сохраняются: файл переписывается.

## File Structure

| Файл | Ответственность |
|---|---|
| `core/ui/.../VisualPickerNavigation.kt` (new) | `VisualPickerMode`, seed/result через `SavedStateHandle`, публичные `rememberVisualSelectionResult`/`openVisualPicker` |
| `core/ui/.../components/VisualPicker.kt` | `VisualPickerScreen(initial, mode, onBack, onDone)`; в `PHOTO_ONLY` нет ячейки иконки и редактора |
| `core/ui/.../components/BankAvatar.kt`, `CategoryAvatar.kt` | приоритет фото над логотипом/иконкой |
| `core/data/.../CashbackDao.kt` | чтение по id, `imagePath` в `UPDATE` категории, новый `updateBankVisuals` |
| `core/data/.../CashbackRepository.kt`, `CashbackRepositoryImpl.kt` | контракт записи визуала с `imagePath`, чтение сущности по id |
| `core/presentation/.../CashbackViewModel.kt` | сохранение/замена/удаление файлов фото, передача пути в репозиторий |
| `feature/cashback/.../CashbackScreen.kt` | список по фреймам 0/4/5: h1, сегменты, карточки, пустое состояние |
| `feature/cashback/.../AddCashbackScreen.kt` | маршрут, состояние визарда, переходы, диалоги удаления, приём результата пикера |
| `feature/cashback/.../CashbackWizardUi.kt` (new) | `WizardChip`, строки банка/категории, `AddRow`, `SearchEmpty`, заголовок секции |
| `feature/cashback/src/main/res/values*/strings.xml` | тексты визарда |

## Review Focus

1. **Поиск без результатов** — показывается пустое состояние с кнопкой «Добавить», а не пустой белый список; после добавления новой сущности поиск сбрасывается.
2. **Дубликат имени** — репозиторий возвращает id существующей строки; визард не зависает на шаге создания, а выделяет существующий банк/категорию.
3. **Сбой сохранения фото** (`VisualStore.save` вернул `""`) — прежнее фото не удаляется, сущность не теряет оформление.
4. **Процент** — пусто/`0`/`100`/`100,5`/`abc`: `0` валиден, `100,5` и мусор — ошибка, пустое поле не даёт сохранить.
5. **Удаление сущности с фото** — файл удаляется; если удалён выбранный банк, визард возвращается на шаг выбора банка без выбранной строки.

---

### Task 1: Общий контракт пикера в `core:ui` и режим `PHOTO_ONLY`

**Files:**
- Create: `core/ui/src/main/java/com/example/marle/core/ui/VisualPickerNavigation.kt`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/VisualPicker.kt`
- Modify: `core/ui/src/main/res/values/strings.xml`, `core/ui/src/main/res/values-en/strings.xml`
- Modify: `feature/categories/src/main/java/com/example/marle/feature/categories/VisualSelectionRow.kt`
- Modify: `app/src/main/java/com/example/marle/navigation/NavGraph.kt:220-235`

**Interfaces:**
- Produces:
  - `enum class VisualPickerMode { ICON_OR_PHOTO, PHOTO_ONLY }`
  - `const val VISUAL_PICKER_MODE_KEY = "visual_picker_mode"`
  - `@Composable fun rememberVisualSelectionResult(navController: NavController): VisualSelection?`
  - `fun NavController.openVisualPicker(selection: VisualSelection, mode: VisualPickerMode = VisualPickerMode.ICON_OR_PHOTO)`
  - `@Composable fun VisualPickerScreen(initial: VisualSelection, mode: VisualPickerMode, onBack: () -> Unit, onDone: (VisualSelection) -> Unit)`

- [ ] **Step 1: Вынести контракт в новый файл**

Перенести тела `rememberVisualSelectionResult` и `openVisualPicker` из
`feature/categories/.../VisualSelectionRow.kt` в
`core/ui/.../VisualPickerNavigation.kt` (пакет `com.example.marle.core.ui`), сделать
функции публичными. В том же файле объявить `VisualPickerMode` и ключ режима.
`openVisualPicker` дополнительно пишет режим:

```kotlin
fun NavController.openVisualPicker(
    selection: VisualSelection,
    mode: VisualPickerMode = VisualPickerMode.ICON_OR_PHOTO
) {
    currentBackStackEntry?.savedStateHandle?.apply {
        set(VISUAL_SELECTION_KEY, selection)
        set(VISUAL_PICKER_MODE_KEY, mode)
    }
    navigate(Screen.VisualPicker.route) { launchSingleTop = true }
}
```

- [ ] **Step 2: Удалить дубли из `VisualSelectionRow.kt` и импортировать новые функции**

В `VisualSelectionRow.kt` остаются только `VisualSelectionRow` и её импорты; вызовы в
`AddCategoryScreen.kt`/`EditCategoryScreen.kt` не меняются, т.к. функции теперь в
`core.ui` и импортируются оттуда.

- [ ] **Step 3: Добавить режим в `VisualPickerScreen`**

Сигнатура получает `mode: VisualPickerMode`. В `PHOTO_ONLY`:
`editingIcon` всегда `false`; `PhotoGrid` получает новый параметр `showIconCell: Boolean`
и при `false` не добавляет первую ячейку; заголовок — `R.string.visual_picker_photo_title`.
Кнопка «Сохранить» возвращает `VisualSelection` без изменений иконки/цвета.

- [ ] **Step 4: Прокинуть режим в `NavGraph`**

```kotlin
val mode = navController.previousBackStackEntry
    ?.savedStateHandle
    ?.get<VisualPickerMode>(VISUAL_PICKER_MODE_KEY)
    ?: VisualPickerMode.ICON_OR_PHOTO
VisualPickerScreen(initial = initial, mode = mode, onBack = ..., onDone = ...)
```

- [ ] **Step 5: Строки**

`core/ui` ru: `<string name="visual_picker_photo_title">Фото</string>`;
en: `Photo`.

- [ ] **Step 6: Проверка**

Run: `./gradlew :core:ui:compileDebugKotlin :feature:categories:compileDebugKotlin :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 7: Commit**

```bash
git add core/ui feature/categories app/src/main/java/com/example/marle/navigation/NavGraph.kt
git commit -m "refactor: share visual picker contract and add photo-only mode"
```

---

### Task 2: `imagePath` в записи кэшбэка и чтение сущностей по id

**Files:**
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackDao.kt:60-90`
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackRepository.kt:20-26`
- Modify: `core/data/src/main/java/com/example/marle/data/CashbackRepositoryImpl.kt:73-131`
- Test: `core/data/src/test/java/com/example/marle/data/CashbackRepositoryImplTest.kt` (new)

**Interfaces:**
- Consumes: `Bank.imagePath`, `CashbackCategory.imagePath` (уже есть).
- Produces:
  - `CashbackDao.findBank(id: Long): Bank?`, `CashbackDao.findCategory(id: Long): CashbackCategory?`
  - `CashbackDao.updateCategoryVisuals(id: Long, iconName: String, colorIndex: Int, imagePath: String)`
  - `CashbackDao.updateBankVisuals(id: Long, colorIndex: Int, imagePath: String)`
  - `CashbackRepository.getBank(id: Long): Bank?`, `getCategory(id: Long): CashbackCategory?`
  - `CashbackRepository.addCustomBank(name: String, colorIndex: Int, imagePath: String = "")`
  - `CashbackRepository.addCustomCategory(name: String, iconName: String, colorIndex: Int, imagePath: String = "")`
  - `CashbackRepository.updateCategoryVisuals(id: Long, iconName: String, colorIndex: Int, imagePath: String)`
  - `CashbackRepository.updateBankVisuals(id: Long, colorIndex: Int, imagePath: String)`

- [ ] **Step 1: Написать падающий тест репозитория**

Новый `CashbackRepositoryImplTest` на MockK + `runTest`:

```kotlin
@Test
fun `addCustomBank writes the photo path into the bank`() = runTest {
    val dao = mockk<CashbackDao>(relaxed = true)
    val slot = slot<Bank>()
    coEvery { dao.insertBank(capture(slot)) } returns 5L
    CashbackRepositoryImpl(dao).addCustomBank("Тинькофф", 3, "visuals/a.jpg")
    slot.captured.imagePath shouldBe "visuals/a.jpg"
    slot.captured.colorIndex shouldBe 3
}

@Test
fun `addCustomCategory writes the photo path into the category`() = runTest { /* тот же приём, insertCategory */ }

@Test
fun `updateBankVisuals sends color and photo path to the dao`() = runTest {
    val dao = mockk<CashbackDao>(relaxed = true)
    CashbackRepositoryImpl(dao).updateBankVisuals(7, 2, "visuals/b.jpg")
    coVerify { dao.updateBankVisuals(7, 2, "visuals/b.jpg") }
}

@Test
fun `updateCategoryVisuals sends the photo path to the dao`() = runTest {
    val dao = mockk<CashbackDao>(relaxed = true)
    CashbackRepositoryImpl(dao).updateCategoryVisuals(9, "Pets", 4, "visuals/c.jpg")
    coVerify { dao.updateCategoryVisuals(9, "Pets", 4, "visuals/c.jpg") }
}
```

- [ ] **Step 2: Запустить тест — должен упасть**

Run: `./gradlew :core:data:testDebugUnitTest --tests "*CashbackRepositoryImplTest*"`
Expected: FAIL — нет метода с 4 аргументами / нет `updateBankVisuals`.

- [ ] **Step 3: Расширить DAO**

```kotlin
@Query("SELECT * FROM banks WHERE id = :id LIMIT 1")
suspend fun findBank(id: Long): Bank?

@Query("SELECT * FROM cashback_categories WHERE id = :id LIMIT 1")
suspend fun findCategory(id: Long): CashbackCategory?

@Query("UPDATE cashback_categories SET iconName = :iconName, colorIndex = :colorIndex, imagePath = :imagePath WHERE id = :id")
suspend fun updateCategoryVisuals(id: Long, iconName: String, colorIndex: Int, imagePath: String)

@Query("UPDATE banks SET colorIndex = :colorIndex, imagePath = :imagePath WHERE id = :id")
suspend fun updateBankVisuals(id: Long, colorIndex: Int, imagePath: String)
```

- [ ] **Step 4: Расширить контракт и реализацию репозитория**

`Bank(... imagePath = imagePath)` в `addCustomBank`, `CashbackCategory(... imagePath = imagePath)`
в `addCustomCategory`. Новые методы — по образцу `updateCategoryVisuals`: `runCatching`,
лог `Level.SEVERE`, `_onError.tryEmit(Unit)`, `throw e`. Чтения по id — `runCatching`,
при ошибке `null` + `_onError`.

- [ ] **Step 5: Запустить тест — должен пройти**

Run: `./gradlew :core:data:testDebugUnitTest --tests "*CashbackRepositoryImplTest*"`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add core/data
git commit -m "feat: persist cashback bank and category photos"
```

---

### Task 3: `VisualStore` в `CashbackViewModel` и жизненный цикл файлов

**Files:**
- Modify: `core/presentation/src/main/java/com/example/marle/core/presentation/CashbackViewModel.kt`
- Test: `core/presentation/src/test/java/com/example/marle/core/presentation/CashbackViewModelTest.kt`

**Interfaces:**
- Consumes: Task 2 контракт; `VisualStore.save(uri): String`, `VisualStore.delete(path)`, `getBank/getCategory`.
- Produces (публичные методы ViewModel):
  - `addCustomBank(name: String, colorIndex: Int, imageUri: Uri? = null)`
  - `addCustomCategory(name: String, iconName: String, colorIndex: Int, imageUri: Uri? = null)`
  - `updateCategoryVisuals(id: Long, iconName: String, colorIndex: Int, imagePath: String? = null, imageUri: Uri? = null)` — `imagePath = null` значит «оставить текущее фото»
  - `updateBankVisuals(id: Long, colorIndex: Int, imagePath: String? = null, imageUri: Uri? = null)`

- [ ] **Step 1: Обновить конструктор теста и написать падающие тесты**

В setup: `visualStore = mockk(relaxed = true)`,
`viewModel = CashbackViewModel(repository, context, eventHelper, visualStore)`.

Новые тесты:

```kotlin
@Test
fun `addCustomBank saves the picked photo and passes its path`() = runTest {
    val uri = mockk<Uri>()
    coEvery { visualStore.save(uri) } returns "visuals/new.jpg"
    viewModel.addCustomBank("Тинькофф", 3, uri)
    coVerify { repository.addCustomBank("Тинькофф", 3, "visuals/new.jpg") }
}

@Test
fun `updateCategoryVisuals deletes the previous photo when a new one is saved`() = runTest {
    val uri = mockk<Uri>()
    every { repository.getCategory(7) } returns groceries.copy(id = 7, imagePath = "visuals/old.jpg")
    coEvery { visualStore.save(uri) } returns "visuals/new.jpg"
    viewModel.updateCategoryVisuals(7, "Pets", 5, imagePath = "", imageUri = uri)
    coVerify { visualStore.delete("visuals/old.jpg") }
    coVerify { repository.updateCategoryVisuals(7, "Pets", 5, "visuals/new.jpg") }
}

@Test
fun `updateCategoryVisuals with an icon clears the photo`() = runTest {
    every { repository.getCategory(7) } returns groceries.copy(id = 7, imagePath = "visuals/old.jpg")
    viewModel.updateCategoryVisuals(7, "Pets", 5, imagePath = "")
    coVerify { visualStore.delete("visuals/old.jpg") }
    coVerify { repository.updateCategoryVisuals(7, "Pets", 5, "") }
}

@Test
fun `updateCategoryVisuals keeps the old photo when the new one fails to save`() = runTest {
    val uri = mockk<Uri>()
    every { repository.getCategory(7) } returns groceries.copy(id = 7, imagePath = "visuals/old.jpg")
    coEvery { visualStore.save(uri) } returns ""
    viewModel.updateCategoryVisuals(7, "Pets", 5, imagePath = "", imageUri = uri)
    coVerify(exactly = 0) { visualStore.delete(any()) }
    coVerify { repository.updateCategoryVisuals(7, "Pets", 5, "visuals/old.jpg") }
}

@Test
fun `deleteBank deletes the bank photo file`() = runTest {
    every { repository.getBank(10) } returns vtb.copy(imagePath = "visuals/bank.jpg")
    viewModel.deleteBank(10)
    coVerify { visualStore.delete("visuals/bank.jpg") }
}

@Test
fun `deleteCategory deletes the category photo file`() = runTest {
    every { repository.getCategory(1) } returns groceries.copy(imagePath = "visuals/cat.jpg")
    viewModel.deleteCategory(1)
    coVerify { visualStore.delete("visuals/cat.jpg") }
}
```

Существующие тесты `addCustomCategory`/`updateCategoryVisuals`/`addCustomBank` обновить под
новые аргументы (`coVerify { repository.addCustomCategory("Зоотовары", "Pets", 5, "") }`,
`repository.updateCategoryVisuals(7, "Pets", 5, "")`, `repository.addCustomBank("Тинькофф", 3, "")`).

- [ ] **Step 2: Запустить — падает**

Run: `./gradlew :core:presentation:testDebugUnitTest --tests "*CashbackViewModelTest*"`
Expected: FAIL — конструктор не принимает `VisualStore`, аргументов не хватает.

- [ ] **Step 3: Реализовать методы**

Правило выбора итогового пути (одно на банк и категорию):

```kotlin
val previousPath = repository.getCategory(id)?.imagePath.orEmpty()
val savedPath = imageUri?.let { visualStore.save(it) }.orEmpty()
val finalPath = when {
    savedPath.isNotEmpty() -> savedPath
    imageUri != null -> previousPath    // сохранение не удалось — не теряем старое фото
    imagePath != null -> imagePath      // явный выбор пользователя ("" = иконка)
    else -> previousPath                // старый вызов без данных о фото
}
if (previousPath.isNotEmpty() && previousPath != finalPath) visualStore.delete(previousPath)
repository.updateCategoryVisuals(id, iconName, colorIndex, finalPath)
```

`addCustomBank`/`addCustomCategory`: `val path = imageUri?.let { visualStore.save(it) }.orEmpty()`,
затем вызов репозитория с `path`. Если репозиторий вернул `id < 0`, удалить только что
сохранённый файл (`visualStore.delete(path)`), чтобы не оставлять сироту.

`deleteBank`/`deleteCategory`: прочитать сущность, удалить строку, затем файл.

- [ ] **Step 4: Запустить — проходит**

Run: `./gradlew :core:presentation:testDebugUnitTest --tests "*CashbackViewModelTest*"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add core/presentation
git commit -m "feat: manage cashback visual photo files in the view model"
```

---

### Task 4: Фото в `BankAvatar` и `CategoryAvatar`

**Files:**
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/BankAvatar.kt:20-32`
- Modify: `core/ui/src/main/java/com/example/marle/core/ui/components/CategoryAvatar.kt:31-67`

**Interfaces:**
- Consumes: `rememberVisualImageModel(imagePath)`, `EntityAvatar`.
- Produces: без изменения сигнатур; `BankAvatar` рисует фото → лого → буква, `CategoryAvatar` — фото → иконка.

- [ ] **Step 1: `BankAvatar`**

```kotlin
@Composable
fun BankAvatar(bank: Bank, size: Dp, modifier: Modifier = Modifier) {
    val photo = rememberVisualImageModel(bank.imagePath)
    if (photo != null) {
        EntityAvatar(
            imageModel = photo,
            icon = null,
            background = bankColor(bank),
            size = size,
            modifier = modifier,
            shape = CircleShape
        )
    } else {
        Avatar(
            imageRes = bankLogoResOrNull(bank.logoKey),
            text = bank.name.take(1),
            size = size.value.toInt(),
            backgroundColor = bankColor(bank),
            textColor = Color.White
        )
    }
}
```

`Avatar` не принимает `modifier` — обернуть в `Box(modifier)` как раньше, если он нужен.

- [ ] **Step 2: `CategoryAvatar(category)`**

В ядро `CategoryAvatar(icon, background, foreground, size, modifier)` добавить
`imageModel: Any? = null`; при непустой модели рисовать
`EntityAvatar(imageModel, icon = null, background, size, modifier, shape = CircleShape)`,
иначе — текущий кружок с иконкой (размер иконки 0.6× сохранить). Перегрузка с
`CashbackCategory` передаёт `rememberVisualImageModel(category.imagePath)`.

- [ ] **Step 3: Проверка**

Run: `./gradlew :core:ui:compileDebugKotlin :feature:cashback:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add core/ui
git commit -m "feat: show bank and cashback category photos in avatars"
```

---

### Task 5: Экран кэшбэка — фреймы 0/4/5

**Files:**
- Modify: `feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackScreen.kt`
- Modify: `feature/cashback/src/main/res/values/strings.xml`
- Modify: `feature/cashback/src/main/res/values-en/strings.xml`

**Interfaces:**
- Consumes: `sortGroupsByBestPercent`, `BankAvatarStack`, `EmptyState`, `SegmentedControl`.
- Produces: без изменения публичной сигнатуры `CashbackScreen(navController, viewModel)`.

- [ ] **Step 1: Строки**

ru:
- `cashback_empty_title` → `Пока нет кешбэка`
- `cashback_empty_description` → `Добавьте категории, чтобы извлечь максимальную выгоду из кешбэков`
- `cashback_add_button` → `Добавить`

en — соответствующие значения (`No cashback yet`, `Add categories to get the most out of your cashback`, `Add`).

- [ ] **Step 2: Перестроить верх экрана**

`Scaffold(topBar = CustomNavigationBar(title = null, leftIcon = BackIcon, leftAction = popBackStack, rightIcon1 = AddIcon, rightAction1 = navigate(AddCashback)))`.
В контенте:
`Text("Кешбэк", style = FinanceTypography.h1)` с отступами `16` по горизонтали и `8` сверху,
ниже `SegmentedControl` (отступы `16/12`), ниже список/пустое состояние.

- [ ] **Step 3: Карточка списка**

`LazyColumn` с `contentPadding(16, 24, 16, 24)` и `spacedBy(8.dp)`.
Порядок: `groups?.let(::sortGroupsByBestPercent)` (самый высокий процент первым).
Карточка: `Row(height 98.dp, clip r16, background backgroundSurface01, padding 16)`;
слева `Column(weight 1, spacedBy 2)` — название `FinanceTypography.h5`, строка
`"${bank.name} ${formatPercent(percent)}"` через `", "`
(`FinanceTypography.label2`, `textSoft`); справа `BankAvatarStack(size = 40.dp, overlap = 24.dp, maxAvatars = 4)`.

- [ ] **Step 4: Пустое состояние**

`EmptyState(painter = painterResource(CoreUiR.drawable.empty_state), title = ..., description = ..., buttonText = "Добавить", onButtonClick = add, modifier = Modifier.fillMaxSize())`.
Карточка-подложка не нужна: `EmptyState` уже центрирует контент.

- [ ] **Step 5: Проверка**

Run: `./gradlew :feature:cashback:compileDebugKotlin :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL. Вручную: пустой список показывает заголовок и кнопку; с данными
карточки идут по убыванию процента, фото банков видно в стопке.

- [ ] **Step 6: Commit**

```bash
git add feature/cashback
git commit -m "feat: restyle cashback list after the Figma layout"
```

---

### Task 6: Визард — каркас, шаг банка, новый банк (фреймы 1/1.1/1.2/1.2.1)

**Files:**
- Modify (перезаписать): `feature/cashback/src/main/java/com/example/marle/feature/cashback/AddCashbackScreen.kt`
- Create: `feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackWizardUi.kt`
- Modify: `feature/cashback/src/main/res/values/strings.xml`, `values-en/strings.xml`

**Interfaces:**
- Consumes: Task 1 `openVisualPicker(selection, mode)`, `rememberVisualSelectionResult`; Task 3 методы ViewModel.
- Produces для задач 7–8:
  - `private enum class WizardStep { BANK, NEW_BANK, CATEGORIES, NEW_CATEGORY, FINAL }`
  - `@Composable internal fun WizardChip(text: String, selected: Boolean, onClick: () -> Unit)`
  - `@Composable internal fun WizardSectionTitle(text: String)`
  - `@Composable internal fun WizardRow(avatar: @Composable () -> Unit, title: String, trailing: @Composable () -> Unit = {}, onClick: () -> Unit = {}, onLongClick: (() -> Unit)? = null)`
  - `@Composable internal fun WizardAddRow(text: String, onClick: () -> Unit)`
  - `@Composable internal fun WizardSearchEmpty(title: String, description: String, onAdd: () -> Unit)`

- [ ] **Step 1: Каркас состояния**

`AddCashbackScreen(navController, viewModel)`:
- собрать `banks`, `categories`, `groups` (как сейчас);
- `var step by rememberSaveable { mutableStateOf(WizardStep.BANK) }`;
- `var selectedBankId by rememberSaveable { mutableStateOf(NoBank) }`;
- `var search by rememberSaveable { mutableStateOf("") }`;
- `var selectedCategoryIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }`;
- `var percentPreset by rememberSaveable { mutableStateOf<Double?>(null) }`;
- `var customPercent by rememberSaveable { mutableStateOf("") }`;
- `var customPercentMode by rememberSaveable { mutableStateOf(false) }`;
- `var newBankName by rememberSaveable { mutableStateOf("") }`;
- `var newBankVisual by rememberSaveable { mutableStateOf(VisualSelection()) }`;
- `var newCategoryName by rememberSaveable { mutableStateOf("") }`;
- `var newCategoryVisual by rememberSaveable { mutableStateOf(VisualSelection(iconName = availableIcons.first().name)) }`;
- `var pickerTarget by rememberSaveable { mutableStateOf(PickerTarget.NONE) }`;
- `var deletingBankId`, `deletingCategoryId` (диалоги);
- `var pendingBankName`, `pendingCategoryName` (автовыбор после создания).

Заголовок шага: `BANK` → «Выбор банка», `NEW_BANK` → «Новый банк»,
`CATEGORIES` → «Выбор категорий», `NEW_CATEGORY` → «Новая категория», `FINAL` → «Новый кешбек».
`Scaffold` с `CustomNavigationBar(title = stepTitle, leftIcon = BackIcon, leftAction = { onBack() })`.

`onBack`: `BANK` → `popBackStack()`; `NEW_BANK`/`CATEGORIES` → `BANK`;
`NEW_CATEGORY`/`FINAL` → `CATEGORIES`; сбросить `search`.

Нижняя панель `ButtonBar` показывается на `NEW_BANK` (Сохранить, enabled = имя не пусто)
и на `FINAL` (Сохранить); на `CATEGORIES` — «Продолжить» (задача 7).

- [ ] **Step 2: Шаг `BANK`**

`AppSearchField(query = search, onQueryChange = ..., placeholder = "Название банка")`.
Ниже белая карточка `Column(clip r16, backgroundSurface01, padding(horizontal 16, vertical 4))`
со строками `WizardRow` высотой 64: `BankAvatar(size = 40.dp)`, имя `FinanceTypography.label1`,
для `bank.isCustom` — trailing `DeleteButton` (40.dp, иконка удаления) → `deletingBankId`.
Фильтр: `name.contains(search.trim(), ignoreCase = true)`.
Пустой результат поиска → `WizardSearchEmpty("К сожалению такой банк найти не удалось",
"Попробуйте добавить его вручную", onAdd = { step = NEW_BANK })`.
Под карточкой — `WizardAddRow("Добавить банк")` → `NEW_BANK`.
Тап по строке: `selectedBankId = bank.id; search = ""; step = CATEGORIES`.

- [ ] **Step 3: Шаг `NEW_BANK`**

`AppTextField(value = newBankName, label = "Название банка")`;
`VisualSelectionRow`-аналог: `EntityAvatar` 64 dp (фото/цвет) + кнопка «Изменить» →
`pickerTarget = NEW_BANK; navController.openVisualPicker(newBankVisual, PHOTO_ONLY)`.
Цвет по умолчанию — от имени: `abs(name.hashCode()) % availableColors.size`
(пересчитывать при смене имени, пока фото не выбрано).
Пикер возвращает `VisualSelection` → `newBankVisual = it` (`LaunchedEffect(visualResult)`).
«Сохранить»: `pendingBankName = newBankName.trim()`,
`viewModel.addCustomBank(pendingBankName, newBankVisual.colorIndex, newBankVisual.pickedImageUri?.let(Uri::parse))`.
`LaunchedEffect(banks, pendingBankName)`: найти банк по имени → `selectedBankId = it.id`;
`pendingBankName = null`; `newBankName = ""`; `newBankVisual = VisualSelection()`; `step = CATEGORIES`.

- [ ] **Step 4: Заглушки шагов 7–8**

`CATEGORIES`/`NEW_CATEGORY`/`FINAL` пока рендерят пустой `Box` — компилируется,
функциональность добавляют задачи 7–8 (промежуточный коммит не выкатывается).

- [ ] **Step 5: Строки шага**

ru: `cashback_wizard_bank_title` = `Выбор банка`, `cashback_wizard_new_bank_title` = `Новый банк`,
`cashback_wizard_new_category_title` = `Новая категория`, `cashback_wizard_categories_title` = `Выбор категорий`,
`cashback_wizard_final_title` = `Новый кешбек`, `cashback_search_bank_placeholder` = `Название банка`,
`cashback_search_bank_empty_title` = `К сожалению такой банк найти не удалось`,
`cashback_search_bank_empty_description` = `Попробуйте добавить его вручную`,
`cashback_add` = `Добавить`, `cashback_visual_change` = `Изменить`.
en — параллельно.

- [ ] **Step 6: Проверка**

Run: `./gradlew :feature:cashback:compileDebugKotlin :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL. Вручную: список банков фильтруется; «Добавить банк» открывает
форму; фото открывает пикер в режиме «Фото» (без сетки иконок); сохранение нового банка
переводит на шаг категорий.

- [ ] **Step 7: Commit**

```bash
git add feature/cashback
git commit -m "feat: add cashback wizard bank step with bank photos"
```

---

### Task 7: Шаг категорий и новая категория (фреймы 2/2.1/2.2)

**Files:**
- Modify: `feature/cashback/src/main/java/com/example/marle/feature/cashback/AddCashbackScreen.kt`
- Modify: `feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackWizardUi.kt`
- Modify: `feature/cashback/src/main/res/values/strings.xml`, `values-en/strings.xml`

**Interfaces:**
- Consumes: Task 6 каркас; Task 3 `updateCategoryVisuals`; Task 1 пикер.
- Produces: заполненные `selectedCategoryIds`, `percentPreset`, `customPercent`, `customPercentMode` для Task 8.

- [ ] **Step 1: Строки**

ru: `cashback_selected_categories` (plurals: one `Выбрана %d категория`, few `Выбрано %d категории`,
many `Выбрано %d категорий`), `cashback_search_category_placeholder` = `Название категории`,
`cashback_search_category_empty_title` = `К сожалению такую категорию найти не удалось`,
`cashback_search_category_empty_description` = `Попробуйте добавить её вручную`,
`cashback_add_category` уже есть, `cashback_category_visual` = `Иконка и цвет`.
en: `%d category selected` / `%d categories selected`, `Category name`, `No matching category`,
`Try adding it manually`, `Icon and color`.

- [ ] **Step 2: Шаг `CATEGORIES`**

Верх: `AppSearchField(placeholder = "Название категории")`. Если `selectedCategoryIds` не пусто —
`Text(pluralStringResource(...), style = FinanceTypography.h4)` между поиском и карточкой.
Карточка как у банков, строки 64 dp:
- слева `CategoryAvatar(size = 40.dp, modifier = Modifier.clickable { openPicker(EXISTING_CATEGORY, category) })`
  — тап по аватару не переключает чекбокс;
- имя `FinanceTypography.label1`, `weight(1f)`;
- справа `Checkbox(selected = id in selectedCategoryIds, onClick = toggle)`;
- для `category.isCustom` — `combinedClickable(onClick = toggle, onLongClick = { deletingCategoryId = id })`.

Фильтр по имени. Пустой результат → `WizardSearchEmpty(..., onAdd = { step = NEW_CATEGORY })`.
Под карточкой — `WizardAddRow("Добавить категорию")`.

Нижняя кнопка «Продолжить»: `enabled = selectedCategoryIds.isNotEmpty() && finalPercent() != null; onClick = { step = FINAL }`.

- [ ] **Step 3: Предзаполнение из сохранённого месяца**

```kotlin
LaunchedEffect(selectedBankId, groups) {
    if (selectedBankId == NoBank || selectedBankId == prefilledBankId || groups == null) return@LaunchedEffect
    val saved = groups.mapNotNull { group ->
        group.banks.firstOrNull { it.bank.id == selectedBankId }?.let { group.category.id to it.percent }
    }
    selectedCategoryIds = saved.map { it.first }.toSet()
    val percent = saved.maxOfOrNull { it.second }
    if (percent != null) {
        val isPreset = percent == percent.toInt().toDouble() && percent in 1.0..5.0
        percentPreset = if (isPreset) percent else null
        customPercentMode = !isPreset
        customPercent = formatAmountEdit(percent)
    }
    prefilledBankId = selectedBankId
}
```

- [ ] **Step 4: Шаг `NEW_CATEGORY`**

`AppTextField(label = "Название категории")` + превью `EntityAvatar` 64 dp и кнопка «Изменить» →
`pickerTarget = NEW_CATEGORY; openVisualPicker(newCategoryVisual, ICON_OR_PHOTO)`.
«Сохранить»: `pendingCategoryName = name.trim()`;
`viewModel.addCustomCategory(name, visual.iconName, visual.colorIndex, visual.pickedImageUri?.let(Uri::parse))`.
`LaunchedEffect(categories, pendingCategoryName)` → найти по имени, добавить id в
`selectedCategoryIds`, сбросить `pendingCategoryName`, `step = CATEGORIES`.
Если имя пустое или категория с таким именем уже есть — просто выделить существующую и вернуться.

- [ ] **Step 5: Правка оформления существующей категории**

`PickerTarget.EXISTING_CATEGORY` + `editingCategoryId`: перед открытием заполнить
`VisualSelection(iconName = category.iconName, colorIndex = cashbackCategoryColorIndex(category),
imagePath = category.imagePath)`. В `LaunchedEffect(visualResult)`:
`viewModel.updateCategoryVisuals(id, selection.iconName, selection.colorIndex,
selection.imagePath, selection.pickedImageUri?.let(Uri::parse))`, затем сбросить target.

- [ ] **Step 6: Проверка**

Run: `./gradlew :feature:cashback:compileDebugKotlin :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL. Вручную: чекбоксы, счётчик «Выбрано N», поиск с пустым
состоянием и «Добавить», тап по аватару открывает полный пикер, правка сохраняется сразу.

- [ ] **Step 7: Commit**

```bash
git add feature/cashback
git commit -m "feat: add cashback wizard category step with visual editing"
```

---

### Task 8: Итоговый шаг, процент и сохранение (фреймы 3/3.2/3.2.1)

**Files:**
- Modify: `feature/cashback/src/main/java/com/example/marle/feature/cashback/AddCashbackScreen.kt`
- Modify: `feature/cashback/src/main/java/com/example/marle/feature/cashback/CashbackWizardUi.kt`
- Modify: `feature/cashback/src/main/res/values/strings.xml`, `values-en/strings.xml`
- Delete: неиспользуемые импорты/компоненты старого экрана (`ModalCard`, `IconPicker`, `ColorPicker`, `PercentRow`, `BankRow` — только если больше не используются в других файлах фичи)

**Interfaces:**
- Consumes: Task 7 состояние выбора.
- Produces: сохранение записей через `viewModel.saveEntries(bankId, entries)` и возврат на список.

- [ ] **Step 1: Строки**

ru: `cashback_final_categories` = `Категории`, `cashback_final_percent` = `Процент`,
`cashback_percent_custom` = `Свой`, `cashback_percent_input_label` = `Введите число`,
`cashback_percent_clear` = `Очистить`, `cashback_continue` = `Продолжить`,
`cashback_percent_error` = `0 – 100` (есть).
en: `Categories`, `Percent`, `Custom`, `Enter a number`, `Clear`, `Continue`.

- [ ] **Step 2: Шаг `FINAL`**

Сверху карточка банка (белая, r16, строка 64): `BankAvatar(40.dp)`, имя, без действия.
Ниже `WizardSectionTitle("Категории")` и `BarCloud`/`FlowRow` из `WizardChip`:
чип = название категории, `selected` не нужен — все выбранные категории рисуются
зелёными (`FinanceTheme.colors.brandDefault`), `onClick` открывает пикер правки этой категории.
Ниже `WizardSectionTitle("Процент")` и `BarCloud`:
чипы `1%`…`5%` (значения `1.0..5.0`) + «Свой». Выбор чипа:
`percentPreset = value; customPercentMode = false`; «Свой»: `customPercentMode = true`.
Если `customPercentMode` — `AppTextField(value = customPercent, label = "Введите число",
keyboardType = Number, isError = customPercent.isNotBlank() && parsePercentInput(customPercent) == null,
trailingIcon = clear IconButton { customPercent = "" })`.

`val percent = if (customPercentMode) parsePercentInput(customPercent) else percentPreset`
`val canSave = selectedCategoryIds.isNotEmpty() && percent != null`
`onClick`: `viewModel.saveEntries(selectedBankId, selectedCategoryIds.map { CategoryPercent(it, percent!!) })`,
затем `navController.popBackStack()`.

- [ ] **Step 3: Удалить старый код**

Из `AddCashbackScreen.kt` удалить диалоги банка/категории/визуала и `PercentRow`/`BankRow`/
`AddRow`, если они не используются (визард использует компоненты из `CashbackWizardUi.kt`).
Диалоги удаления банка/категории оставить: `ModalCard` с подтверждением, вызов
`viewModel.deleteBank(id)` / `viewModel.deleteCategory(id)`; после удаления выбранного банка:
`selectedBankId = NoBank; step = BANK`.

- [ ] **Step 4: Проверка**

Run: `./gradlew :feature:cashback:compileDebugKotlin :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL. Вручную:
1. банк → категории → «Продолжить» → чипы категорий и процента;
2. «Свой» + `15` → «Сохранить» активна; `100,5` → ошибка и кнопка неактивна;
3. сохранение возвращает на список, snackbar «Кешбэк успешно сохранен», записи за выбранный месяц;
4. повторный вход в визард с этим банком предзаполняет категории и процент.

- [ ] **Step 5: Commit**

```bash
git add feature/cashback
git commit -m "feat: finish cashback wizard with shared percent and save"
```

---

### Task 9: Документация и общая проверка

**Files:**
- Modify: `docs/history.md` (запись сверху, Phase 4)
- Modify: `docs/superpowers/specs/2026-11-10-visual-picker-design.md` (статус шага 3 → ✅)
- Modify: `docs/backlog.md` (только если пункт про кэшбэк закрывается)

- [ ] **Step 1: Полная проверка**

Run: `./gradlew testDebugUnitTest checkModuleBoundaries`
Expected: BUILD SUCCESSFUL, 0 failed.
Run: `./gradlew :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 2: Записать Phase 4**

В `docs/history.md` сверху: что изменено (визард, фото банков/категорий, `PHOTO_ONLY`,
контракт репозитория), какие проверки выполнены, что не проверялось (эмулятор/визуальный
прогон, экспорт Figma-ассетов), риски (общий процент вместо индивидуального).

- [ ] **Step 3: Commit**

```bash
git add docs
git commit -m "docs: record the cashback wizard implementation"
```

---

## Self-Review

- **Spec coverage:** шаг 3 спеки покрыт задачами 1–8: общий пикер (1), данные (2), файлы (3),
  фото в аватарах (4), список (5), банк (6), категории (7), итог (8).
- **Type consistency:** `VisualPickerMode`/`VISUAL_PICKER_MODE_KEY` (1) используются в 6–7;
  `addCustomBank(name, colorIndex, imagePath)` (2) вызывается из ViewModel (3);
  `updateCategoryVisuals(..., imagePath, imageUri)` (3) — из 7; `WizardChip`/`WizardRow` (6) — в 7–8.
- **Review Focus:** (1),(2) — ручные проверки задач 6–7; (3) — тест задачи 3;
  (4) — `parsePercentInput` + шаг 8; (5) — тесты задачи 3 и ручная проверка задачи 8.
- **Proportion:** план не дублирует тела композаблов, фиксирует сигнатуры, состояние и точные тексты.
