# План: настройка валюты отображения

Спека: см. обсуждение. Валюта влияет только на обозначение сумм, конвертации нет.

## Решения
- Фиксированный список: RUB, USD, EUR, KZT, UAH, GBP, JPY. Дефолт — RUB.
- Правило символа: после числа с пробелом — ₽, ₸, ₴; перед числом без пробела — $, €, £, ¥.
- Прокидка через `LocalCurrency` (staticCompositionLocalOf), провайдер — `MainActivity`.
- Экран выбора — по образцу `LanguageScreen`; данные — в `SettingsViewModel`.

## Чеклист
- [x] `utils/Currency.kt` — enum + `LocalCurrency`
- [x] `utils/FormatUtils.kt` — `formatMoney(..., currency: Currency)`
- [x] `data/UserPreferencesRepository.kt` — ключ `currency`, `Flow`, `setCurrency`
- [x] `viewmodels/SettingsViewModel.kt` — `currency`, `setCurrency`
- [x] `MainActivity.kt` — провайдить `LocalCurrency`
- [x] `screens/CurrencyScreen.kt` — новый экран + `@Preview`
- [x] `navigation/Screen.kt` — маршрут `currency`
- [x] `navigation/NavGraph.kt` — ветка
- [x] `screens/SettingsScreen.kt` — строка в «Основных»
- [x] call-site'ы: Dashboard, CategoryTransactionsScreen, GoalTransactionsScreen, GoalProgressCell, SwipeTransactionRow
- [x] строки ru/en
- [x] тесты: FormatUtilsTest, UserPreferencesRepositoryTest
- [x] `./gradlew testDebugUnitTest` (342/0), `connectedDebugAndroidTest` (63/0)
- [x] запись в `docs/history.md`

## Итог
Реализовано 2026-10-06. Отдельный `CurrencyViewModel` не вводился — данные в `SettingsViewModel`.