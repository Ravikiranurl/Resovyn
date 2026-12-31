# Resovyn ProGuard / R8 Rules (tightened for smaller, faster release APK)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

# Kotlinx Serialization serializers & models
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}
-keep,includedescriptorclasses class com.resovyn.music.**$$serializer { *; }
-keepclassmembers class com.resovyn.music.** {
    *** Companion;
}
-keepclasseswithmembers class com.resovyn.music.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.resovyn.music.playback.EqSettings { *; }
-keep class com.resovyn.music.playback.EqPreset { *; }
-keep class com.resovyn.music.playback.PersistedQueueState { *; }

# Room entities & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.resovyn.music.data.db.** { *; }
-keep class com.resovyn.music.data.db.PlaylistWithCount { *; }
-keep class com.resovyn.music.data.db.ArtistPlayStat { *; }

# Media3 / ExoPlayer HLS & AudioProcessors
-keep class androidx.media3.exoplayer.hls.HlsMediaSource$Factory { *; }
-dontwarn androidx.media3.**

# OkHttp / Okio / Coil
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn java.lang.invoke.**
-dontwarn coil3.**
