# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Optimization settings
-optimizationpasses 5
-allowaccessmodification
-repackageclasses ''

# Keep native methods for JNI
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep LlamaInference JNI interface
-keep class com.assistant.data.ai.LlamaInference { *; }
-keepclassmembers class com.assistant.data.ai.LlamaInference {
    native <methods>;
}

# Keep ONNX Runtime classes
-keep class ai.onnxruntime.** { *; }

# Keep Room entities and DAOs
-keep class com.assistant.data.local.entity.** { *; }
-keep interface com.assistant.data.local.dao.** { *; }

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.lifecycle.HiltViewModel { *; }

# Keep serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.assistant.**$$serializer { *; }
-keepclassmembers class com.assistant.** {
    *** Companion;
}
-keepclasseswithmembers class com.assistant.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Compose classes
-keep class androidx.compose.** { *; }
-keep class androidx.compose.runtime.** { *; }

# Keep Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Keep OkHttp for model downloads
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Keep DataStore
-keep class androidx.datastore.*.** { *; }

