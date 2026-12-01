# ============================================================
# LOG STRIPPING
# ============================================================
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
    public static int println(...);
}

# ============================================================
# ATTRIBUTES (required for reflection, annotations, generics)
# ============================================================
-keepattributes *Annotation*, Signature, Exceptions, InnerClasses

# ============================================================
# ACTIVITIES
# ============================================================
-keep public class * extends android.app.Activity
-keep public class * extends androidx.activity.ComponentActivity { *; }

# ============================================================
# APP MODELS / DATA
# ============================================================
-keep class mob.alarm.solupp.data.** { *; }
-keep class mob.alarm.solupp.models.** { *; }
-keep class mob.alarm.solupp.features.card_vault.data.** { *; }
-keepclassmembers class mob.alarm.solupp.ui.** {
    public <init>(...);
}

# ============================================================
# ROOM
# ============================================================
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.PrimaryKey <fields>;
    @androidx.room.ColumnInfo <fields>;
    @androidx.room.TypeConverter <methods>;
}
-dontwarn androidx.room.paging.**

# ============================================================
# KOTLINX SERIALIZATION
# ============================================================
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class ** { *; }
-keepclassmembers class ** {
    *** Companion;
    static final kotlinx.serialization.descriptors.SerialDescriptor $serializer;
}
-keepclassmembers class ** {
    @kotlinx.serialization.SerialName <fields>;
}

# ============================================================
# KOIN (official rule — reflection-heavy)
# ============================================================
-keep class org.koin.** { *; }
-keep class kotlin.Metadata { *; }

# ============================================================
# PARCELABLE
# ============================================================
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# ============================================================
# VIEW BINDING
# ============================================================
-keepclassmembers class **.databinding.** {
    public static <methods>;
    public <init>(...);
}

# ============================================================
# VIEWMODELS
# ============================================================
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# ============================================================
# ML KIT — LATIN ONLY (FULL R8-SAFE)
# ============================================================
# Public API entry points
-keep class com.google.mlkit.vision.text.TextRecognition { *; }
-keep class com.google.mlkit.vision.text.TextRecognizer { *; }
-keep class com.google.mlkit.vision.text.Text { *; }
-keep class com.google.mlkit.vision.text.Text$* { *; }

# ⚠️ CRITICAL: keep the whole vision.text tree
-keep class com.google.mlkit.vision.text.** { *; }
-keep class com.google.mlkit.vision.common.** { *; }

# Latin script recognizer
-keep class com.google.mlkit.vision.text.latin.** { *; }

# ⚠️ CRITICAL: ML Kit common — component registrar / MlKitContext.
#   Stripping any of these causes the NPE you saw in TextRecognition.getClient().
-keep class com.google.mlkit.common.** { *; }
-keep class com.google.mlkit.common.internal.** { *; }
-keep class com.google.mlkit.common.sdkinternal.** { *; }

# GMS internal reflection targets
-keep class com.google.android.gms.internal.mlkit_vision_text** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_common** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_common** { *; }

# If you use play-services-mlkit-text-recognition (bundled variant):
-keep class com.google.android.gms.internal.mlkit_vision_text_bundled.** { *; }

# Firebase component discovery (ML Kit uses this pattern internally)
-keep class com.google.firebase.components.** { *; }
-keep class com.google.firebase.** { *; }

# RemoteModel annotation target
-keepclassmembers class * {
    @com.google.mlkit.common.model.RemoteModel *;
}

-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.firebase.**

# ============================================================
# GLANCE APP WIDGET
# ============================================================
-keepclassmembers class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keepclassmembers class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidget
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
-dontwarn androidx.glance.**
# Glance ActionCallback (critical for clickable actions)
-keep class * implements androidx.glance.appwidget.action.ActionCallback { *; }

# General Glance protection
-keep class androidx.glance.appwidget.** { *; }
-keepclassmembers class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }


# Glance
-keep class androidx.glance.** { *; }
-keep class androidx.glance.appwidget.** { *; }

# WorkManager (Glance uses it internally for sessions)
-keep class androidx.work.** { *; }
-keep class androidx.work.impl.** { *; }

# If using DataStore for widget state
-keep class androidx.datastore.** { *; }

# If using kotlinx.serialization for widget state
-keepattributes *Annotation*, InnerClasses
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}



# Uncomment ONLY if you use a custom GlanceStateDefinition:
# -keep class * implements androidx.glance.state.GlanceStateDefinition { *; }

# Uncomment ONLY if you use ActionCallback (actionRunCallback):
# -keep class * extends androidx.glance.appwidget.action.ActionCallback { *; }

# ============================================================
# YOUR CUSTOM WIDGET PACKAGE
# ============================================================
-keep class mob.alarm.solupp.features.add_card_widget.** { *; }

# ============================================================
# SUPPRESS WARNINGS
# ============================================================
-dontwarn kotlinx.serialization.**
-dontwarn org.koin.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**