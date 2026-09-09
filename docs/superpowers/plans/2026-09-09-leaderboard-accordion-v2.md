# Аккордеон лидерборда категории v2 — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Аккордеоны лидерборда становятся ЕДИНСТВЕННЫМ списком операций экрана категории. Удаляется общий `LazyColumn` всех транзакций внизу; добавляется маскирование сумм в режиме приватности вместо скрытия карточки; раскрытие группы — мгновенное, без анимации размера и поворота шеврона.

**Architecture:** Экран (`CategoryTransactionsScreen.kt`) — один вертикальный список: заголовок (итог + название) сверху, ниже аккордеон-лидерборд (6 групп = топ-5 + «Другое», покрывает 100% операций). Условие показа сменяется с `!masked && buckets.size >= 2` на `buckets.isNotEmpty()`; `masked` прокидывается внутрь карточки. Агрегатор и данные (NoteBuckets.transactions) не меняются.

**Tech Stack:** Kotlin, Jetpack Compose (Material3), `listSaver` + `SnapshotStateList` (крэш-фикс из v1 `d76635f` уже в коде, менять нельзя).

## Global Constraints

- JDK: `C:\Program Files\Android\Android Studio1\jbr`. Сборка/тесты через PowerShell:
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
- **`NoteBuckets.kt`, `NoteBucketsTest.kt`, агрегация — НЕ трогать.** Топ-5 по `|сумме|` + «Другое» (пустые примечания + хвост за топ-5) покрывает все операции периода — это уже удовлетворяет «аккордеоны вместо общего списка».
- **Крэш-фикс v1** (`rememberSaveable(listSaver...)`) обязателен к сохранению — не менять форму.
- Ключи групп: `"other:" + otherLabel` для «Другое», иначе `label`.
- Раскрытие мгновенное: БЕЗ `animateContentSize()`, БЕЗ `animateFloatAsState`/`rotate`. Шеврон — замена иконки `ExpandMore`/`ExpandLess`.
- Маскирование: заголовки — `MaskedAmountText`, строки — `masked = masked`, TalkBack-описание суммы при маске — `privacy_amount_placeholder`.
- Все user-visible строки — в `strings.xml`; новых строк не требуется.
- Коммит после каждой проверенной задачи; стейджить только свои файлы; `.idea/*` и `.superpowers/sdd/*` **не коммитить**. Стиль: `fix:`/`feat:`/`docs:`.
- Тесты зелёные на каждом коммите (136).

---

### Task 1: Экран — аккордеоны вместо общего списка + маскирование + мгновенное раскрытие

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt`

**Interfaces:**
- Consumes: `NoteBucket(label, amount, isOther, transactions)` (существует); `SwipeTransactionRow(transaction, swipeState, categoryVisuals, subtitle, valueColorOverride, contentDescription, masked, onEdit, onDelete)` (существует); `MaskedAmountText(text, masked, style, color, blurRadius)` (существует); `rememberSwipeState()`, `rememberSaveable(listSaver)`.
- Produces: у `LeaderboardCard`/`AccordionRow` появляется параметр `masked: Boolean`; общий `LazyColumn` удаляется.

- [ ] **Step 1: Прочитать текущий файл экрана**

Прочитать `C:\Users\User\Desktop\FinanceTrackerCompose\app\src\main\java\com\example\financetrackercompose\screens\CategoryTransactionsScreen.kt` целиком перед изменениями (убедиться, что список строк соответствует актуальному состоянию после коммитов `8970f6c` + `d76635f`).

- [ ] **Step 2: Сменить условие показа аккордеона**

В блоке `else` (после `EmptyState`) заменить:

```kotlin
                if (!masked && buckets.size >= 2) {
                    LeaderboardCard(
                        ...
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                val swipeState = rememberSwipeState()
                LazyColumn(...) { items(transactions, ...) { ... } }
```

на:

```kotlin
                if (buckets.isNotEmpty()) {
                    LeaderboardCard(
                        buckets = buckets,
                        catIcon = catIcon,
                        catColor = catColor,
                        catVisuals = catVisuals,
                        otherLabel = otherLabel,
                        masked = masked,
                        onEdit = { id ->
                            navController.navigate(Screen.EditTransaction(id).route) { launchSingleTop = true }
                        },
                        onDelete = { transaction -> viewModel.deleteTransaction(transaction) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    )
                }
```

Примечания:
- `masked` больше не прячет аккордеон — он маскирует суммы внутри.
- Порог `buckets.size >= 2` снят: одна группа тоже показывается.
- Общий `LazyColumn` и его `swipeState` удаляются; вертикальный скролл переносится на аккордеон-карточку (карточка не ленивая — Column внутри, но типовые объёмы ок).
- Если в файле остаются неиспользуемые импорты `foundation.lazy.*`, `drop`, `collectAsStateWithLifecycle` (если используется для txFlow — оставить) — подчистить только ставшие мёртвыми.

- [ ] **Step 3: Маскирование в `LeaderboardCard`/`AccordionRow`**

В `LeaderboardCard` добавить параметр `masked: Boolean` и передать его в каждый `AccordionRow(...)`. В `AccordionRow`:

1. Добавить параметр `masked: Boolean`.
2. Заголовочную сумму заменить с:
   ```kotlin
   Text(
       text = formatMoney(bucket.amount),
       style = FinanceTypography.label2_strong,
       color = FinanceTheme.colors.textSoft
   )
   ```
   на:
   ```kotlin
   MaskedAmountText(
       text = formatMoney(bucket.amount),
       masked = masked,
       style = FinanceTypography.label2_strong,
       color = FinanceTheme.colors.textSoft
   )
   ```
3. `contentDescription` в `semantics` при маске не должен раскрывать сумму:
   ```kotlin
   contentDescription = buildString {
       append(bucket.label)
       append(", ")
       append(if (masked) stringResource(R.string.privacy_amount_placeholder) else formatMoney(bucket.amount))
   }
   ```
   (нужный `stringResource` уже доступен в экране).
4. Внутри раскрытой группы `SwipeTransactionRow(..., masked = false, ...)` → `masked = masked`.

- [ ] **Step 4: Мгновенное раскрытие без анимации**

В `AccordionRow`:
- Удалить `animateContentSize()` с внешней `Column`.
- Удалить `val chevronRotation by animateFloatAsState(...)` и `Modifier.rotate(...)`.
- Иконку шеврона заменить на условную:
  ```kotlin
  Icon(
      imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
      contentDescription = null,
      tint = FinanceTheme.colors.textSoft
  )
  ```
- Удалить ставшие мёртвыми импорты: `androidx.compose.animation.animateContentSize`, `androidx.compose.animation.core.animateFloatAsState`, `androidx.compose.ui.draw.rotate`.

- [ ] **Step 5: Сборка и тесты**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL (если ошибка — неиспользуемый импорт; удалить только мёртвые).

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest`
Expected: зелёный (136 тестов, без изменений в NoteBucketsTest).

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/CategoryTransactionsScreen.kt
git commit -m "fix: аккордеон лидерборда вместо общего списка, маскирование сумм, мгновенное раскрытие"
```

---

### Task 2: История + backlog

**Files:**
- Modify: `docs/history.md`
- Modify: `docs/backlog.md`

- [ ] **Step 1: `docs/history.md`**

Дописать в конец:

```markdown
## Лидерборд категории: аккордеоны v2 — единственный список операций (2026-09-09)

- Общий список транзакций под лидербордом удалён; аккордеоны (топ-5 + «Другое», покрывают 100% операций периода) — единственный список операций экрана. Агрегация не менялась.
- Раскрытие группы мгновенное: убраны animateContentSize и поворот шеврона (ExpandMore/ExpandLess). Крэш-фикс listSaver сохранён.
- Приватность: вместо скрытия карточки суммы заголовков маскируются через MaskedAmountText, строки — masked=true, TalkBack-описание суммы скрывается placeholder'ом.
- Порог показа: buckets.isNotEmpty() (в т.ч. одна группа, в т.ч. при активной защите). Проверка на устройстве — пользователем (backlog 9.19).
```

Замечание: при внесении записи сохранить прежние записи (аккордеон v1 и лидерборд из начала файла), добавить новую в конец.

- [ ] **Step 2: `docs/backlog.md`**

Найти строку по 9.19 (визуальная проверка лидерборда). Указать: v6 — аккордеоны как единственный список (без общего списка, маскирование сумм, мгновенное раскрытие), проверяется пользователем на устройстве после v2.

- [ ] **Step 3: Commit**

```bash
git add docs/history.md docs/backlog.md
git commit -m "docs: лидерборд-аккордеоны v2 — история и зона проверки"
```

---

### Task 3: Визуальная проверка на устройстве (пользователем)

- [ ] **Step 1:** Установить собранную сборку на устройство.
- [ ] **Step 2:** Открыть категорию с операциями: 6 аккордеонов, внизу НЕТ общего списка; раскрыть группу — список её операций появляется мгновенно; раскрыть несколько групп одновременно.
- [ ] **Step 3:** Включить защиту приватности: суммы заголовков и операции маскируются (`•••`/blur); карточка остаётся на экране.
- [ ] **Step 4:** Проверить категорию с одним примечанием в месяце (одна группа показывается) и категорию с пустым месяцем (EmptyState).
- [ ] **Step 5:** Результат — в `docs/backlog.md` 9.19; при замечаниях — правки как отдельная задача.