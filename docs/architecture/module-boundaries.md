# Границы модулей

Правила зависимостей и порядок переноса при переходе на мультимодульность.
Проверяются сборкой: `./gradlew checkModuleBoundaries`.

## Core-модули

Проект содержит базовые core-модули: `:core:common`, `:core:designsystem`, `:core:ui`,
`:core:data`, `:core:presentation`.

**`:core:presentation`.** Когда несколько фич используют одно и то же activity-scoped
состояние (`FinanceViewModel`, `CategoriesViewModel`, `GoalsViewModel`,
`CashbackViewModel`), эти ViewModel и общие presentation-хелперы (даты, форматирование,
cashback-группировка) живут в `:core:presentation`. Модуль зависит от `:core:common`,
`:core:data`, `:core:ui` и НЕ зависит от `:feature:*`. Фичи получают нужный
ViewModel/состояние параметром из `NavGraph`, а не импортом из другой фичи.

## Правила зависимостей

- `:feature:*` МОГУТ зависеть от `:core:*`.
- `:core:*` НЕ должны зависеть от `:feature:*`.
- `:core:data` НЕ должен зависеть от `:core:ui` / `:core:designsystem` (только чистые
  Android/Kotlin + Room).
- `:core:presentation` НЕ должен зависеть от `:core:designsystem` напрямую
  (Compose-runtime допустим для `@Stable`).
- `:app` МОЖЕТ зависеть от `:core:*` и `:feature:*` для сборки графа навигации.
- `:feature:*` НЕ должны зависеть друг от друга напрямую.

## `:app` как точка входа

`:app` тонкий: `MarleApplication`, `MainActivity`, `MarleApp`, `navigation/NavGraph`,
`ui/components/SplashScreen`, `ComponentPreview`. Экраны и большая часть UI вынесены в
`:feature:*`. DI-склейка (`di/AppModule.kt`) живёт в `:core:data` и подключается к `:app`
транзитивно.

## Поэтапный перенос

Порядок при добавлении новых модулей: `:core:common` → `:core:designsystem` → `:core:ui`
→ `:core:data` → `:feature:*` (по одному) → зачистка `:app`. После каждого модуля —
`./gradlew assembleDebug`; перед выносом крупной фичи — проверка изоляции.
