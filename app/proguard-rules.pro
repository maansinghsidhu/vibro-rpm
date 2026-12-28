# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.vibrorpm.**$$serializer { *; }
-keepclassmembers class com.northfield.vibrorpm.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.vibrorpm.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep class com.northfield.vibrorpm.data.local.** { *; }
-dontwarn androidx.room.paging.**

# Play Billing v8
-keep class com.android.billingclient.api.** { *; }

# Firebase & Credentials
-keepattributes Signature, Exceptions
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }

# Glance AppWidget
-keep class com.northfield.vibrorpm.widget.** { *; }
