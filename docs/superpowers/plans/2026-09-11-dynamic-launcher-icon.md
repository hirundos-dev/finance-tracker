# Dynamic Launcher Icon Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Динамическая иконка приложения (sad/norm/happy) по дельте текущего месяца (Duolingo-паттерн через activity-alias + setComponentEnabledSetting).

**Architecture:** Три `activity-alias` на `MainActivity`, у каждого свой `@mipmap`-adaptive-icon (фон = PNG-сцена 1024², залитая на весь кадр) и свой launcher-intent-filter. Включён ровно один. `MainActivity` получает `TransactionRepository`, в `lifecycleScope + repeatOnLifecycle(STARTED)` слушает `getPeriodSummary(startOfCurrentMonth(), endOfCurrentMonth())` → `LauncherIconState.fromDelta(delta)` → `LauncherIconController.apply(context, state)` (PackageManager). Чистый маппер — в `utils/`, unit-тестируется.

**Tech Stack:** Kotlin, Android Framework (PackageManager, activity-alias, adaptive-icon), Hilt (inject в MainActivity), JUnit4 + Kotest.

## Global Constraints

- Имена компонентов-алиасов: строго `LauncherAliasHappy`, `LauncherAliasNorm`, `LauncherAliasSad` (совпадение manifest ↔ контроллер).
- Сегментная логика: `delta < 0 → SAD; 0..15000 → NORM; > 15000 → HAPPY`.
- `res/drawable-nodpi/ic_launcher_{happy,norm,sad}.png` — копии с рабочего стола (1024×1024). Без алгоритмической перегенерации.
- Не трогать чужие незакоммиченные изменения (`CategoryTransactionsScreen.kt`, `.idea/*`, `.superpowers/sdd/*`).
- Без комментариев в коде. Enum-имя «happy» пишется как есть (имя ресурса/алиаса, не строка UI).
- Строки UI не добавляются (фича без текста).
- Каждый таск завершается проверкой (`compileDebugKotlin`, `testDebugUnitTest`) и коммитом.

---

### Task 1: Ресурсы иконок + манифест (самый хрупкий — проверка собираемостью)

**Files:**
- Copy: `C:\Users\User\Desktop\{happy,norm,sad}.png` → `app/src/main/res/drawable-nodpi/ic_launcher_{happy,norm,sad}.png`
- Create: `res/mipmap-anydpi/ic_launcher_happy.xml`, `ic_launcher_norm.xml`, `ic_launcher_sad.xml`
  (adaptive-icon, `<background android:drawable="@drawable/ic_launcher_happy"/>`, без foreground — маска сама обрежет фон).
- Rewrite: `res/mipmap-anydpi/ic_launcher.xml`, `ic_launcher_round.xml` → happy-сцена.
- Delete: `res/drawable/ic_launcher_background.xml`, `res/drawable/ic_launcher_foreground.png`.
- `AndroidManifest.xml`:
  - `MainActivity` — убрать `<intent-filter>` MAIN/LAUNCHER (остаётся `exported=true`, theme, windowSoftInputMode).
  - Три `activity-alias` с `targetActivity=".MainActivity"`, каждый:
    - `android:enabled` — happy=`true`, norm/sad=`false` (fresh-install default = happy).
    - `android:exported="true"`, `android:icon`/`roundIcon` = свой `@mipmap/ic_launcher_{state}`, `android:label="@string/app_name"`.
    - `<intent-filter><action MAIN/><category LAUNCHER/></intent-filter>`.

<!-- Careful: exactly one alias enabled at install, aliases always resolve to MainActivity; enable/disable via PackageManager, never remove filter -->

- [ ] **Step 1:** Copy PNGs; create 3 adaptive xml; rewrite base ic_launcher(+round) to happy; delete green drawables.
- [ ] **Step 2:** Manifest: strip MainActivity filter; add 3 aliases (happy enabled).
- [ ] **Step 3:** `./gradlew compileDebugKotlin` + `assembleDebug` (валидность манифеста/ресурсов). Коммит `feat: launcher icon — ресурсы sad/norm/happy + activity-alias (Task 1)`.

---

### Task 2: Чистый маппер состояния (TDD)

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/utils/LauncherIconState.kt`
- Test: `app/src/test/java/com/example/financetrackercompose/utils/LauncherIconStateTest.kt`

**Interfaces:**
```kotlin
enum class LauncherIconState(val aliasName: String) {
    HAPPY("LauncherAliasHappy"),
    NORM("LauncherAliasNorm"),
    SAD("LauncherAliasSad");
    companion object {
        fun fromDelta(delta: Double): LauncherIconState
    }
}
```

- [ ] **Step 1:** Тест-файл (границы): `-0.01→SAD`, `0.0→NORM`, `15000.0→NORM`, `15000.01→HAPPY`, `100→NORM`, `99999.0→HAPPY`, `-99999.0→SAD`.
- [ ] **Step 2:** Реализация `fromDelta`:
  `when { delta < 0.0 -> SAD; delta > 15000.0 -> HAPPY; else -> NORM }`.
- [ ] **Step 3:** Прогон теста. Коммит `feat: launcher icon — маппер дельты → состояние (Task 2)`.

---

### Task 3: Применение иконики через PackageManager

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/utils/LauncherIconController.kt`

```kotlin
object LauncherIconController {
    fun apply(context: Context, state: LauncherIconState) {
        val pm = context.packageManager
        LauncherIconState.entries.forEach { candidate ->
            val enabled = candidate == state
            val cn = ComponentName(context, "${context.packageName}.${candidate.aliasName}")
            pm.setComponentEnabledSetting(
                cn,
                if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
```

- [ ] **Step 1:** Реализовать controller с пустым `context`? — Нет, это Android-утилита, unit-тестом через Robolectric не покрываем (нет зависимости). Проверка — компиляцией; логика тривиальна и согласована с manifest именами.
- [ ] **Step 2:** `compileDebugKotlin`. Коммит `feat: launcher icon — PackageManager-контроллер (Task 3)`.

---

### Task 4: Подключение в MainActivity (live-обновление)

**Files:**
- Edit: `MainActivity.kt`

- `@Inject lateinit var transactionRepository: TransactionRepository`
- В `onCreate` после `setContent` (или отдельным `repeatOnLifecycle`-блоком):
  ```kotlin
  lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
          val start = DateUtils.startOfCurrentMonth()
          val end = DateUtils.endOfCurrentMonth()
          transactionRepository.getPeriodSummary(start, end, TransactionType.INCOME, TransactionType.EXPENSE)
              .collect { summary ->
                  val delta = summary.income - summary.expense
                  LauncherIconController.apply(this@MainActivity, LauncherIconState.fromDelta(delta))
              }
      }
  }
  ```
  Флоу реактивен: правки транзакций в сессии переключают иконку; ON_START перезапускает коллекцию с новыми границами месяца. (Проверить влюченность `androidx.lifecycle:lifecycle-runtime-ktx` и `repeatOnLifecycle` импорты.)

- [ ] **Step 1:** Реализация в MainActivity.
- [ ] **Step 2:** `compileDebugKotlin` + `testDebugUnitTest`. Коммит `feat: launcher icon — live-переключение в MainActivity (Task 4)`.

---

### Task 5: Итоговая проверка + документация

- [ ] **Step 1:** `./gradlew testDebugUnitTest` (все suites) + `assembleDebug`.
- [ ] **Step 2:** `docs/history.md` — запись (конвенционная таблица).
- [ ] **Step 3:** `docs/backlog.md` — 9.9 → done.
- [ ] **Step 4:** Коммит `docs: launcher icon — history + backlog 9.9 done`. Коммиты Task 1–4 уже в git; ревью-версия — отдельным проходом, если потребуется.