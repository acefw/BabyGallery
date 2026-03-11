# Add project specific ProGuard rules here.

# Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.babygallery.**$$serializer { *; }
-keepclassmembers class com.babygallery.** {
    *** Companion;
}
-keepclasseswithmembers class com.babygallery.** {
    kotlinx.serialization.KSerializer serializer(...);
}
