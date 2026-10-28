# Proposal

## Why

Сейчас весь проект в единственном модуле `:app`. По мере роста кода сложнее держать слои в порядке, дольше сборка, выше шанс случайных связей между экранами. 

Нужно перейти на мультимодульную архитектуру, чтобы жёстче разграничить зависимости и упростить дальнейшее развитие проекта.

## What Changes

- Ввести модули `:core:*` (common, designsystem, ui, data) и `:feature:*`
- Перенести переиспользуемый код в `core`, экраны/фичи — в `feature`
- Оставить `:app` только как точку входа (Application, MainActivity, MarleApp, NavGraph, DI)
- Ввести и зафиксировать правила зависимостей между модулями
- Переносить поэтапно, снизу вверх, с проверкой сборки на каждом шаге

## Capabilities

### New Capabilities
- `module-boundaries`: Правила зависимостей между core/feature/app, структура модулей и порядок выноса

### Modified Capabilities
- (none)

## Impact

**Gradle:** `settings.gradle.kts`, `build.gradle.kts` каждого модуля, `gradle.properties` при необходимости  
**Код:** `app/src/` будет сильно поредеть, появятся `core/*`, `feature/*`  
**DI/Hilt:** переработка модулей под новые модули  
**Ресурсы:** строки/тема могут переехать в `core:designsystem`  
**Сборка:** `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`
