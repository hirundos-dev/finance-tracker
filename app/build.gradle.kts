plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.example.marle"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.marle"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }


    buildFeatures {
        compose = true
    }

    lint {
        // AGP намеренно удержан на 9.3.3 (см. gradle/libs.versions.toml): это верхняя
        // поддерживаемая версия для текущего Android Studio и Kotlin 2.4.20 (9.4.x несовместим).
        disable += "AndroidGradlePluginVersion"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    sourceSets {
        getByName("androidTest") {
            // Схемы Room теперь принадлежат :core:data (там живёт FinanceDatabase).
            assets.directories.add("$projectDir/../core/data/schemas")
        }
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:presentation"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:backup"))
    implementation(project(":feature:reminders"))
    implementation(project(":feature:transactions"))
    implementation(project(":feature:categories"))
    implementation(project(":feature:goals"))
    implementation(project(":feature:cashback"))
    implementation(project(":feature:overview"))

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

    implementation(libs.kotlinx.coroutines.android)
    // Версия-пин, НЕ мёртвая зависимость: код её не импортирует, но она нужна
    // транзитивно. androidx.room:room-migration (приходит через room-testing в androidTest)
    // читает bundle-схемы через kotlinx-serialization-json 1.8.x, а navigation и
    // lifecycle-viewmodel-savedstate тянут 1.7.3. Объявлено именно в implementation:
    // AGP consistent resolution наследует выбранную здесь 1.8.1 в тестовый classpath —
    // без этой строки dependencyInsight показывает room-migration 1.8.1 -> 1.7.3.
    implementation(libs.kotlinx.serialization.json)

    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.paging.runtime.ktx)
    implementation(libs.androidx.paging.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.work.compiler)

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
    androidTestImplementation(libs.androidx.room.runtime)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.kotest.assertions.core.jvm)
    androidTestImplementation(libs.turbine)
}

// Границы модулей проверяются вместе с `:app:check` (а значит и `./gradlew check`).
tasks.named("check") {
    dependsOn(rootProject.tasks.named("checkModuleBoundaries"))
}