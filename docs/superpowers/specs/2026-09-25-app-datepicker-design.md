# Дизайн: собственный календарь AppDatePicker (замена Material3 DatePicker)

Дата: 2026-09-25
Статус: **deferred** — спека утверждена (brainstorming), реализация отложена. См. `docs/backlog.md` 9.2.

## Контекст и проблема

`EditTransactionScreen.kt:234-275` использует Material3 `DatePicker` в `UniversalBottomSheet`
(календарь + Apply/Cancel) — последняя raw Material-точка после создания
`AppTextField`/`AppDateField` (backlog 9.2). Материаловский штатный календарь:
- не темизирован под `FinanceTheme` (свои Material-цвета/шрифты);
- не даёт настроек навигации (нет «возврата к текущему месяцу», приглушённые соседние дни);
- ограничение «только история» не настраивается;

Цель: собственный компонент `AppDatePicker` в дизайн-системе проекта (токены, типографика,
локализация RU/EN), оставить флоу `UniversalBottomSheet` + кнопки Apply/Cancel.

## Решения (утверждены в brainstorming)

- **Навигация** — заголовок месяца+год по центру, стрелки ‹ › по бокам (переключение месяца).
- **Ограничение дат** — тап разрешён только до сегодня включительно (прошлое + сегодня);
  будущие дни заблокированы (выглядят disabled). Ограничение фиксированное, не параметр.
- **Подтверждение** — кнопки Apply/Cancel сохраняются (как сейчас): тап по дню подсвечивает
  выбор, Apply подтверждает, Cancel закрывает.
- **Первый день недели** — по локали: RU → понедельник, EN → воскресенье.
- **Дни соседних месяцев** — показываются приглушёнными (`textMuted`), сетка всегда 6×7
  (стабильная высота). Тап по дню соседнего месяца выбирает его и переключает отображение
  на тот месяц.
- **«Сегодня»** — текущий день подсвечивается обводкой (кликабелен). Тап по заголовку
  «Май 2026» возвращает на текущий месяц.
- **Выбранный день** — заливка `brandDefault`/`brandOnDefault`; календарь открывается на
  месяце выбранной даты (`selectedDate`), не обязательно текущем.

## Архитектура

### Чистый генератор сетки `utils/CalendarMonth.kt` (не UI)

```kotlin
object CalendarMonth {
    // Ячейка сетки
    data class Day(
        val date: LocalDate,
        val isCurrentMonth: Boolean,   // false — день соседнего месяца
        val isToday: Boolean,
        val isSelected: Boolean,
        val isFuture: Boolean,
    )

    // Сетка 6×7 с днями по неделям; начало недели по локали (RU — Пн, EN — Вс)
    fun build(
        displayedMonth: YearMonth,
        selectedDate: LocalDate?,
        locale: Locale,
    ): List<List<Day>>

    // Заголовки дней недели (Пн..Вс / Mon..Sun) с учётом локали и первого дня недели
    fun weekdayHeaders(locale: Locale): List<String>
}
```

- Не зависит от Compose/контекста — unit-тестируется (bounds сетки 6×7, первый день недели
  по локали, `isFuture` против `today`, `isCurrentMonth`).
- `LocalDate` + `java.time` (в проекте уже используется).

### Компонент `ui/components/AppDatePicker.kt`

```kotlin
@Composable
fun AppDatePicker(
    initialSelectedDate: LocalDate?,   // месяц открытия и подсветка выбора
    onDateSelected: (LocalDate) -> Unit,  // тап по разрешённому дню (в т.ч. чужой месяц)
    modifier: Modifier = Modifier,
)
```

- Stateless по внешнему виду: токены `displayedYear` + `displayedMonth` — внутренние
  `rememberSaveable { mutableIntStateOf(...) }` (YearMonth инициализируется месяцем
  `initialSelectedDate` либо текущим; в Bundle хранятся два Int, не YearMonth).
- Структура:
  - Шапка: стрелка ‹ (disabled на прошлых месяцах нельзя опустить ниже разумного предела —
    нижняя граница отсутствует), заголовок `«Май 2026»` (tap-to-today), стрелка › (disabled,
    когда показан текущий месяц — дальше будущего не идём).
  - Сетка: строка заголовков дней недели (`weekdayHeaders`, `caption`, `textSoft`), затем
    `LazyColumn`/`Column` строк дней (7 ячеек в строке, равные ширины).
  - Ячейка дня: `Size(48.dp)` (тач-таргет), приглушённые соседние — `textMuted`; сегодня —
    обводка `1.dp` (`brandDefault`); выбранный — заливка `brandDefault`, текст `brandOnDefault`;
    будущее — disabled (`statePropsDisableText`), некликабельно. Цифры — `caption`.
- Семантика: заливка клетки дня тап-таргет ≥48dp; будущие/приглушённые состояния — визуально
  и по `enabled`. Заголовок месяца — кликабельный узел с contentDescription «К текущему месяцу».
- Строки заголовков/«к текущему месяцу» — в `res/values/strings.xml` (+ EN).

### Экран `EditTransactionScreen.kt`

- `UniversalBottomSheet` остаётся (`isScrollable = false`, `fillMaxHeight = true`,
  `title = transaction_date_label`).
- Вместо `DatePicker(state = datePickerState)` → `AppDatePicker(initialSelectedDate = ..., onDateSelected = ...)`.
- Внутреннее состояние экрана: `displayedSelectedLocalDate` (паттерн «подсветка до Apply»),
  Apply записывает `selectedDate`/`dateText`, сохраняя время суток из старой даты (логика
  строк 250-259 без изменений), Cancel закрывает без записи.
- `rememberDatePickerState` и импорты Material3 `DatePicker` удаляются.

## Затрагиваемые файлы

- New: `utils/CalendarMonth.kt` + `test/utils/CalendarMonthTest.kt`
- New: `ui/components/AppDatePicker.kt` (+ `@Preview`)
- Modify: `screens/EditTransactionScreen.kt` (шторка), `res/values*/strings.xml` (RU+EN,
  паритет сохраняется)

## Тестирование

- `CalendarMonthTest` (JVM/Kotest, ~8-10 тестов): границы сетки, первый день недели RU/EN,
  `isFuture`/`isToday`/`isSelected`/`isCurrentMonth`, weekdayHeaders RU/EN.
- `compileDebugKotlin` + `testDebugUnitTest` — обязательные гейт-проверки.
- Визуально — превью (обе темы), реальная проверка на экране EditTransaction по готовности
  к реализации (девайс-часть при deferred-реализации).

## Approved аппрувсполнителя

Спека утверждена пользователем устно 2026-09-25 в brainstorming; реализация отложена —
календарь будет в отдельном заходе после текущих задач (поиск, переименование).