-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt

# Keep kotlinx.serialization generated serializers & companions for domain models
-keep,includedescriptorclasses class com.wearos.arcanedungeon.domain.model.**$$serializer { *; }
-keepclassmembers class com.wearos.arcanedungeon.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.wearos.arcanedungeon.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep enum values used in serialization
-keepclassmembers enum com.wearos.arcanedungeon.domain.model.** {
    *;
}
