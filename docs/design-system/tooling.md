# Инструменты и обновление токенов

## Откуда брать значения

MCP `figma-console`, файл Figma **Palka UI**. Сервер — `npx figma-console-mcp`
(проект `opencode.json`), чтение переменных идёт через Desktop Bridge plugin,
подключённый к открытому файлу.

```
figma_get_variables()                 → коллекции, режимы, значения токенов
figma_get_styles()                    → текстовые стили, эффекты, заливки, сетки
figma_get_component()                 → свойства и спецификация компонента
figma_get_component_for_development() → дерево с boundVariables и токенами
figma_take_screenshot()               → визуальная проверка состояния
```

`figma_get_design_system_kit` — один вызов вместо трёх, если нужен весь набор
(токены + стили + компоненты). Для точечного обновления лучше отдельные инструменты:
ответ kit большой.

В figma-console v2 инструменты грузятся наборами (`toolsets`), а `figma-console-mcp@latest`
(2.5.1) не подключается к текущей сборке OpenCode — `mcp connect failed: Method not found`.
Поэтому версия закреплена на `1.46.0`. Перед обновлением проверить подключение и при
необходимости включить набор через `figma_enable_toolsets`. Токен `FIGMA_ACCESS_TOKEN`
нужен для REST-фолбэка; чтение через Desktop Bridge работает и без него.

Если инструмент отвечает, что Desktop Bridge не подключён — открыть файл в Figma
Desktop и запустить плагин; уже полученные значения не терять, дожать после
переподключения.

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
