# OverviewTopBar

Верхняя панель главного экрана: аватар, заголовок по центру, уведомления.

Файл: `feature/overview/.../components/OverviewTopBar.kt`
Figma: `navBar`, `7087:37739` (внутри `7081:37379`).

## Анатомия

| Элемент | Размер | Отступы |
|---|---|---|
| Контейнер | высота 48 + inset статус-бара | горизонтальный padding 8 |
| Аватар | 40, круг | левый тач-таргет 48 |
| Заголовок | по центру, `fillMaxWidth` | горизонтальный padding 56 (не заезжает под иконки) |
| Уведомления | иконка 24 | правый тач-таргет 48 |

Аватар — общий `Avatar` без имени: `neutralMuted` + иконка `Person` цветом
`textDefault`. Иконка уведомлений — `Icons.Rounded.Notifications`,
`contentDescription` из `settings_notifications`.

## Токены

| Роль | Токен |
|---|---|
| Фон текста и иконок | `textDefault` |
| Фон аватара | `neutralMuted` |
| Заголовок | `FinanceTypography.h5` (16/24 SemiBold) |
| Размер аватара | 40.dp |
| Тач-таргет | 48.dp |

## Состояния

| Состояние | Поведение |
|---|---|
| Default | Аватар, «Профиль», колокольчик |
| Pressed | Ripple внутри тач-таргета 48 (аватар и иконка) |
| Disabled | Не предусмотрено: обе кнопки всегда доступны |
| Selected | Не применимо |
| Empty | Не применимо: заголовок передаёт экран |
| Loading | Скелетона нет: панель статична |

## Использование

```kotlin
OverviewTopBar(
    title = stringResource(R.string.overview_profile),
    onProfileClick = { navController.navigate(Screen.Settings.route) },
    onNotificationsClick = { navController.navigate(Screen.Reminders.route) }
)
```

Входит в `Scaffold.topBar`; `Scaffold` при этом обязан иметь
`contentWindowInsets = WindowInsets(0, 0, 0, 0)`, иначе статус-бар посчитается дважды.
