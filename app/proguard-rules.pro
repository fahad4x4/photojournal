# ---------- عام ----------
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keep class kotlin.Metadata { *; }

# ---------- Room ----------
-keep class com.fahad.photojournal.data.local.** { *; }

# ---------- Hilt / Dagger ----------
-keep,allowobfuscation @interface dagger.hilt.** { *; }
-keep class dagger.hilt.** { *; }
-keepclasseswithmembernames class * { @javax.inject.Inject <init>(...); }

# ---------- WorkManager ----------
-keep class com.fahad.photojournal.data.reminder.ReminderWorker { *; }
-keep class * extends androidx.work.ListenableWorker { <init>(...); }

# ---------- MapLibre (يستخدم JNI وتفكير) ----------
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.**
-keep class com.mapbox.** { *; }
-dontwarn com.mapbox.**

# ---------- JSON ----------
-keep class org.json.** { *; }

# ---------- Coil ----------
-dontwarn okhttp3.**
-dontwarn okio.**
