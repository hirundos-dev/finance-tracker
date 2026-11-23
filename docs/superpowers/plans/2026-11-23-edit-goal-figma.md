# Экран редактирования цели по макету Figma — план реализации

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Привести `EditGoalScreen` к выделенному макету `7298:55793`: заголовок, удаление иконкой в навбаре, одна кнопка «Сохранить», зазоры секций 24 dp.

**Architecture:** Правка только уровня UI фичи `:feature:goals` и одной ru-строки; логика сохранения, удаления и навигации не трогается. `CustomNavigationBar` уже умеет принимать правую иконку, `DeleteIcon` и `ButtonBar` с единственной кнопкой уже есть в `:core:ui` — новые компоненты и зависимости не нужны.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Gradle KTS, JUnit4 + Kotest (unit-тесты остальных модулей).

**Spec:** `docs/superpowers/specs/2026-11-23-edit-goal-figma-design.md`

## Global Constraints

- Только `edit_goal/{id}`; `AddGoalScreen` не меняется.
- Не добавлять зависимости, не менять `Goal`, БД, бэкапы и навигацию.
- Скрытые слои макета (`Frame 214`, `Subtitle`, `Discription`, `Subheading`, «Как в системе») не реализовывать.
- Сохранить диалог подтверждения удаления и возврат на `Screen.Goals.route`.
- Документация и коммиты — на русском; один коммит на задачу; не пушить, PR не создавать.
- Не включать в коммиты `.idea/*`, `.superpowers/*`.

## Review Focus

- **Удаление иконкой навбара при случайном нажатии** — должен открываться тот же `AlertDialog`, а не удалять сразу; проверка вручную на эмуляторе в Task 2.
- **Отказ от правок после исчезновения кнопки «Отмена»** — стрелка навбара и системный back обязаны вызывать `popBackStack()`; проверка вручную в Task 2.
- **Кнопка «Сохранить» на всю ширину** — `ButtonBar` без `secondaryButton`, активность по прежней валидации (название не пустое и сумма > 0); проверка вручную в Task 2.
- **Поворот экрана с несохранёнными правками** — `filledForGoalId` в `rememberSaveable` продолжает заполнять поля один раз; проверка вручную в Task 2.
- **Английская локаль после смены ru-строки** — `values-en` остаётся `Edit goal`, новая строка не нужна; проверка `git diff` и `:feature:goals:compileDebugKotlin` в Task 1.

---

### Task 1: UI и строка заголовка

**Files:**
- Modify: `feature/goals/src/main/java/com/example/marle/feature/goals/EditGoalScreen.kt:113-234`
- Modify: `feature/goals/src/main/res/values/strings.xml:13`

**Interfaces:**
- Consumes: `CustomNavigationBar(rightIcon1, rightAction1)`, `DeleteIcon()`, `ButtonBar(primaryButton, secondaryButton?)`, `AlertDialog` — все уже есть в `:core:ui`.
- Produces: `EditGoalScreen(goalId: Long, goalsViewModel: GoalsViewModel, navController: NavController)` — сигнатура не меняется.

- [ ] **Step 1: Заменить ru-строку заголовка**

В `feature/goals/src/main/res/values/strings.xml` заменить значение `goal_edit_title` с `Редактировать цель` на `Изменить цель`. `values-en/strings.xml` не трогать.

- [ ] **Step 2: Переставить удаление в навбар**

В `EditGoalScreenContent` передать в `CustomNavigationBar`: `rightIcon1 = { DeleteIcon() }`, `rightAction1 = { showDeleteDialog = true }`. Импортировать `DeleteIcon` из `com.example.marle.core.ui.components`. Удалить блок `if (goal != null) { Spacer(16.dp); Button(onClick = { showDeleteDialog = true }, size = ButtonSize.M, variant = ButtonVariant.SECONDARY) { ... goal_delete_button } }` из контента. `showDeleteDialog`, диалог и `onDeleteGoal` оставить без изменений.

- [ ] **Step 3: Оставить одну кнопку в нижней панели**

Убрать `"-secondaryButton ="` из `ButtonBar` в `bottomBar`: остаётся только `primaryButton` — «Сохранить» `size = ButtonSize.L`, `variant = ButtonVariant.PRIMARY`, прежние `onClick` и `enabled`. `CoreUiR.string.cancel` в этом экране после этого не используется — убрать неиспользуемый импорт/ссылку, если компилятор выявит.

- [ ] **Step 4: Выровнять зазоры секций**

Заменить оба отдельно стоящих `Spacer(modifier = Modifier.height(16.dp))`, предшествующие `AppHeaderH4` «Сумма» и «Срок», на `Spacer(modifier = Modifier.height(24.dp))`. Остальные зазоры (8 dp между полями, 16 dp после заголовка секции, верх 8 dp) не трогать.

- [ ] **Step 5: Компиляция и тесты**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; ./gradlew :feature:goals:compileDebugKotlin testDebugUnitTest --console=plain`
Expected: BUILD SUCCESSFUL, unit-тесты зелёные, без регрессий.

- [ ] **Step 6: Commit**

```bash
git add feature/goals/src/main/java/com/example/marle/feature/goals/EditGoalScreen.kt feature/goals/src/main/res/values/strings.xml
git commit -m "feat: форма редактирования цели по макету 7298:55793"
```

---

### Task 2: Документация и итоговая проверка

**Files:**
- Modify: `docs/design-system/screens/goals/goal-form.md`
- Modify: `docs/design-system/screens/goals/figma-mapping.md`
- Modify: `docs/history.md`

**Interfaces:**
- Consumes: изменения Task 1.
- Produces: обновлённое описание формы и запись Phase 4 в `docs/history.md`.

- [ ] **Step 1: Обновить документацию**

В `goal-form.md` раздел «Редактирование» дополнить: заголовок «Изменить цель», удаление иконкой в навбаре с подтверждением, одна кнопка «Сохранить», зазоры 24 dp перед секциями. В `figma-mapping.md` строку `7298:55793` заменить с «Совпадает: редактирование открывается иконкой в навбаре» на описание четырёх приведённых правок; убрать «Как в системе» из перечисления скрытых слоёв только если решение по нему меняется (поспецификации — не меняется).

- [ ] **Step 2: Полная проверка**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; ./gradlew testDebugUnitTest compileDebugKotlin checkModuleBoundaries assembleDebug --console=plain`
Expected: BUILD SUCCESSFUL, `GRADLE_EXIT=0`.

Run: `git diff --check`
Expected: пустой вывод, код 0.

- [ ] **Step 3: Проверка на эмуляторе**

Установить собранный APK на `emulator-5556`, открыть любую цель → редактирование. Подтвердить: заголовок «Изменить цель»; иконка корзины справа в навбаре и диалог подтверждения; одна кнопка «Сохранить»; зазоры перед «Сумма»/«Срок»; стрелка назад отменяет правки; поворот экрана сохраняет введённое; сохранение и удаление работают.

- [ ] **Step 4: Запись Phase 4 и коммит**

Добавить в `docs/history.md` запись с 🔍 Root Cause, 🔧 Fix, 📡 Blast Zone, ⚠️ Risks, ✅ How to Verify по формату соседних записей.

```bash
git add docs/design-system/screens/goals/goal-form.md docs/design-system/screens/goals/figma-mapping.md docs/history.md
git commit -m "docs: редактирование цели приведено к макету 7298:55793"
```
