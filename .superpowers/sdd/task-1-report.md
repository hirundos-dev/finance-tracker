# Task 1 Report — Checkbox: геометрия по спеку

## Status
DONE

## Что сделано
1. **Spacing.kt** — добавлен токен `Radius.xs = 4.dp` первой строкой внутри `object Radius` (Spacing.kt:15).
2. **Checkbox.kt** — полная замена по коду из брифа:
   - плашка 24×24, радиус `Radius.xs` (4dp) для clip Row/Box/border;
   - бордер `CheckboxBorderWidth = 2.dp` (было 1.5);
   - unselected/unchecked-фон → `Color.Transparent` (было `backgroundSurface01`);
   - иконка фикс `16.dp`, рендер только `if (selected)` — удалена scale-анимация `animateDpAsState` (0→16dp) и неиспользуемые импорты.
   - Публичная сигнатура `Checkbox(selected, onClick, modifier, label, enabled)` не менялась. Зовущего кода нет (только previews).
3. Сборка и тесты: `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — SUCCESS, **180/0** (21 XML-файл, 0 failures/errors).
4. `docs/history.md` — добавлена запись в формате 🔍/🔧/📡/⚠️/✅.
5. Коммит: `bc35d7a` — `refactor: checkbox по Figma-, радиус 4, бордер 2, прозрачный unselected (11.x)`.

## safe-fix — Phase 1–4
- **Root Cause** (Phase 1): Checkbox расходился с Figma-спеком: radius 6 vs 4, border 1.5 vs 2, unselected bg `backgroundSurface01` vs transparent.
- **Minimal fix** (Phase 2): только геометрия по спеку; цвета остались на существующих SemanticColors (brandDefault/neutralMuted/outlineDefault/brandOnDefault/textDefault/textMuted); новых hex не вводилось.
- **Self-check** (Phase 3): callers — только превью (сигнатура сохранена); импорты согласованы (убраны `animateDpAsState`, `height`); константы вынесены в private vals; edge-cases: disabled→neutralMuted, unselected→transparent+outlineDefault, label цвет по enabled.

## Blast zone
- Затронуты только `Spacing.kt` (object Radius, +1 токен; другие radius-токены не тронуты), `Checkbox.kt`, `docs/history.md`.
- Прочие потребители `Radius.*` не затронуты — добавочный токен `xs` их не меняет.

## Наблюдение вне задачи
- В корне репозитория появился untracked `classes.jar` (вероятно, артефакт прерванного первого запуска Gradle — `ChildProcess.kill`). Не удалён и не закоммичен — вне scope задачи. Рекомендуется проверить/удалить вручную, если он точно не нужен.
- `.idea/deploymentTargetSelector.xml` (чужая модификация) не стейджился согласно AGENTS.md.

## Как проверить
1. `./gradlew compileDebugKotlin` и `./gradlew testDebugUnitTest` — зелёные (180/0).
2. В приложении: невыбранный checkbox — прозрачный фон, бордер 2dp radius 4; выбранный — заливка brandDefault + check 16dp.

## Отчёт
Файл: `C:\Users\User\Desktop\FinanceTrackerCompose\.superpowers\sdd\task-1-report.md`