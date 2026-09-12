# 4th Launcher Icon State (DEFAULT star) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a 4th launcher-icon state `DEFAULT` (star) shown when the current month has no transactions, and make it the cold-install default.

**Architecture:** Extend `LauncherIconState` enum with `DEFAULT("LauncherAliasDefault")`, replace `fromDelta(delta)` selector with `fromSummary(income, expense)` that returns `DEFAULT` when both are 0, add a 4th `activity-alias` in the manifest (star icon, `enabled="true"`), and switch other aliases to `enabled="false"`. `LauncherIconController` iterates `entries` so it picks up the new state automatically.

**Tech Stack:** Kotlin, Room (`PeriodSummaryDto`), PackageManager `setComponentEnabledSetting`, JUnit4 + Kotest assertions, Jetpack Compose (untouched).

## Global Constraints

- Manifest default launcher = `LauncherAliasDefault` (star), `enabled="true"`; happy/norm/sad `enabled="false"`.
- User-visible strings in `res/values/strings.xml` — not needed here (no new strings).
- `DEFAULT` is distinct from `NORM`: a balanced month (transactions exist, `income == expense`) stays `NORM`.
- No schema changes, no new libraries.
- Every code change follows `docs/safe-fix.md` (Root Cause → minimal fix → self-check → history.md).
- Commit style: `feat:`/`fix:`/`docs:` + short description; run `testDebugUnitTest` before committing.

---

### Task 1: Add DEFAULT state and fromSummary selector

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/utils/LauncherIconState.kt`
- Test: `app/src/test/java/com/example/financetrackercompose/utils/LauncherIconStateTest.kt`

**Interfaces:**
- Produces: `enum LauncherIconState { DEFAULT("LauncherAliasDefault"), HAPPY("LauncherAliasHappy"), NORM("LauncherAliasNorm"), SAD("LauncherAliasSad") }` with `companion object { const val HAPPY_THRESHOLD = 15000.0; fun fromSummary(income: Double, expense: Double): LauncherIconState }`. `fromDelta` is removed.

- [ ] **Step 1: Write the failing test (rewrite `LauncherIconStateTest.kt`)**

```kotlin
package com.example.financetrackercompose.utils

import io.kotest.matchers.shouldBe
import org.junit.Test

class LauncherIconStateTest {

    @Test
    fun `no transactions in month is DEFAULT`() {
        LauncherIconState.fromSummary(0.0, 0.0) shouldBe LauncherIconState.DEFAULT
    }

    @Test
    fun `negative delta is SAD`() {
        LauncherIconState.fromSummary(100.0, 100.01) shouldBe LauncherIconState.SAD
    }

    @Test
    fun `large negative delta is SAD`() {
        LauncherIconState.fromSummary(0.0, 99999.0) shouldBe LauncherIconState.SAD
    }

    @Test
    fun `zero delta with transactions is NORM`() {
        LauncherIconState.fromSummary(500.0, 500.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `small positive delta is NORM`() {
        LauncherIconState.fromSummary(1000.0, 900.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `delta at upper boundary is NORM`() {
        LauncherIconState.fromSummary(15000.0, 0.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `delta just above boundary is HAPPY`() {
        LauncherIconState.fromSummary(15000.01, 0.0) shouldBe LauncherIconState.HAPPY
    }

    @Test
    fun `large positive delta is HAPPY`() {
        LauncherIconState.fromSummary(99999.0, 0.0) shouldBe LauncherIconState.HAPPY
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.financetrackercompose.utils.LauncherIconStateTest" --console=plain`
Expected: COMPILATION FAILURE — `fromSummary` unresolved.

- [ ] **Step 3: Write minimal implementation — replace `LauncherIconState.kt` contents**

```kotlin
package com.example.financetrackercompose.utils

enum class LauncherIconState(val componentName: String) {
    DEFAULT("LauncherAliasDefault"),
    HAPPY("LauncherAliasHappy"),
    NORM("LauncherAliasNorm"),
    SAD("LauncherAliasSad");

    companion object {
        const val HAPPY_THRESHOLD = 15000.0

        fun fromSummary(income: Double, expense: Double): LauncherIconState {
            val delta = income - expense
            return when {
                income == 0.0 && expense == 0.0 -> DEFAULT
                delta < 0.0 -> SAD
                delta > HAPPY_THRESHOLD -> HAPPY
                else -> NORM
            }
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.financetrackercompose.utils.LauncherIconStateTest" --console=plain`
Expected: BUILD SUCCESSFUL, 8 tests, 0 failures. (`LauncherIconStateTest` should appear in app/build/test-results/testDebugUnitTest/.)

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/utils/LauncherIconState.kt app/src/test/java/com/example/financetrackercompose/utils/LauncherIconStateTest.kt
git commit -m "feat: add LauncherIconState.DEFAULT and fromSummary selector"
```

---

### Task 2: Manifest — add LauncherAliasDefault, make it cold-install default

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `LauncherIconState.DEFAULT("LauncherAliasDefault")` (must exist before the component name is referenced anywhere in code; manifest itself has no compile-time dependency).
- Produces: `activity-alias .LauncherAliasDefault` (MAIN/LAUNCHER, `exported="true"`, icon `@mipmap/ic_launcher`, roundIcon `@mipmap/ic_launcher_round`, targetActivity `.MainActivity`), `enabled="true"`; `.LauncherAliasHappy/Norm/Sad` → `enabled="false"`.

- [ ] **Step 1: Add LauncherAliasDefault before LauncherAliasHappy (after `MainActivity`, line 38)**

Insert between `</activity>` (line 38) and `<activity-alias android:name=".LauncherAliasHappy"` (line 40):

```xml
        <activity-alias
            android:name=".LauncherAliasDefault"
            android:enabled="true"
            android:exported="true"
            android:icon="@mipmap/ic_launcher"
            android:roundIcon="@mipmap/ic_launcher_round"
            android:label="@string/app_name"
            android:targetActivity=".MainActivity">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity-alias>
```

- [ ] **Step 2: Set happy/norm/sad aliases to enabled="false"**

In each of `LauncherAliasHappy`, `LauncherAliasNorm`, `LauncherAliasSad` change `android:enabled="true"` → `android:enabled="false"` (note: Happy is currently `true`, Norm/Sad are already `false`).

- [ ] **Step 3: Build to verify manifest links**

Run: `.\gradlew.bat :app:assembleDebug --console=plain`
Expected: BUILD SUCCESSFUL (resource/manifest merge OK; `@mipmap/ic_launcher_round` resolves).

- [ ] **Step 4: Commit**

```bash
git add app/src/main/AndroidManifest.xml
git commit -m "feat: manifest LauncherAliasDefault as cold-install default icon"
```

---

### Task 3: MainActivity uses fromSummary

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/MainActivity.kt:62`

**Interfaces:**
- Consumes: `LauncherIconState.fromSummary(income: Double, expense: Double): LauncherIconState` from Task 1.
- Produces: `desiredIconState` now becomes `DEFAULT` on an empty month; no other behavior change (apply still only on `ON_STOP`).

- [ ] **Step 1: Update the call**

In `MainActivity.kt` line 62 replace:

```kotlin
desiredIconState = LauncherIconState.fromDelta(summary.income - summary.expense)
```

with:

```kotlin
desiredIconState = LauncherIconState.fromSummary(summary.income, summary.expense)
```

- [ ] **Step 2: Compile to verify the resolved call**

Run: `.\gradlew.bat :app:compileDebugKotlin --console=plain`
Expected: BUILD SUCCESSFUL (no references to `fromDelta` remain — grep the file for `fromDelta`, must be 0 hits).

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/MainActivity.kt
git commit -m "feat: MainActivity selects DEFAULT icon for empty month"
```

---

### Task 4: Full verification + history

**Files:**
- Modify: `docs/history.md`
- Reference: `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/example/financetrackercompose/MainActivity.kt`, `app/src/main/java/com/example/financetrackercompose/utils/LauncherIconState.kt`, `app/src/main/java/com/example/financetrackercompose/utils/LauncherIconController.kt`

- [ ] **Step 1: Run full unit-test suite**

Run: `.\gradlew.bat testDebugUnitTest --console=plain`
Expected: BUILD SUCCESSFUL, 151 tests (8 rewritten `LauncherIconStateTest` replacing the old 8, total unchanged), 0 failures.

- [ ] **Step 2: Verify controller enumerates 4 states (no code change)**

Check `LauncherIconController.kt` `apply()` iterates `LauncherIconState.entries` — it does; `DEFAULT` is now one of the entries automatically. No edit needed. State this in the history entry.

- [ ] **Step 3: Update `docs/history.md`**

Insert a new entry at the top of the change log (after `# Change History`, before `### 2026-09-12 — fix: приложение закрывается…`):

```markdown
### 2026-09-12 — feat: 4-е состояние лаунчер-иконки DEFAULT (звезда) при пустом месяце

| | |
|---|---|
| 🔍 Root Cause | Лаунчер-иконка переключала только 3 состояния (happy/norm/sad). Иконка-звезда существовала как ресурс (`ic_launcher_default`), но не участвовала в переключении: пустой месяц давал `NORM`, холодная установка включала `LauncherAliasHappy` по манифесту. |
| 🔧 Fix | Добавлен `LauncherIconState.DEFAULT("LauncherAliasDefault")`; селектор заменён на `fromSummary(income, expense)` — при `income == 0 && expense == 0` (нет транзакций в месяце) возвращает `DEFAULT`. В манифесте добавлен `LauncherAliasDefault` (`enabled="true"`, иконка `@mipmap/ic_launcher`/`ic_launcher_round`), happy/norm/sad переведены в `enabled="false"` — холодная установка показывает звезду. `LauncherIconController` не менялся (итерирует `entries`). |
| 📡 Blast Zone | `LauncherIconState.kt`, `LauncherIconStateTest.kt` (переписан: 8 тестов на `fromSummary`, включая `(0,0) → DEFAULT`), `AndroidManifest.xml`, `MainActivity.kt` (вызов `fromSummary`). `LauncherIconController.kt` не менялся. `compileDebugKotlin`/`assembleDebug` — BUILD SUCCESSFUL; `testDebugUnitTest` — 151 тест, 0 failures. |
| ⚠️ Risks | 1) `income == 0 && expense == 0` трактуется как «нет транзакций»; транзакция с суммой 0.0 дала бы DEFAULT вместо NORM (интерфейс не позволяет нулевые суммы). 2) При `adb install -r` runtime-состояние алиасов сохраняется — иконка может остаться с прошлой сессии до первого ON_STOP. 3) Сбалансированный месяц (`income == expense`, транзакции есть) — NORM, а не DEFAULT. |
| ✅ How to Verify | 1) `testDebugUnitTest` — 151/0. 2) `assembleDebug` — BUILD SUCCESSFUL. 3) На эмуляторе после `adb uninstall` → install: иконка в лаунчере — звезда; добавление одной транзакции с доходом → HAPPY, с расходом → SAD; пустой месяц после удаления всех транзакций → снова звезда. |
```

- [ ] **Step 4: Commit**

```bash
git add docs/history.md
git commit -m "docs: history entry for 4th launcher icon state (DEFAULT)"
```

---

### Task 5: Emulator verification (manual, panika check)

Performed only if emulator `emulator-5554` is available (no code changes).

- [ ] **Step 1: Fresh install**

Run (PowerShell):
```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb uninstall com.example.financetrackercompose
& $adb install app\build\outputs\apk\debug\app-debug.apk
& $adb shell am start -W -n com.example.financetrackercompose/.MainActivity
```
Expected: install OK, activity starts, window stays (no close).

- [ ] **Step 2: Check launcher shows star (DEFAULT)**

After `onCreate` → press HOME → `& $adb shell dumpsys package com.example.financetrackercompose | Select-String "enabledComponents|disabledComponents"`
Expected: `enabledComponents: com.example.financetrackercompose.LauncherAliasDefault`; disabled: the other three.

- [ ] **Step 3: Report result**

Report to the user: emulator observations, plus note that deviation from expectations is logged as a follow-up.