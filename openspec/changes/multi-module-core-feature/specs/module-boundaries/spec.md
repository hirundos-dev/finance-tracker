# Module Boundaries

## Purpose
Зафиксировать правила зависимостей и порядок переноса при переходе на мультимодульность.

## Requirements

### Requirement: Core modules
Проект должен содержать базовые core-модули.

#### Scenario: Core structure
- **WHEN** рефакторинг завершён
- **THEN** существуют `:core:common`, `:core:designsystem`, `:core:ui`, `:core:data`

### Requirement: Dependency rules
Должны соблюдаться жёсткие правила зависимостей.

#### Scenario: Allowed dependencies
- **WHEN** анализируются зависимости модулей
- **THEN** `:feature:*` МОГУТ зависеть от `:core:*`
- **THEN** `:core:*` НЕ должны зависеть от `:feature:*`
- **THEN** `:core:data` НЕ должен зависеть от `:core:ui`/`:core:designsystem` (только чистые Android/Kotlin + Room)
- **THEN** `:app` МОЖЕТ зависеть от `:core:*` и `:feature:*` для сборки графа навигации
- **THEN** `:feature:*` НЕ должны зависеть друг от друга напрямую

### Requirement: App as entry point
`:app` должен стать тонким.

#### Scenario: App scope
- **WHEN** переход завершён
- **THEN** `:app` содержит только `Application`, `MainActivity`, `MarleApp`, `NavGraph`, `di/AppModule` для склейки модулей
- **THEN** экраны и большая часть UI вынесены в `:feature:*`

### Requirement: Incremental migration
Переход должен быть поэтапным.

#### Scenario: Bottom-up order
- **WHEN** выполняется перенос
- **THEN** порядок: `:core:common` -> `:core:designsystem` -> `:core:ui` -> `:core:data` -> `:feature:*` (по одной) -> зачистка `:app`
- **THEN** после каждого модуля проверяется `./gradlew assembleDebug`
- **THEN** перед выносом крупной фичи проверяется изоляция
