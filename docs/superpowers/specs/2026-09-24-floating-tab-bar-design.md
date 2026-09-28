# Плавающая капсульная нижняя навигация (по спеке bs.tabBar.svg)

> **Устарело в части состава табов (2026-09-28).** Спека описывает 4 таба. Сам
> компонент (капсула, скругление 50%, тень, круглое «+») действующий, но
> сейчас таббар содержит 2 пункта — «Финансы» (Обзор) и «Настройки», а входы
> в «Историю» и «Цели» перенесены в шапку Обзора иконками. Описание четырёх
> табов не актуально. См. `docs/history.md`.

## Context & Problem

Текущая нижняя навигация — Material 3 `NavigationBar` высотой 96дп с FAB-заглушкой
(`ui/components/NavigationBarWithFab.kt`): 4 таба + «+»-пилюля, прижатая к табу
«История». Пользователь предоставил дизайн-спеку компонента (`C:\Users\User\Desktop\bs.tabBar.svg`,
лист-обзор — `tabbar.svg`):

- Плавающая белая капсула со скруглением 50%, обводка 1px `#E9EBEC`, мягкая тень
  (dy=8, blur=20, чёрный 10%). Зазор между капсулой и низом экрана.
- 4 равных таба (иконка + подпись). Выбранный таб — пилюля `#35373B`@8%
  (48×101.5), иконка `#43454B`, подпись `#35373B`; невыбранные — `#606B7E`.
- Иконки на всех табах в спеке — один и тот же placeholder-глиф (в приложении
  будут иконки экранов из `Screen`).

Решения, принятые на шторме (2026-09-24):

- **Объём:** только таб-бар; остальное из `tabbar.svg` (экраны-заглушки и пр.) — вне задачи.
- **Слоты:** 5 равных слотов в капсуле — `Обзор · История · [+] · Цели · Настройки`.
- **«+»:** прямо в капсуле (брендовая заливка, круглая форма 48дп, иконка `Add` 24дп
  `brandOnDefault`, без подписи), по центру между «История» и «Цели».
- **Палитра:** исходная нейтраль шкалы спеки маппится на семантические токены темы
  (поддержка светлой и тёмной темы — в спеке светлая).
- **Навигация и гейтинг `isMainScreen`** — как сейчас; сигнатура
  `MainNavigationBar(navController, onAddClick)` не меняется.

## Proposed Solution

### Внешний вид

| Параметр | Значение | Токен |
|---|---|---|
| Высота капсулы | 60дп | — |
| Отступ капсулы от краёв | 16дп по горизонтали | `Spacing.md` |
| Зазор снизу | 16дп | `Spacing.md` |
| Скругление капсулы | 50% (`RoundedCornerShape(percent = 50)`) | — |
| Фон капсулы | `backgroundSurface01` (light) / `backgroundSurface03` (dark) | `FinanceTheme.colors` |
| Обводка | 1дп `outlineSoft` | `FinanceTheme.colors` |
| Тень | `elevationShadow(ElevationLevel.LARGE)` (в тёмной теме тень отключена штатно) | `Theme.kt` |
| Слоты | 5 равных (`weight(1f)`) | — |

| Состояние | Иконка | Подпись | Пилюля |
|---|---|---|---|
| Выбран | `textDefault` | `textDefault`, `FinanceTypography.caption` | `neutralDefault.copy(alpha = 0.08f)`, скругление 50%, врезка по вертикали |
| Не выбран | `textMuted` | `textMuted` | — |

Иконки табов — 20дп; «+» — круг 48дп `brandDefault`, иконка `Add` 24дп
`brandOnDefault`, внутри своего слота по центру.

### Компонент

Новый файл `ui/components/FloatingTabBar.kt` (взамен `NavigationBarWithFab.kt`):

```kotlin
data class TabItem(
    val label: String,
    val icon: ImageVector
)

@Composable
fun FloatingTabBar(
    items: List<TabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onAddClick: () -> Unit
)
```

- Stateless: состояние (выбранный индекс) поднимается вверх — снаружи решается,
  какой индекс выбран; `MainNavigationBar` считает его по текущему роуту через чистую функцию.
- Каждый слот: `Column(icon + label)` либо круг «+» (последний слот — центр).
- Theming через `FinanceTheme.colors`, типографика — `FinanceTypography.caption`.

### Чистая функция `tabIndexForRoute`

```kotlin
fun tabIndexForRoute(currentRoute: String?, items: List<Screen>): Int
```

- Возвращает индекс экрана из `items`, у которого `route == currentRoute`, иначе `-1`.
- При `-1` пилюля не подсвечивается ни на одном табе (текущее поведение сохраняется).
- Вынесена как top-level в `FloatingTabBar.kt` — JVM-тестируема (без Compose).

### Wrapper и интеграция

- `MainNavigationBar(navController: NavController, onAddClick: () -> Unit)` — та же
  сигнатура; внутри строит `items` из `bottomNavItems =
  listOf(Screen.Overview, Screen.History, Screen.Goals, Screen.Settings)` с
  подписями из строк (переиспользование: `tab_overview`, `tab_history`, `goals_title`,
  `nav_settings`, `add`), `selectedIndex = tabIndexForRoute(currentRoute, bottomNavItems)`,
  `onSelect` — `navController.navigate(...)` с `popUpTo`/`launchSingleTop`/`restoreState` (как сейчас).
- `FinanceTrackerApp.kt` не меняется: вызов `MainNavigationBar(navController, onAddClick)`
  и гейтинг `isMainScreen` остаются как есть.
- `NavigationBarWithFab.kt` удаляется (больше нет ссылок — проверить grep по проекту).

### Preview

- Два `@Preview` (light + dark) на stateless-содержимом `FloatingTabBar(...)` с
  сэмпл-данными, один индекс выбран. Передаются статичные строки, без ViewModel,
  без NavController — по конвенции `@Preview` из AGENTS.md.

### Строки

Новых строк нет — только переиспользование существующих. Parity RU/EN 165=165 сохраняется.

### Тесты

- Юнит (JVM, чистые функции): `tabIndexForRoute` —
  точное совпадение роута → индекс; несовпадение/null → `-1`; роуты с параметрами
  (`edit_goal/{id}` и т.п.) → `-1` (MainNavigationBar всё равно не показывается на под-экранах).
- Проверка: `:app:compileDebugKotlin` + `:app:testDebugUnitTest`.

## Expected Outcomes

- Плавающая капсула 60дп по спеке: 4 навигационных таба + круглый «+» по центру,
  брендовая заливка; подсветка выбранного таба пилюлей; светлая и тёмная тема.
- Навигация между 4 главными экранами и переход по «+» не регрессируют;
  сигнатура и точки вызова не меняются.
- Ноль новых строк (разница RU/EN строк = 0), полный прогон тестов зелёный.

## Considered Alternatives

- **«+» как отдельный FAB, «пристыкованный» к капсуле/экрану** — отклонено: пользователь
  выбрал «+» прямо в капсуле, 5-й слот по центру.
- **«+» с подписью как обычный таб** — отклонено: выбрана круглая форма 48дп без подписи.
- **Случайный маппинг нейтралей #34373B/#606B7E напрямую** — отклонено: они переводятся
  в семантические токены (`neutralDefault`@8%, `textDefault`, `textMuted`), чтобы тема
  оставалась консистентной в light/dark.
- **Сохранить Material `NavigationBar` и просто ужимать высоту** — отклонено: не даёт
  плавающую капсулу с обводкой и круглой пилюлей.
- **Иконки без подписей** — отклонено: подписи есть в спеке и в текущей навигации.

## Risks & Trade-offs

- **Пилюля выбранного таба** — нейтраль @8% на подложке капсулы: контраст ниже, чем у
  Material-индикатора. Согласовано со спекой; проверить визуально в обеих темах.
- **Тень `elevationShadow(LARGE)`** — динамическая тень зависит от альфы цвета капсулы
  и темы; проверить, что в тёмной теме капсула не сливается с фоном.
- **`selectedIndex = -1`** на под-экранах — в `MainNavigationBar` не попадает (гейт
  `isMainScreen`), но для preview корректно обрабатывается (нет пилюли).
- **Удаление `NavigationBarWithFab.kt`** — убедиться по grep, что `NavigationBar`,
  `NavigationBarItem`, `NavigationBarItemDefaults` больше нигде не используются.
- **Выравнивание «+»** — круг 48дп по центру слота, без влияния на высоту капсулы.

## Implementation Plan

TDD, поэтапно (коммит после каждой проверенной части):

1. Юнит-тест `tabIndexForRoute` (красный) + реализация чистой функции (зелёный).
2. `FloatingTabBar.kt`: `TabItem` + stateless `FloatingTabBar` + wrapper
   `MainNavigationBar` + `tabIndexForRoute` + `@Preview` light/dark.
3. Удалить `NavigationBarWithFab.kt`; grep по `NavigationBar`-символам в проекте.
4. Проверка: `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, parity RU/EN 165=165.
5. `docs/history.md` + `docs/superpowers/specs` + commit.