# Keep kotlinx.serialization models, serializers, and metadata
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.momeword.app.** { *; }
-keep,includedescriptorclasses class com.momeword.app.**$$serializer { *; }
-keepclassmembers class com.momeword.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.momeword.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities, DAOs, database, domain models, online/importer DTOs
-keep class com.momeword.app.data.local.** { *; }
-keep class com.momeword.app.data.ai.** { *; }
-keep class com.momeword.app.data.importer.** { *; }
-keep class com.momeword.app.data.online.** { *; }
-keep class com.momeword.app.domain.model.** { *; }

# Keep Application, MainActivity, BroadcastReceivers, and WorkManager Workers
-keep class com.momeword.app.MomeWordApp { *; }
-keep class com.momeword.app.MainActivity { *; }
-keep class com.momeword.app.notification.** { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# OkHttp / Okio optional TLS provider warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
