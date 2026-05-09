# Firebase
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Model classes (needed for Firebase deserialization)
-keep class com.canteenqplus.models.** { *; }
-keepclassmembers class com.canteenqplus.models.** {
    public <init>();
    *;
}

# Keep enum values
-keepclassmembers enum * { *; }
