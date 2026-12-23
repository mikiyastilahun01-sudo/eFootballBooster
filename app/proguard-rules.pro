# Keep app entry points and system services
-keep class com.example.efootballbooster.MainActivity { *; }
-keep class com.example.efootballbooster.BoostVpnService { *; }
-keep class com.example.efootballbooster.FloatingHudService { *; }

# Keep readable line numbers for crash debugging
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin Coroutines safety
-dontwarn kotlinx.coroutines.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
