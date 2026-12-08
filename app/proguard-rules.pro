# Keep KLIPSUP JS bridge methods
-keepclassmembers class app.aliasnull.klipsup.** {
    @android.webkit.JavascriptInterface <methods>;
}
