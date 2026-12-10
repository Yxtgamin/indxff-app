# Firebase Realtime Database serialization & Kotlin metadata
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepclassmembers class com.indxff.** { *; }
-keep class com.indxff.core.model.** { *; }
-keepnames class com.google.firebase.database.**

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
