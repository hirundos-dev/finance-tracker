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
> После переноса ресурсов в `:core:ui` (этап 6) туда же уехали ещё 18: AccordionItem, AppDateField,
> AppImage, AppSearchField, AppTextField, Avatar, Chip, EmptyState, ErrorBlock, FloatingTabBar,
> GoalProgressCell, MaskedAmountText, ModalCard, PanelHeader, PrivacyHintDialog, Snackbar,
> SwipeButtonLayoutBase, UniversalCell (вместе со строками `privacy_*`, `retry`, `reset`,
> `nav_overview`, `avatar`, `change`, `clear_input`, `goal_completed`, `transaction_date_picker`,
> `accessibility_*` и дроуаблами `empty_state`, `ic_close_small`).
> Остались в `:app`: `BankAvatar`, `CategoryAvatar`, `SwipeTransactionRow` (завязаны на `:core:data`),
> `SplashScreen` (завязан на `FinanceViewModel`) и неиспользуемый `BottomSheet`.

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
- [x] 6.1 Выбрать самую изолированную фичу (например `:feature:settings`)
- [x] 6.2 Создать `feature/settings`
- [x] 6.3 Перенести экран, ViewModel (если только для неё), стили
- [x] 6.4 Обновить NavGraph в `:app`
- [x] 6.5 `./gradlew assembleDebug` — успешно

> В `:feature:settings` переехали `SettingsScreen`, `ThemeScreen`, `LanguageScreen` и
> `SettingsViewModel`, `ThemeViewModel`, `LanguageViewModel` + их тесты (17) и свои строки/дроуаблы.
> Попутно поднято в core то, без чего фича не собиралась: `EventHelper`, `safeLaunch`,
> `FaceDownSensor` → `:core:common`; `AppLocaleManager` → `:core:data`; `Screen`,
> `CustomNavigationBar` и функция-иконки (`BackIcon`, `AddIcon`, …) → `:core:ui`.
> Из-за `android.nonTransitiveRClass=true` общие строки живут в `:core:ui`
> (`add`, `back`, `close`, `delete`, `nav_settings`, `settings_about`, …) и подключаются
> как `import com.example.marle.core.ui.R as CoreUiR`.
>
> Известный долг: `SettingsViewModel` (приватность/датчик) пока импортируют экраны,
> оставшиеся в `:app` (`History`, `Dashboard`, `CurrencyScreen`, `CategoryTransactionsScreen`,
> `GoalTransactionsScreen`, `OverviewBetaScreen`) и `MainActivity`/`MarleApp`. Это допустимо
> (`:app` → `:feature`), но при выносе этих экранов в свои фичи состояние приватности нужно
> поднять в core. Экраны `About`, `Reminders`, `Backup`, `Currency` остались в `:app` —
> они тянут `:core:ui`-компоненты с ресурсами и будут вынесены вместе со своими фичами.

## 6a. `:feature:backup`
- [x] 6a.1 Создать `feature/backup`, перенести `BackupScreen`, `BackupViewModel`, `BackupManager`, `CSVHelper`, `XlsxHelper`, `XlsxReader`, `XlsxWriter`, `ExcelDate` + 7 тестов
- [x] 6a.2 Перенести строки `settings_*` (20) в ресурсы фичи, `error_load` → `:core:ui`
- [x] 6a.3 Обновить `settings.gradle.kts`, `app/build.gradle.kts`, импорты в `MainActivity`/`MarleApp`/`NavGraph`
- [x] 6a.4 `./gradlew assembleDebug` + `testDebugUnitTest` + `:app:assembleDebugAndroidTest` — успешно

> `BackupViewModel` остаётся hoisted в `MainActivity` (activity-scope): импорт не должен
> отменяться при уходе с экрана, поэтому `:app` → `:feature` зависимость здесь осознанная.
> `BackupScreen` использует `CoreUiR.string.error_load` и свои `settings_*` строки.
> Урок модуля: без `testImplementation(libs.org.json)` unit-тесты падают с
> `JSONObject.optInt not mocked` — org.json в unit-тестах не мокается автоматически.

## 6b. `:feature:reminders`
- [x] 6b.1 Создать `feature/reminders`, перенести `notifications/` (`NotificationController`, `ReminderPolicy`, `ReminderScheduler`, `ReminderWorker`), `RemindersScreen`, `RemindersViewModel` + 4 теста
- [x] 6b.2 Перенести строки `reminder_*`/`reminders_*` (11), `ic_launcher_default` → `:core:ui`
- [x] 6b.3 Разорвать зависимость `NotificationController` от `MainActivity` (launcher-интент), обновить `settings.gradle.kts`, `app/build.gradle.kts`, импорты
- [x] 6b.4 `./gradlew assembleDebug` + `testDebugUnitTest` + `:app:assembleDebugAndroidTest` — успешно

> `:feature:reminders` тянет `work-runtime-ktx` + `hilt-work` + `ksp(hilt-work-compiler)`:
> `@HiltWorker` должен генерировать агрегированные deps в своём модуле.
> Долг обновления: `ReminderScheduler` использует `ExistingPeriodicWorkPolicy.KEEP` и
> имя работы `reminders_periodic`; на уже установленных сборках в WorkManager осталась
> запись с прежним FQN `com.example.marle.notifications.ReminderWorker`. После обновления
> она не сможет инстанцироваться (`KEEP` её не перезапишет) — напоминания перестанут
> приходить, пока данные приложения не очищены или пока не добавлен одноразовый
> `cancelUniqueWork`-миграция. Для чистой установки проблемы нет.

## 6c. `About`/`Currency` → `:feature:settings`
- [x] 6c.1 Перенести `AboutScreen`, `CurrencyScreen` в `:feature:settings`
- [x] 6c.2 Перенести 12 строк (`app_title`, `copyright`, `settings_version`, `settings_csv_format`, `settings_save_location`, `currency_*`)
- [x] 6c.3 Явные импорты в `NavGraph` (wildcard `screens.*` сохранён для остальных)
- [x] 6c.4 `./gradlew assembleDebug` + `testDebugUnitTest` + `:app:assembleDebugAndroidTest` — успешно

## 6d. `:core:presentation`
- [x] 6d.1 Создать `core/presentation`, перенести 4 activity-scoped ViewModel (`Finance`, `Categories`, `Goals`, `Cashback`) + 4 теста
- [x] 6d.2 Перенести `DashboardDecorator`, `DashboardMonthAggregator` (+2 теста) и presentation-хелперы `DateUtils`, `MonthNames`, `CashbackCalc` (+3 теста)
- [x] 6d.3 Перенести 26 строк ViewModel'ей и `values{,-en}/date_strings.xml` (месячные массивы, `date_today`/`date_yesterday`)
- [x] 6d.4 Вынести `availableColors`/`availableColorLongs` из `:app/data/CategoryIcons.kt` в `:core:ui`
- [x] 6d.5 `./gradlew assembleDebug` + `testDebugUnitTest` + `:app:assembleDebugAndroidTest` — успешно

> Kotlin-пакет хелперов (`DateUtils`, `MonthNames`, `CashbackCalc`) намеренно оставлен
> `com.example.marle.utils`: иначе пришлось бы переписать импорты в ~16 экранах `:app`.
> Это временный split-пакет с `:app/utils` (там остались `HistoryGroups`, `NoteBuckets`);
> после выноса `transactions`/`history` он исчезнет.
> `MonthNamesFixtures` (тестовая фикстура) существует в двух копиях — в `:app` (для
> `HistoryGroupsTest`) и в `:core:presentation` (для `DateUtilsTest`); убирается вместе
> с выносом `HistoryGroups`.
> Палитра `availableColors`/`availableColorLongs` лежит в `:core:ui`
> (`com.example.marle.core.ui`): её используют и UI-пикеры, и `:core:presentation`.
> Порядок цветов = сохранённый `colorIndex` в БД, менять только с миграцией.

## 6e. `:core:ui` — общие UI-остатки
- [x] 6e.1 Перенести каталог иконок `CategoryIcons.kt` (+45 строк `icon_*` на локаль) и визуалы `CategoryVisuals`/`CashbackCategoryVisuals`
- [x] 6e.2 Перенести `components/SwipeTransactionRow`, `components/BottomSheet`, `components/BankAvatar`, `components/CategoryAvatar`
- [x] 6e.3 Вынести аватарные хелперы из `:core:presentation/CashbackCalc.kt` в `core/ui/.../AvatarLayout.kt` + `AvatarLayoutTest` (6 тестов), чтобы `:core:ui` не зависел от `:core:presentation`
- [x] 6e.4 Перенести 46 `logo_*.png` в `core/ui/src/main/res/drawable-nodpi` и задачу `generateBankLogoMap` в `core/ui/build.gradle.kts` (собственный `R`, `kotlin.srcDir`, `preBuild`)
- [x] 6e.5 `:core:ui` получил `implementation(project(":core:data"))` (компоненты принимают `Category`/`Transaction`/`CashbackCategory`/`Bank`)
- [x] 6e.6 `./gradlew :core:ui:assembleDebug` + `:app:assembleDebug` + `testDebugUnitTest` (479/0) + `:app:assembleDebugAndroidTest` — успешно

> `CashbackPresetsTest` читает `logo_*.png` с диска: после переноса путь ищется в
> `core/ui/src/main/res/drawable-nodpi` (от `app/` и от корня репозитория). Если тесту
> понадобится `:core:ui`, переносить его в `:core:data` нельзя — там будет цикл
> (`:core:ui` → `:core:data`).
> В `app/src/main/java/com/example/marle/ui/` остался только `components/SplashScreen.kt`
> (`AppStartSplash`), он удалится вместе с выносом `:app`-навигации.

## 6f. `:feature:transactions`
- [x] 6f.1 Перенести `History`, `AddTransaction`, `EditTransactionScreen` в `:feature:transactions` (пакет `com.example.marle.feature.transactions`)
- [x] 6f.2 `HistoryGroups.kt` (`DayGroup`, `buildDayGroups`, `appendDayGroups`) → фича; `NoteBuckets.kt` (`NoteBucket`, `parseKeywords`, `aggregateNoteBuckets`) → `:core:data`
- [x] 6f.3 Перенести 5 тестов (`AddTransactionTest`, `HistoryFocusDismissTest`, `HistoryRefreshIndicatorTest`, `HistorySearchScopeTest`, `HistoryGroupsTest`) + `MonthNamesFixtures` в фичу, `NoteBucketsTest` в `:core:data`
- [x] 6f.4 Перенести 27 строк в `feature/transactions/src/main/res/values{,-en}`; `cancel`/`save` → `:core:ui`
- [x] 6f.5 Разорвать зависимость `History` от `SettingsViewModel`: флаги приватности приходят параметрами из `NavGraph`
- [x] 6f.6 `./gradlew :feature:transactions:assembleDebug` + `:app:assembleDebug` + `testDebugUnitTest` (479/0) + `:app:assembleDebugAndroidTest` — успешно

> `:feature:transactions` не использует Hilt: ViewModel'и приходят параметрами из `:app`,
> `@HiltViewModel` в модуле нет. Поэтому в build-файле только compose/navigation/paging.
> `cashbackCategoryColorIndex`-подобных общих хелперов фича не тянет: всё нужное уже в `:core:ui`.
> `MonthNamesFixtures` после переноса живёт в `:core:presentation` (для `DateUtilsTest`) и в
> тестах `:feature:transactions` (для `HistoryGroupsTest`); копии независимы.
> `cancel`/`save` переехали в `:core:ui`, поэтому `EditCategoryScreen`/`EditGoalScreen`
> (пока в `:app`) используют `CoreUiR.string.cancel/save`.

## 6g. `:feature:categories`
- [x] 6g.1 Перенести `CategoriesScreen`, `AddCategoryScreen`, `EditCategoryScreen`, `CategoryTransactionsScreen` в `:feature:categories`
- [x] 6g.2 Общие строки `category_color_label`, `category_icon_label`, `empty_no_category_transactions` → `:core:ui` (нужны и `goals`)
- [x] 6g.3 `CategoryTransactionsScreen` больше не зависит от `SettingsViewModel`: флаги приватности приходят параметрами из `NavGraph`
- [x] 6g.4 `./gradlew :feature:categories:assembleDebug` + `:app:assembleDebug` + `testDebugUnitTest` (479/0) + `:app:assembleDebugAndroidTest` — успешно

> В `:app`-ресурсах остались осиротевшие комментарии-секции (категории, транзакции,
> пустые состояния, поиск, ошибки) — убираются одной чисткой вместе с выносом
> `dashboard`/`overview`, когда в `:app` почти не останется строк.

## 6h. `:feature:goals`
- [x] 6h.1 Перенести `GoalsScreen`, `AddGoalScreen`, `EditGoalScreen`, `GoalTransactionsScreen` в `:feature:goals`
- [x] 6h.2 Перенести 12 строк (`goal_*`, `goals_empty_*`, `of_target`, `percent_completed`) в ресурсы фичи; общие `category_color_label`/`category_icon_label`/`empty_no_category_transactions` берутся из `CoreUiR`
- [x] 6h.3 `GoalTransactionsScreen` больше не зависит от `SettingsViewModel`: флаги приватности приходят параметрами из `NavGraph`
- [x] 6h.4 `./gradlew :feature:goals:assembleDebug` + `:app:assembleDebug` + `testDebugUnitTest` (479/0) + `:app:assembleDebugAndroidTest` — успешно

## 6i. `:feature:cashback`
- [x] 6i.1 Перенести `CashbackScreen`, `AddCashbackScreen` в `:feature:cashback`
- [x] 6i.2 Перенести 19 строк (`cashback_tab_*`, `cashback_empty_*`, форма добавления/удаления) в ресурсы фичи
- [x] 6i.3 Вынести общее в `:core:ui`: `cashbackCategoryLabel()` (нужен и `OverviewBetaScreen`) + 12 строк (`cashback_title`, `cashback_category_*`)
- [x] 6i.4 `./gradlew :feature:cashback:assembleDebug` + `:app:assembleDebug` + `testDebugUnitTest` (479/0) + `:app:assembleDebugAndroidTest` — успешно

## 6j. `:feature:overview`
- [x] 6j.1 Перенести `Dashboard` (route `overview`) и `OverviewBetaScreen` в `:feature:overview`, удалить пакет `:app/screens/`
- [x] 6j.2 Перенести 16 строк + 3 plurals (`expenses_*`, `recent_operations_*`, `tab_*`, `cashback_widget_*`, `overview_beta_*`, `transactions_count_percent`) в ресурсы фичи
- [x] 6j.3 `Dashboard` принимает `privacyHideEnabled`/`privacyHidden` из `NavGraph` (маска — `enabled && hidden`, как раньше); `OverviewBetaScreen` принимает готовый `masked` (историческое поведение — только `privacyHideEnabled`)
- [x] 6j.4 Финальная чистка `app/src/main/res/values{,-en}/strings.xml`: остались `app_name` и `loading`; удалён неиспользуемый `cashback_add` и все осиротевшие комментарии-секции
- [x] 6j.5 `./gradlew :feature:overview:assembleDebug` + `:app:assembleDebug` + `testDebugUnitTest` (479/0) + `:app:assembleDebugAndroidTest` — успешно

## 7. Cleanup & verify
- [x] 7.1 Убрать пустые пакеты в `:app`
- [x] 7.2 `:app` оставить только точку входа + NavGraph — в `:app` остались `MarleApplication`, `MainActivity`, `MarleApp`, `navigation/NavGraph`, `ui/components/SplashScreen`, `ComponentPreview`; `screens/`, `viewmodels/`, `utils/`, `data/`, `di/`, `notifications/`, `ui/{theme,tokens}` удалены
- [x] 7.3 `./gradlew testDebugUnitTest` — успешно
- [x] 7.4 Зафиксировать в `docs/history.md`
