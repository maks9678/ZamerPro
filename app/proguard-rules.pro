# Room, Compose, Navigation, Lifecycle (ViewModel) и корутины несут свои consumer-правила.

# Читаемые стек-трейсы вместе с mapping.txt
-keepattributes SourceFile,LineNumberTable

# Room: база и сущности
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Gson 2.9.1 своих правил не несет: без этих строк TypeToken теряет тип в R8 full mode
-keepattributes Signature, *Annotation*
-keep,allowobfuscation,allowshrinking class com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken

# Модели, которые Gson читает по именам полей
-keep class com.example.zamerpro.Class.** { *; }
-keepclassmembers enum com.example.zamerpro.** { *; }
