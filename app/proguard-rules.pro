# =====================================================================
# Ayush Khoj Browser (AetherBrowse) — R8 Full Mode ProGuard Rules
# =====================================================================

# Preserve source file & line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# ---- Kotlin Coroutines ----
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# ---- AndroidX WebKit & JavaScript Bridges ----
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
-keep class androidx.webkit.** { *; }
-dontwarn androidx.webkit.**

# ---- Room Database ----
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-dontwarn androidx.room.paging.**

# ---- Moshi JSON Serialization ----
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}

# ---- OkHttp3 & Okio ----
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# ---- Biometric ----
-keep class androidx.biometric.** { *; }

# ---- Coil ----
-dontwarn coil.**

# ---- ZXing QR Code ----
-dontwarn com.google.zxing.**

# ---- R8 Safe Optimization Rules ----
-allowaccessmodification

# ---- AndroidX Lifecycle, ViewModel & DataStore ----
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application);
}
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# ---- WebView Clients & App Core Engines ----
-keep class * extends android.webkit.WebViewClient { *; }
-keep class * extends android.webkit.WebChromeClient { *; }
-keep class com.example.AyushKhojApp { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.ui.browser.BrowserViewModel { *; }
-keep class com.example.engine.** { *; }
-keep class com.example.privacy.** { *; }

# ---- App Core Models, OTA & Anti-Tamper Integrity ----
-keep class com.example.data.local.entity.** { *; }
-keep class com.example.core.config.** { *; }
-keep class com.example.core.preferences.** { *; }
-keep class com.example.update.** { *; }
-keep class com.example.core.security.VerifiedCreatorIdentity { *; }
-keep class com.example.core.security.IntegrityCheckResult { *; }

# Strip all verbose/debug/info logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}
