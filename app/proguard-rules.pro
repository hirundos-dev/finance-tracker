# Правила R8 для release-сборки (app/build.gradle.kts: isMinifyEnabled = true).
#
# Пакет обязан совпадать с namespace приложения (app/build.gradle.kts: com.example.marle).
# Здесь до 2026-10-06 стоял `com.example.financetrackercompose` — пакет, которого в проекте
# нет, поэтому правила ничего не защищали и выглядели как страховка, которой не было.

-keep class * extends androidx.room.RoomDatabase { *; }
-keep @dagger.hilt.** class * { *; }
-dontwarn dagger.hilt.**

# Room-домен: entity/DAO/репозитории. Правило широкое; сужение — отдельная задача
# (см. docs/archive/backlog-done.md, 12.17: первый release-прогон состоялся 2026-10-29).
-keep class com.example.marle.data.** { *; }
