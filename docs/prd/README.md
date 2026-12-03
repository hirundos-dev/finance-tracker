# PRD

Продуктовая память проекта: что строим и зачем. Реализацию здесь не описываем —
для неё есть `docs/architecture.md`, `docs/design-system/` и код.

| Документ | Что | Статус |
|---|---|---|
| [product.md](product.md) | PRD приложения целиком | In progress |
| [app/cashback.md](app/cashback.md) | Кешбэк | In progress |
| [app/todo.md](app/todo.md) | Задачи | In progress |
| [app/settings.md](app/settings.md) | Настройки | In progress |

Новая фича: скопировать `_template.md` в `app/<фича>.md`, заполнить и добавить строку
в таблицу выше.

**Статусы:** `Draft` → `In progress` → `Done` (или `Dropped`).

**Правила**
- PRD — про намерение, а не про код: без миграций, классов и номеров строк.
- `Success` и `How` — проверяемые: по ним решаем, удалась фича или нет.
- После релиза PRD не удаляется: он объясняет, зачем фича существует.
- Идеи, которые не входят в текущую версию, — в раздел `Ideas backlog` этого PRD.
