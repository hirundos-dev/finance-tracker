// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt.android) apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}

// --- Instrumented-тесты: модули без src/androidTest (backlog 13.8) ---
// AGP и для них собирает пустой test APK без раннера в classpath, из-за чего
// `./gradlew connectedDebugAndroidTest` падал с ClassNotFoundException.
// Пустых прогонов не нужно: выключаем connected-задачу там, где тестов нет.
subprojects {
    if (!projectDir.resolve("src/androidTest").isDirectory) {
        tasks.matching { it.name.startsWith("connected") && it.name.endsWith("AndroidTest") }
            .configureEach { enabled = false }
    }
}

// --- Границы модулей (правила: docs/architecture/module-boundaries.md) ---

private val projectDependencyPattern = Regex("""project\(\s*"(:[\w:]+)"\s*\)""")

private fun declaredProjectDependencies(moduleDir: File): Set<String> {
    val buildFile = moduleDir.resolve("build.gradle.kts")
    if (!buildFile.isFile) return emptySet()
    return projectDependencyPattern.findAll(buildFile.readText())
        .mapTo(sortedSetOf()) { it.groupValues[1] }
}

private fun boundaryViolations(path: String, dependencies: Set<String>): List<String> {
    val violations = mutableListOf<String>()
    fun report(dependency: String, rule: String) {
        violations += "$path -> $dependency ($rule)"
    }

    dependencies.filter { it == ":app" }.forEach { report(it, "на :app зависит только :app") }
    if (path.startsWith(":core:")) {
        dependencies.filter { it.startsWith(":feature:") }
            .forEach { report(it, ":core не зависит от :feature") }
    }
    if (path.startsWith(":feature:")) {
        dependencies.filter { it.startsWith(":feature:") }
            .forEach { report(it, ":feature не зависит от другой :feature") }
    }
    if (path == ":core:data") {
        dependencies.filter { it == ":core:ui" || it == ":core:designsystem" }
            .forEach { report(it, ":core:data не зависит от UI-модулей") }
    }
    if (path == ":core:presentation") {
        dependencies.filter { it == ":core:designsystem" }
            .forEach { report(it, ":core:presentation не зависит от :core:designsystem") }
    }
    return violations
}

tasks.register("checkModuleBoundaries") {
    group = "verification"
    description = "Проверяет правила зависимостей между модулями"
    doLast {
        val modules = subprojects
            .filter { it.file("build.gradle.kts").isFile }
            .sortedBy { it.path }
        val violations = modules.flatMap { module ->
            boundaryViolations(module.path, declaredProjectDependencies(module.projectDir))
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Нарушены границы модулей (docs/architecture/module-boundaries.md):\n" +
                    violations.joinToString("\n") { "  - $it" }
            )
        }
        logger.lifecycle("Границы модулей соблюдены: ${modules.size} модулей.")
    }
}
