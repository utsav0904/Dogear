# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dogear.app.data.model.**$$serializer { *; }
-keepclassmembers class com.dogear.app.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.dogear.app.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Jsoup classes for reflection/selectors
-keep public class org.jsoup.** { public *; }

# Keep Room entities & WorkManager workers
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep WebView JS extraction safe & avoid stripping OkHttp/Coil internals
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
