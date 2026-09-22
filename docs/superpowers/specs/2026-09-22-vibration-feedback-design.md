# 2026-09-22 — Vibration feedback (backlog 9.5)

## Context & Problem

Приложение не даёт тактильного отклика. Идея backlog 9.5: короткое вибро на ошибку и на
face-down переворот (маскировка сумм, включённая в 9.4/`SettingsViewModel`) — notify,
не раздражая.

Охват согласован с пользователем: **короткий одиночный тик, без переключателя в
настройках**; вибрируют (1) ERROR-snackbar и (2) face-down переворот, когда сработал
`FaceDownToggleGate.onGravity`.

## Current state (код)

- Snackbar-транспорт: `EventHelper.sendEvent` → `Channel` → `AppSnackbarHost`
  (`ui/components/Snackbar.kt`), событие `UiEvent.ShowSnackbar(message, type)`,
  `SnackbarType { SUCCESS, ERROR, INFO, WARNING }`. `AppSnackbarHost(eventHelper, modifier)`
  имеет `@Preview`.
- Face-down: `SettingsViewModel` (`@HiltViewModel`, ctor: `userPreferencesRepository`,
  `@ApplicationContext context`), `privacyListener.onSensorChanged` вызывает
  `gate.onGravity(...)` → переключает `_privacyHidden`.
- `MainActivity` — Hilt-активность: `@Inject lateinit var eventHelper`, передаёт
  `eventHelper` в `FinanceTrackerApp` → `AppSnackbarHost`.
- minSdk = 26. Permission `VIBRATE` в манифесте отсутствует (normal permission, runtime-запрос
  не нужен).
- `AndroidLogger` — паттерн `runCatching` для не-фатальных системных вызовов.

## Proposal

### 1. `VibrationController` (новый, `utils/VibrationController.kt`)

`@Singleton class VibrationController @Inject constructor(@ApplicationContext context)`.

```kotlin
fun shortTick() {
    val vibrator = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    } ?: return
    runCatching {
        vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
```

- Один класс — обе точки срабатывания используют его (DRY).
- `runCatching` + null-guard: молчаливый no-op при отсутствии вибратора/permission — как
  `AndroidLogger`. Не глотает ошибки самих тестов.

### 2. Точка «ошибка» — `AppSnackbarHost` (`ui/components/Snackbar.kt`)

Новый опциональный параметр `vibrateOnError: () -> Unit = {}` (default — существующие
вызовы и `@Preview` не меняются). В `LaunchedEffect` при
`event is UiEvent.ShowSnackbar && event.type == SnackbarType.ERROR` → `vibrateOnError()`.

### 3. Точка «face-down» — `SettingsViewModel`

Добавить `private val vibrationController: VibrationController` в ctor (Hilt-
автовнедрение). В `onSensorChanged`, где `gate.onGravity(...)` вернул true:
`_privacyHidden.value = !_privacyHidden.value; vibrationController.shortTick()`.
Срабатывает только на сам переворот (уже gate-логика), не на каждое изменение.

### 4. Сборка

`MainActivity`: `@Inject lateinit var vibrationController`; передать в `FinanceTrackerApp`
(новый параметр) → `AppSnackbarHost(vibrateOnError = { vibrationController.shortTick() })`.

### 5. Manifest

`<uses-permission android:name="android.permission.VIBRATE" />` — normal, без runtime-запроса.

## Data flow

```
ERROR snackbar: ViewModel → EventHelper → AppSnackbarHost(+vibrateOnError) → VibrationController.shortTick()
face-down:     Sensor → SettingsViewModel.onSensorChanged → gate.onGravity→true → VibrationController.shortTick()
```

## Testing

- `VibrationControllerTest` (unit, JUnit4 + Kotest + MockK): mock `Context` + `Vibrator`,
  assert `vibrator.vibrate(...)` вызван 1 раз c `VibrationEffect.createOneShot` (includeAmplitude
  каст для assert); vibrator null / getSystemService → null — no-op без throw;
  (SDK-ветка 31+ недоступна в JVM — покрыта чтением, отметить в рисках).
- Существующие VM-тесты: `SettingsViewModelTest`, `CategoriesViewModelTest`,
  `GoalsViewModelTest`, `BackupViewModelTest` — добавить `VibrationController` (mockk) в
  конструкторы. `EventHelperTest` не меняется.
- Прогон: `./gradlew testDebugUnitTest` — 187 + новые, 0 failures; `compileDebugKotlin`.

## Blast zone

`utils/VibrationController.kt` (new), `ui/components/Snackbar.kt` (1 параметр + 1 условие),
`viewmodels/SettingsViewModel.kt` (ctor + 1 строка в onSensorChanged), `MainActivity.kt`
(`@Inject` + передача), `FinanceTrackerApp.kt` (1 параметр + передача),
`AndroidManifest.xml` (1 permission), 4 VM-теста (ctor mockk).

## Risks

- **JVM-тест не покрывает SDK >= 31 ветку** (`VibratorManager` API 31): ветка проверяется
  чтением и `assembleDebug`-компиляцией; на эмуляторе/устройстве — ручная проверка.
- **Амплитуда 20 мс `DEFAULT_AMPLITUDE`** — субъективна; при «не нравится» меняется в одном
  месте `VibrationController`.
- Вибро на ERROR может добавить тактильный шум при частых ошибках — согласовано (только
  ERROR, без SUCCESS/WARNING/INFO).

## Out of scope

- Переключатель в Настройках, настройка амплитуды/паттерна, вибро на SUCCESS/другие
  действия, вибро-превью.