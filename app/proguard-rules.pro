# Add project specific ProGuard rules here.
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.aixwallet.** { *; }
-keepclassmembers class com.aixwallet.** { *; }
-keep interface com.aixwallet.** { *; }
