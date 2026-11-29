# Auralis R8 / ProGuard Rules

# Preserve line numbers and source file names for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Auralis Domain & Service Entrypoints
-keep class com.auralis.music.domain.** { *; }
-keep class com.auralis.music.player.PlaybackService { *; }
-keep class com.auralis.music.service.AuralisDownloadService { *; }

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# NewPipeExtractor & Rhino JS Engine (required for YouTube stream extraction)
-keep class org.schabi.newpipe.extractor.** { *; }
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.schabi.newpipe.extractor.**
-dontwarn org.mozilla.javascript.**
-dontwarn org.jsoup.**
-dontwarn org.commonmark.**
-dontwarn com.grack.nanojson.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Kotlin Coroutines & Annotations
-dontwarn kotlinx.coroutines.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# AppAuth OAuth 2.0 PKCE
-keep class net.openid.appauth.** { *; }
-dontwarn net.openid.appauth.**

# SMBJ (Read-only SMB2/3 LAN source)
-keep class com.hierynomus.smbj.** { *; }
-dontwarn com.hierynomus.**
-dontwarn net.engio.mbassy.**
-dontwarn javax.el.**
-dontwarn javax.security.auth.kerberos.**
-dontwarn org.ietf.jgss.**
-dontwarn javax.naming.**
-dontwarn org.bouncycastle.**
