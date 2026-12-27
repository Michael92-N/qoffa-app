# Qoffa WebView app - R8 rules.
# The Activity is referenced from the manifest and the framework calls it back,
# so keep it and its members untouched.
-keep class dev.qoffa.app.MainActivity { *; }

# Anything exposed to the page through a WebView JavaScript bridge.
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# WebView callbacks are invoked by the framework, never from our own code.
-keep class * extends android.webkit.WebViewClient { *; }
-keep class * extends android.webkit.WebChromeClient { *; }
