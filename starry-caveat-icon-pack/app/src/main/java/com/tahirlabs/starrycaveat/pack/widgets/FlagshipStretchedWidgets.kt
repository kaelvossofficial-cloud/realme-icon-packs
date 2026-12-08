package com.tahirlabs.starrycaveat.pack.widgets

import android.content.Intent
import android.provider.AlarmClock
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.tahirlabs.starrycaveat.pack.R

// === 1x2 Vertical Flagship Stretched Tiles ===

class ClockStretchedWidget : StarryStretchedGlanceWidget(
    drawableResId = R.drawable.st_clock_1x2,
    label = "Starry Clock",
    candidatePackages = listOf(
        "com.coloros.alarmclock",
        "com.oneplus.deskclock",
        "com.google.android.deskclock",
        "com.android.deskclock",
    ),
    fallbackAction = AlarmClock.ACTION_SHOW_ALARMS,
)

class ClockStretchedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockStretchedWidget()
}

class FilesStretchedWidget : StarryStretchedGlanceWidget(
    drawableResId = R.drawable.st_my_files_1x2,
    label = "Starry My Files",
    candidatePackages = listOf(
        "com.coloros.filemanager",
        "com.oplus.filemanager",
        "com.oneplus.filemanager",
        "com.google.android.apps.nbu.files",
        "com.android.documentsui",
        "com.google.android.documentsui",
    ),
)

class FilesStretchedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FilesStretchedWidget()
}

class NotesStretchedWidget : StarryStretchedGlanceWidget(
    drawableResId = R.drawable.st_notes_realme_1x2,
    label = "Starry Notes",
    candidatePackages = listOf(
        "com.coloros.note",
        "com.oplus.note",
        "com.oneplus.note",
        "com.google.android.keep",
    ),
)

class NotesStretchedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NotesStretchedWidget()
}

// === 2x1 Horizontal Flagship Stretched Tiles ===

class GalleryStretchedWidget : StarryStretchedGlanceWidget(
    drawableResId = R.drawable.st_photos_realme_2x1,
    label = "Starry Gallery",
    candidatePackages = listOf(
        "com.coloros.gallery3d",
        "com.oplus.gallery3d",
        "com.oneplus.gallery",
        "com.google.android.apps.photos",
    ),
    fallbackCategory = Intent.CATEGORY_APP_GALLERY,
)

class GalleryStretchedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GalleryStretchedWidget()
}

class MusicStretchedWidget : StarryStretchedGlanceWidget(
    drawableResId = R.drawable.st_music_note_2x1,
    label = "Starry Music",
    candidatePackages = listOf(
        "com.heytap.music",
        "com.oppo.music",
        "com.coloros.music",
        "com.google.android.apps.youtube.music",
        "com.spotify.music",
    ),
    fallbackCategory = Intent.CATEGORY_APP_MUSIC,
)

class MusicStretchedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MusicStretchedWidget()
}

class WeatherStretchedWidget : StarryStretchedGlanceWidget(
    drawableResId = R.drawable.st_weather_2x1,
    label = "Starry Weather",
    candidatePackages = listOf(
        "com.coloros.weather2",
        "com.coloros.weather",
        "com.oplus.weather",
        "com.google.android.googlequicksearchbox",
    ),
)

class WeatherStretchedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherStretchedWidget()
}
