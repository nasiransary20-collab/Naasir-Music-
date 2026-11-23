# ==============================================================================
# Naasir Music - R8 Shrinking, DEX Optimization & Obfuscation Rules
# ==============================================================================

# Preserve clean stack traces (file names stripped, line numbers preserved)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations, generics, and enclosing metadata required by Kotlin/Compose/Room/Firebase
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Keep Kotlin metadata & reflection helpers cleanly
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.reflect.**

# Keep MainActivity & declared background Services / Receivers
-keep class com.example.MainActivity { *; }
-keep class com.example.audio.MediaPlaybackService { *; }
-keep class com.example.audio.FloatingPlayerService { *; }
-keep class com.example.audio.VolumeOverlayService { *; }
-keep class androidx.media.session.MediaButtonReceiver { *; }

# Keep AndroidX Media & MediaSession callbacks
-keep class android.support.v4.media.** { *; }
-keep class androidx.media.** { *; }
-dontwarn androidx.media.**

# Keep Room Database, DAOs, and Entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>(...);
}
-dontwarn androidx.room.**

# Keep resource classes referenced dynamically (e.g. ResourcesCompat.getFont / R.raw / R.drawable)
-keepclassmembers class com.example.R$* {
    public static <fields>;
}

# Keep Model classes & Serialized / Firestore / State classes cleanly
-keep class com.example.model.** { *; }
-keep class com.example.sync.CloudPartyState { *; }
-keep class com.example.sync.LocalPartyState { *; }
-keep class com.example.audio.AudioEngineTelemetry { *; }
-keep class com.example.audio.PlayerState { *; }

# Coroutines & Flow R8 safety
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**
-dontwarn sun.misc.Unsafe

# Firebase (Firestore, Auth, AppCheck, AI Logic) & Credential Manager
-keepattributes Exceptions
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_snuff.IgnoreJRERequirement

# OkHttp / Coil / Retrofit safety
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Strip verbose/debug logging calls in release DEX for smaller bytecode & faster runtime
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
