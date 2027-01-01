# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
-keep class com.avero.atomicreminder.data.local.** { *; }

# Kotlin serialization
-keepattributes *Annotation*, InnerClasses, Signature, Exception
-dontnote kotlinx.serialization.**
-keep,includedescriptorclasses class com.avero.atomicreminder.**$$serializer { *; }
-keepclassmembers class com.avero.atomicreminder.** {
    *** Companion;
}
-keepclasseswithmembers class com.avero.atomicreminder.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.avero.atomicreminder.data.backup.** { *; }

# WorkManager
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}

# AdMob / Play Services Ads
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.ads.** { *; }
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.ads.**

# UMP consent SDK
-keep class com.google.android.ump.** { *; }
-dontwarn com.google.android.ump.**

# Keep reminder and focus receivers
-keep class com.avero.atomicreminder.notify.** { *; }
