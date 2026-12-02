# Preserve line numbers for production stack traces; hide original file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin / Kotlin reflection metadata
-keep class kotlin.Metadata { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Room (androidx.room)
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Database class * { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.TypeConverter class * { *; }
-keep class **_Impl { *; }
-dontwarn androidx.room.paging.**
-keep class com.happypuppy.simpletinygarden.data.local.** { *; }

# Koin 4.x
-keep class com.happypuppy.simpletinygarden.di.** { *; }
-keep class com.happypuppy.simpletinygarden.audio.** { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-dontwarn org.koin.**

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.debug.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# AndroidX DataStore (Preferences)
-dontwarn androidx.datastore.**

# AndroidX Navigation Compose (@Serializable routes)
-keepnames class androidx.navigation.** { *; }
-dontwarn androidx.navigation.**
-keep class com.happypuppy.simpletinygarden.presentation.navigation.** { *; }
-keepclassmembers class com.happypuppy.simpletinygarden.presentation.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.happypuppy.simpletinygarden.presentation.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Jetpack Compose
-dontwarn androidx.compose.**
