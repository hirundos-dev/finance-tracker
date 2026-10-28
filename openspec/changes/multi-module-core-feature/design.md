# Design

## Context
Single-module Android проект. Переход на мультимодульность внутри текущего репозитория.

## Module layout
```
core/common, core/designsystem, core/ui, core/data, core/presentation
feature/<name> (overview, cashback, transactions, categories, goals, settings, ...)
app
```

## Dependency graph
- app -> core/*, feature/*
- feature -> core/common, core/designsystem, core/ui, core/data, core/presentation (только по необходимости)
- core/presentation -> core/common, core/data, core/ui (R-строки; Compose-runtime для `@Stable`)
- core/ui -> core/common, core/designsystem
- core/designsystem -> core/common (минимально)
- core/data -> core/common
- core/common -> (no internal modules)

## core/presentation
Модуль для состояния, которое делят несколько фич. Сейчас в нём четыре
activity-scoped ViewModel (`Finance`, `Categories`, `Goals`, `Cashback`), их строки,
и presentation-хелперы, которые им нужны: `DateUtils`, `MonthNames` (+ месячные
массивы/`date_*`), `CashbackCalc`. Kotlin-пакет хелперов временно оставлен
`com.example.marle.utils`, чтобы не переписывать импорты в экранах; после выноса
последних фич остатки `:app/utils` уедут в свои фичи и split-пакета не останется.
Фича получает нужный ViewModel параметром из `NavGraph` (`:app` — единственный,
кто имеет право склеивать модули), поэтому фичи не зависят друг от друга.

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
