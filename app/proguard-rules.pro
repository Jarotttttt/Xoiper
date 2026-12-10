# Keep Linphone SDK JNI & callbacks
-keep class org.linphone.** { *; }
-dontwarn org.linphone.**

# Keep Room database & entities
-keep class com.xoiper.android.core.database.** { *; }
