# marle — Android

Личное приложение учёта финансов (доходы/расходы), полностью офлайн.
Стек: Kotlin, Jetpack Compose, Room, Coroutines, Flow, Hilt.

## Навигация: где что лежит

| Что | Где |
|-----|-----|
| Архитектура и решения (ADR) | `adr/` — индекс `adr/README.md`, основное `adr/0001-architecture-mvvm-udf.md` |
| Карта архитектуры: слои, модули, инварианты, конвенции | `docs/architecture.md` — границы модулей в `docs/architecture/module-boundaries.md` |
| Что строим и зачем (продукт и фичи) | `docs/prd/` — `product.md` + `app/*.md`, шаблон `_template.md` |
| Дизайн-система: токены, правила, паттерны (универсальные) | `docs/design-system/README.md` |
| UI приложения: компоненты и экраны конкретных фич | `docs/ui/README.md` |
| Лог изменений — читать в начале сессии | `docs/history.md` (текущий месяц), архив — `docs/archive/history-*.md` |
| Открытые пункты, идеи и техдолг (включая security-находки) | `docs/backlog.md` — закрытые пункты в `docs/archive/backlog-done.md` |
| Протокол любой правки кода | `docs/safe-fix.md` |
| Figma/токены через MCP | `docs/design-system/tooling.md` |
| Планы и спеки сложных фич (процесс, не документация) | рабочий архив `.superpowers/archive/` (вне git): `plans/YYYY-MM-DD-тема.md`, `specs/YYYY-MM-DD-тема-design.md` |
| Скилы проекта (подгружаются агентом) | `.opencode/skills/<id>/SKILL.md` |
| Кастомные команды | `.opencode/commands/<name>.md` → `/имя` |
| Спека экранов целей | `docs/ui/screens/goals/README.md` |
| Версии зависимостей | `gradle/libs.versions.toml` |
| Исходники приложения | `app/src/main/java/com/example/marle/` (Application, MainActivity, MarleApp, NavGraph, SplashScreen) |
| Модули | `core/` (`common`, `designsystem`, `ui`, `data`, `presentation`) и `feature/` (`settings`, `backup`, `reminders`, `transactions`, `categories`, `goals`, `tasks`, `cashback`, `overview`) — список в `settings.gradle.kts` |

Доступные скилы: `code-review-checklist`, `delivery-planning`, `git-diff-analysis`,
`kotlin-patterns`, `kotlin-testing`, `ponytail`, `requirements-spec`, `sasha`
(актуальный список — в `.opencode/skills/`). Переключение интенсивности Ponytail —
`/ponytail lite|full|ultra|off`.

Точки входа приложения: `MarleApplication.kt`, `MainActivity.kt`, `MarleApp.kt`,
`navigation/`.

## Operating Principles

### Communication
- Начинай с результата; сохраняй важные доказательства и оговорки, убирай преамбулы и повторы.
- Не соглашайся автоматически: обосновывай ошибку или слабость решения и предлагай альтернативу.
- Сложные технические изменения сначала объясняй через продуктовый эффект, компромиссы и риски, затем кратко — через реализацию и проверку.

### Autonomy
- Ответы, объяснения, ревью, диагностика и планы не разрешают изменения; запросы изменить, реализовать или исправить разрешают локальные обратимые действия и релевантные проверки в рамках задачи.
- Спрашивай перед внешними, разрушительными, необратимыми или платными действиями, публикацией, деплоем, раскрытием секретов либо существенным расширением задачи.
- При существенной неоднозначности запроси решение; иначе назови допущение и продолжай.

### Code & Tools
- Определяй инструменты проекта по конфигурации, документации и lock-файлам; не подменяй отсутствующий раннер молча.
- Сохраняй несвязанные пользовательские изменения; не применяй разрушительные git-команды и не завершай процессы, не относящиеся однозначно к задаче.

## Fix Protocol

Каждое изменение кода идёт по `docs/safe-fix.md`. Кратко, Phase 1–4:
1. **Phase 1 — Root Cause:** обязательно читать затронутые файлы; при баге установи причину по коду/конфигурации/логам; отделяй факты от предположений.
2. **Phase 2 — Минимальный fix:** наименьшее изменение, устраняющее причину, без попутных рефакторингов.
3. **Phase 3 — Self-check:** проверяй результат пропорционально риску; явно указывай выполненные проверки, непроверенное и оставшиеся риски.
4. **Phase 4 — Запись в `docs/history.md`** — кратко, ≤ 10 строк; детали (диффы, логи, рассуждения) — в теле коммита. Живой файл держит только текущий месяц, старое уезжает в `docs/archive/history-YYYY-MM.md`.

**Без Phase 1–4 ни строчки.** Change-log не обновлён — fix не завершён.

## Build & Test

```
./gradlew assembleDebug          # сборка APK
./gradlew testDebugUnitTest      # unit-тесты (JUnit4 + Kotest, Turbine, MockK)
./gradlew connectedDebugAndroidTest   # instrumented-тесты (нужен эмулятор)
./gradlew checkModuleBoundaries  # границы модулей (входит в `:app:check`)
```

Перед коммитом прогонять `./gradlew testDebugUnitTest` (и, где уместно,
`compileDebugKotlin`). Правила границ модулей — `docs/architecture/module-boundaries.md`;
их нарушение валит `checkModuleBoundaries`.

## Git & Commits

- Коммитить после каждой завершённой проверенной правки (не ждать явного запроса) — это базовая точка отката. Один логический коммит = одна цель.
- Стиль сообщений: `fix:`/`feat:`/`refactor:`/`docs:`/`test:` + краткое описание.
- Стейджить только свои файлы; не включать чужие/пред-существующие изменения (например `.idea/*`, `.superpowers/*`).

## Banned Practices

- `GlobalScope` — только `viewModelScope` или явный `CoroutineScope`.
- UI state не хранится в БД напрямую — только через репозиторий.
- Новые библиотеки — без обсуждения нельзя.
- Схема БД — без надлежащей миграции нельзя.
- One change = one purpose.
- Разрушительные git-команды вне scope задачи (rebase --force, reset --hard, push --force).
- Завершение процессов, не относящихся однозначно к задаче.