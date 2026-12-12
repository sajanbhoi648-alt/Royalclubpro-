# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep class names for readable stack traces and for reflections used by
# Firestore (it builds models from documents by field name) and Moshi.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

-keep class com.example.domain.model.** { *; }
-keep class com.example.data.firebase.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.google.firebase.firestore.* <fields>;
}
-keep class * implements com.google.firebase.firestore.PropertyName { *; }

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
