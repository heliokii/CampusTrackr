# ONNX Runtime reaches Java classes via JNI/reflection
-keep class ai.onnxruntime.** { *; }

# Keep kotlinx.serialization generated companions, $$serializer classes, and Navigation/Supabase DTOs under R8
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }

-keep,includedescriptorclasses class io.github.heliokii.campustrackr.**$$serializer { *; }
-keepclassmembers class io.github.heliokii.campustrackr.** { *** Companion; }
-keepclasseswithmembers class io.github.heliokii.campustrackr.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class io.github.heliokii.campustrackr.data.** { *; }
-keep class io.github.heliokii.campustrackr.navigation.** { *; }

# Supabase Kotlin SDK & Ktor reflection/serializers
-keep class io.github.jan.supabase.** { *; }
-dontwarn java.lang.management.**
-dontwarn org.slf4j.**
