# Группировка экрана «Настройки» по макету settings.svg

Дата: 2026-09-24

## Context & Problem

Пользователь прислал макет `C:\Users\User\Desktop\settings.svg` и попросил «как тебе экран настроек». По итогам обсуждения (см. ниже) принято: макет — **стилевой референс**, а не жёсткий шаблон. Из него берём:

1. **Группировку** настроек в разделы с собственными заголовками.
2. **Компоновку строки-тумблера**: слева текст (заголовок + подпись), справа Switch.
3. **Общий заголовок экрана** (шапка «Настройки» как сейчас).

Сознательно НЕ берём:

- верхнюю «пилюлю»-сегмент-контрол (y162–210 макета) — по решению пользователя «он нам на настройках не нужен»;
- круглые 14px «пули»-иконки строк — это текстовые глифы макета (буквы «О»), не настоящие иконки; в приложении используем штатные `AppIcon24` в нейтральном кружке 40dp;
- back-arrow и статус «слоённого» экрана — «Настройки» остаются нижним табом без кнопки «назад».

## Current Behavior

`SettingsScreen.kt` — таб: `Scaffold` + `CustomNavigationBar("Настройки")` + `LazyColumn` из **7 отдельных `ActionCard`** (каждый — своя карточка с квадратным бейджем 48dp):

| # | Действие | Поведение |
|---|---|---|
| 1 | Бэкап | → Backup |
| 2 | Категории | → Categories |
| 3 | Тема | → Theme |
| 4 | Язык | → Language |
| 5 | Уведомления | → Reminders |
| 6 | О приложении | → About |
| 7 | Скрывать суммы (тумблер) | Switch в `trailing` |

Проблема: 7 плоских карточек без смысловой группировки; тумблер приватности — одна из равноправных карточек; макет предлагает сгруппированную структуру «карточка = раздел с заголовком-строкой и вложенными строками».

## Goals / Non-Goals

**Goals:**
- Сгруппировать все настройки в 3 раздела: «Общие», «Данные», «Прочее».
- Заголовок раздела — первая строка внутри карточки (по макету, решение пользователя).
- Единый нейтральный стиль бейджей строк (без цветовой кодировки разделов).
- Тумблер «Скрывать суммы» — строка с Switch справа, без chevron.
- Поведение (навигация, VM, данные) — без изменений.

**Non-Goals:**
- Не переносим «Настройки» из нижнего бара.
- Не добавляем новых настроек или переключателей сверх существующих.
- Не меняем дизайн-токены, шрифты, навигацию.

## Proposed Solution

### Экранная структура

```text
Scaffold
 └─ CustomNavigationBar("Настройки")        ← общий заголовок (как сейчас)
 └─ LazyColumn (contentPadding md, вертикальный отступ sm)
     ├─ Card «Общие»
     │   ├─ заголовок-строка: «Общие» (label1_strong, textDefault, без иконки, некликабельно)
     │   ├─ строка: Тема · Светлая, тёмная или системная        >  → Theme
     │   ├─ строка: Язык · Русский, английский или системный    >  → Language
     │   └─ строка: Скрывать суммы · <существ. подпись>   [Switch] (без >)
     ├─ Card «Данные»
     │   ├─ заголовок-строка: «Данные»
     │   ├─ строка: Бэкап · Экспорт и импорт данных            >  → Backup
     │   └─ строка: Категории · Управление категориями         >  → Categories
     └─ Card «Прочее»
         ├─ заголовок-строка: «Прочее»
         ├─ строка: Уведомления · Напоминания о записях и бекапе  >  → Reminders
         └─ строка: О приложении · Версия, лицензия, данные    >  → About
```

### Новый компонент `ui/components/SettingsGroupCard.kt`

Stateless, слот-API (заголовок + произвольные строки). По мотивам `ActionCard`, с учётом отличий.

```kotlin
@Composable
fun SettingsGroupCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card( // как в ActionCard: backgroundSurface01, Radius.lg, elevation xsmall
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = FinanceTheme.colors.backgroundSurface01
        ),
        elevation = CardDefaults.cardElevation(FinanceTheme.elevations.xsmall)
    ) {
        Column(Modifier.padding(vertical = Spacing.sm)) {
            // заголовок-строка: padding(start=md, end=md), label1_strong/textDefault, некликабельно
            Text(
                text = title,
                style = FinanceTypography.label1_strong,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.padding(horizontal = Spacing.md)
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            content()
        }
    }
}
```

### Строка `SettingsRow` (в том же файле)

```kotlin
@Composable
fun SettingsRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
    showChevron: Boolean = true
)
```

- **Бейдж**: квадрат 48dp со скруглением `RoundedCornerShape(Radius.lg)` (как в `UniversalCell`/категориях), фон `neutralMuted`, внутри `AppIcon24(tint = neutralDefault)`. **Единый нейтральный стиль** для всех строк (решение пользователя; цветовая кодировка не применяется).
- Текст: `label1`/`textDefault` (title) + `caption`/`textSoft` (subtitle), как в `ActionCard`.
- Справа: `trailing` (если задан) + chevron `KeyboardArrowRight` только при `showChevron`.
- Чего НЕТ: разделителей между строками (решение пользователя), зазоры только `Spacing.sm`.
- `onClick` обязателен для рядовых строк; заголовок-строка — некликабельный `Text`.

### `SettingsScreen.kt`

`SettingsScreenContent` переписывается на 3 `SettingsGroupCard` (больше не использует 7 `ActionCard`). Прокидывание состояния/колбеков не меняется: `privacyHideEnabled` + `onPrivacyHideToggle` как сейчас; `navController` для переходов. Обёртка `SettingsScreen` и `SettingsViewModel` — без изменений.

### Строки `res/values*/strings.xml`

Новые ключи (RU + EN), parity: настоящее RU — 165 → **168**; EN — 165 → **168**:

| Ключ | RU | EN |
|---|---|---|
| `settings_group_general` | Общие | General |
| `settings_group_data` | Данные | Data |
| `settings_group_misc` | Прочее | Other |

(Последний — по прямому решению пользователя: раздел 3 назван «Прочее», т.к. «О приложении» дублировал бы название строки.)

## Considered Alternatives

- **A. Только перегруппировка через существующий `ActionCard`** (3 карточки-группы с подписями над ними) — минимум кода, ноль новых компонентов, но не передаёт макет: нет заголовка-строки внутри карточки и склейки строк в одной карточке. Отклонено: пользователь подтвердил карточку-группу с заголовком внутри.
- **C. Полная копия макета** (14px «пули», пилюля-сегмент, back-arrow) — нарушает дизайн-систему проекта (24dp-кратность иконок) и навигацию; пилюлю и back пользователь явно исключил. Отклонено.
- Заголовки групп как отдельные подписи НАД карточками — отклонено пользователем: «как в макете», т.е. заголовок-строка внутри карточки.

## Risks

- **Визуальная регрессия чтения**: цветовая кодировка бейджей (brandMuted/infoMuted/successMuted/extraMuted) исчезает — все кружки станут `neutralMuted`. Это согласовано с пользователем (единый нейтральный кружок).
- Строки изменятся в размере: 48dp квадрат → 40dp круг; контент строки тот же. Превью/тесты только проверяют компиляцию.
- **Строковые ресурсы**: 3 имени групп — семантика специфична для экрана; отдельных unit-тестов на них нет.
- Итоговый `testDebugUnitTest` не должен падать (не трогаем логику); `compileDebugKotlin` — успешный. Параллельность gradle-задач недопустима (гейт CWD), запускать последовательно.
- `SettingsScreenPreview` обновляется на новые компоненты, `navController` — `rememberNavController()` (как сейчас).

## Implementation Plan

1. Добавить строки `settings_group_general/data/misc` в `values/strings.xml` и `values-en/strings.xml` (+3 RU, +3 EN; parity 168=168).
2. Создать `ui/components/SettingsGroupCard.kt`: `SettingsGroupCard` + `SettingsRow` + `@Preview` (один превью с заголовком и строкой с тумблером).
3. Переписать `SettingsScreen.kt::SettingsScreenContent` (3 карточки-группы; удалить 7 ActionCard и неиспользуемые импорты иконок/`AppIcon24` при необходимости).
4. Прогнать `compileDebugKotlin`, затем отдельно `testDebugUnitTest` (ожидаем 259/0), `compileDebugAndroidTestKotlin`.
5. Обновить `docs/history.md` и `.superpowers/sdd/progress.md`; закоммитить спеки отдельно (`docs:`), реализацию отдельно (`refactor:`).

## Acceptance Criteria

- Экран «Настройки» (таб) показывает 3 карточки-группы «Общие», «Данные», «Прочее»; внутри каждой — заголовок-строка и рядовые строки.
- Все 6 переходов работают как раньше (Backup, Categories, Theme, Language, Reminders, About).
- Тумблер «Скрывать суммы» — строка с Switch справа, без chevron; переключение работает (privacyHideEnabled).
- Бейджи строк — единый нейтральный кружок (neutralMuted + AppIcon24 neutralDefault); никаких цветных.
- Разделителей между строками нет.
- Parity строк 168=168; `testDebugUnitTest` 259/0; `compileDebugKotlin` SUCCESS.