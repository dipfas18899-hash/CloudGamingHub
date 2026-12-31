# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.cloudgaminghub.app.**$$serializer { *; }
-keepclassmembers class com.cloudgaminghub.app.** { *** Companion; }
-keepclasseswithmembers class com.cloudgaminghub.app.** { kotlinx.serialization.KSerializer serializer(...); }

# WebView JavaScript Interface bridge
-keepclassmembers class com.cloudgaminghub.app.feature.streaming.WebRtcJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# Room entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
