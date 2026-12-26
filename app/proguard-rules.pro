# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Gson / models stored as JSON
-keep class com.example.zamerpro.Class.** { *; }
-keepclassmembers class * {
    <init>(...);
}

# Enums used in persisted data
-keepclassmembers enum com.example.zamerpro.** { *; }

# Compose / coroutines
-dontwarn org.jetbrains.annotations.**
