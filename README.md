# marle

Личное приложение для учёта доходов и расходов на Android. Полностью офлайн: без аккаунтов, без сети, данные лежат в локальной базе Room.

## Возможности

- **Операции** — доходы и расходы с категорией, датой, заметкой и мерчантом; история с фильтрами и поиском.
- **Категории** — свои и предустановленные, с иконкой, цветом или фото.
- **Цели** — накопления с целевой суммой, сроком и взносами; прогресс считается по операциям.
- **Задачи** — бэклог, «в работе», выполненные.
- **Кешбэк** — банки и категории кешбэка с процентами; на дашборде — самая выгодная категория.
- **Обзор** — суммы за период, доходы/расходы, последние операции, активные задачи.
- **Приватность** — скрытие сумм по тумблеру и автоматически, когда телефон лежит экраном вниз.
- **Бэкап** — экспорт и импорт CSV, JSON и XLSX, ZIP с фотографиями; восстановление одной транзакцией.
- **Настройки** — тема, язык (ru/en), валюта, напоминания о бэкапе и простоях.

## Стек

Kotlin, Jetpack Compose, Material 3, Room, Hilt, Coroutines и Flow, Navigation Compose, WorkManager.
`minSdk 26`, `targetSdk 37`, JVM 11. Сборка: Gradle 9.7.1, AGP 9.3.3, Kotlin 2.4.20.

## Архитектура

15 модулей: `:app` (composition root) → `:feature:*` (экраны и ViewModel фич) → `:core:*` (общие слои).

```
app                 точка входа, навигация, тема
core/common         утилиты и форматирование денег, события
core/data           Room, репозитории, миграции
core/designsystem   токены, типографика, тени
core/ui             компоненты Compose, навигационные маршруты
core/presentation   ViewModel'и, общие для нескольких фич
feature/*           backup, cashback, categories, goals, overview,
                    reminders, settings, tasks, transactions
```

Правила зависимостей между слоями описаны в [`docs/architecture/module-boundaries.md`](docs/architecture/module-boundaries.md) и проверяются задачей `checkModuleBoundaries`.

## Сборка

```bash
./gradlew assembleDebug            # APK
./gradlew installDebug             # установка на подключённое устройство
```

Нужен JDK 21 и Android SDK с платформой 37. `local.properties` с путём к SDK не коммитится.

## Тесты

```bash
./gradlew testDebugUnitTest        # JUnit4 + Kotest, Turbine, MockK
./gradlew connectedDebugAndroidTest   # нужен эмулятор или устройство
./gradlew lintDebug
```

Инструментальные тесты рассчитаны на образ **API 36**: на API 37 Espresso 3.7.0 падает с `NoSuchMethodException: InputManager.getInstance` — ограничение стенда, не кода.

## Документация

| Что | Где |
|---|---|
| Архитектурные решения (ADR) | [`adr/`](adr/README.md) |
| Карта архитектуры и границы модулей | [`docs/architecture.md`](docs/architecture.md) |
| Продуктовые требования к фичам | [`docs/prd/`](docs/prd/README.md) |
| Дизайн-система | [`docs/design-system/README.md`](docs/design-system/README.md) |
| Спеки экранов | [`docs/ui/README.md`](docs/ui/README.md) |
| Открытые пункты и техдолг | [`docs/backlog.md`](docs/backlog.md) |
| Лог изменений | [`docs/history.md`](docs/history.md) |
| Правила работы с кодом | [`docs/safe-fix.md`](docs/safe-fix.md), [`AGENTS.md`](AGENTS.md) |

## Лицензия

MIT — см. [`LICENSE`](LICENSE).
