# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in C:\Users\cpmon\AppData\Local\Android\Sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools-proguard.html

# OkHttp rules
-keepattributes Signature
-keepattributes *Annotation*
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**

# Jsoup rules
-keep class org.jsoup.** { *; }

# Coil
-keep class coil.** { *; }
-dontwarn coil.**

# Media3 / ExoPlayer
# Media3 usually bundles its own rules, but these ensure session stability
-keep class androidx.media3.session.** { *; }
-keep interface androidx.media3.session.** { *; }

# Keep data classes that might be serialized/deserialized via reflection or Jsoup
-keep class dk.Android.Cpmonster.StreamPlayer.data.** { *; }

# General Kotlin and Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepnames class kotlinx.coroutines.android.AndroidExceptionPreHandler {}
-keepnames class kotlinx.coroutines.android.AndroidDispatcherFactory {}
