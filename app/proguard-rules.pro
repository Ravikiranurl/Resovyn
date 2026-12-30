# Sonora ProGuard / R8 Rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keep class com.sonora.music.data.innertube.** { *; }
-keep class com.sonora.music.data.lyrics.** { *; }
-keep class com.sonora.music.data.db.** { *; }
-keep class com.sonora.music.domain.** { *; }
-keep class com.sonora.music.playback.EqSettings { *; }
-keep class com.sonora.music.playback.PersistedQueueState { *; }

# Kotlinx Serialization serializers
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}
-keep,includedescriptorclasses class com.sonora.music.**$$serializer { *; }

# Media3 / ExoPlayer HLS & AudioProcessors
-keep class androidx.media3.exoplayer.hls.** { *; }
-dontwarn androidx.media3.**

# OkHttp / Okio / Coil
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn java.lang.invoke.**
-dontwarn coil3.**
