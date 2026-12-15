pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "marle"
include(
    ":app",
    ":core:common",
    ":core:designsystem",
    ":core:ui",
    ":core:data",
    ":core:presentation",
    ":feature:settings",
    ":feature:backup",
    ":feature:reminders",
    ":feature:transactions",
    ":feature:categories",
    ":feature:goals",
    ":feature:tasks",
    ":feature:cashback",
    ":feature:overview",
    ":feature:car",
)
 
