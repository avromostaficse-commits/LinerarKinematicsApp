# Keep Room database implementations
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Preserve Kotlin enum lookup methods used by DataStore persistence
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}