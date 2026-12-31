# Keep Kotlin serialization, Room entities, and domain enums
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.shike.fasting.**$$serializer { *; }
-keepclassmembers class com.shike.fasting.** {
    *** Companion;
}
-keepclasseswithmembers class com.shike.fasting.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.shike.fasting.data.local.entity.** { *; }
-keep class com.shike.fasting.data.repository.ShikeBackupBundle { *; }
-keepclassmembers enum com.shike.fasting.** { *; }

