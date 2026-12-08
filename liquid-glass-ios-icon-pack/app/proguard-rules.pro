-keep class com.tahirlabs.liquidglass.ios.pack.widgets.** { *; }
-keepclassmembers class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    public <init>();
}
-keepclassmembers class * extends androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
-keepclassmembers class com.tahirlabs.liquidglass.ios.pack.R$* {
    public static <fields>;
}
