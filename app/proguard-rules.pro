# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.huang.qingka.**$$serializer { *; }
-keepclassmembers class com.huang.qingka.** {
    *** Companion;
}
-keepclasseswithmembers class com.huang.qingka.** {
    kotlinx.serialization.KSerializer serializer(...);
}
