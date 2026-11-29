# Preserve Kotlin Serialization & Room entities
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.example.data.repository.**$$serializer { *; }
-keepclassmembers class com.example.data.repository.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.data.repository.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Media3 & Room keep rules
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
