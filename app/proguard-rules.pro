# Resovyn ProGuard / R8 Rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keep class com.resovyn.music.data.innertube.** { *; }
-keep class com.resovyn.music.data.lyrics.** { *; }
-keep class com.resovyn.music.data.db.** { *; }
-keep class com.resovyn.music.domain.** { *; }
-keep class com.resovyn.music.playback.EqSettings { *; }
-keep class com.resovyn.music.playback.PersistedQueueState { *; }

# Kotlinx Serialization serializers
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}
-keep,includedescriptorclasses class com.resovyn.music.**$$serializer { *; }

# Media3 / ExoPlayer HLS & AudioProcessors
-keep class androidx.media3.exoplayer.hls.** { *; }
-dontwarn androidx.media3.**

# OkHttp / Okio / Coil
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn java.lang.invoke.**
-dontwarn coil3.**
