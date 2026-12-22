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

# 2.5.1: true obfuscation. Keep database column field names only; class and
# method names remain eligible for obfuscation. Room's generated adapters use
# compiled references, while the field names define stable entity/schema names.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keepclassmembers class com.zilo1002.cangxia.data.Note { <fields>; }
-keepclassmembers class com.zilo1002.cangxia.data.Draft { <fields>; }
-keepclassmembers class com.zilo1002.cangxia.data.Attachment { <fields>; }
-keepclassmembers class com.zilo1002.cangxia.data.NoteRevision { <fields>; }
-keepclassmembers class com.zilo1002.cangxia.data.NoteComment { <fields>; }
-keepclassmembers class com.zilo1002.cangxia.data.Warehouse { <fields>; }

# Values are persisted through Enum.name()/valueOf(), so preserve only the
# named constants whose string values form stored preferences/records.
-keepclassmembers enum com.zilo1002.cangxia.ui.preview.ReaderFlipMode {
    public static final * SCROLL;
    public static final * FLIP;
    public static final * VOLUME;
}
-keepclassmembers enum com.zilo1002.cangxia.ui.preview.ReaderFlipCover {
    public static final * SMOOTH;
    public static final * COVER;
    public static final * NONE;
}
-keepclassmembers enum com.zilo1002.cangxia.data.templates.Countdown$Repeat {
    public static final * NONE;
    public static final * YEARLY;
    public static final * MONTHLY;
}
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
