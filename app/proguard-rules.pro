-keep class * extends androidx.room.RoomDatabase { *; }
-keep @dagger.hilt.** class * { *; }
-dontwarn dagger.hilt.**
-keep class com.example.financetrackercompose.data.** { *; }
-keep class com.example.financetrackercompose.viewmodels.** { *; }

