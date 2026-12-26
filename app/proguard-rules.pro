# Disha - Rajasthan GK — R8 / ProGuard Release Rules
# Preserves Kotlinx Serialization, Ktor, Supabase DTOs, Room entities, and WorkManager workers.

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Kotlinx Serialization (official keep rules for R8 full mode)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.disha.app.**$$serializer { *; }
-keepclassmembers class com.disha.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.disha.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.disha.app.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.disha.app.** { *; }

# Domain models, Room entities, and Supabase/Cloudflare remote DTOs
-keep class com.disha.app.domain.model.** { *; }
-keep class com.disha.app.data.local.entity.** { *; }
-keep class com.disha.app.data.remote.** { *; }

# Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# WorkManager background sync worker (instantiated via reflection)
-keep class com.disha.app.data.sync.** extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Ktor HTTP client & Android engine
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.atomicfu.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
