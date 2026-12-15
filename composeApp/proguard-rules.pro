# Room, navigation, serialization and Compose ship their own consumer rules.
# Keep the Room database implementation (created reflectively on Android as a fallback).
-keep class * extends androidx.room.RoomDatabase { <init>(); }
