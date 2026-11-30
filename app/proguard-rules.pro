# TDLib: classes are created and read from native code via JNI
-keep class org.drinkless.tdlib.** { *; }
-dontwarn org.drinkless.tdlib.**

# Keep line numbers for readable crash logs
-keepattributes SourceFile,LineNumberTable

# Media3 session service is referenced from the manifest (kept automatically), playback classes ship their own rules
-dontwarn javax.annotation.**
-dontwarn org.checkerframework.**
-dontwarn com.google.errorprone.annotations.**
