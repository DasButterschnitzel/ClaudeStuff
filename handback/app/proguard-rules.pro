# Handback release rules. Kotlin serialization needs its generated serializers kept.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class dev.tmp.handback.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.tmp.handback.**$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class dev.tmp.handback.** {
    *** Companion;
    *** INSTANCE;
}
# No logging in release builds.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
