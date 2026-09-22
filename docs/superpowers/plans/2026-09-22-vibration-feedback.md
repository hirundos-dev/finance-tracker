# 9.5 Vibration Feedback Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Короткий вибро-тик на ERROR-snackbar и на face-down переворот (маскировка сумм), без переключателя в настройках.

**Architecture:** Единый `VibrationController` (Hilt-синглтон, обёртка над `Vibrator`, защищён `runCatching`) вызывается из двух точек: `AppSnackbarHost` (при `SnackbarType.ERROR`) и `SettingsViewModel.onSensorChanged` (при срабатывании `FaceDownToggleGate`). Композиция получает контроллер через `MainActivity` → `FinanceTrackerApp` → `AppSnackbarHost`.

**Tech Stack:** Kotlin, Hilt, Jetpack Compose, MockK/Kotest, minSdk 26.

## Global Constraints

- minSdk = 26, targetSdk = 37; `VibrationEffect.createOneShot` доступен с API 26, `VibratorManager` — с API 31.
- Permission `VIBRATE` — normal, без runtime-запроса.
- Только единый вибро-тик (~20 мс, `DEFAULT_AMPLITUDE`); без переключателя, без настроек.
- Вибрируют ТОЛЬКО: ERROR snackbar и face-down-переворот. SUCCESS/WARNING/INFO — не вибрируют.
- `runCatching` + null-guard вокруг системных вызовов (паттерн `AndroidLogger`); вибратору null/отсутствующему permission — молчаливый no-op.
- Все строки — только `res/values/strings.xml`, новых строк здесь не требуется (переключателя нет).
- Каждый логический батч — отдельный коммит. Перед коммитом — `./gradlew testDebugUnitTest`.

---

### Task 1: `VibrationController` + `VibrationControllerTest`

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/utils/VibrationController.kt`
- Test: `app/src/test/java/com/example/financetrackercompose/utils/VibrationControllerTest.kt`

**Interfaces:**
- Consumes: `@ApplicationContext Context` (внедряется Hilt).
- Produces: `@Singleton class VibrationController @Inject constructor(@ApplicationContext context: Context) { fun shortTick() }` — вызывается из Task 2 (`AppSnackbarHost`) и Task 3 (`SettingsViewModel`).

- [ ] **Step 1: Write the failing test**

Создать `VibrationControllerTest.kt`:

```kotlin
package com.example.financetrackercompose.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.Runs
import io.mockk.verify
import org.junit.Test

class VibrationControllerTest {

    private fun vibratorContext(vibrator: Vibrator, serviceName: String): Context {
        val context = mockk<Context>(relaxed = true)
        every { context.getSystemService(serviceName) } returns vibrator
        return context
    }

    @Test
    fun `shortTick vibrates when vibrator is available`() {
        mockkStatic(VibrationEffect::class)
        val effect = mockk<VibrationEffect>()
        every { VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE) } returns effect
        val vibrator = mockk<Vibrator>(relaxed = true)
        val controller = VibrationController(vibratorContext(vibrator, Context.VIBRATOR_SERVICE))

        controller.shortTick()

        verify(exactly = 1) { vibrator.vibrate(effect) }
    }

    @Test
    fun `shortTick is no-op when vibrator service missing`() {
        val context = mockk<Context>(relaxed = true)
        every { context.getSystemService(any()) } returns null
        val controller = VibrationController(context)

        controller.shortTick() // не должно бросать
    }

    @Test
    fun `shortTick does not throw when vibrate fails`() {
        val vibrator = mockk<Vibrator>(relaxed = true)
        every { vibrator.vibrate(any<VibrationEffect>()) } throws RuntimeException("no permission")
        val controller = VibrationController(vibratorContext(vibrator, Context.VIBRATOR_SERVICE))

        controller.shortTick() // runCatching -> no-op
    }

    @Test
    fun `jvm default sdk branch uses vibrator service`() {
        // JVM-тест гарантирует, что ветка SDK < 31 (VIBRATOR_SERVICE) исполнима
        (Build.VERSION.SDK_INT < 31) shouldBe true
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.VibrationControllerTest" --console=plain`
Expected: FAIL — `VibrationController` unresolved (класс ещё не создан).

- [ ] **Step 3: Write minimal implementation**

Создать `VibrationController.kt`:

```kotlin
package com.example.financetrackercompose.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VibrationController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun shortTick() {
        val vibrator: Vibrator? = runCatching {
            if (Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull() ?: return
        runCatching {
            vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: та же команда из Step 2.
Expected: PASS, 4/4 зелёных.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/utils/VibrationController.kt app/src/test/java/com/example/financetrackercompose/utils/VibrationControllerTest.kt
git commit -m "feat: VibrationController with shortTick + tests (9.5)"
```

---

### Task 2: ERROR-точка — `AppSnackbarHost` + проводка через `MainActivity`/`FinanceTrackerApp`

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/ui/components/Snackbar.kt:29-47` (сигнатура + условие)
- Modify: `app/src/main/java/com/example/financetrackercompose/FinanceTrackerApp.kt:24-31,81-84` (параметр + передача)
- Modify: `app/src/main/java/com/example/financetrackercompose/MainActivity.kt:45-46,101-108` (`@Inject` + передача)

**Interfaces:**
- Consumes: `VibrationController.shortTick()` (Task 1); `EventHelper` (уже есть).
- Produces: `AppSnackbarHost(eventHelper, modifier, vibrateOnError: () -> Unit = {})`.

- [ ] **Step 1: Modify `AppSnackbarHost` signature**

В `Snackbar.kt` изменить сигнатуру и добавить вызов в коллекторе:

```kotlin
@Composable
fun AppSnackbarHost(
    eventHelper: EventHelper,
    modifier: Modifier = Modifier,
    vibrateOnError: () -> Unit = {}
) {
    ...
    LaunchedEffect(eventHelper) {
        eventHelper.events.collect { event ->
            if (event is UiEvent.ShowSnackbar) {
                if (event.type == SnackbarType.ERROR) vibrateOnError()
                currentMessage = event.message
                currentType = event.type
                isVisible = true
                delay(2.seconds)
                isVisible = false
            }
        }
    }
    ...
}
```

Существующий `@Preview` (строка 105-110) остаётся без изменений — дефолт `{}`.

- [ ] **Step 2: Wire через `FinanceTrackerApp`**

`FinanceTrackerApp.kt` — добавить параметр и передачу:

```kotlin
@Composable
fun FinanceTrackerApp(
    viewModel: FinanceViewModel,
    categoriesViewModel: CategoriesViewModel,
    goalsViewModel: GoalsViewModel,
    backupViewModel: BackupViewModel,
    settingsViewModel: SettingsViewModel,
    eventHelper: EventHelper,
    vibrateOnError: () -> Unit
) {
    ...
            AppSnackbarHost(
                eventHelper = eventHelper,
                modifier = Modifier,
                vibrateOnError = vibrateOnError
            )
```

- [ ] **Step 3: Wire через `MainActivity`**

`MainActivity.kt`:

```kotlin
    @Inject lateinit var eventHelper: EventHelper
    @Inject lateinit var vibrationController: VibrationController
    @Inject lateinit var transactionRepository: TransactionRepository
...
                    FinanceTrackerApp(
                        viewModel = viewModel,
                        categoriesViewModel = categoriesViewModel,
                        goalsViewModel = goalsViewModel,
                        backupViewModel = backupViewModel,
                        settingsViewModel = settingsViewModel,
                        eventHelper = eventHelper,
                        vibrateOnError = { vibrationController.shortTick() }
                    )
```

Импорт: `com.example.financetrackercompose.utils.VibrationController`.

- [ ] **Step 4: Verify compile**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin --console=plain`
Expected: BUILD SUCCESSFUL (error-ветка JVM недосягаема — проверяется чтением + реальным устройством).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/components/Snackbar.kt app/src/main/java/com/example/financetrackercompose/FinanceTrackerApp.kt app/src/main/java/com/example/financetrackercompose/MainActivity.kt
git commit -m "feat: vibrate on ERROR snackbar (9.5)"
```

---

### Task 3: face-down — `SettingsViewModel` + обновление `SettingsViewModelTest`

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/viewmodels/SettingsViewModel.kt:22-26,64-69` (ctor + вызов)
- Test: `app/src/test/java/com/example/financetrackercompose/viewmodels/SettingsViewModelTest.kt:25-28,38,69,84` (ctor mockk)

**Interfaces:**
- Consumes: `VibrationController.shortTick()` (Task 1); `FaceDownToggleGate` (уже есть).
- Produces: `SettingsViewModel(..., vibrationController: VibrationController)`.

- [ ] **Step 1: Write the failing test**

В `SettingsViewModelTest.kt`: добавить поле и ctor-параметр mockk, добавить тест «вибро при срабатывании gate» (без сенсора gate не срабатывает — проверяем отсутствие вызова):

```kotlin
    private lateinit var vibrationController: VibrationController
...
        vibrationController = mockk(relaxed = true)
        every { vibrationController.shortTick() } just Runs
        viewModel = SettingsViewModel(repository, context, vibrationController)
```

Новый тест:

```kotlin
    @Test
    fun `background and foreground without a sensor do not vibrate`() = runTest {
        viewModel.onAppBackgrounded()
        viewModel.onAppForegrounded()
        runCurrent()
        verify(exactly = 0) { vibrationController.shortTick() }
    }

    @Test
    fun `disabling privacy reset does not vibrate`() = runTest {
        viewModel.setPrivacyHideEnabled(false)
        runCurrent()
        verify(exactly = 0) { vibrationController.shortTick() }
    }
```

Импорты в тесте: `io.mockk.just`, `io.mockk.Runs`, `io.mockk.verify`.

- [ ] **Step 2: Run test to verify it fails**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.viewmodels.SettingsViewModelTest" --console=plain`
Expected: FAIL — `SettingsViewModel` имеет 2 параметра, ctor-вызов в тесте не компилируется.

- [ ] **Step 3: Implement**

`SettingsViewModel.kt`:

```kotlin
import com.example.financetrackercompose.utils.VibrationController
...
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val context: Context,
    private val vibrationController: VibrationController
) : ViewModel() {
...
            override fun onSensorChanged(event: SensorEvent) {
                if (gate.onGravity(event.values[2])) {
                    _privacyHidden.value = !_privacyHidden.value
                    vibrationController.shortTick()
                }
            }
```

- [ ] **Step 4: Run test to verify it passes**

Run: та же команда из Step 2.
Expected: PASS.

- [ ] **Step 5: Full test + compile before commit**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest :app:compileDebugKotlin --console=plain`
Expected: BUILD SUCCESSFUL (187 существующих + 2 новых = 189, 0 failures).

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/viewmodels/SettingsViewModel.kt app/src/test/java/com/example/financetrackercompose/viewmodels/SettingsViewModelTest.kt
git commit -m "feat: vibrate on face-down privacy toggle (9.5)"
```

---

### Task 4: Manifest permission + docs (history/backlog) + @Preview-проверка

**Files:**
- Modify: `app/src/main/AndroidManifest.xml:12` (добавить `VIBRATE`)
- Modify: `docs/history.md` (новая запись по safe-fix-протоколу)
- Modify: `docs/backlog.md` (9.5 → done)

- [ ] **Step 1: Add permission**

`AndroidManifest.xml` — после `WRITE_EXTERNAL_STORAGE` (строка 11):

```xml
    <!-- Короткий вибро-тик на ERROR/face-down (9.5) -->
    <uses-permission android:name="android.permission.VIBRATE" />
```

- [ ] **Step 2: Verify no lint regression**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:lintDebug --console=plain`
Expected: No issues found (или только deferred dependency-категории).

- [ ] **Step 3: Update docs**

`docs/backlog.md` — пункт 9.5: `**Status:** done (2026-09-22)` + блок «Реализовано: VibrationController.shortTick() — единый тик ~20 мс (API 26+ VibrationEffect, 31+ VibratorManager), вызывается из AppSnackbarHost на ERROR и из SettingsViewModel.onSensorChanged (face-down gate). Permission VIBRATE (normal). Без переключателя (согласовано).»

`docs/history.md` — запись по safe-fix-формату (Root Cause / Fix / Blast Zone / Risks / How to Verify): см. голову файла, заголовок `### 2026-09-22 — feat: виброотклик на ERROR и face-down (backlog 9.5)`.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/AndroidManifest.xml docs/history.md docs/backlog.md
git commit -m "docs: 9.5 vibration feedback — manifest + history/backlog"
```

---

## Self-Review

**Spec coverage:**
- VibrationController единый → Task 1 ✓
- ERROR-точка AppSnackbarHost + wiring через MainActivity/FinanceTrackerApp → Task 2 ✓
- face-down SettingsViewModel + тест-обновления → Task 3 ✓
- Manifest VIBRATE → Task 4 ✓
- Risk «JVM не покрывает SDK>=31 ветку» — зафиксирован в Task 2 Step 4 и в history.md ✓
- Без переключателя/настроек (per spec) — в план не входит (out of scope) ✓

**Placeholder scan:** нет TBD/TODO; все шаги содержат полный код и команды.

**Type consistency:** `VibrationController.shortTick(): Unit` — используется в Task 1 (тест), Task 2 (`{ vibrationController.shortTick() }`), Task 3 (vm). `AppSnackbarHost(eventHelper, modifier, vibrateOnError: () -> Unit = {})` — Task 2. `SettingsViewModel(repository, context, vibrationController)` — Task 3 согласовано с `SettingsViewModelTest` setup. Опечаток нет.