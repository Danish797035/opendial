# OpenDial R8 / ProGuard keep rules (release hardening + shrinking)
# Keep Telecom entry points referenced by AndroidManifest.xml
-keep class com.danish.opendial.OpenDialApp { *; }
-keep class com.danish.opendial.MainActivity { *; }
-keep class com.danish.opendial.InCallActivity { *; }
-keep class com.danish.opendial.call.OpenDialInCallService { *; }
-keep class com.danish.opendial.call.OpenDialCallScreeningService { *; }
-keep class com.danish.opendial.call.CallActionReceiver { *; }
-keep class com.danish.opendial.util.NoteReminderReceiver { *; }
-keep class com.danish.opendial.util.ReminderBootReceiver { *; }
-keep class com.danish.opendial.widget.QuickDialWidgetProvider { *; }

# Keep Compose and Kotlin metadata/coroutines safe
-dontwarn kotlin.reflect.**
-dontwarn java.lang.instrument.**
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class kotlin.Metadata { *; }

# org.json / Android platform APIs
-keep class org.json.** { *; }
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve line numbers for readable crash reports without exposing identifiers
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
