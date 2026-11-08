# Инструменты и обновление токенов

## Откуда брать значения

MCP `figma-bridge`, файл Figma **Palka UI**.

```
list_files()                  → fileKey (меняется: файл не сохранён, ключ вида unsaved-…)
get_variable_defs(fileKey)    → все 4 коллекции, значения по режимам
get_styles(fileKey)           → текстовые стили, эффекты, заливки, сетки
get_node(fileKey, nodeId)     → геометрия, паддинги, заливки конкретного узла
```

Цвета приходят как `{r,g,b,a}` в 0…1 — в hex переводить `round(x*255)`.
Семантика приходит как `VARIABLE_ALIAS` на `simple/*`; разворачивать по id.
Узлы (`get_node`) **не отдают** `boundVariables` — привязку определять по значению
и по режиму, а не по API.

Если `get_variable_defs` падает с `Unable to establish connection to Figma` — плагин
отвалился, значения уже полученные не терять, дожать после переподключения.

## Порядок обновления

1. Figma → этот справочник → Kotlin.
2. Значения в `docs/design-system/foundations/*` и в `theme/*.kt` должны совпадать
   буквально. Расхождение — баг, а не «примерно так».
3. Изменил токен — проверь тёмную тему. Половина токенов имеет разные значения по режимам.

## Соответствие Kotlin ↔ Figma

- Имена Kotlin **не** переименовываются под Figma. Таблица соответствия — в
  [foundations/colors.md](foundations/colors.md) и
  [foundations/typography.md](foundations/typography.md).
- `elements/*` в Figma = `text*` в Kotlin (`elements/muted` → `textMuted`).
- Примитивы `simple/*` в фичах запрещены: только `FinanceTheme.colors.*`,
  `Spacing.*`, `Radius.*`, `FinanceTypography.*`.

## Проверки

| Что | Команда |
|---|---|
| Компиляция ДС | `./gradlew :core:designsystem:compileDebugKotlin` |
| Unit-тесты | `./gradlew testDebugUnitTest` |
| Границы модулей | `./gradlew checkModuleBoundaries` |
| Визуал | эмулятор, обе темы, главный экран |

`JAVA_HOME` в этом окружении не задан; JDK лежит в
`C:\Program Files\Android\Android Studio1\jbr`.

## Как добавить токен

1. Токен появляется в Figma (переменная или стиль), а не в коде.
2. Строка в нужной таблице справочника.
3. Поле в `SemanticColors` / `FinanceTypography` / `Spacing` + значение в
   `LightTheme` и `DarkTheme`.
4. Никаких дефолтов «на всякий случай»: у каждого поля значение в обеих темах.
