# Design: 4-е состояние лаунчер-иконки DEFAULT (звезда)

## Context & Problem

Динамическая лаунчер-иконка переключает 3 состояния happy/norm/sad по
месячному результату `income − expense`. Ресурс 4-й иконки (звезда,
`ic_launcher_default`) существует, но используется только как статичная
иконка `MainActivity` и не участвует в переключении.

Наблюдаемые проблемы:
1. Пустой месяц даёт `NORM` (лицо), а ожидается «продукт ещё не знаком с данными» — звезда.
2. Холодная установка показывает `Happy` (манифест включает `LauncherAliasHappy`),
   а не дефолтную иконку приложения.
3. Пользователь ожидает 4 состояния: default + happy/norm/sad.

## Proposed Solution

Добавить 4-е состояние `DEFAULT`:

1. **`LauncherIconState`** — новый элемент `DEFAULT("LauncherAliasDefault")`.
   Логика выбора выносится из `fromDelta(delta)` в `fromSummary(income, expense)`:
   - `income == 0.0 && expense == 0.0` (в месяце нет транзакций) → `DEFAULT`;
   - иначе прежняя логика: `delta < 0` → SAD, `delta > 15000` → HAPPY, иначе NORM.
2. **`AndroidManifest.xml`** — добавить `activity-alias LauncherAliasDefault`
   (icon `@mipmap/ic_launcher`, roundIcon `@mipmap/ic_launcher_round`,
   exported, target `MainActivity`, MAIN/LAUNCHER filter), `enabled="true"`.
   У `LauncherAliasHappy/Norm/Sad` сменить `enabled="false"` — холодная
   установка даёт звезду.
3. **`LauncherIconController`** — без изменений: `entries` теперь содержит
   4 состояния, переключение работает автоматически.
4. **`MainActivity.kt`** — заменить `fromDelta(summary.income - summary.expense)`
   на `fromSummary(summary.income, summary.expense)`.
5. **`LauncherIconStateTest`** — переписать под `fromSummary` (включая кейс
   «(0,0) → DEFAULT»).

## Considered Alternatives

- **B: не добавлять 4-й алиас**, а заменить NORM на звезду. Отвергнуто —
  пользователь хочет именно 4 состояния (звезда + happy/norm/sad), norm не убирается.
- **C: DEFAULT только до первого расчёта**. Отвергнуто — пользователь выбрал
  семантику «нет транзакций в месяце = звезда», независимо от числа запусков.

## Semantics

| Условие | Иконка |
|---|---|
| В месяце нет транзакций (`income == 0 && expense == 0`) | DEFAULT (звезда) |
| `income − expense < 0` | SAD |
| `income − expense > 15000` | HAPPY |
| иначе | NORM |

Сбалансированный месяц (есть транзакции, но `income == expense`) остаётся NORM.

## Behavior after fix

- Холодная установка: звезда (не happy).
- До появления данных: звезда.
- Добавлены транзакции: sad/norm/happy по месячному результату.
- Практическая проверка: `LauncherIconController.apply` вызывает
  `setComponentEnabledSetting` на все 4 алиаса в одном цикле — активность
  переключается между ними так же, как раньше между 3.

## Risks

1. `income == 0 && expense == 0` трактуется как «нет транзакций». Если в БД
   допускается транзакция с суммой `0.0`, одна такая запись даст `DEFAULT`
   вместо NORM — крайне маловероятно: интерфейс не позволяет нулевые суммы.
2. Manifest-`enabled` меняется: холодная установка теперь всегда звезда.
   Для пользователя с прежним `-r`-обновлением иконка может остаться с прошлой
   сессии (runtime-состояние сохраняется) — та же механика, что уже описана в фиксе закрытия.
3. Round-иконка звезды уже задана через `@mipmap/ic_launcher_round` — новые
   ресурсы не нужны.

## Implementation Plan

1. `LauncherIconState.kt`: +`DEFAULT`, +`fromSummary`, удалить `fromDelta`
   (переписать вызовы и тесты).
2. `AndroidManifest.xml`: +`LauncherAliasDefault`, enabled happy/norm/sad → false.
3. `MainActivity.kt`: вызов `fromSummary`.
4. `LauncherIconStateTest.kt`: переписать под `fromSummary` (0,0 → DEFAULT; ±границы сохранить).
5. `compileDebugKotlin` + `testDebugUnitTest` (151 + новые тесты, 0 failures).
6. history.md, commit.