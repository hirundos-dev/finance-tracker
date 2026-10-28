# module-boundaries Specification

## Purpose
Зафиксировать правила зависимостей и порядок переноса при переходе на мультимодульность.

## Requirements

### Requirement: Core modules
Проект должен содержать базовые core-модули.

#### Scenario: Core structure
- **WHEN** рефакторинг завершён
- **THEN** существуют `:core:common`, `:core:designsystem`, `:core:ui`, `:core:data`, `:core:presentation`

#### Scenario: core:presentation scope
- **WHEN** несколько фич используют одно и то же activity-scoped состояние (`FinanceViewModel`, `CategoriesViewModel`, `GoalsViewModel`, `CashbackViewModel`)
- **THEN** эти ViewModel и общие presentation-хелперы (даты, форматирование, cashback-группировка) живут в `:core:presentation`
- **THEN** `:core:presentation` зависит от `:core:common`, `:core:data`, `:core:ui` и НЕ зависит от `:feature:*`
- **THEN** фичи получают нужный ViewModel/состояние параметром из `NavGraph`, а не импортом из другой фичи

### Requirement: Dependency rules
Должны соблюдаться жёсткие правила зависимостей.

#### Scenario: Allowed dependencies
- **WHEN** анализируются зависимости модулей
- **THEN** `:feature:*` МОГУТ зависеть от `:core:*`
- **THEN** `:core:*` НЕ должны зависеть от `:feature:*`
- **THEN** `:core:data` НЕ должен зависеть от `:core:ui`/`:core:designsystem` (только чистые Android/Kotlin + Room)
- **THEN** `:core:presentation` НЕ должен зависеть от `:core:designsystem` напрямую (Compose-runtime допустим для `@Stable`)
- **THEN** `:app` МОЖЕТ зависеть от `:core:*` и `:feature:*` для сборки графа навигации
- **THEN** `:feature:*` НЕ должны зависеть друг от друга напрямую

### Requirement: App as entry point
`:app` должен стать тонким.

#### Scenario: App scope
- **WHEN** переход завершён
- **THEN** `:app` содержит только `MarleApplication`, `MainActivity`, `MarleApp`, `navigation/NavGraph`, `ui/components/SplashScreen`, `ComponentPreview`
- **THEN** экраны и большая часть UI вынесены в `:feature:*`
- **THEN** DI-склейка (`di/AppModule.kt`) живёт в `:core:data` и подключается к `:app` транзитивно

### Requirement: Incremental migration
Переход должен быть поэтапным.

#### Scenario: Bottom-up order
- **WHEN** выполняется перенос
- **THEN** порядок: `:core:common` -> `:core:designsystem` -> `:core:ui` -> `:core:data` -> `:feature:*` (по одной) -> зачистка `:app`
- **THEN** после каждого модуля проверяется `./gradlew assembleDebug`
- **THEN** перед выносом крупной фичи проверяется изоляция
