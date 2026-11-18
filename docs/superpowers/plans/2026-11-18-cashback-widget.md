# Обновлённый виджет кешбека Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Заменить виджет кешбека 328×176 на карточку 328×92 с заголовком, двустрочным списком категорий и стопкой из трёх круглых аватаров с бейджем скрытых категорий.

**Architecture:** `CashbackCard` в `:feature:overview` остаётся единственным владельцем виджета и сохраняет сигнатуру `groups/onOpen/modifier`; `OverviewScreen` не меняется. Раскладка строится на существующих токенах и хелперах `:core:ui` (`buildAvatarRowLayout`, `cashbackCategoryColorsOf`, `cashbackCategoryIcon`), `CategoryChipRow` удаляется как оставшийся без вызовов дубль.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Kotest/JUnit4, Gradle.

**Spec:** `docs/superpowers/specs/2026-11-18-cashback-widget-design.md`

## Global Constraints

- Все UI-тексты — через строковые ресурсы `values/strings.xml` (ru) и `values-en/strings.xml` (en).
- Новые библиотеки не добавлять; схему БД не менять.
- Сохранять чужие незакоммиченные файлы: `.idea/gradle.xml`, `opencode.json`, `.superpowers/figma-cashback/`, `pal.txt`, `core/ui/src/test/.../components/`.
- Каждое изменение по `docs/safe-fix.md`: Root Cause → минимальный fix → self-check → запись в `docs/history.md`.
- Один логический коммит = одна цель, сообщение `fix:` / `feat:`.
- JDK: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'` (21.0.10).
- Тесты: `./gradlew testDebugUnitTest checkModuleBoundaries -x :core:ui:testDebugUnitTest` — в `:core:ui` лежит чужой падающий `CropGeometryTest.kt`.

## Review Focus

- **0 категорий:** остаётся карточка 92 высотой с подсказкой `cashback_widget_empty` и без стопки/бейджа — тест: ручная сверка по макету `7139:72852` (`pad=16`, текст 296×32, скрытый блок аватаров не рисуется).
- **3 категории:** три аватара 40 с шагом 24 (стопка 88), бейджа нет — тест: `buildAvatarRowLayout(total = 3, maxSlots = 4)` уже покрыт существующим `AvatarLayoutTest` как случай «всё влезает без бейджа».
- **4 и больше категорий:** `+N` = `size - 3`, бейдж r999 `minWidth = 40`, текст 20/28 SemiBold; для 7 — `+4`, для 99 — `+96` — тест: существующий `AvatarLayoutTest.avatar row gives one slot to the badge on overflow` плюс ручная проверка чисел 7 и 99 при ревью кода.
- **Длинные имена категорий:** описание режется до двух строк с эллипсисом, текстовый блок сжимается, но стопка не вылезает за карточку — тест: ручная проверка на 7 длинных именах; ширины из макета (200 без бейджа, 176 с ним) сходятся по арифметике `328 - 32 - 8 - stack`.
- **Тёмная тема и клик:** цвета только токенами темы, карточка целиком остаётся кликабельной и открывает `Screen.Cashback` — тест: просмотр кода на отсутствие хардкод-цветов и сохранение `clickable(role = Role.Button, onClick = onOpen)`.

---

### Task 1: Виджет по макету 328×92

**Files:**
- Modify: `feature/overview/src/main/java/com/example/marle/feature/overview/components/CashbackCard.kt`
- Delete: `feature/overview/src/main/java/com/example/marle/feature/overview/components/CategoryChipRow.kt`
- Modify: `feature/overview/src/main/res/values/strings.xml`
- Modify: `feature/overview/src/main/res/values-en/strings.xml`
- Modify: `docs/history.md`, `docs/backlog.md`

**Interfaces:**
- Consumes: `CashbackGroup` (`core:presentation`, `com.example.marle.utils`), `sortGroupsByBestPercent(groups)`, `cashbackCategoryLabel(category)`, `cashbackCategoryColorsOf(category): Pair<Color, Color>`, `cashbackCategoryIcon(category): ImageVector`, `buildAvatarRowLayout(total: Int, maxSlots: Int): AvatarRowLayout(visible, overflow)`; токены `FinanceTheme.colors`, `FinanceTypography.h5/caption/numberXL_strong`, `Spacing.xs/sm/md`, `Radius.btn/full`.
- Produces: `CashbackCard(groups: List<CashbackGroup>, onOpen: () -> Unit, modifier: Modifier = Modifier)` с прежней сигнатурой; `OverviewScreen` не меняется.

- [ ] **Step 1: Root Cause — зафиксировать в комментарии KDoc старое и новое состояние**

  В `CashbackCard.kt` заменить KDoc: вместо «328×176, заголовок 20/28, сводка, чипы r16» указать источник `widgetCashback` (Figma `7138:22957` и др.), 328×92, `pad=16`, r20, заголовок 16/24, описание 12/16 в две строки, три аватара 40 r999 и бейдж скрытых категорий. Никакого кода ещё не менять.

- [ ] **Step 2: Обновить строки заголовка**

  В `values/strings.xml` значение `cashback_widget_title` → `Кешбек`; в `values-en/strings.xml` → `Cashback`. Имена ресурсов и `cashback_widget_empty` не трогать. Остальные `cashback_widget_*`-ресурсы оставить (backlog 20.1).

- [ ] **Step 3: Переписать тело `CashbackCard`**

  Сигнатура не меняется. Убрать `buildCashbackSummary`, `cashbackSummaryText`, `AppHeaderH4`, `CategoryChipRow`, `Spacer(Modifier.height(...))` и их импорты. Внутри:
  - `sorted = remember(groups) { sortGroupsByBestPercent(groups) }`;
  - внешний `Row` с `fillMaxWidth()`, `clip(RoundedCornerShape(Radius.btn))`, `background(colors.backgroundElevated01)`, `clickable(role = Role.Button, onClick = onOpen)`, `padding(Spacing.md)`, `verticalAlignment = Alignment.CenterVertically`;
  - левый `Column(Modifier.weight(1f))` с `verticalArrangement = Arrangement.spacedBy(Spacing.xs)`: `Text` заголовка стилем `h5`/`textDefault`, `maxLines = 1`, `Ellipsis`; `Text` описания стилем `caption`/`textSoft`, `maxLines = 2`, `Ellipsis`; текст описания — `cashback_widget_empty` при пустом `groups`, иначе `sorted.map { cashbackCategoryLabel(it.category) }.joinToString(", ")`;
  - при непустом `groups`: `Spacer(Modifier.width(Spacing.sm))` и `Row` стопки с `horizontalArrangement = Arrangement.spacedBy((-16).dp)`, `verticalAlignment = Alignment.CenterVertically`;
  - в стопке — первые `layout.visible` категорий из `buildAvatarRowLayout(sorted.size, maxSlots = 4)`; каждый аватар — `Box(40.dp).clip(CircleShape).background(background)` с `Icon(cashbackCategoryIcon(category), tint = foreground, Modifier.size(24.dp))`, цвета из `cashbackCategoryColorsOf(category)`;
  - бейдж только при `layout.overflow > 0`: `Box.height(40.dp).widthIn(min = 40.dp).clip(CircleShape).background(colors.neutralMuted).padding(horizontal = 6.dp)` с `Text("+$overflow", style = numberXL_strong, color = colors.textMuted, maxLines = 1)`.

- [ ] **Step 4: Удалить `CategoryChipRow.kt`**

  Файл `feature/overview/.../components/CategoryChipRow.kt` удалить: после Step 3 у `CategoryChipRow` нет вызовов (проверено поиском по репозиторию), а квадратные чипы r16 и нахлёст 8 не соответствуют макету.

- [ ] **Step 5: Self-check — компиляция и границы модулей**

  Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :feature:overview:compileDebugKotlin :app:compileDebugKotlin checkModuleBoundaries --console=plain`
  Expected: `BUILD SUCCESSFUL`, без ошибок по удалённым импортам и границам модулей.

- [ ] **Step 6: Self-check — тесты**

  Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat testDebugUnitTest checkModuleBoundaries -x :core:ui:testDebugUnitTest --console=plain`
  Expected: `BUILD SUCCESSFUL`, число падений 0. Отдельно прочитать `core/ui/src/test/java/com/example/marle/core/ui/AvatarLayoutTest.kt`: случая `maxSlots = 4` там нет, но поведение «один слот под бейдж, overflow = total - visible» покрыто на `maxSlots = 9`.

- [ ] **Step 7: Записать протокол правки и backlog**

  В начало `docs/history.md` добавить запись `### 2026-11-18 — fix: виджет кешбека по макету widgetCashback` с колонками 🔍 Root Cause / 🔧 Fix / 📡 Blast Zone / ⚠️ Risks / ✅ How to Verify по факту выполненных шагов. В конец `docs/backlog.md` — раздел 20 с пунктами 20.1 (неиспользуемые строки `cashback_widget_range`, `cashback_widget_summary`, plurals `cashback_widget_categories`/`banks`) и 20.2 (`buildCashbackSummary`/`CashbackSummary` в `:core:presentation` остались только с тестами).

- [ ] **Step 8: Коммит**

  Run: `git add feature/overview/src/main/java/com/example/marle/feature/overview/components/CashbackCard.kt feature/overview/src/main/java/com/example/marle/feature/overview/components/CategoryChipRow.kt feature/overview/src/main/res/values/strings.xml feature/overview/src/main/res/values-en/strings.xml docs/history.md docs/backlog.md docs/superpowers/specs/2026-11-18-cashback-widget-design.md docs/superpowers/plans/2026-11-18-cashback-widget.md`
  Run: `git commit -m "fix: виджет кешбека по обновлённому макету"`
  Expected: один коммит, в `git status --short` остаются только чужие незакоммиченные файлы из Global Constraints.
