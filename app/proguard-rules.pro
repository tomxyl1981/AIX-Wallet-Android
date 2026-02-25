# AIX Wallet ProGuard Rules

# Keep all app classes
-keep class com.aixwallet.** { *; }
-keep interface com.aixwallet.** { *; }

# Keep BouncyCastle
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

# Keep OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Keep Retrofit
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }

# Keep Gson
-keep class com.google.gson.** { *; }
-keepattributes *Annotation*
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep model classes
-keep class com.aixwallet.wallet.** { *; }
-keep class com.aixwallet.network.model.** { *; }
-keep class com.aixwallet.crypto.skycoin.** { *; }

# Keep crypto classes
-keep class com.aixwallet.crypto.** { *; }

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Suppress R8 warnings
-dontwarn reactor.blockhound.integration.BlockHoundIntegration
-dontwarn io.netty.**
-keep class io.netty.** { *; }

# Keep line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
