# Add project specific ProGuard rules here.
#
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# 信封叠放 WebView bridge: keep the methods the bundled page calls.
-keepclassmembers class com.zilo1002.cangxia.ui.home.LetterStackBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# 2.5.1: true obfuscation. The blanket -dontobfuscate and the whole-package
# data keep are gone; only names something outside compiled references
# depends on stay.
#
# Room finds AppDatabase_Impl by the canonicalname + "_Impl" convention, so
# RoomDatabase subclasses keep their class names (room-runtime's consumer
# rules say the same). Entity members stay because database column names
# are derived from the field names, and existing databases and backups
# written by older versions must keep matching.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keepclassmembers class com.zilo1002.cangxia.data.Note { *; }
-keepclassmembers class com.zilo1002.cangxia.data.Draft { *; }
-keepclassmembers class com.zilo1002.cangxia.data.Attachment { *; }
-keepclassmembers class com.zilo1002.cangxia.data.NoteRevision { *; }

# Enums are persisted by constant name in a few places (reader prefs:
# ReaderFlipMode / ReaderFlipCover; countdown calendar signature: Repeat),
# so constant names must survive the 2.5.0 -> 2.5.1 upgrade unchanged.
-keepclassmembers enum * { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
