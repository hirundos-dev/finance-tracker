# Дизайн: собственные поля ввода AppTextField / AppDateField

Дата: 2026-09-11
Статус: утверждён (brainstorming, секции 1–5)

> Заменено спекой `2026-11-13-inputs-design.md`: поля приведены к компоненту
> дизайн-системы `inputText` — 56 dp, заливка `neutralMuted`, r16, текст `h5`,
> без плавающей метки и без вариантов `UNDERLINE`/`BOX`.

## Контекст и проблема

Приложение использует Material3 `OutlinedTextField` для всех текстовых полей
(сумма, примечание, дата) на 8 экранах. Дизайн-система (Figma) содержит
спеку собственных компонентов ввода — `inputText` и `inputDate` (позиции
ios/android: подчёркнутое поле с плавающей меткой) и web (бокс с обводкой).

Цель: создать собственные компоненты по спеке, подключить на экраны
транзакций, используя собственную дизайн-систему проекта (цвета,
типографику), а не цвета/шрифты из спеки.

## Референс из Figma — ключевые правила

### inputText (компонент `bs.inputText`, 18 вариантов)
- Стиль `ios/android`: поле 358×64, подчёркнутое линией 1px, без рамки;
  стиль `web`: бокс 358×92, обводка, radius 24.
- Плавающая метка: пустое поле — 16sp по центру, заполненное/фокус — 14sp сверху.
- Состояния: default, active/focused, error, disabled, readOnly, skeleton.
- У iOS/android в readOnly подчёркивание отсутствует; у web в readOnly
  заливка бокса вместо обводки.
- Значение — 16sp.

### inputDate (компонент `bs.inputDate`)
- Та же механика поля (ios/android), плюс маска значения `maskDate`
  (введённое значение) и круглая кнопка-иконка календаря внутри поля
  (40×40, radius full), иконка не кастомизируется.
- Тап по полю → нативная цифровая клавиатура; тап по иконке → datePicker/drumPicker;
  подтверждение вставляется по маске; в пикере по умолчанию текущий день.
- Состояния: те же + skeleton.
- `isClearable` — только для заполненного поля, не в disabled/readOnly; по умолчанию off.
- Валидация: в состоянии error `description` заменяется текстом ошибки
  (на стороне продукта); error → active только когда пользователь начал ввод.
- readOnly: значение можно выделить и скопировать; edit menu нативное.
- Диапазон дат: введённое вне диапазона значение не блокируется на ввод;
  диапазон настраивается на уровне продукта.

## Решения (утверждены в brainstorming)

- Два публичных компонента с единой визуальной сердцевиной:
  - `AppTextField` — вся отрисовка (метка, линия/обводка, состояния, supportingText, слоты иконок).
  - `AppDateField` — тонкая обёртка: маска «дд.ММ.гггг» + круглая кнопка-календарь + `onCalendarClick`.
  - `DateMask` — чистый утилитный форматтер (не UI), юнит-тестируемый.
- В стиле поля два варианта через параметр `variant: AppInputVariant { UNDERLINE, BOX }`.
  По умолчанию `UNDERLINE` (android-паттерн из спеки); если не подойдёт — переключаемся на `BOX`.
- Ошибка показывается текстом под полем (`supportingText`, красный при `isError`).
- Дату пользователь вводит и маской (цифровая клавиатура), и через календарь (иконка);
  время суток из имеющейся даты сохраняется при любом способе правки.
- Подход реализации: полностью свой компонент на `BasicTextField` (единый код-путь для обоих стилей).

### Допущения
- Маска даты — «дд.ММ.гггг» (русская локаль).
- `isClearable`, `readOnly`, `skeleton` — возможности компонента; в экраны
  транзакций сейчас включаем только реально используемое.
- Диапазон дат и «не блокировать ввод» — на уровне экрана, не компонента.
- Все строки — в `res/values/strings.xml`.

## Архитектура компонентов

### AppTextField (ui/components/AppTextField.kt)

```kotlin
enum class AppInputVariant { UNDERLINE, BOX }

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    variant: AppInputVariant = AppInputVariant.UNDERLINE,
    placeholder: String? = null,
    isError: Boolean = false,
    supportingText: String? = null,   // текст под полем; при isError — текст ошибки
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isClearable: Boolean = false,     // X-кнопка, только если value непустое
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
)
```

Внутренности:
- `BasicTextField` в `Box`, без рамок M3.
- Плавающая метка: позиция/размер анимируются (`animateDpAsState`/`animateFloatAsState`,
  ~150ms). Состояние метки: пусто+нефокус → 16sp по центру; иначе → 14sp сверху.
- Линия (UNDERLINE) или обводка (BOX) — `Modifier.drawBehind` высотой 1dp /
  обводка radius `Radius.xl` (24dp).
- Цвет курсора — `brandDefault`.
- Высота поля 64dp, типографика: значение `body2` (16sp), метка пустого состояния
  `label2` (16sp), плавающая `caption` (14sp), `supportingText` `caption`.

### AppDateField (ui/components/AppDateField.kt)

```kotlin
@Composable
fun AppDateField(
    value: String,                    // всегда в формате "дд.ММ.гггг" (незаполненный — "")
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    variant: AppInputVariant = AppInputVariant.UNDERLINE,
    isError: Boolean = false,
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    onCalendarClick: () -> Unit
)
```

- Применяет `DateMask.format` к вводу (только цифры → «дд.ММ.гггг»).
- Круглая кнопка-иконка календаря (40×40, radius full) справа; тап → `onCalendarClick`.

### DateMask (utils/DateMask.kt)

```kotlin
object DateMask {
    fun format(digits: String): String        // "1205" -> "12.05." -> "12.05.2026"
    fun isValid(value: String): Boolean        // полная валидная дата
    fun toLocalDateOrNull(value: String): LocalDate?
}
```

Чистый объект, без Compose и контекста. Покрыть unit-тестами.

## Стилизация — маппинг на токены

Цвета из `FinanceTheme.colors` (SemanticColors). Тёмная/светлая — автоматически.

| Элемент | Default | Focus | Error | Disabled | readOnly |
|---|---|---|---|---|---|
| Линия/обводка | `outlineDefault` | `brandDefault` | `errorDefault` | `outlineMuted` | нет; BOX: заливка `backgroundSurface03` |
| Метка | `textSoft` | `brandDefault` | `errorDefault` | `statePropsDisableText` | `textSoft` |
| Значение | `textDefault` | `textDefault` | `textDefault` | `statePropsDisableText` | `textDefault` |
| supportingText | `textSoft` | — | `errorDefault` | — | — |
| Курсор | `brandDefault` | | | | |

Плавающая метка: пусто+нефокус = 16sp по центру (`label2`), заполнено/фокус = 14sp сверху (`caption`).

## Экраны (wiring)

- **AddTransaction.kt**: поле суммы → `AppTextField(UNDERLINE)`. Сохраняем
  комбинированный ввод «математика + комментарий», `parseInputWithMath`, автокатегория,
  автофокус+клавиатура при старте, парсеры — без изменений. Ошибка на «Сохранить» →
  `isError=true` + `supportingText`.
- **EditTransactionScreen.kt**:
  - сумма → `AppTextField(UNDERLINE)`, `KeyboardType.Decimal`;
  - дата → `AppDateField`: ввод цифр в маску И/ИЛИ иконка-календарь →
    существующий `UniversalBottomSheet` + `DatePicker` (переиспользуем без изменений);
  - примечание → `AppTextField(UNDERLINE)`.

## Ошибки и валидация

- При вводе `isError=false` (сброс в обработчике `onValueChange`, как сейчас).
- Валидация остаётся в обработчике кнопки экрана; компонент лишь отображает
  `isError`/`supportingText`.
- Диапазон дат не блокирует ввод (правило спеки) — проверка на уровне экрана.

## Тестирование

- `DateMaskTest` — unit-тесты: форматирование, валидность, крайние случаи.
- Прогон `./gradlew testDebugUnitTest` перед коммитом.

## Не входит в объём

- Подключение на экраны категорий и целей (отдельная итерация).
- Skeleton-состояние в реальных экранах (нет форм с загрузкой).
- Кастомизация иконки календаря (по спеке — не кастомизируется).