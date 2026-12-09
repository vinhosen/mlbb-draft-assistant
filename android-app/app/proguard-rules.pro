# Keep JNA native dispatch and UniFFI generated bindings
-keep class com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.** { *; }
-keep class com.mlbb.draft.bridge.** { *; }
-dontwarn com.sun.jna.**
