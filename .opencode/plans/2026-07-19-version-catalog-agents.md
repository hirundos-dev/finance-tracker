# Version Catalog + KSP Migration + AGENTS.md Sync

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Migrate from inline dependency strings to Gradle Version Catalog (`libs.versions.toml`), migrate Hilt from kapt to KSP, and synchronize AGENTS.md with actual project state.

**Tech Stack:** Gradle 9.3.1, AGP 8.13.2, Kotlin 2.0.20, KSP 2.0.20-1.0.25, Hilt 2.52, Room 2.6.1

---

## Task 1: Rewrite Version Catalog

**Files:**
- Rewrite: `gradle/libs.versions.toml`

**Current state:** File exists but is stale (AGP 9.1.0 vs real 8.13.2, Kotlin 2.2.10 vs real 2.0.20) and unused.

**Target `libs.versions.toml`:**

```toml
[versions]
agp = "8.13.2"
kotlin = "2.0.20"
ksp = "2.0.20-1.0.25"
hilt = "2.52"
room = "2.6.1"
coroutines = "1.9.0"
composeBom = "2024.11.00"
navigationCompose = "2.9.7"
lifecycle = "2.8.7"
activityCompose = "1.10.1"
coreKtx = "1.15.0"
paging = "3.3.2"
hiltNavigationCompose = "1.2.0"
materialIconsExtended = "1.7.8"
junit = "4.13.2"
kotest = "5.9.1"
turbine = "1.2.0"
mockk = "1.13.13"
espressoCore = "3.6.1"
androidxJunit = "1.2.1"
roomTesting = "2.6.1"
orgJson = "20231013"

[libraries]
# AndroidX Core
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }

# Lifecycle
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }

# Activity
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }

# Compose BOM
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
androidx-compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended", version.ref = "materialIconsExtended" }

# Navigation
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }

# Room
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-room-paging = { group = "androidx.room", name = "room-paging", version.ref = "room" }
androidx-room-testing = { group = "androidx.room", name = "room-testing", version.ref = "room" }

# Paging
androidx-paging-runtime-ktx = { group = "androidx.paging", name = "paging-runtime-ktx", version.ref = "paging" }
androidx-paging-compose = { group = "androidx.paging", name = "paging-compose", version.ref = "paging" }

# Hilt
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
hilt-navigation-compose = { group = "androidx.hilt", name = "hilt-navigation-compose", version.ref = "hiltNavigationCompose" }

# Coroutines
kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutines" }

# Testing
junit = { group = "junit", name = "junit", version.ref = "junit" }
kotest-assertions-core-jvm = { group = "io.kotest", name = "kotest-assertions-core-jvm", version.ref = "kotest" }
turbine = { group = "app.cash.turbine", name = "turbine", version.ref = "turbine" }
mockk = { group = "io.mockk", name = "mockk", version.ref = "mockk" }
androidx-test-ext-junit = { group = "androidx.test.ext", name = "junit", version.ref = "androidxJunit" }
androidx-test-espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espressoCore" }
org-json = { group = "org.json", name = "json", version.ref = "orgJson" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt-android = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
```

- [ ] **Step 1:** Write `gradle/libs.versions.toml`
- [ ] **Step 2:** Verify file syntax (no typos in group/name/version.ref)

---

## Task 2: Migrate Root build.gradle.kts to Version Catalog

**Files:**
- Modify: `build.gradle.kts` (root)

**Current:**
```kotlin
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
    id("com.google.devtools.ksp") version "2.0.20-1.0.25" apply false
    id("com.google.dagger.hilt.android") version "2.52" apply false
}
```

**Target:**
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt.android) apply false
}
```

- [ ] **Step 1:** Edit root `build.gradle.kts`
- [ ] **Step 2:** Verify `./gradlew projects` resolves

---

## Task 3: Migrate app/build.gradle.kts to Version Catalog + KSP

**Files:**
- Modify: `app/build.gradle.kts`

**Changes:**
1. Replace all inline dependency strings with `libs.xxx` references
2. Replace `kapt("com.google.dagger:hilt-compiler:2.52")` → `ksp(libs.hilt.compiler)`
3. Remove `kotlin("kapt")` plugin
4. Remove `kapt { correctErrorTypes = true }` block

**Target plugins block:**
```kotlin
plugins {
    id(libs.plugins.android.application.get())
    id(libs.plugins.kotlin.android.get())
    id(libs.plugins.kotlin.compose.get())
    id(libs.plugins.ksp.get())
    id(libs.plugins.hilt.android.get())
}
```

**Target dependencies block:**
```kotlin
dependencies {
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.coroutines.android)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.room.paging)

    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.paging.runtime.ktx)
    implementation(libs.androidx.paging.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Additional testing
    testImplementation(libs.kotest.assertions.core.jvm)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
```

- [ ] **Step 1:** Edit `app/build.gradle.kts` — plugins block (remove kapt)
- [ ] **Step 2:** Edit `app/build.gradle.kts` — dependencies block (catalog refs)
- [ ] **Step 3:** Remove `kapt { correctErrorTypes = true }` block

---

## Task 4: Verify Compilation

- [ ] **Step 1:** `./gradlew assembleDebug` — should build successfully
- [ ] **Step 2:** `./gradlew testDebugUnitTest` — unit tests should pass
- [ ] **Step 3:** If no device: `./gradlew assembleDebugAndroidTest` — verify androidTest compiles

**Expected:** KSP generates Hilt code correctly. No `ClassNotFoundException` or DI errors.

**Risk:** Hilt KSP may generate slightly different code paths than kapt. If Hilt DI fails at runtime (app crash on launch), revert to kapt and investigate.

---

## Task 5: Sync AGENTS.md

**Files:**
- Modify: `AGENTS.md`

**Changes:**

1. **Architecture line 54:** `collectAsState()` → `collectAsStateWithLifecycle()`
   - Current: `ViewModel exposes a single StateFlow<UiState> per screen, collected via collectAsState().`
   - New: `ViewModel exposes a single StateFlow<UiState> per screen, collected via collectAsStateWithLifecycle().`

2. **Testing section (lines 91-94):** Update to reflect actual state
   - Current: "Currently only placeholder ExampleUnitTest and ExampleInstrumentedTest."
   - New: List actual test coverage (FormatUtils, DateUtils, CSVHelper, BackupManager, CategoriesViewModel, TransactionDao, CategoryDao, GoalDao)
   - Current: "JUnit5, Turbine for Flow"
   - New: "JUnit4 + Kotest assertions, Turbine for Flow, MockK for ViewModel mocking"
   - Add: `./gradlew testDebugUnitTest` for unit tests, `./gradlew connectedAndroidTest` for instrumented tests

3. **Testing section:** Add note about Hilt KSP
   - After Task 3, Hilt uses KSP instead of kapt. Add to DI section: "Hilt code generation via KSP (not kapt)."

- [ ] **Step 1:** Edit AGENTS.md line 54 (collectAsState → collectAsStateWithLifecycle)
- [ ] **Step 2:** Edit AGENTS.md testing section
- [ ] **Step 3:** Edit AGENTS.md DI section (Hilt KSP note)

---

## Task 6: Commit

- [ ] **Step 1:** `git add -A`
- [ ] **Step 2:** `git commit -m "build: migrate to version catalog + Hilt KSP, sync AGENTS.md"`

---

## Verification Checklist

| Check | Command | Expected |
|-------|---------|----------|
| Version catalog resolves | `./gradlew projects` | No errors |
| Compilation | `./gradlew assembleDebug` | BUILD SUCCESSFUL |
| Unit tests | `./gradlew testDebugUnitTest` | All PASS |
| AndroidTest compilation | `./gradlew assembleDebugAndroidTest` | BUILD SUCCESSFUL |
| Hilt DI works | Install APK, launch app | No crash, navigation works |
| AGENTS.md accuracy | Read file | Matches actual project state |
