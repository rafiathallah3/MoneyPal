-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class com.anonymous.MoneyPal.data.remote.** { *; }
-keep class com.anonymous.MoneyPal.data.local.** { *; }

# Keep kotlinx.serialization generated serializers and companions
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class * {
    public static kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.anonymous.MoneyPal.**$$serializer { *; }
-keepclassmembers class com.anonymous.MoneyPal.** {
    *** Companion;
}
-keepclasseswithmembers class com.anonymous.MoneyPal.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep OkHttp / Kotlin coroutines metadata used by reflection
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
