# Splash-лоадер «4 точки» на старте приложения

Дата: 2026-09-12  
Статус: approved (design)

## Проблема

При старте приложения системный splash (API 31+) показывает иконку лаунчера — «странное лого», не связанное с дизайном. Затем NavGraph рендерит Dashboard, который держит `LoadingBlock` (материальный спиннер), пока из Room не придут первые данные (`monthSummaryList == null`, `Dashboard.kt:164`).

Цель: заменить стартовое «лого» на анимированный лоадер «4 точки» из `loading.svg`, тема-зависимый (цвета из `FinanceTheme.colors`), показываемый до готовности первых данных дашборда.

## Источник

`loading.svg` (120×120): пилюля-фон со скруглением, внутри 4 точки (r=6, отступы x=4/16/28/40 в SVG-координатах), волна бежит слева направо. Анимация: каждая точка последовательно пульсирует — подъём по Y и scale до ~1.5, период цикла 1.432268s, потерян stagger 20% между точками. Цвета SVG: фон `#F7F7F7`, точки `#D7D9DE`, активная `#1052F9`.

## Требования

1. При старте `MainActivity` показывается полноэкранный Compose-splash с лоадером «4 точки».
2. Скрытие — когда готовы первые данные дашборда (`FinanceViewModel.allMonthsData` → `monthSummaryList != null`), но не ранее 600 мс от показа (защита от мерцания при мгновенном старте).
3. Переход при скрытии — плавный fade.
4. Цвета из токенов темы (`FinanceTheme.colors`), чтобы лоадер адаптировался к тёмной/светлой теме:
   - фон сплasha / фон-пилюля = `backgroundSurface02` (Background 02 по спецификации проекта);
   - пассивные точки = `textSoft` (в покое), активная = `brandDefault`.
5. Ровно один полный цикл волны заметен пользователю (обеспечивается п.2).
6. Системный splash (API 31+): не должен показывать лаунчер-иконку; на старте — чистый фоновый цвет на долю секунды, затем Compose-splash с точками.
7. Новая зависимость не подключается.
8. `LoadingBlock` в остальных экранах не меняется (вне скоупа).

## Архитектура

### Новые файлы

1. `ui/components/LoaderDots.kt`
   - Stateless-компонент `LoaderDots(size: Dp)`.
   - Одна `rememberInfiniteTransition`, период 1432 мс.
   - 4 точки в `Row` с `Arrangement.SpaceBetween` (позиции x эквивалентны 10/30/50/70% ширины — то же соотношение, что 4/16/28/40 из 48-пиксельной линейки SVG).
   - Каждая точка: `Box`-круг, `graphicsLayer` с `translationY` (подъём вверх на долю размера) и `scale` (до 1.5f), stagger 20% периода между точками.
   - Цвета: активная — `brandDefault`, пассивные — `textSoft` (при желании с прозрачностью в покое).

2. `ui/components/SplashScreen.kt`
   - `SplashScreen(modifier: Modifier = Modifier, content: @Composable () -> Unit)`.
   - Полноэкранный `Box` с `background(FinanceTheme.colors.backgroundSurface02)`, по центру `LoaderDots`.
   - Семантика: `contentDescription` «Загрузка» + `liveRegion = Polite` (принцип из `LoadingBlock`).

### Изменяемые файлы

3. `MainActivity.kt`
   - Принять флаг готовности: собирать `allMonthsData` из `FinanceViewModel` (`collectAsStateWithLifecycle`), готовность = `monthSummaryList != null`.
   - Держать состояние показа сплasha: `var splashVisible by remember { mutableStateOf(true) }`.
   - Логика скрытия: `LaunchedEffect(ready)` — если `ready`, задержать до `minShowTimeMillis` (600 мс) от старта, затем fade-выход сплasha.
   - Композиция: `Box { FinanceTrackerApp(...); if (splashVisible) SplashScreen(modifier = Modifier.fillMaxSize()) }` + AnimatedVisibility для fade.
   - Внимание: `FinanceViewModel` уже создаётся в `MainActivity.setContent` — от него же брать данные, никакого второго экземпляра.

4. `res/values/themes.xml` + новый `res/values-v31/themes.xml`
   - В `values/themes.xml` остаётся базовый `Theme.FinanceTrackerCompose` (`android:Theme.Material.Light.NoActionBar`) — для API < 31.
   - В новом `values-v31/themes.xml`: стиль `Theme.FinanceTrackerCompose` с тем же именем, наследует `android:Theme.Material.Light.NoActionBar` + атрибуты: `windowSplashScreenBackground` = фон-цвет старта, `windowSplashScreenAnimatedIcon` = прозрачный vector (пустой), `postSplashScreenTheme` = `@style/Theme.FinanceTrackerCompose`.
   - Значение фонового цвета — статичный ресурс `res/values/colors.xml` (например, `splash_background`), не зависящий от темы в первом приближении; на 31+ переключение темы до Compose недоступно, фон нейтральный.

### Поток данных

```
Room → FinanceViewModel.allMonthsData → monthSummaryList (null до первого эмита)
   → MainActivity: ready = monthSummaryList != null
   → SplashScreen скрывается (min 600 мс показа, fade)
   → NavGraph → Overview → Dashboard (данные уже готовы, LoadingBlock не виден)
```

## Реализация лоадера (соответствие SVG)

- Период: `1432L` мс (`1.432268s`).
- Stagger между точками: `0.20f` от периода (SVG stagger 20%, согласно `kf_Dot_*`).
- Волна (одна точка): подъём (Y) до пика и возврат; `scale` 1→1.5→1; тайминг аппроксимирован от SVG (кубическая bezier), точная кривая в Compose не воспроизводится 1-в-1 — допустимо, т.к. общий силуэт (бегущая волна) сохраняется.
- 4 точки одинакового дисплея; активная цветом `brandDefault`, пассивные `textSoft`.

## Тестирование

- `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest` — BUILD SUCCESSFUL, 151 тест / 0 failures (все живые тесты проходят; новых unit-тестов не планируется — компонент визуальный).
- Ручная проверка (пользователь):
  1. Запуск на API 26–30: вместо системного «белого» окна — Compose-splash с точками сразу, потом данные.
  2. Запуск на API 31+: системный splash — пустой цвет (без иконки), затем Compose-splash с точками.
  3. Тёмная и светлая темы: точки `brandDefault`/`textSoft` видны, фон подходит.
  4. Холодный старт с большими данными: лоадер крутится до готовности; пустая БД: точки видны минимум 600 мс, без мерцания.

## Границы и риски

- Не трогается `LoadingBlock` на других экранах.
- Не добавляются зависимости.
- Риск: тёмная/светлая тема не влияет на системный splash на API 31+ (первый кадр) — фон фиксированный; минимально (доля секунды), приемлемо.
- Риск: `allMonthsData` уже собирается в Dashboard и не «расходуется» от повторного коллекта (StateFlow) — безопасно коллектить повторно в MainActivity.
- Риск: сплasha скрытие по готовности потребует не вызвать преждевременный скролл/анимацию в Dashboard (см. ниже).

## Эдж-кейсы

- Пустая БД (первый запуск): `monthSummaryList` приходит `emptyList()` не-null → готовность true быстро → min 600 мс удерживает сплash.
- `allMonthsData` коллектится и в Dashboard, и в MainActivity — оба skонусом на `StateFlow`, коллект с `collectAsStateWithLifecycle` не ломает воспроизведение.
- Ориентация/восстановление: сплash показывается только при первом показе; saveable-состояние не требуется.

## Критерии завершения

- [ ] Сплash виден на старте в обеих темах и на API 26+.
- [ ] Скрытие ≤ 600 мс мин, при готовности данных.
- [ ] Системный splash на API 31+ без лаунчер-иконки.
- [ ] `compileDebugKotlin` BUILD SUCCESSFUL, `testDebugUnitTest` 151/0.