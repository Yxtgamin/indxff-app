# Firebase Realtime Database serialization & Kotlin metadata
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepclassmembers class com.indxff.** { *; }
-keep class com.indxff.core.model.** { *; }
-keepnames class com.google.firebase.database.**

# AdMob & Google UMP Consent SDK
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }
-dontwarn com.google.android.gms.ads.**

# AndroidX Credentials & Google Sign-In
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
