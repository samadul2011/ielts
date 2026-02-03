# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve line number information for debugging stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ===================================
# General Android Rules
# ===================================
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes Exceptions
-keepattributes InnerClasses
-keepattributes EnclosingMethod

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep custom views
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Keep onClick methods referenced in XML
-keepclassmembers class * extends android.app.Activity {
    public void *(android.view.View);
}

# Keep Parcelables
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# ===================================
# ViewBinding Rules
# ===================================
-keep class * extends androidx.viewbinding.ViewBinding {
    public static ** bind(android.view.View);
    public static ** inflate(android.view.LayoutInflater);
}
-keep class com.samadul.ielts.databinding.** { *; }

# ===================================
# AndroidX and Architecture Components
# ===================================
# ViewModel
-keep class * extends androidx.lifecycle.ViewModel {
    <init>();
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application);
}

# LiveData
-keep class androidx.lifecycle.LiveData { *; }
-keep class androidx.lifecycle.MutableLiveData { *; }

# Lifecycle
-keepclassmembers class ** {
    @androidx.lifecycle.OnLifecycleEvent *;
}

# RecyclerView
-keep class androidx.recyclerview.widget.RecyclerView$ViewHolder {
    public <init>(...);
}

# ===================================
# Kotlin Rules
# ===================================
-keep class kotlin.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# ===================================
# Retrofit & OkHttp Rules
# ===================================
-keepattributes Signature
-keepattributes Exceptions
-keepattributes *Annotation*

# Retrofit
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# OkHttp Platform
-dontwarn okhttp3.internal.platform.**
-keep class okhttp3.internal.platform.** { *; }

# ===================================
# Gson Rules
# ===================================
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# Prevent stripping of generic type information in Gson
-keepattributes Signature
-keep class * implements java.io.Serializable { *; }

# ===================================
# App Model Classes
# ===================================
# Keep all data classes and models
-keep class com.samadul.ielts.ListeningTest { *; }
-keep class com.samadul.ielts.ReadingTest { *; }
-keep class com.samadul.ielts.ReadingQuestion { *; }
-keep class com.samadul.ielts.WritingTask { *; }
-keep class com.samadul.ielts.SpeakingPrompt { *; }
-keep class com.samadul.ielts.Question { *; }

# Keep network and repository classes
-keep class com.samadul.ielts.network.** { *; }
-keep class com.samadul.ielts.repository.** { *; }

# Keep ViewModels
-keep class com.samadul.ielts.*ViewModel { *; }
-keep class com.samadul.ielts.*ViewModel$* { *; }

# Keep Adapters
-keep class com.samadul.ielts.*Adapter { *; }
-keep class com.samadul.ielts.*Adapter$* { *; }

# ===================================
# WebView Rules
# ===================================
-keepclassmembers class * extends android.webkit.WebViewClient {
    public void *(android.webkit.WebView, java.lang.String, android.graphics.Bitmap);
    public boolean *(android.webkit.WebView, java.lang.String);
}
-keepclassmembers class * extends android.webkit.WebChromeClient {
    public void *(android.webkit.WebView, java.lang.String);
}

# JavaScript Interface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# ===================================
# TextToSpeech and MediaRecorder
# ===================================
-keep class android.speech.tts.** { *; }
-keep class android.media.MediaRecorder { *; }
-keep class android.media.MediaPlayer { *; }

# ===================================
# Material Design
# ===================================
-keep class com.google.android.material.** { *; }
-dontwarn com.google.android.material.**
-dontnote com.google.android.material.**

# ===================================
# Reflection Rules
# ===================================
# Keep classes accessed via reflection
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# ===================================
# Remove Logging in Production
# ===================================
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}

# ===================================
# Optimization Settings
# ===================================
# Allow aggressive optimization
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification
-dontpreverify

# ===================================
# Suppress Warnings
# ===================================
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn java.lang.instrument.ClassFileTransformer
-dontwarn sun.misc.SignalHandler
