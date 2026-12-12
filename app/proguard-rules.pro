# Dawak R8 / ProGuard optimization & keep rules

# Keep line numbers & source file metadata for clean crash stack traces
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep all @Keep annotated classes and members (Firebase/Firestore models, Room, etc.)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Firestore data models and POJO deserialization constructors/fields
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName *;
    @com.google.firebase.firestore.DocumentId *;
}

# Keep Room entities, DAOs, and generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Keep AndroidX Lifecycle ViewModels & SavedState constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# Keep BroadcastReceivers and Notification entrypoints referenced from AndroidManifest
-keep class com.example.notifications.** { *; }

# Keep Kotlin Metadata & Coroutines internals used by reflection/Flow
-keep class kotlin.Metadata { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Strip verbose and debug logs in release builds to avoid runtime string allocation & logcat overhead
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
