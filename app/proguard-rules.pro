# Preserve Kotlin Serialization, Navigation Compose @Serializable routes & Room entities
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve @Serializable classes, routes, and serializers in Kyoutify
-keep,includedescriptorclasses class com.example.data.repository.**$$serializer { *; }
-keepclassmembers class com.example.data.repository.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.data.repository.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.example.ui.navigation.** { *; }
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep class com.example.model.** { *; }
-keep class com.example.auth.** { *; }
-keep class com.example.data.remote.** { *; }
-keep @androidx.annotation.Keep class * { *; }

# Firebase Auth & Firestore
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }
-dontwarn com.google.firebase.**

# Media3 & Room keep rules
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# Strip verbose debug logs in release builds (preserve Log.w & Log.e)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
