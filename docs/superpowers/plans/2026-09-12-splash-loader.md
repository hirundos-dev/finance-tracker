# Splash-лоадер «4 точки» Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Убрать «странное лого» в окне старта: показывать на старте приложения Compose-splash с анимированным лоадером «4 точки» из `loading.svg` до готовности первых данных дашборда (мин. 600 мс), с темо-зависимыми цветами, и сделать системный splash (API 31+) чистым цветом без иконки.

**Architecture:** `MainActivity` оборачивает `FinanceTrackerApp` в `Box`; поверх рисуется `AppStartSplash` — контейнер `AnimatedVisibility` + `SplashScreen`. Готовность данных = `FinanceViewModel.allMonthsData != null` (тот же `StateFlow`, что читает `Dashboard.kt:75`). `LoaderDots` — stateless-компонент на `rememberInfiniteTransition` (период 1432 мс, stagger 20%). Системный splash API 31+ настраивается через `values-v31/themes.xml` (фон = `splash_background`, иконка = прозрачный vector). Новые зависимости не подключаются.

**Tech Stack:** Kotlin, Jetpack Compose, `AnimatedVisibility`, `rememberInfiniteTransition`, Hilt (существующие ViewModels), ресурсы `values-v31/themes.xml`.

## Global Constraints
- Новая зависимость не подключается (без `core-splashscreen`).
- Строки в `res/values/strings.xml` (без hardcode).
- `minSdk 26`, `compileSdk/targetSdk 36`.
- Каждый новый `@Preview` должен компилироваться, обёрнут в `FinanceTrackerTheme`.
- Все user-visible строки — через `stringResource`.
- Цвета только из `FinanceTheme.colors` / `R.color.*` (токены).
- Не менять `LoadingBlock` и остальные экраны (вне скоупа).
- Проверка: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --console=plain` (таймаут команды ≥ 600000 мс).
- Коммит после всех задач одним логическим коммитом.
- После реализации — запись в `docs/history.md` и `docs/backlog.md` (п. 9.8, статус `idea` → `done`).

---

### Task 1: Компонент `LoaderDots`

Анимированный лоадер: пилюля `backgroundSurface02`, внутри 4 точки, волна проходит слева направо (scale 1→1.5 и подъём по Y у активной точки), активная — `brandDefault`, пассивные — `textSoft`. Период цикла 1432 мс, stagger между точками 20% периода.

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/LoaderDots.kt`

**Interfaces:**
- Consumes: `FinanceTheme.colors` (`brandDefault`, `textSoft`, `backgroundSurface02`), токен `Radius.full`.
- Produces: `@Composable fun LoaderDots(size: Dp = 120.dp, modifier: Modifier = Modifier)` — используется в Task 2.

- [ ] **Step 1: Создать файл `LoaderDots.kt`**

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.tokens.Radius
import kotlin.math.PI
import kotlin.math.cos

private const val LoaderDotsPeriodMillis = 1432
private const val LoaderDotsStaggerScale = 0.20f
private const val LoaderDotsPeakScale = 1.5f

@Composable
fun LoaderDots(
    size: Dp = 120.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "loaderDots")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = LoaderDotsPeriodMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loaderDotsProgress"
    )

    val activeColor = FinanceTheme.colors.brandDefault
    val inactiveColor = FinanceTheme.colors.textSoft
    val pillColor = FinanceTheme.colors.backgroundSurface02

    val dotSize = size * 0.10f
    val density = LocalDensity.current
    val peakHeightPx = with(density) { (dotSize * 0.60f).toPx() }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(Radius.full))
            .background(pillColor),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = size * 0.08f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                val phase = (progress + 0.5f - index * LoaderDotsStaggerScale + 1f) % 1f
                val pulse = (1f - cos(2f * PI.toFloat() * phase)) / 2f
                val dotColor = lerp(inactiveColor, activeColor, pulse)
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .graphicsLayer {
                            translationY = -pulse * peakHeightPx
                            scaleX = 1f + pulse * (LoaderDotsPeakScale - 1f)
                            scaleY = 1f + pulse * (LoaderDotsPeakScale - 1f)
                        }
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Preview
@Composable
private fun LoaderDotsPreview() {
    FinanceTrackerTheme {
        LoaderDots()
    }
}
```

Примечание по типам: `progress` — `Float` в [0,1), `phase` — `Float` в [0,1) (формула `+0.5 − index·stagger` даёт каскад пиков слева направо: точка 0 пик на при 0%, точка 3 на 60% периода, как в SVG); `pulse` в [0,1] — косинусоидальный импульс каждой точки (пик на середине). `peakHeightPx` — подъём активной точки по Y в px; `LoaderDotsPeakScale = 1.5f` — масштаб импульса из SVG. Импорт `androidx.compose.ui.platform.LocalDensity` обязателен.

- [ ] **Step 2: Проверить компиляцию компонента**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:compileDebugKotlin --console=plain`
Expected: `BUILD SUCCESSFUL` (без ошибок типов/`LocalDensity`).

- [ ] **Step 3: Визуальный снапшот (опционально, если есть эмулятор)**

Запустить приложение, убедиться: пилюля фон-цвет темы, волна проходит слева направо, активная точка `brandDefault`. Если эмулятора нет — пропустить с пометкой в self-check.

---

### Task 2: `SplashScreen` + контейнер `AppStartSplash`

Экран на весь размер с фоном `backgroundSurface02`, по центру `LoaderDots`, семантика `liveRegion = Polite` и `contentDescription`. `AppStartSplash` — состояние показа: скрыть через `AnimatedVisibility` (exit fade 300 мс), когда данные готовы И прошло ≥ 600 мс.

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/components/SplashScreen.kt`

**Interfaces:**
- Consumes: `LoaderDots(size, modifier)` (Task 1), `FinanceViewModel.allMonthsData` (`StateFlow<List<FinanceViewModel.MonthSummary>?>`), `R.string.loading` (Task 3), `FinanceTheme.colors.backgroundSurface02`.
- Produces: `@Composable fun SplashScreen(modifier: Modifier = Modifier)` и `@Composable fun AppStartSplash(viewModel: FinanceViewModel, modifier: Modifier = Modifier)` — использует `MainActivity` в Task 4.

- [ ] **Step 1: Создать файл `SplashScreen.kt`**

```kotlin
package com.example.financetrackercompose.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.viewmodels.FinanceViewModel
import kotlinx.coroutines.delay

private const val SplashMinShowMillis = 600L

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(R.string.loading)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FinanceTheme.colors.backgroundSurface02)
            .semantics {
                contentDescription = loadingLabel
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.Center
    ) {
        LoaderDots()
    }
}

@Composable
fun AppStartSplash(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val monthSummaryList by viewModel.allMonthsData.collectAsStateWithLifecycle()
    val dataReady = monthSummaryList != null

    var minShown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SplashMinShowMillis)
        minShown = true
    }
    val visible = !(dataReady && minShown)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(300)),
        modifier = modifier
    ) {
        SplashScreen()
    }
}

@Preview
@Composable
private fun SplashScreenPreview() {
    FinanceTrackerTheme {
        SplashScreen()
    }
}
```

Убрать неиспользуемые импорты: `Text` не используется — в этой версии импорта нет; `FinanceViewModel` используется в `AppStartSplash`, импорт нужен. `MutableStateFlow`/`StateFlow` здесь не нужны, `collectAsStateWithLifecycle` уже есть.

- [ ] **Step 2: Добавить строку `loading` в `strings.xml`** (Task 3 связан ресурсами; строка нужна именно здесь — внести в этот же шаг)

Добавить в `app/src/main/res/values/strings.xml`:

```xml
    <string name="loading">Загрузка</string>
```

- [ ] **Step 3: Проверить компиляцию**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:compileDebugKotlin --console=plain`
Expected: `BUILD SUCCESSFUL`.

---

### Task 3: Ресурсы системного splash (API 31+)

Системный splash на Android 12+ должен показывать чистый цвет без иконки лаунчера: фон = `@color/splash_background`, иконка = прозрачный vector.

**Files:**
- Create: `app/src/main/res/values-v31/themes.xml`
- Create: `app/src/main/res/drawable/ic_splash_transparent.xml`
- Modify: `app/src/main/res/values/colors.xml`

**Interfaces:**
- Consumes: — (чистые ресурсы).
- Produces: стиль `Theme.FinanceTrackerCompose` (переопределение для API 31+) с `android:windowSplashScreenBackground` / `android:windowSplashScreenAnimatedIcon`; `@color/splash_background`; `@drawable/ic_splash_transparent`.

- [ ] **Step 1: Добавить цвет `splash_background`**

В `app/src/main/res/values/colors.xml` после `launcher_default_bg`:

```xml
    <color name="splash_background">#FAFAFA</color>
```

Значение `#FAFAFA` — `Gray98` (светлая `backgroundSurface02`) из `ui/theme/Primitives.kt:31`. Фиксированный: системный splash не знает Compose-темы, компромисс задокументирован в спеке/рисках.

- [ ] **Step 2: Создать прозрачную иконку**

`app/src/main/res/drawable/ic_splash_transparent.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#00000000"
        android:pathData="M0,0h24v24h-24z" />
</vector>
```

- [ ] **Step 3: Создать `values-v31/themes.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.FinanceTrackerCompose" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowSplashScreenBackground">@color/splash_background</item>
        <item name="android:windowSplashScreenAnimatedIcon">@drawable/ic_splash_transparent</item>
        <item name="android:postSplashScreenTheme">@style/Theme.FinanceTrackerCompose</item>
    </style>
</resources>
```

- [ ] **Step 4: Проверить сборку ресурсов**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:processDebugResources --console=plain`
Expected: `BUILD SUCCESSFUL` (нет ошибок aapt на `windowSplashScreen*`).

---

### Task 4: Интеграция в `MainActivity`

Оборачиваем `FinanceTrackerApp` в `Box`, поверх рисуем `AppStartSplash(viewModel)`. Изменения только в `setContent` — бизнес-логика (иконка, onError) не трогается.

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/MainActivity.kt` (в `setContent`, внутри `FinanceTrackerTheme`)

**Interfaces:**
- Consumes: `AppStartSplash(viewModel, modifier)` (Task 2).
- Produces: — (итоговое приложение).

- [ ] **Step 1: Обернуть `FinanceTrackerApp` в `Box`**

В `MainActivity.kt` строка 104–111 (текущий вызов `FinanceTrackerApp(...)`) заменяется на:

```kotlin
                Box(modifier = Modifier.fillMaxSize()) {
                    FinanceTrackerApp(
                        viewModel = viewModel,
                        categoriesViewModel = categoriesViewModel,
                        goalsViewModel = goalsViewModel,
                        backupViewModel = backupViewModel,
                        settingsViewModel = settingsViewModel,
                        eventHelper = eventHelper
                    )
                    AppStartSplash(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
```

- [ ] **Step 2: Обновить импорты**

Добавить (в алфавитном порядке существующих импортов):

```kotlin
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.example.financetrackercompose.ui.components.AppStartSplash
```

- [ ] **Step 3: Проверить компиляцию**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:compileDebugKotlin --console=plain`
Expected: `BUILD SUCCESSFUL`.

---

### Task 5: Полная верификация + документация + коммит

**Files:**
- Modify: `docs/history.md` (новая запись в начало), `docs/backlog.md` (п. 9.8 → `done`)

- [ ] **Step 1: Полный прогон сборки и тестов**

Run: `$env:JAVA_HOME='C:\Program Files\Android\Android Studio1\jbr'; .\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --console=plain` (timeout ≥ 600000)
Expected: `BUILD SUCCESSFUL` для обоих; `testDebugUnitTest` — 151 тест, 0 failures.

- [ ] **Step 2: Обновить `docs/history.md`** (запись в начало, в формате существующих)

```markdown
### 2026-09-12 — feat: splash с анимированным лоадером «4 точки» на старте приложения

| | |
|---|---|
| 🔍 Root Cause | На старте системный splash (API 31+) показывал лаунчер-иконку («странное лого»), затем Dashboard держал `LoadingBlock` до готовности данных (`monthSummaryList == null`). Отдельного сплash-экрана не было — `MainActivity` сразу рендерил `FinanceTrackerApp`. |
| 🔧 Fix | Создан `LoaderDots` — stateless-компонент (пилюля `backgroundSurface02`, 4 точки, волна слева направо, период 1432 мс, stagger 20%, активная `brandDefault`/пассивные `textSoft`). `SplashScreen` — полноэкранный фон `backgroundSurface02` + `LoaderDots` по центру. `AppStartSplash` в `MainActivity` поверх `FinanceTrackerApp` скрывается через `AnimatedVisibility` (fade 300 мс) при `allMonthsData != null` AND ≥ 600 мс. Системный splash API 31+: `values-v31/themes.xml` — фон `@color/splash_background` (#FAFAFA, Gray98), иконка — прозрачный vector. Строка `loading`. |
| 📡 Blast Zone | Новые: `LoaderDots.kt`, `SplashScreen.kt`, `values-v31/themes.xml`, `ic_splash_transparent.xml`; изменены: `MainActivity.kt` (обёртка Box + сплash), `colors.xml`, `strings.xml`. Не тронуты: `LoadingBlock`, прочие экраны, навигация, ViewModels (кроме чтения), Hilt-граф. `compileDebugKotlin` — BUILD SUCCESSFUL; `testDebugUnitTest` — BUILD SUCCESSFUL (151 тест, 0 failures). |
| ⚠️ Risks | 1) Системный splash (первый кадр API 31+) фиксированный светлый — пользователь тёмной темы увидит светлый фон <1 с (компромисс без `core-splashscreen`). 2) Живого рендера на устройстве нет — анимация/цвета проверены только сборкой; нужен запуск на API 26 и 31+. |
| ✅ How to Verify | 1) `compileDebugKotlin` + `testDebugUnitTest` — BUILD SUCCESSFUL (151/0). 2) Запуск на API 26–30: Compose-сплash с точками сразу, потом данные без `LoadingBlock`. 3) Запуск на API 31+: системный splash — чистый цвет без иконки, затем точки. 4) Обе темы: точки видны, фон адаптивен. |
```

- [ ] **Step 3: Обновить `docs/backlog.md` (п. 9.8)**

Заменить:

```markdown
### 9.8 Экран загрузки
**Status:** idea

**Идея:** сделать более приятным. Сейчас просто логотип в плохом разрешении; хочется красивого, учитывающего тему приложения.
```

на:

```markdown
### 9.8 Экран загрузки
**Status:** done

**Реализовано (2026-09-12):** Compose-splash с анимированным лоадером «4 точки» из `loading.svg` (волна слева направо, период 1432 мс, stagger 20%, цвета из токенов темы). Показывается на старте в `MainActivity` поверх `FinanceTrackerApp`, скрывается при готовности `allMonthsData` (мин. 600 мс, fade). Системный splash API 31+ — чистый цвет без иконки (`values-v31/themes.xml`). Файлы: `LoaderDots.kt`, `SplashScreen.kt`. Детали — history.md.
```

- [ ] **Step 4: Стейджить только свои файлы и закоммитить**

```bash
git add app/src/main/java/com/example/financetrackercompose/MainActivity.kt app/src/main/java/com/example/financetrackercompose/ui/components/LoaderDots.kt app/src/main/java/com/example/financetrackercompose/ui/components/SplashScreen.kt app/src/main/res/values-v31/themes.xml app/src/main/res/drawable/ic_splash_transparent.xml app/src/main/res/values/colors.xml app/src/main/res/values/strings.xml docs/history.md docs/backlog.md docs/superpowers/specs/2026-09-12-splash-loader-design.md
git commit -m "feat: splash screen with animated loader dots (loading.svg)"
```

Перед коммитом проверить `git status` — не включать чужие/пред-существующие изменения (`.idea/*`, deploymentTargetSelector).

---

## Self-Review

**1. Spec coverage:**
- Требование 1 (сплash на старте) → Task 4 (Box + `AppStartSplash`). ✅
- Требование 2 (скрытие при `allMonthsData != null`, мин. 600 мс) → Task 2 `AppStartSplash`. ✅
- Требование 3 (fade) → Task 2 (`fadeOut` 300 мс). ✅
- Требование 4 (токены темы) → Task 1 (`FinanceTheme.colors`). ✅
- Требование 5 (один полный цикл заметен) → мин. 600 мс ≈ два цикла почти; гарантирует видимость волны. ✅
- Требование 6 (системный splash без иконки) → Task 3. ✅
- Требование 7 (без зависимостей) → соблюдено, только Compose API. ✅
- Требование 8 (`LoadingBlock` не трогать) → не трогается. ✅

**2. Placeholder scan:** Конкретный код в каждом шаге; «опционально» только в визуальном снапшоте Task 1 с явной альтернативой. ✅

**3. Type consistency:**
- `LoaderDots(size: Dp = 120.dp, modifier: Modifier = Modifier)` — Task 1 → Task 2. ✅
- `AppStartSplash(viewModel: FinanceViewModel, modifier: Modifier = Modifier)` — Task 2 → Task 4. ✅
- `FinanceViewModel.allMonthsData` тип `StateFlow<List<MonthSummary>?>` согласован (FinanceViewModel.kt:53). ✅
- `radius.full` = `999.dp` — пилюля (Spacing.kt:14–20). ✅