# Firebase and Google Play Services
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Keep your data models (POJOs) - DO NOT OBFUSCATE
-keep class com.example.simpletrackingui.User { *; }
-keep class com.example.simpletrackingui.Expense { *; }
-keep class com.example.simpletrackingui.Payment { *; }
-keepclassmembers class com.example.simpletrackingui.User { *; }
-keepclassmembers class com.example.simpletrackingui.Expense { *; }
-keepclassmembers class com.example.simpletrackingui.Payment { *; }

# Keep all classes in the package
-keep class com.example.simpletrackingui.** { *; }

# --- WORKMANAGER & ROOM FIX (CRITICAL) ---
# This prevents the "Failed to create an instance of class androidx.work.impl.WorkDatabase" crash
-keep class androidx.work.impl.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.work.impl.**
-keep class androidx.startup.** { *; }

# MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }
-dontwarn com.github.mikephil.charting.**

# AndroidX and UI
-keep class androidx.appcompat.** { *; }
-keep class com.google.android.material.** { *; }
-keep class androidx.biometric.** { *; }
-keep class com.example.simpletrackingui.databinding.** { *; }

# Keep line numbers for debugging
-keepattributes SourceFile,LineNumberTable
