# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# 信封叠放 WebView bridge: keep the methods the bundled page calls.
-keepclassmembers class com.zilo1002.cangxia.ui.home.LetterStackBridge {
    @android.webkit.JavascriptInterface <methods>;
}
