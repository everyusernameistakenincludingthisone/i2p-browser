# i2p Browser R8 / ProGuard optimization rules (consumer ARMv8+ release)

# Preserve Room entities, DAOs, and generated database classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep Quick Settings Tiles, Foreground Service, and Application entrypoints
-keep class com.example.I2pBrowserApp { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.service.** { *; }

# Keep WebView proxy override and AndroidX WebKit classes
-keep class androidx.webkit.** { *; }
-dontwarn org.chromium.support_lib_boundary.**

# Keep BiometricPrompt and CameraX reflection targets
-keep class androidx.biometric.** { *; }
-keep class androidx.camera.** { *; }

# Keep OkHttp / Okio clean under R8 full mode
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep ZXing core QR encoder/decoder classes intact
-keep class com.google.zxing.** { *; }

# Strip noisy debug/verbose logging in production release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
