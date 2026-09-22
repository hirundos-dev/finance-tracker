# 9.15 Language Selection (EN/RU/SYSTEM) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Переключение языка приложения (English / Русский / Системный) отдельным экраном в Настройках, формат дат `dd.MM.yyyy` сохраняется для обеих локалей.

**Architecture:** Каркас темы (enum → DataStore → repo → VM → экран) + применение локали через `attachBaseContext` (appcompat отсутствует). `AppLocaleManager` (Hilt-синглтон) кэширует `Locale` и пересохраняет через `Locale.setDefault`; `MainActivity.attachBaseContext` оборачивает base-контекст в конфигурацию с выбранной локалью; смена языка → `recreate()`.

**Tech Stack:** Kotlin, Hilt, Jetpack Compose, DataStore, MockK/Kotest/junit, java.time (для DateUtils).

## Global Constraints

- minSdk = 26; appcompat в зависимостях НЕТ → `AppCompatDelegate.setApplicationLocales` недоступен.
- Формат даты `dd.MM.yyyy` НЕ меняется (решение пользователя №3); `DateMask` не трогаем.
- `android:localeConfig` в манифест НЕ добавляем (управление языком только внутри приложения).
- Recreate при смене языка — согласовано (стек навигации сбрасывается).
- Все пользовательские строки — в `res/values*/strings.xml`, плейсхолдеры/plurals 1:1 между RU и EN.
- `collectAsStateWithLifecycle()` для нового экрана (конвенция AGENTS.md).
- Каждый логический батч — отдельный коммит; перед коммитом `./gradlew testDebugUnitTest` + `:app:compileDebugKotlin`.
- Окружение: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"`, вывод в файл из-за PowerShell-редиректа.

---

### Task 1: `LanguageMode` enum + репозиторий + тесты

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/ui/theme/LanguageMode.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/data/UserPreferencesRepository.kt:18-42`
- Test: `app/src/test/java/com/example/financetrackercompose/data/UserPreferencesRepositoryTest.kt`

**Interfaces:**
- Consumes: `ThemeMode`-паттерн (существующий).
- Produces: `enum class LanguageMode { SYSTEM, RU, EN; fun toLocale(systemLocale: Locale): Locale }`; `UserPreferencesRepository.languageMode: Flow<LanguageMode>` + `suspend fun setLanguageMode(mode: LanguageMode)`. Потребляется Task 2 (`AppLocaleManager`) и Task 3 (`LanguageViewModel`).

- [ ] **Step 1: Write the failing test**

Создать `LanguageMode.kt`:

```kotlin
package com.example.financetrackercompose.ui.theme

import java.util.Locale

enum class LanguageMode {
    SYSTEM,
    RU,
    EN;

    fun toLocale(systemLocale: Locale): Locale = when (this) {
        SYSTEM -> systemLocale
        RU -> Locale.forLanguageTag("ru")
        EN -> Locale.forLanguageTag("en")
    }
}
```

Добавить в `UserPreferencesRepositoryTest.kt` (после тестов themeMode) 4 теста:

```kotlin
    @Test
    fun `languageMode defaults to SYSTEM`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.languageMode.test {
            awaitItem() shouldBe LanguageMode.SYSTEM
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setLanguageMode persists and emits selected mode`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.languageMode.test {
            awaitItem() shouldBe LanguageMode.SYSTEM

            repository.setLanguageMode(LanguageMode.EN)
            val emitted = awaitItem()
            emitted shouldBe LanguageMode.EN
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setLanguageMode overwrites previous selection`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.languageMode.test {
            awaitItem() shouldBe LanguageMode.SYSTEM

            repository.setLanguageMode(LanguageMode.EN)
            awaitItem() shouldBe LanguageMode.EN

            repository.setLanguageMode(LanguageMode.RU)
            awaitItem() shouldBe LanguageMode.RU
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `persisted language survives re-creation of repository`() = runTest {
        val file = File(temporaryFolder.root, "test.preferences_pb")

        val firstScope = CoroutineScope(UnconfinedTestDispatcher())
        val first = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(
                scope = firstScope,
                produceFile = { file }
            )
        )
        first.setLanguageMode(LanguageMode.RU)
        firstScope.cancel()

        val second = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file }
            )
        )
        second.languageMode.test {
            awaitItem() shouldBe LanguageMode.RU
            cancelAndIgnoreRemainingEvents()
        }
    }
```

Добавить импорт в тест: `import com.example.financetrackercompose.ui.theme.LanguageMode`.

- [ ] **Step 2: Run test to verify it fails**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.data.UserPreferencesRepositoryTest" --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task1-red.log"`
Expected: FAIL — `UserPreferencesRepository` не имеет `languageMode`.

- [ ] **Step 3: Implement repository support**

`UserPreferencesRepository.kt`:

```kotlin
import com.example.financetrackercompose.ui.theme.LanguageMode
import com.example.financetrackercompose.ui.theme.ThemeMode
...
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val PRIVACY_HIDE_ENABLED = booleanPreferencesKey("privacy_hide_enabled")
        val PRIVACY_HINT_NEVER = booleanPreferencesKey("privacy_hint_never")
    }
...
    val languageMode: Flow<LanguageMode> = dataStore.data.map { preferences ->
        preferences[Keys.LANGUAGE_MODE]?.let { stored ->
            LanguageMode.entries.firstOrNull { it.name == stored }
        } ?: LanguageMode.SYSTEM
    }
...
    suspend fun setLanguageMode(mode: LanguageMode) {
        dataStore.edit { preferences ->
            preferences[Keys.LANGUAGE_MODE] = mode.name
        }
    }
```

- [ ] **Step 4: Run test to verify it passes**

Run: та же команда из Step 2.
Expected: PASS, 12/12 в файле.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/ui/theme/LanguageMode.kt app/src/main/java/com/example/financetrackercompose/data/UserPreferencesRepository.kt app/src/test/java/com/example/financetrackercompose/data/UserPreferencesRepositoryTest.kt
git commit -m "feat: LanguageMode enum + DataStore language setting + tests (9.15)"
```

---

### Task 2: `AppLocaleManager` + Application + MainActivity

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/utils/AppLocaleManager.kt`
- Test: `app/src/test/java/com/example/financetrackercompose/utils/AppLocaleManagerTest.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/FinanceTrackerApplication.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/MainActivity.kt:1-20,49-51`

**Interfaces:**
- Consumes: `UserPreferencesRepository.languageMode` (Task 1).
- Produces: `@Singleton class AppLocaleManager @Inject constructor(repo)` с `suspend fun initFromPreferences()`, `fun wrapLocale(base: Context): Context`, `suspend fun setLanguageMode(mode)`; `val cachedLocale: Locale`. Потребляется из `FinanceTrackerApplication` и `LanguageViewModel` (Task 3).

- [ ] **Step 1: Write the failing test**

Создать `AppLocaleManagerTest.kt`:

```kotlin
package com.example.financetrackercompose.utils

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.ui.theme.LanguageMode
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.util.Locale

class AppLocaleManagerTest {

    private fun managerWith(mode: LanguageMode): AppLocaleManager {
        val repository = mockk<UserPreferencesRepository>(relaxed = true) {
            every { languageMode } returns MutableStateFlow(mode)
        }
        val manager = AppLocaleManager(repository)
        return manager
    }

    @Test
    fun `initFromPreferences SYSTEM keeps system locale`() = runTest {
        val systemLocale = Locale.getDefault()
        val manager = managerWith(LanguageMode.SYSTEM)

        manager.initFromPreferences()

        manager.cachedLocale.language shouldBe systemLocale.language
    }

    @Test
    fun `setLanguageMode RU sets locale and persists`() = runTest {
        val repository = mockk<UserPreferencesRepository>(relaxed = true) {
            every { languageMode } returns MutableStateFlow(LanguageMode.SYSTEM)
        }
        val manager = AppLocaleManager(repository)

        manager.setLanguageMode(LanguageMode.RU)

        manager.cachedLocale.language shouldBe "ru"
        coVerify { repository.setLanguageMode(LanguageMode.RU) }
    }

    @Test
    fun `wrapLocale wraps with cached locale configuration`() {
        val manager = managerWith(LanguageMode.EN)
        val resources = mockk<Resources>(relaxed = true) {
            every { configuration } returns Configuration()
        }
        val wrapped = mockk<Context>()
        val base = mockk<Context>(relaxed = true) {
            every { resources } returns resources
            every { createConfigurationContext(any()) } returns wrapped
        }

        val result = manager.wrapLocale(base)

        result shouldBe wrapped
        verify { base.createConfigurationContext(any()) }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.AppLocaleManagerTest" --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task2-red.log"`
Expected: FAIL — `AppLocaleManager` unresolved.

- [ ] **Step 3: Implement `AppLocaleManager`**

Создать `AppLocaleManager.kt`:

```kotlin
package com.example.financetrackercompose.utils

import android.content.Context
import android.content.res.Configuration
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.ui.theme.LanguageMode
import kotlinx.coroutines.flow.first
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppLocaleManager @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) {
    private val systemLocale: Locale = Locale.getDefault()

    @Volatile
    var cachedLocale: Locale = systemLocale
        private set

    suspend fun initFromPreferences() {
        apply(userPreferencesRepository.languageMode.first())
    }

    fun wrapLocale(base: Context): Context {
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(cachedLocale)
        return base.createConfigurationContext(configuration)
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        apply(mode)
        userPreferencesRepository.setLanguageMode(mode)
    }

    private fun apply(mode: LanguageMode) {
        cachedLocale = mode.toLocale(systemLocale)
        Locale.setDefault(cachedLocale)
    }
}
```

- [ ] **Step 4: Implement Application и MainActivity**

`FinanceTrackerApplication.kt`:

```kotlin
package com.example.financetrackercompose

import android.app.Application
import com.example.financetrackercompose.utils.AppLocaleManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.runBlocking

@HiltAndroidApp
class FinanceTrackerApplication : Application() {

    @Inject
    lateinit var localeManager: AppLocaleManager

    override fun onCreate() {
        super.onCreate()
        runBlocking { localeManager.initFromPreferences() }
    }
}
```

`MainActivity.kt` — добавить импорт `android.content.Context` и метод:

```kotlin
    override fun attachBaseContext(newBase: Context) {
        val manager = (newBase.applicationContext as? FinanceTrackerApplication)?.localeManager
        super.attachBaseContext(manager?.wrapLocale(newBase) ?: newBase)
    }
```

- [ ] **Step 5: Run tests + compile**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.AppLocaleManagerTest" :app:compileDebugKotlin --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task2-green.log"`
Expected: PASS + BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/utils/AppLocaleManager.kt app/src/test/java/com/example/financetrackercompose/utils/AppLocaleManagerTest.kt app/src/main/java/com/example/financetrackercompose/FinanceTrackerApplication.kt app/src/main/java/com/example/financetrackercompose/MainActivity.kt
git commit -m "feat: AppLocaleManager applies app locale at startup (9.15)"
```

---

### Task 3: `LanguageViewModel` + маршрут + NavGraph + Settings entry + строки

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/viewmodels/LanguageViewModel.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/navigation/Screen.kt:26`
- Modify: `app/src/main/java/com/example/financetrackercompose/navigation/NavGraph.kt:139-152`
- Modify: `app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt:14-15,110-141`
- Modify: `app/src/main/res/values/strings.xml:95-97`

**Interfaces:**
- Consumes: `LanguageMode` + `repo.languageMode/setLanguageMode` (Task 1), `AppLocaleManager` (Task 2).
- Produces: VM контракт `LanguageViewModel.languageMode: StateFlow<LanguageMode>` + `setLanguageMode(mode)`; маршрут `Screen.Language`; `NavGraph`-рноут; `ActionCard` в Settings. Потребляется Task 4 (`LanguageScreen`).

- [ ] **Step 1: Создать `LanguageViewModel`** (контракт как `ThemeViewModel`)

`LanguageViewModel.kt`:

```kotlin
package com.example.financetrackercompose.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.ui.theme.LanguageMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LanguageViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val languageMode: StateFlow<LanguageMode> = userPreferencesRepository.languageMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LanguageMode.SYSTEM
    )

    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch {
            userPreferencesRepository.setLanguageMode(mode)
        }
    }
}
```

- [ ] **Step 2: Добавить маршрут и рноут**

`Screen.kt` (рядом с `Theme`):

```kotlin
    object Language : Screen("language")
```

`NavGraph.kt` — после блока `Screen.Theme` (строки 140-152) добавить:

```kotlin
        composable(
            route = Screen.Language.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            val languageViewModel: LanguageViewModel = hiltViewModel()
            LanguageScreen(
                languageViewModel = languageViewModel,
                navController = navController
            )
        }
```

Импорт: `import com.example.financetrackercompose.viewmodels.LanguageViewModel`. (`LanguageScreen` создаётся в Task 4 — чтобы компилировалось, пакет `screens`; реноут добавить вместе с Task 4 или сразу создать заглушку. Предпочтительно: реноут в Task 3, а `LanguageScreen` в Task 4 — тогда коммит Task 3 не компилируется. Требование «каждый коммит компилируется» → реноут перенести в Task 4.)

**Решение:** реноут и импорт `LanguageScreen` реализуем в Task 4. В Task 3 — только VM + `Screen.Language` + строки + Settings-карта (Settings-карта ссылается только на `Screen.Language.route`, компилируется без экрана).

- [ ] **Step 3: Строки и Settings entry**

`strings.xml` — после блока theme (строки 95-97):

```xml
    <string name="settings_language">Язык</string>
    <string name="settings_language_subtitle">Русский, английский или системный</string>
    <string name="language_system">Системный</string>
    <string name="language_russian">Русский</string>
    <string name="language_english">English</string>
```

`SettingsScreen.kt` — импорт `Icons.Default.Language`, вставить ActionCard (после блока «Тема», строки 110-125):

```kotlin
            item {
                ActionCard(
                    icon = {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = null,
                            tint = FinanceTheme.colors.extraDefault,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    iconBackground = FinanceTheme.colors.extraMuted,
                    title = stringResource(R.string.settings_language),
                    subtitle = stringResource(R.string.settings_language_subtitle),
                    onClick = { navController.navigate(Screen.Language.route) }
                )
            }
```

- [ ] **Step 4: Compile + test**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task3.log"`
Expected: BUILD SUCCESSFUL (193+4=197 tests).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/viewmodels/LanguageViewModel.kt app/src/main/java/com/example/financetrackercompose/navigation/Screen.kt app/src/main/java/com/example/financetrackercompose/screens/SettingsScreen.kt app/src/main/res/values/strings.xml
git commit -m "feat: LanguageViewModel + Settings entry + strings (9.15)"
```

---

### Task 4: `LanguageScreen` (stateless content + @Preview) + NavGraph-рноут

**Files:**
- Create: `app/src/main/java/com/example/financetrackercompose/screens/LanguageScreen.kt`
- Modify: `app/src/main/java/com/example/financetrackercompose/navigation/NavGraph.kt:139-152` (ренот из Task 3)

**Interfaces:**
- Consumes: `LanguageViewModel` (Task 3), `AppLocaleManager` (Task 2) — через `recreate()`.
- Produces: `@Composable fun LanguageScreen(languageViewModel, navController)`; `@Preview LanguageScreenPreview`. Реноут `Screen.Language` из NavGraph.

- [ ] **Step 1: Создать `LanguageScreen`**

`LanguageScreen.kt` (паттерн ThemeScreen; три карточки-строки; recreate через `LaunchedEffect`):

```kotlin
package com.example.financetrackercompose.screens

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.components.BackIcon
import com.example.financetrackercompose.ui.components.CustomNavigationBar
import com.example.financetrackercompose.ui.components.RadioButton
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.ui.theme.LanguageMode
import com.example.financetrackercompose.ui.tokens.Radius
import com.example.financetrackercompose.ui.tokens.Spacing
import com.example.financetrackercompose.viewmodels.LanguageViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageScreen(
    languageViewModel: LanguageViewModel,
    navController: NavController
) {
    val currentMode by languageViewModel.languageMode.collectAsStateWithLifecycle()
    LanguageScreenContent(
        currentMode = currentMode,
        navController = navController,
        onSelectMode = languageViewModel::setLanguageMode
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageScreenContent(
    currentMode: LanguageMode,
    navController: NavController,
    onSelectMode: (LanguageMode) -> Unit
) {
    val context = LocalContext.current
    var previousMode by remember { mutableStateOf<LanguageMode?>(null) }
    LaunchedEffect(currentMode) {
        if (previousMode != null && previousMode != currentMode) {
            (context as? Activity)?.recreate()
        }
        previousMode = currentMode
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.settings_language),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues)
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            LanguageOption(
                title = stringResource(R.string.language_system),
                selected = currentMode == LanguageMode.SYSTEM,
                onClick = { onSelectMode(LanguageMode.SYSTEM) }
            )
            LanguageOption(
                title = stringResource(R.string.language_russian),
                selected = currentMode == LanguageMode.RU,
                onClick = { onSelectMode(LanguageMode.RU) }
            )
            LanguageOption(
                title = stringResource(R.string.language_english),
                selected = currentMode == LanguageMode.EN,
                onClick = { onSelectMode(LanguageMode.EN) }
            )
        }
    }
}

@Composable
private fun LanguageOption(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = if (selected) FinanceTheme.colors.brandMuted else FinanceTheme.colors.backgroundSurface01,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault,
                modifier = Modifier.weight(1f)
            )
            RadioButton(
                selected = selected,
                onClick = onClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun LanguageScreenPreview() {
    FinanceTrackerTheme {
        val navController = rememberNavController()
        LanguageScreenContent(
            currentMode = LanguageMode.SYSTEM,
            navController = navController,
            onSelectMode = {}
        )
    }
}
```

- [ ] **Step 2: Реноут в NavGraph** (перенести из описания Task 3)

`NavGraph.kt` — после блока Theme (140-152):

```kotlin
        composable(
            route = Screen.Language.route,
            enterTransition = { forwardTransition() },
            exitTransition = { backwardTransition() },
            popEnterTransition = { popBackwardTransition() },
            popExitTransition = { popForwardTransition() }
        ) {
            val languageViewModel: LanguageViewModel = hiltViewModel()
            LanguageScreen(
                languageViewModel = languageViewModel,
                navController = navController
            )
        }
```

Импорты: `import android.icu.util.Locale` не нужен; добавить
`import com.example.financetrackercompose.viewmodels.LanguageViewModel`.

- [ ] **Step 3: Compile + test**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task4.log"`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/screens/LanguageScreen.kt app/src/main/java/com/example/financetrackercompose/navigation/NavGraph.kt
git commit -m "feat: LanguageScreen with system/russian/english selection (9.15)"
```

---

### Task 5: Локализация `DateUtils` + тесты

**Files:**
- Modify: `app/src/main/java/com/example/financetrackercompose/utils/DateUtils.kt:10-30,32-50,86-128,162-183`
- Test: `app/src/test/java/com/example/financetrackercompose/utils/DateUtilsTest.kt`

**Interfaces:**
- Consumes: `Locale.getDefault()` (после `Locale.setDefault` из Task 2 = app-локаль).
- Produces: те же функции с опциональным `locale: Locale` (default `Locale.getDefault()`) — source-compatible со всеми call-sites.

- [ ] **Step 1: Write the failing test**

Обновить `DateUtilsTest.kt` — добавить RU (через locale-параметр) и EN-кейсы:

```kotlin
package com.example.financetrackercompose.utils

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

private val ru = Locale.forLanguageTag("ru")
private val en = Locale.forLanguageTag("en")

class DateUtilsTest {

    @Test
    fun `getMonthName january ru`() {
        getMonthName(0, ru) shouldBe "Январь"
    }

    @Test
    fun `getMonthName january en`() {
        getMonthName(0, en) shouldBe "January"
    }

    @Test
    fun `getMonthName december ru`() {
        getMonthName(11, ru) shouldBe "Декабрь"
    }

    @Test
    fun `getMonthName out of range`() {
        getMonthName(12, ru) shouldBe ""
    }

    @Test
    fun `getMonthNameGenitive january ru`() {
        getMonthNameGenitive(0, ru) shouldBe "января"
    }

    @Test
    fun `getMonthNameGenitive january en equals nominative`() {
        getMonthNameGenitive(0, en) shouldBe "January"
    }

    @Test
    fun `getMonthNameGenitive december ru`() {
        getMonthNameGenitive(11, ru) shouldBe "декабря"
    }

    @Test
    fun `getShortMonthName january ru and en`() {
        getShortMonthName(0, ru) shouldBe "янв"
        getShortMonthName(0, en) shouldBe "Jan"
    }
    ...
```

Остальные существующие тесты обновить на locale-параметр (`ru`) и добавить EN-версии для `toHistoryDateLabel` / `formatPeriodLabel` / `formatDateTime`:

- `toHistoryDateLabel(now, ru)` → «Сегодня», `toHistoryDateLabel(now, en)` → "Today"
- `toHistoryDateLabel(yesterday, ru)` → «Вчера», `en` → "Yesterday"
- `toHistoryDateLabel(older, ru)` → «15 марта»
- `formatDateTime(date)` c locale-параметром — проверить «17», «2026», «14:30».

- [ ] **Step 2: Run test to verify it fails**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest --tests "com.example.financetrackercompose.utils.DateUtilsTest" --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task5-red.log"`
Expected: FAIL — несовпадение сигнатур (locale-параметр).

- [ ] **Step 3: Implement**

`DateUtils.kt` — заменить блок строк 10–30 и переписать функции с locale-параметрами:

```kotlin
package com.example.financetrackercompose.utils

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val defaultLocale: Locale
    get() = Locale.getDefault()

fun getMonthName(month: Int, locale: Locale = defaultLocale): String {
    if (month !in 0..11) return ""
    return LocalDate.of(2024, month + 1, 1)
        .format(DateTimeFormatter.ofPattern("MMMM", locale))
}

fun getMonthNameGenitive(month: Int, locale: Locale = defaultLocale): String {
    if (month !in 0..11) return ""
    return LocalDate.of(2024, month + 1, 15)
        .format(DateTimeFormatter.ofPattern("d MMMM", locale))
        .substringAfter(" ")
}

fun getShortMonthName(month: Int, locale: Locale = defaultLocale): String {
    if (month !in 0..11) return ""
    return LocalDate.of(2024, month + 1, 1)
        .format(DateTimeFormatter.ofPattern("MMM", locale))
        .removeSuffix(".")
}
```

`formatPeriodShort`, `formatPeriodLabel`, `toHistoryDateLabel`, `formatDateTime` — добавить параметр `locale: Locale = defaultLocale`, пробросить во внутренние вызовы, «Сегодня/Вчера» через хелпер:

```kotlin
private fun todayWord(locale: Locale): String =
    if (locale.language == "ru") "Сегодня" else "Today"

private fun yesterdayWord(locale: Locale): String =
    if (locale.language == "ru") "Вчера" else "Yesterday"
```

Конкретные замены:
- `formatPeriodLabel(startDate, endDate, locale)` — «Сегодня»→`todayWord(locale)`, «Вчера»→`yesterdayWord(locale)`, месяцы через `locale`.
- `toHistoryDateLabel(timestamp, locale)` и `toHistoryDateLabel(timestamp, now, locale)`.
- `formatDateTime(millis, locale)` — `DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)`.
- `createPeriodDates(startDate, endDate)` не существует — следуйте текущей сигнатуре файла; все месяцы заменить на locale-варианты.

- [ ] **Step 4: Run test to verify it passes**

Run: та же команда из Step 2.
Expected: PASS.

- [ ] **Step 5: Полный тест + compile**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest :app:compileDebugKotlin --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task5-full.log"`
Expected: BUILD SUCCESSFUL (все call-sites компилируются с default-параметром).

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/financetrackercompose/utils/DateUtils.kt app/src/test/java/com/example/financetrackercompose/utils/DateUtilsTest.kt
git commit -m "feat: locale-aware DateUtils (ru/en month names, today/yesterday) (9.15)"
```

---

### Task 6: `values-en/strings.xml` — полный перевод

**Files:**
- Create: `app/src/main/res/values-en/strings.xml`

**Interfaces:**
- Consumes: `values/strings.xml` (RU, 145 строк + 5 новых language-строк).
- Produces: полный EN-перевод, ключи и плейсхолдеры/plurals 1:1.

- [ ] **Step 1: Создать файл с переводом**

Копия структуры RU-файла, перевод каждого `<string>`; plurals `transactions_count_percent` — только `one`/`other` (в EN нет `few`): `%d operation • %d%%` / `%d operations • %d%%`. Новые language-строки:

```xml
    <string name="settings_language">Language</string>
    <string name="settings_language_subtitle">Russian, English or system</string>
    <string name="language_system">System</string>
    <string name="language_russian">Русский</string>
    <string name="language_english">English</string>
```

Обязательно сохранить плейсхолдеры: `%d`, `%1$d`, `%2$d`, `%3$d`, `%4$d`, `%s`, `%1$s`, `%d%%` (убедиться в совпадении количества и порядка с RU).

- [ ] **Step 2: Verify translation parity (key-сравнение)**

Run (PowerShell):
```powershell
$ru = Select-String -Path "app\src\main\res\values\strings.xml" -Pattern 'name="([^"]+)"' | ForEach-Object { $_.Matches[0].Groups[1].Value }
$en = Select-String -Path "app\src\main\res\values-en\strings.xml" -Pattern 'name="([^"]+)"' | ForEach-Object { $_.Matches[0].Groups[1].Value }
Compare-Object $ru $en
```
Expected: выход пустой (наборы ключей идентичны).

- [ ] **Step 3: lint + compile**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:lintDebug :app:compileDebugKotlin --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task6-lint.log"`
Expected: BUILD SUCCESSFUL; без ошибки `MissingTranslation`.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/values-en/strings.xml
git commit -m "feat: English translation (values-en) (9.15)"
```

---

### Task 7: Финальная проверка + docs (history/backlog)

**Files:**
- Modify: `docs/history.md` (новая запись по safe-fix-протоколу)
- Modify: `docs/backlog.md` (9.15 → done)

- [ ] **Step 1: Полный прогон**

Run: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat :app:testDebugUnitTest :app:compileDebugKotlin :app:lintDebug --console=plain *> "C:\Users\User\AppData\Local\Temp\opencode\lang-task7-full.log"`
Expected: BUILD SUCCESSFUL, все тесты PASS (~197+EN-кейсы DateUtils), lint без новых ошибок.

- [ ] **Step 2: Update docs**

`docs/backlog.md` — 9.15: `**Status:** done (2026-09-22)` + блок «Реализовано: экран «Язык» в Настройках (Системный/Русский/English), LANGUAGE через DataStore (`language_mode`), `AppLocaleManager` (attachBaseContext + `Locale.setDefault`), `values-en/strings.xml` — полный перевод, DateUtils локализован (ru-генитив сохранён), формат дат `dd.MM.yyyy` не менялся.»

`docs/history.md` — запись по safe-fix (Root Cause / Fix / Blast Zone / Risks / How to Verify), заголовок `### 2026-09-22 — feat: языки (RU/EN/SYSTEM) — экран «Язык», AppLocaleManager, values-en (backlog 9.15)`.

- [ ] **Step 3: Функциональная проверка (ручная, на устройстве)**

1. Настройки → «Язык» → выбрать English → приложение пересоздаётся, UI на английском.
2. Выбрать «System» (телефон RU) → снова русский; телефон EN → английский.
3. Дата в истории: RU «15 марта», EN «15 March»; «Сегодня»/«Today».
4. Формат ввода даты `dd.MM.yyyy` в обеих локалях.

- [ ] **Step 4: Commit**

```bash
git add docs/history.md docs/backlog.md
git commit -m "docs: 9.15 languages — history/backlog"
```

---

## Self-Review

**Spec coverage:**
- LanguageMode+repo → Task 1 ✓
- AppLocaleManager (attachBaseContext + setDefault) + Application + MainActivity → Task 2 ✓
- LanguageViewModel + маршрут + Settings + строки → Task 3 ✓
- LanguageScreen (3 карточки + recreate) + NavGraph → Task 4 ✓
- DateUtils ru/en, генитив сохранён, «Сегодня/Вчера» → Task 5 ✓
- values-en полный перевод + parity-check → Task 6 ✓
- lint/test/docs → Task 7 ✓
- `localeConfig` НЕ добавляем; формат `dd.MM.yyyy` сохранён; out-of-scope не завезены ✓

**Placeholder scan:** нет TBD/TODO; все шаги с кодом и командами.

**Type consistency:** `LanguageMode{SYSTEM,RU,EN}`, `toLocale(systemLocale)` — Task 1; `AppLocaleManager` сигнатуры — Task 2; VM `languageMode/setLanguageMode` — Task 3; `LanguageScreen(languageViewModel, navController)` — Task 4; `getMonthName(month, locale=default)`, `getMonthNameGenitive`, `getShortMonthName`, `formatPeriodLabel(start,end,locale)`, `toHistoryDateLabel(ts,locale)/(ts,now,locale)`, `formatDateTime(ts,locale)` — Task 5. Реноут NavGraph добавляется только в Task 4 (компилируемость каждого коммита соблюдена).