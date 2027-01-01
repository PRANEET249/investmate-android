# Preserve line numbers for Play Console Crashlytics / ANR deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room Database, DAOs & Entities
-keep class com.investmate.app.data.local.InvestMateDatabase { *; }
-keep class com.investmate.app.data.local.entity.** { *; }
-keep class com.investmate.app.data.local.dao.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Google Mobile Ads SDK & Mediation
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }
-keep class com.google.ads.mediation.admob.AdMobAdapter { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Strip verbose debug logs from Release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Preserve AdSize static methods for Large Anchored Adaptive Banner resolution
-keep class com.google.android.gms.ads.AdSize {
    public static *;
}

# Preserve WorkManager CoroutineWorker constructor under R8
-keep class com.investmate.app.core.reminders.MonthlyReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
