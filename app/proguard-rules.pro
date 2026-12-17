# Mindful ProGuard / R8 Release Rules

# Preserve source file and line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable

# Kotlinx Serialization (type-safe Navigation Compose routes)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities and database
-keep class com.example.data.local.** { *; }

# WorkManager workers and Hilt EntryPoints
-keep class com.example.worker.** { *; }
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
