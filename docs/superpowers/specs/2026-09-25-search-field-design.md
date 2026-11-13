# Дизайн: собственное search-поле (AppTextField в NavBarSearch) + переименование приложения

Дата: 2026-09-25
Статус: утверждён (brainstorming, секции 1–3)

> Заменено спекой `2026-11-13-inputs-design.md`: поле поиска приведено к компоненту
> дизайн-системы `inputSearch` — 48 dp, заливка `neutralMuted`, r16, текст `h5`, без тени.

## Контекст и проблема

Две независимые задачи из backlog 9.2 и пользовательского запроса:

1. **Search-поле.** `NavBarSearch.kt:34` использует raw `BasicTextField` (h5-стиль, ручной
   placeholder) — не соответствует дизайн-системе после появления `AppTextField`
   (плавающая метка, состояния, иконки, очистка). Последняя raw точка в шапке поиска.
2. **Название приложения.** `app_name = "FinanceTrackerCompose"` — техническое; пользователь
   хочет «marle» (строчные).

## Решения (утверждены в brainstorming)

### Search-поле

- `NavBarSearch` переиспользует `AppTextField` (variant `UNDERLINE`) в `title`-слоте `TopAppBar`.
- Компонент: плавающая метка (`label` = текст поиска), ведущая иконка `SearchIcon()` слева,
  `isClearable = true` (крестик при непустом запросе), `keyboardOptions = ImeAction.Done`.
- Автофокус сохраняется: `focusRequester` вешается на `modifier` `AppTextField`
  (`FocusRequester.requestFocus()` находит focusable-цель внутри).
- Остальное без изменений: back-иконка, фон `backgroundSurface02`, `windowInsets`,
  сигнатура `NavBarSearch(query, onQueryChange, onBack, modifier, focusRequester)`.
- Caller `SearchScreen.kt:121-128` — правка минимальна: убрать аргумент
  `placeholder = stringResource(R.string.search_placeholder)` (метку несёт `AppTextField`,
  строку `search_placeholder` используем как `label` внутри `NavBarSearch`).

**Замечание:** `AppTextField.leadingIcon` отрисовывается в боксе `CenterStart` с
`padding(start = 8.dp)` — совпадает с текущим позиционированием иконки; новых строк не нужно.

### Переименование

- `values/strings.xml` + `values-en/strings.xml`: `app_name` → `marle` (паритет 168=168
  сохраняется; перевод имени не требуется).
- Манифест не трогаем: 5 ссылок `@string/app_name` (application + 4 activity-alias
  launcher-иконок) уже указывают на строку — имя меняется автоматически.
- Брендинг уровня кода/пакета не меняется (это переименование названия, не рефактор пакетов).

## Затрагиваемые файлы

- Modify: `ui/components/NavBarSearch.kt` (title-слот → `AppTextField`, `placeholder`-параметр удалён)
- Modify: `res/values/strings.xml`, `res/values-en/strings.xml` (`app_name` → `marle`)
- Modify: `screens/SearchScreen.kt` (убрать аргумент `placeholder`)

## Проверка

- `compileDebugKotlin` — BUILD SUCCESSFUL.
- `testDebugUnitTest` — BUILD SUCCESSFUL (правки UI + строки, unit-тесты затронуты не будут).
- Устройство: экран Поиск — поле с плавающей меткой (поиск), лупой слева, крестиком очистки
  при вводе, автофокус и клавиатура по входу; значок приложения/ярлык — «marle».

## Вне объёма

- Календарь `AppDatePicker` — отдельная спека `docs/superpowers/specs/2026-09-25-app-datepicker-design.md`,
  отложена.
- Использование `AppTextField` в других TopAppBar (фильтры, заголовки экранов) — не включено
  (нет продуктозапроса).