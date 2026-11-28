# MoonPair R8 / ProGuard Rules

# Preserve Kotlin metadata & Compose / Coroutines internals
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Keep our enum values & data classes used for preferences / JSON serialization
-keepclassmembers enum com.reiux.moonpair.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Navigation3 route keys used at runtime
-keep class com.reiux.moonpair.HyperOsNavRoute** { *; }

# Strip debug/info logcat calls in release R8 builds (keep Log.w / Log.e intact)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Suppress optional desktop/JVM warnings from transitive libraries
-dontwarn java.lang.invoke.**
-dontwarn org.jetbrains.annotations.**
-dontwarn javax.annotation.**
