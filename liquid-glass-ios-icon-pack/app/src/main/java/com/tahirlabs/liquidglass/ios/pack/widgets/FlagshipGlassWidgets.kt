package com.tahirlabs.liquidglass.ios.pack.widgets

import android.content.Intent
import android.provider.AlarmClock
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.tahirlabs.liquidglass.ios.pack.R

// === 1x2 Vertical Liquid Glass Tiles ===

class ClockGlassWidget : LiquidGlassStretchedWidget(
    drawableResId = R.drawable.st_clock_1x2,
    label = "Liquid Glass Clock",
    candidatePackages = listOf(
        "com.coloros.alarmclock",
        "com.oneplus.deskclock",
        "com.google.android.deskclock",
        "com.android.deskclock",
    ),
    fallbackAction = AlarmClock.ACTION_SHOW_ALARMS,
)

class ClockGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockGlassWidget()
}

class FilesGlassWidget : LiquidGlassStretchedWidget(
    drawableResId = R.drawable.st_my_files_1x2,
    label = "Liquid Glass My Files",
    candidatePackages = listOf(
        "com.coloros.filemanager",
        "com.oplus.filemanager",
        "com.oneplus.filemanager",
        "com.google.android.apps.nbu.files",
        "com.android.documentsui",
        "com.google.android.documentsui",
    ),
)

class FilesGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FilesGlassWidget()
}

class NotesGlassWidget : LiquidGlassStretchedWidget(
    drawableResId = R.drawable.st_notes_realme_1x2,
    label = "Liquid Glass Notes",
    candidatePackages = listOf(
        "com.coloros.note",
        "com.oplus.note",
        "com.oneplus.note",
        "com.google.android.keep",
    ),
)

class NotesGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NotesGlassWidget()
}

class WeatherGlassWidget : LiquidGlassStretchedWidget(
    drawableResId = R.drawable.st_weather_1x2,
    label = "Liquid Glass Weather",
    candidatePackages = listOf(
        "com.coloros.weather2",
        "com.coloros.weather",
        "com.oplus.weather",
        "com.google.android.googlequicksearchbox",
    ),
)

class WeatherGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherGlassWidget()
}

// === 2x1 Horizontal Liquid Glass Tiles ===

class GalleryGlassWidget : LiquidGlassStretchedWidget(
    drawableResId = R.drawable.st_photos_realme_2x1,
    label = "Liquid Glass Gallery",
    candidatePackages = listOf(
        "com.coloros.gallery3d",
        "com.oplus.gallery3d",
        "com.oneplus.gallery",
        "com.google.android.apps.photos",
    ),
    fallbackCategory = Intent.CATEGORY_APP_GALLERY,
)

class GalleryGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GalleryGlassWidget()
}

class MusicGlassWidget : LiquidGlassStretchedWidget(
    drawableResId = R.drawable.st_music_note_2x1,
    label = "Liquid Glass Music",
    candidatePackages = listOf(
        "com.heytap.music",
        "com.oppo.music",
        "com.coloros.music",
        "com.google.android.apps.youtube.music",
        "com.spotify.music",
    ),
    fallbackCategory = Intent.CATEGORY_APP_MUSIC,
)

class MusicGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MusicGlassWidget()
}

class GeminiGlassWidget : LiquidGlassStretchedWidget(
    drawableResId = R.drawable.st_gemini_2x1,
    label = "Liquid Glass Gemini",
    candidatePackages = listOf(
        "com.google.android.apps.bard",
        "com.google.android.googlequicksearchbox",
    ),
)

class GeminiGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GeminiGlassWidget()
}

class WhatsAppGlassWidget : LiquidGlassStretchedWidget(
    drawableResId = R.drawable.st_whatsapp_2x1,
    label = "Liquid Glass WhatsApp",
    candidatePackages = listOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
    ),
)

class WhatsAppGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WhatsAppGlassWidget()
}
