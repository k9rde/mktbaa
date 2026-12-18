-keepattributes SourceFile,LineNumberTable,*Annotation*

# Keep all @Keep classes and Firestore/Update DTO models
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * { *; }

# Keep project data models & JSON DTOs
-keep class com.example.data.** { *; }
-keep class com.example.update.** { *; }

# Firebase & Google Sign-In Credential Manager
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.**

# ZXing QR generator
-keep class com.google.zxing.** { *; }
