# Keep JNA native dispatch and UniFFI generated bindings
-keep class com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.** { *; }
-keep class com.mlbb.draft.bridge.** { *; }
-dontwarn com.sun.jna.**

# Keep Google ML Kit Text Recognition classes
-keep class com.google.mlkit.vision.text.** { *; }
-dontwarn com.google.mlkit.**
