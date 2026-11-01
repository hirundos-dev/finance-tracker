plugins {
    id("com.android.library")
}

android {
    namespace = "com.example.marle.core.common"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    testOptions {
        // LauncherIconControllerTest мокает Context/PackageManager (mockk);
        // returnDefaultValues отвечает дефолтами на незатронутые вызовы android.jar —
        // так же, как в :app, где эти тесты жили раньше.
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    // javax.inject для EventHelper (@Singleton/@Inject).
    implementation(libs.hilt.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotest.assertions.core.jvm)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    // Тесты переехали сюда из :app (utils: DateMask, FormatUtils, LauncherIcon*).
    testImplementation(libs.mockk)
}
