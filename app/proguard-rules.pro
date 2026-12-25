# VYORA Release R8 / ProGuard Rules

# Preserve stack trace line numbers (obfuscated source name)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations & generic signatures for Firestore / Moshi / Retrofit reflection
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep @Keep annotated classes and members (all Firestore data models)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep all VYORA data model classes for Firestore serialization
-keep class com.example.data.model.** { *; }

# Keep Firebase Messaging service entry point
-keep class com.example.core.VyoraMessagingService { *; }

# Moshi & Retrofit
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**

# Coroutines
-dontwarn kotlinx.coroutines.**
