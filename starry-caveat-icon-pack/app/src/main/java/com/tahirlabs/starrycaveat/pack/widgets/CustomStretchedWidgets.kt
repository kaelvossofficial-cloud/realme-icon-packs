package com.tahirlabs.starrycaveat.pack.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.tahirlabs.starrycaveat.pack.R
import com.tahirlabs.starrycaveat.pack.data.PackRepository
import com.tahirlabs.starrycaveat.pack.wallpaper.AutoWallpaperEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object CustomWidgetPrefsKeys {
    val DrawableName = stringPreferencesKey("st_drawable_name")
    val TargetPackage = stringPreferencesKey("target_package")
    val Label = stringPreferencesKey("tile_label")
}

data class PendingCustomTileConfig(
    val drawableName: String,
    val targetPackage: String,
    val label: String,
)

object CustomWidgetPendingStore {
    private const val PREF_NAME = "starry_custom_widget_pending"

    fun savePending(
        context: Context,
        orientation: String,
        drawableName: String,
        targetPackage: String,
        label: String,
    ) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("drawable_$orientation", drawableName)
            .putString("pkg_$orientation", targetPackage)
            .putString("label_$orientation", label)
            .apply()
    }

    fun getPending(context: Context, orientation: String): PendingCustomTileConfig? {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val drawable = sp.getString("drawable_$orientation", null)?.takeIf { it.isNotBlank() } ?: return null
        val pkg = sp.getString("pkg_$orientation", "").orEmpty()
        val label = sp.getString("label_$orientation", drawable).orEmpty()
        return PendingCustomTileConfig(drawable, pkg, label)
    }
}

class PinWidgetSuccessReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        val orientation = intent.getStringExtra(EXTRA_ORIENTATION) ?: "1x2"
        val pending = CustomWidgetPendingStore.getPending(context, orientation)
        val drawableName = intent.getStringExtra(EXTRA_DRAWABLE_NAME) ?: pending?.drawableName ?: return
        val targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE) ?: pending?.targetPackage.orEmpty()
        val label = intent.getStringExtra(EXTRA_LABEL) ?: pending?.label ?: drawableName

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[CustomWidgetPrefsKeys.DrawableName] = drawableName
                    prefs[CustomWidgetPrefsKeys.TargetPackage] = targetPackage
                    prefs[CustomWidgetPrefsKeys.Label] = label
                }
                val widget = if (orientation == "1x2") {
                    CustomVerticalStretchedWidget()
                } else {
                    CustomHorizontalStretchedWidget()
                }
                widget.update(context, glanceId)
            }
            pendingResult.finish()
        }
    }

    companion object {
        const val EXTRA_DRAWABLE_NAME = "extra_drawable_name"
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_ORIENTATION = "extra_orientation"
    }
}

abstract class CustomStretchedGlanceWidget(
    private val orientation: String,
    private val defaultDrawableRes: Int,
    private val defaultLabel: String,
    private val defaultPackage: String,
) : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val pendingFallback = CustomWidgetPendingStore.getPending(context, orientation)
        val storedPrefs = runCatching {
            getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        }.getOrNull()
        val resolvedName = storedPrefs?.get(CustomWidgetPrefsKeys.DrawableName)
            ?.takeIf { it.isNotBlank() }
            ?: pendingFallback?.drawableName
            ?: context.resources.getResourceEntryName(defaultDrawableRes)
        val isNight = withContext(Dispatchers.IO) {
            runCatching {
                val settings = AutoWallpaperEngine.settingsFlow(context).first()
                AutoWallpaperEngine.isNightModeNow(context, settings)
            }.getOrDefault(false)
        }
        val modeBitmap = withContext(Dispatchers.IO) {
            PackRepository.loadDrawableBitmapForMode(context, resolvedName, isNight, maxDimPx = 420)
        }

        provideContent {
            val prefs = currentState<Preferences>()
            val drawableName = prefs[CustomWidgetPrefsKeys.DrawableName] ?: pendingFallback?.drawableName
            val targetPackage = prefs[CustomWidgetPrefsKeys.TargetPackage]
                ?: pendingFallback?.targetPackage?.takeIf { it.isNotBlank() }
                ?: defaultPackage
            val label = prefs[CustomWidgetPrefsKeys.Label]
                ?: pendingFallback?.label?.takeIf { it.isNotBlank() }
                ?: defaultLabel

            val resId = if (!drawableName.isNullOrBlank()) {
                val resolved = context.resources.getIdentifier(
                    drawableName,
                    "drawable",
                    context.packageName,
                )
                if (resolved != 0) resolved else defaultDrawableRes
            } else {
                defaultDrawableRes
            }

            val finalBitmap = if (drawableName.isNullOrBlank() || drawableName == resolvedName) {
                modeBitmap
            } else {
                PackRepository.loadDrawableBitmapForMode(context, drawableName, isNight, maxDimPx = 420)
            }

            val params = actionParametersOf(
                WidgetActionKeys.CandidatePackages to targetPackage,
            )

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(28.dp)
                    .clickable(actionRunCallback<LaunchTargetAppAction>(params)),
            ) {
                Image(
                    provider = finalBitmap?.let { ImageProvider(it) } ?: ImageProvider(resId),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(28.dp),
                )
            }
        }
    }
}

class CustomVerticalStretchedWidget : CustomStretchedGlanceWidget(
    orientation = "1x2",
    defaultDrawableRes = R.drawable.st_clock_1x2,
    defaultLabel = "Custom Starry 1x2 Tile",
    defaultPackage = "com.coloros.alarmclock",
)

class CustomVerticalStretchedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CustomVerticalStretchedWidget()
}

class CustomHorizontalStretchedWidget : CustomStretchedGlanceWidget(
    orientation = "2x1",
    defaultDrawableRes = R.drawable.st_weather_2x1,
    defaultLabel = "Custom Starry 2x1 Tile",
    defaultPackage = "com.coloros.weather2",
)

class CustomHorizontalStretchedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CustomHorizontalStretchedWidget()
}
