# Дизайн: динамический логотип приложения (sad / norm / happy)

Дата: 2026-09-11
Статус: утверждён (brainstorming)
Backlog: 9.9 «Иконка приложения по финансовому состоянию (как Duolingo)»

## Контекст и проблема

Приложение имеет статическую adaptive-иконку (зелёный фон + зайчик). Пользователь
хочет, как у Duolingo: иконка на рабочем столе меняется по финансовой ситуации
текущего месяца. Разработано 3 изображения-сцены (1024×1024, сплошной квадрат без
прозрачности): `happy.png` / `norm.png` / `sad.png` (на рабочем столе разработчика).

## Решения (утверждены в brainstorming)

- **Состояний 3**, правило по дельте текущего месяца
  `delta = income − expense`:
  - `delta < 0` → **sad**
  - `0 ≤ delta ≤ 15000` → **norm**
  - `delta > 15000` → **happy**
  (ровно `0` и ровно `15000` → norm).
- **База manifest** = happy (свежая установка). Старую зелёную иконку удаляем.
  При первом запуске и без данных `delta = 0` → логика переключит на norm
  (manifest — только точка старта, runtime победит).
- **Техника переключения** — Duolingo-паттерн: три `activity-alias` на
  `MainActivity`, у каждого свой launcher-intent-filter и своя иконка; включён
  ровно один. Переключение — `PackageManager.setComponentEnabledSetting`
  (`COMPONENT_ENABLED_STATE_ENABLED` целевому, `DISABLED` остальным,
  `DONT_KILL_APP`).
- **Иконки** — adaptive icon (minSdk 26, legacy не нужен): PNG-сцена как
  `<background>` (маска обрезает края кадра, центр виден). `<foreground>` —
  прозрачный/отсутствует.
- **Источник дельты** — существующий `TransactionRepository.getPeriodSummary(
  start, end, INCOME, EXPENSE)` → `Flow<PeriodSummaryDto(income, expense)>`,
  границы месяца — `DateUtils.startOfCurrentMonth()/endOfCurrentMonth()`.
- **Точка переключения** — `MainActivity` (единственная activity, `@AndroidEntryPoint`):
  `lifecycleScope` + `repeatOnLifecycle(STARTED)`, `collect` флоу → дельта → маппер →
  переключение. Флоу реактивен: правка транзакций в течение сессии меняет иконку;
  каждый запуск/`ON_START` пересчитывает границы месяца.
- **Тестируемость** — чистый маппер `LauncherIconState.fromDelta(delta)`
  (без Android-зависимостей), unit-тесты по границам.

### Допущения
- Offline-приложение: фоновых обновлений иконки нет — иконка обновляется при
  каждом запуске и при изменении данных в запущенном приложении (как Duolingo).
- Задержки/кэширование иконки лаунчером (особенно API 33+) не чиним — это
  платформенное ограничение.
- Иконки в ресурсы кладутся как `drawable-nodpi` (без плотностной перегенерации);
  adaptive-icon сам масштабирует под 108dp.
- Все имена алиасов жёстко согласованы между манифестом и контроллером.

## Блэст-зона

- `AndroidManifest.xml` — MainActivity без launcher-фильтра; 3 `activity-alias`.
- `res/drawable-nodpi/ic_launcher_{happy,norm,sad}.png` — новые (копии с рабочего стола).
- `res/mipmap-anydpi/ic_launcher.xml` / `ic_launcher_round.xml` — пересоздать под happy.
- `res/drawable/ic_launcher_background.xml`, `res/drawable/ic_launcher_foreground.png` — удалить.
- Новые `res/mipmap-anydpi/ic_launcher_{happy,norm,sad}.xml` — adaptive-обёртки.
- `MainActivity.kt` — inject `TransactionRepository`, lifecycle-коллекция, применение иконки.
- Новые: `utils/LauncherIconState.kt` (маппер + enum), `utils/LauncherIconController.kt`
  (работа с PackageManager), тест `LauncherIconStateTest`.

## Проверка

- `./gradlew testDebugUnitTest` — все unit-тесты зелёные (включая новые граничные).
- `./gradlew compileDebugKotlin` — BUILD SUCCESSFUL.
- `./gradlew assembleDebug` — манифест/ресурсы валидны.
- На устройстве: fresh install → happy; добавить расход → sad; добавить доход
  (delta>15000) → happy; вернуть delta∈[0;15000] → norm. Визуальная проверка — на
  устройстве (backlog 9.19-паттерн).