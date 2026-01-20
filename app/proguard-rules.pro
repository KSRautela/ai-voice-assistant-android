# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep llama.cpp native library
-keep class de.kherud.llama.** { *; }
-keepclassmembers class de.kherud.llama.** { *; }

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}
