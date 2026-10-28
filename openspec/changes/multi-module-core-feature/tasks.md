# Tasks

## 0. Analysis
- [x] 0.1 Прочитать `settings.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`
- [x] 0.2 Собрать карту импортов по пакетам (`data/`, `ui/`, `utils/`, `viewmodels/`, `screens/`)
- [x] 0.3 Найти кандидатов в `:core:common` (utils/extensions)
- [x] 0.4 Найти кандидатов в `:core:designsystem` (ui/theme, ui/tokens)
- [x] 0.5 Найти кандидатов в `:core:ui` (ui/components)
- [x] 0.6 Найти кандидатов в `:core:data` (data/*, миграции)
- [x] 0.7 Проанализировать Hilt-модули и навигацию

## 1. Infrastructure
- [x] 1.1 Создать папки `core/`, `core/common`, `core/designsystem`, `core/ui`, `core/data`, `feature/`
- [x] 1.2 Обновить `settings.gradle.kts` (включить новые модули)
- [x] 1.3 Добавить шаблоны `build.gradle.kts` для android-library модулей
- [x] 1.4 Синхронизировать проект, проверить что сборка проходит

## 2. core:common
- [x] 2.1 Перенести `utils/` и подходящие расширения
- [x] 2.2 Исправить namespace/импорты
- [x] 2.3 Добавить зависимость `:core:common` в `:app`
- [x] 2.4 `./gradlew assembleDebug` — успешно

## 3. core:designsystem
- [x] 3.1 Перенести `ui/theme/`, `ui/tokens/`
- [x] 3.2 Исправить импорты, ресурсы при необходимости
- [x] 3.3 Подключить зависимости
- [x] 3.4 `./gradlew assembleDebug` — успешно

## 4. core:ui
- [x] 4.1 Перенести переиспользуемые `ui/components/` по одному/группами
- [x] 4.2 Убрать зависимости от экранов/ViewModel где возможно
- [x] 4.3 Подключить `:core:designsystem`, `:core:common`
- [x] 4.4 `./gradlew assembleDebug` — успешно

> Перенесён 21 компонент без ресурсов `R.*` и без зависимостей от `data`/`viewmodels`.
> Остались в `:app`: компоненты на `R.string`/`R.drawable` (CustomNavigationBar, ModalCard,
> PrivacyHintDialog, Chip, EmptyState, ErrorBlock, UniversalCell, SwipeButtonLayoutBase,
> AccordionItem, AppDateField, AppImage, AppSearchField, AppTextField, Avatar, MaskedAmountText,
> PanelHeader, SplashScreen, FloatingTabBar) и завязанные на `data` (BankAvatar, CategoryAvatar,
> SwipeTransactionRow, GoalProgressCell) — их вынос требует переноса ресурсов и `:core:data`.

## 5. core:data
- [x] 5.1 Перенести `data/` (Entity/DAO/Database/Migrations/Repository)
- [x] 5.2 Перенести связанные Hilt-модули данных
- [x] 5.3 Настроить Room/namespace
- [x] 5.4 Подключить `:core:common`
- [x] 5.5 `./gradlew assembleDebug` — успешно

> Kotlin-пакет `com.example.marle.data` намеренно не менялся: каталог схем Room назван
> по FQN базы (`com.example.marle.data.FinanceDatabase`), на него опирается androidTest
> `MigrationTest`. Схемы переехали в `core/data/schemas`, `:app` подключает их как
> androidTest-assets. `CategoryIcons.kt` (Compose-иконки + `R.drawable`) и
> `CashbackPresetsTest` (сверяет `categoryPalette.size` из designsystem) остались в `:app`.
> `:core:data` зависит только от `:core:common` + compose-runtime (`@Stable`), без ui/designsystem.

## 6. First feature
- [ ] 6.1 Выбрать самую изолированную фичу (например `:feature:settings`)
- [ ] 6.2 Создать `feature/settings`
- [ ] 6.3 Перенести экран, ViewModel (если только для неё), стили
- [ ] 6.4 Обновить NavGraph в `:app`
- [ ] 6.5 `./gradlew assembleDebug` — успешно

## 7. Cleanup & verify
- [ ] 7.1 Убрать пустые пакеты в `:app`
- [ ] 7.2 `:app` оставить только точку входа + NavGraph
- [ ] 7.3 `./gradlew testDebugUnitTest` — успешно
- [ ] 7.4 Зафиксировать в `docs/history.md`
