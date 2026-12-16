# Room, navigation, serialization and Compose ship their own consumer rules.
# Keep the Room database implementation (created reflectively on Android as a fallback).
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Ktor / supabase-kt: optional logging and JVM-only classes that Android doesn't have.
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-dontwarn io.ktor.util.debug.**

# supabase-kt and Ktor use reflection and service lookup in places; keep them whole (stability first).
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }
-keep class io.github.stableboy1.cookbook.social.** { *; }
-dontwarn io.ktor.**
