# Design

## Context
Single-module Android проект. Переход на мультимодульность внутри текущего репозитория.

## Module layout
```
core/common, core/designsystem, core/ui, core/data
feature/<name> (overview, cashback, transactions, categories, goals, settings, ...)
app
```

## Dependency graph
- app -> core/*, feature/*
- feature -> core/common, core/designsystem, core/ui, core/data (только по необходимости)
- core/ui -> core/common, core/designsystem
- core/designsystem -> core/common (минимально)
- core/data -> core/common
- core/common -> (no internal modules)

## Implementation strategy
1. Анализ зависимостей (импорты, Hilt, Room)
2. Создать модули в `settings.gradle.kts`
3. Базовые шаблоны `build.gradle.kts` для android-library
4. Выносить по одному модулю снизу вверх
5. Фиксить импорты, namespace, Hilt-модули
6. Сборка после каждого шага

## Conventions
- `namespace` у каждого модуля свой
- Публичный API модуля минимальный
- `api` только там, где действительно нужно транзитивно
- `implementation` по умолчанию
- Ресурсы переезжают вместе с кодом, который их использует
- Строки общие — рассмотреть `core:designsystem` или держать в модулях

## Risks
- **Циклические зависимости** — ловить на этапе анализа
- **Hilt** — `@InstallIn` нужно править при переносе модулей
- **Room** — `Database`/`Migrations` лучше держать в `core:data`
- **Ресурсы** — R-классы в разных пакетах, могут быть конфликты
- **Тесты** — пути/зависимости поменяются
- **Большой diff** — минимизировать за счёт поэтапного переноса
