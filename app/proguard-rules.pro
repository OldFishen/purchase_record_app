# Default ProGuard rules for AccountBook
-keepclassmembers class * extends androidx.room.RoomDatabase {
    abstract <methods>;
}
-keep class com.example.accountbook.data.database.entity.** { *; }
